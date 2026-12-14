package com.riftwise.app

import com.riftwise.app.data.DataPackVerifier
import com.riftwise.app.data.PackFile
import com.riftwise.app.data.PackManifest
import java.io.File
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.util.Base64
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DataPackIconTest {
  private val keys: KeyPair =
    KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1")) }.generateKeyPair()

  private val contents =
    linkedMapOf(
      "champions.json" to "{}".toByteArray(),
      "patches.json" to "{\"p\":1}".toByteArray(),
      "items.json" to "{\"i\":1}".toByteArray(),
      "icons/champions/reksai.webp" to byteArrayOf(1, 2, 3),
      "icons/abilities/reksai_q.webp" to byteArrayOf(4, 5, 6),
    )

  private fun keyFor(path: String) =
    if (path.startsWith("icons/")) "icon:" + path.removePrefix("icons/").removeSuffix(".webp") else path.removeSuffix(".json")

  private fun manifestJson(paths: Map<String, String> = contents.keys.associateBy { keyFor(it) }, sign: Boolean = true): String {
    val files = JSONObject()
    paths.forEach { (k, p) ->
      files.put(k, JSONObject().put("path", p).put("sha256", DataPackVerifier.sha256Hex(contents[p] ?: ByteArray(0))))
    }
    val o = JSONObject().put("schema", 2).put("packVersion", 9).put("dataVersion", "t").put("files", files).put("signature", "AA==")
    if (!sign) return o.toString()
    val unsigned = DataPackVerifier.parseManifest(o.toString())
    return o.put("signature", sign(unsigned)).toString()
  }

  private fun sign(m: PackManifest): String =
    Signature.getInstance("SHA256withECDSA").run {
      initSign(keys.private)
      update(DataPackVerifier.payload(m))
      Base64.getEncoder().encodeToString(sign())
    }

  private fun bytes(m: PackManifest): MutableMap<PackFile, ByteArray> =
    m.installFiles.values.associateWith { contents.getValue(it.path) }.toMutableMap()

  @Test
  fun `icon paths are validated strictly`() {
    listOf("icons/champions/reksai.webp", "icons/abilities/reksai_q.webp", "icons/items/b-f_sword.webp", "icons/runes/x1.webp", "icons/spells/flash.webp")
      .forEach { assertTrue(it, DataPackVerifier.isSafeIconPath(it)) }
    listOf(
        "icons/champions/../reksai.webp",
        "icons/../champions.json",
        "icons/skins/reksai.webp",
        "icons/champions/RekSai.webp",
        "icons/champions/reksai.png",
        "icons/champions/sub/reksai.webp",
        "/icons/champions/reksai.webp",
        "icons/champions/.webp",
        "champions/reksai.webp",
        "icons/champions/rek sai.webp",
        "",
      )
      .forEach { assertFalse(it, DataPackVerifier.isSafeIconPath(it)) }
    assertTrue(DataPackVerifier.isIconKey("icon:champions/reksai"))
    assertFalse(DataPackVerifier.isIconKey("icon:champions/../x"))
    assertFalse(DataPackVerifier.isIconKey("icon:other/reksai"))
    assertFalse("icon files are not data files", DataPackVerifier.isSafePath("icons/champions/reksai.webp"))
  }

  @Test
  fun `manifest with icons parses and the v2 payload covers them sorted`() {
    val m = DataPackVerifier.parseManifest(manifestJson())
    assertEquals(setOf("icon:champions/reksai", "icon:abilities/reksai_q"), m.icons.keys)
    assertEquals(3, m.knownFiles.size)
    assertEquals(5, m.installFiles.size)
    assertTrue(DataPackVerifier.verifySignature(m, keys.public))
    assertNull(DataPackVerifier.check(m, bytes(m), keys.public))
    val rest = String(DataPackVerifier.payloadV2(m), Charsets.UTF_8).split("\n").drop(3)
    assertEquals(rest.sorted(), rest)
    assertTrue("icon:champions/reksai=${DataPackVerifier.sha256Hex(byteArrayOf(1, 2, 3))}" in rest)
    // Dropping an icon from the manifest breaks the signature.
    assertFalse(DataPackVerifier.verifySignature(m.copy(files = m.files - "icon:champions/reksai"), keys.public))
  }

  @Test
  fun `icon key must point at its own icon path`() {
    val good = contents.keys.associateBy { keyFor(it) }
    val bad =
      listOf(
        good + ("icon:champions/reksai" to "icons/champions/ahri.webp"),
        good + ("icon:champions/reksai" to "icons/champions/../../reksai.webp"),
        good + ("icon:champions/reksai" to "reksai.json"),
        good + ("champions" to "icons/champions/reksai.webp"),
        good + ("icon:skins/reksai" to "icons/skins/reksai.webp"),
      )
    bad.forEach { paths -> assertTrue(paths.toString(), runCatching { DataPackVerifier.parseManifest(manifestJson(paths, sign = false)) }.isFailure) }
  }

  @Test
  fun `missing tampered or oversized icon fails closed`() {
    val m = DataPackVerifier.parseManifest(manifestJson())
    val portrait = m.files.getValue("icon:champions/reksai")
    val missing = bytes(m).apply { remove(portrait) }
    assertEquals("missing icons/champions/reksai.webp", DataPackVerifier.check(m, missing, keys.public))
    val tampered = bytes(m).apply { put(portrait, byteArrayOf(9, 9, 9)) }
    assertEquals("hash icons/champions/reksai.webp", DataPackVerifier.check(m, tampered, keys.public))
    val huge = bytes(m).apply { put(portrait, ByteArray(DataPackVerifier.MAX_ICON_BYTES + 1)) }
    assertEquals("too large icons/champions/reksai.webp", DataPackVerifier.check(m, huge, keys.public))
    assertEquals("signature", DataPackVerifier.check(m, bytes(m)))
  }

  private fun repoFile(vararg candidates: String) = candidates.map { File(it) }.first { it.exists() }

  @Test
  fun `repo pack icons come from datapack-icons and are not bundled in the APK`() {
    val manifest = DataPackVerifier.parseManifest(File(TestData.packDir, "manifest.json").readText())
    val source = repoFile("../datapack-icons", "datapack-icons")
    val bundled = repoFile("src/main/assets/icons", "app/src/main/assets/icons")
    val sourceFiles =
      DataPackVerifier.ICON_KINDS.flatMap { kind ->
        File(source, kind).listFiles().orEmpty().filter { it.name.endsWith(".webp") }.map { "icons/$kind/${it.name}" }
      }
    assertEquals(sourceFiles.toSet(), manifest.icons.values.map { it.path }.toSet())
    manifest.icons.values.forEach { ref ->
      val src = File(source, ref.path.removePrefix("icons/"))
      assertEquals(ref.path, ref.sha256, DataPackVerifier.sha256Hex(src.readBytes()))
      assertEquals(ref.path, ref.sha256, DataPackVerifier.sha256Hex(File(TestData.packDir, ref.path).readBytes()))
      assertFalse("${ref.path} is also bundled", File(bundled, ref.path.removePrefix("icons/")).exists())
      assertTrue(ref.path, src.length() <= DataPackVerifier.MAX_ICON_BYTES)
    }
  }

  @Test
  fun `every champion has a portrait and ability icons in the APK or the pack`() {
    val manifest = DataPackVerifier.parseManifest(File(TestData.packDir, "manifest.json").readText())
    val bundled = repoFile("src/main/assets/icons", "app/src/main/assets/icons")
    val pack = manifest.icons.values.map { it.path }.toSet()
    fun exists(path: String) = path in pack || File(bundled, path.removePrefix("icons/")).exists()
    TestData.bundled.champions.forEach { c ->
      assertTrue(c.id, exists("icons/champions/${c.id}.webp"))
      c.abilities.mapNotNull { it.icon }.forEach { assertTrue(it, exists("icons/abilities/$it.webp")) }
    }
    val reksai = TestData.bundled.champion("reksai")!!
    assertEquals(5, reksai.abilities.count { it.icon != null })
    assertTrue("icons/champions/reksai.webp" in pack)
  }
}
