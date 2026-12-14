package com.riftwise.app

import com.riftwise.app.data.DataPackVerifier
import com.riftwise.app.data.GameDataParser
import com.riftwise.app.data.PackFile
import java.io.File
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DataPackTest {
  private val manifestText = File(TestData.packDir, "manifest.json").readText()
  private val manifest = DataPackVerifier.parseManifest(manifestText)

  private fun bundledDir() = listOf(File("src/main/assets/data"), File("app/src/main/assets/data")).first { it.exists() }

  private fun files(): Map<PackFile, ByteArray> =
    manifest.installFiles.values.associateWith { File(TestData.packDir, it.path).readBytes() }

  @Test
  fun `repo data pack is schema 2 and signed with the production key`() {
    assertEquals(2, manifest.schema)
    assertTrue(DataPackVerifier.verifySignature(manifest))
    assertNull(DataPackVerifier.check(manifest, files()))
  }

  @Test
  fun `repo data pack carries every extra`() {
    DataPackVerifier.ALL_KEYS.forEach { assertTrue(it, it in manifest.files) }
    assertFalse("guides stay bundled", "guides" in manifest.files)
    assertFalse("gold values stay bundled", "gold_values" in manifest.files)
  }

  @Test
  fun `published pack matches the data bundled in the APK`() {
    manifest.knownFiles.values.forEach { ref ->
      val bundled = File(bundledDir(), ref.path)
      assertTrue(ref.path, bundled.exists())
      assertEquals(ref.path, DataPackVerifier.sha256Hex(bundled.readBytes()), DataPackVerifier.sha256Hex(File(TestData.packDir, ref.path).readBytes()))
      assertEquals(ref.path, ref.sha256, DataPackVerifier.sha256Hex(bundled.readBytes()))
    }
  }

  @Test
  fun `every extra in the pack parses`() {
    val core =
      GameDataParser.parse(
        File(TestData.packDir, manifest.champions.path).readText(),
        File(TestData.packDir, manifest.patches.path).readText(),
        File(TestData.packDir, manifest.items.path).readText(),
        manifest.packVersion,
      )
    DataPackVerifier.EXTRA_KEYS.forEach { key ->
      val text = File(TestData.packDir, manifest.files.getValue(key).path).readText()
      DataPackVerifier.validateExtra(core, key, text)
    }
    assertFalse(DataPackVerifier.isValidExtra(core, "meta", "{\"tiers\": 3}"))
    assertFalse(DataPackVerifier.isValidExtra(core, "builds", "not json"))
  }

  @Test
  fun `v2 payload lists every file sorted by key`() {
    val text = String(DataPackVerifier.payloadV2(manifest), Charsets.UTF_8)
    val lines = text.split("\n")
    assertEquals("drakewise-pack-v2", lines[0])
    assertEquals(manifest.packVersion.toString(), lines[1])
    assertEquals(manifest.dataVersion, lines[2])
    val rest = lines.drop(3)
    assertEquals(manifest.files.size, rest.size)
    assertEquals(rest.sorted(), rest)
    assertTrue("champions=${manifest.champions.sha256}" in rest)
    assertTrue("builds=${manifest.files.getValue("builds").sha256}" in rest)
    assertTrue(DataPackVerifier.payload(manifest).contentEquals(DataPackVerifier.payloadV2(manifest)))
  }

  @Test
  fun `schema 1 manifest still verifies with the v1 payload`() {
    val text = javaClass.classLoader!!.getResource("pack_v1_manifest.json")!!.readText()
    val v1 = DataPackVerifier.parseManifest(text)
    assertEquals(1, v1.schema)
    assertEquals(setOf("champions", "patches", "items"), v1.files.keys)
    assertTrue(DataPackVerifier.verifySignature(v1))
    assertEquals("drakewise-pack-v1", String(DataPackVerifier.payload(v1), Charsets.UTF_8).lines().first())
    // The same manifest relabelled as schema 2 must not verify.
    assertFalse(DataPackVerifier.verifySignature(v1.copy(schema = 2)))
  }

  @Test
  fun `tampered file or manifest is rejected`() {
    val tamperedFiles = files().toMutableMap()
    tamperedFiles[manifest.patches] = "{\"patches\":[]}".toByteArray()
    assertEquals("hash patches.json", DataPackVerifier.check(manifest, tamperedFiles))

    val tamperedExtra = files().toMutableMap()
    tamperedExtra[manifest.files.getValue("meta")] = "{}".toByteArray()
    assertEquals("hash meta.json", DataPackVerifier.check(manifest, tamperedExtra))

    val missing = files().toMutableMap().apply { remove(manifest.files.getValue("counters")) }
    assertEquals("missing counters.json", DataPackVerifier.check(manifest, missing))

    val bumped = manifest.copy(packVersion = manifest.packVersion + 1)
    assertFalse(DataPackVerifier.verifySignature(bumped))

    val dropped = manifest.copy(files = manifest.files - "draft")
    assertFalse(DataPackVerifier.verifySignature(dropped))
  }

  @Test
  fun `unsafe paths are rejected`() {
    assertTrue(DataPackVerifier.isSafePath("meta.json"))
    listOf("../meta.json", "/etc/passwd.json", "sub/meta.json", "meta.txt", "manifest.json", "..json", "a\\b.json", "").forEach {
      assertFalse(it, DataPackVerifier.isSafePath(it))
    }
    val evil = manifestText.replace("\"path\": \"meta.json\"", "\"path\": \"../meta.json\"")
    assertTrue(runCatching { DataPackVerifier.parseManifest(evil) }.isFailure)
    val noItems = manifestText.replace("\"items\":", "\"itemz\":")
    assertTrue(runCatching { DataPackVerifier.parseManifest(noItems) }.isFailure)
  }

  @Test
  fun `signature from another key is rejected`() {
    val gen = KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1")) }
    val attacker = gen.generateKeyPair()
    val sig =
      Signature.getInstance("SHA256withECDSA").run {
        initSign(attacker.private)
        update(DataPackVerifier.payload(manifest))
        Base64.getEncoder().encodeToString(sign())
      }
    val forged = manifest.copy(signature = sig)
    assertTrue(DataPackVerifier.verifySignature(forged, attacker.public))
    assertFalse(DataPackVerifier.verifySignature(forged))
  }
}
