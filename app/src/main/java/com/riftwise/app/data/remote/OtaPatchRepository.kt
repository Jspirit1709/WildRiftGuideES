package com.riftwise.app.data.remote

import com.riftwise.app.data.local.PreferencesRepository
import com.riftwise.app.data.model.AppLanguage
import com.riftwise.app.data.model.LenientPatchChangeTypeAdapter
import com.riftwise.app.data.model.PatchPackPayload
import com.riftwise.app.data.repository.GameDataRepository
import com.riftwise.app.data.repository.ImportResult
import com.riftwise.app.data.repository.PatchDeltaMerger
import com.riftwise.app.data.validation.PatchDataValidator
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

private const val OTA_MANIFEST_FILE_DEFAULT = "patch-manifest.json"
private const val OTA_LAUNCH_THROTTLE_MS = 6L * 60L * 60L * 1000L

class OtaPatchRepository(
  private val gameDataRepository: GameDataRepository,
  private val preferencesRepository: PreferencesRepository,
  private val httpClient: OkHttpClient =
    OkHttpClient.Builder()
      .connectTimeout(12, TimeUnit.SECONDS)
      .readTimeout(25, TimeUnit.SECONDS)
      .build(),
  private val validator: PatchDataValidator = PatchDataValidator(),
) {
  private val moshi: Moshi =
    Moshi.Builder()
      .add(LenientPatchChangeTypeAdapter())
      .addLast(KotlinJsonAdapterFactory())
      .build()
  private val releaseAdapter = moshi.adapter(GitHubReleaseDto::class.java)
  private val manifestAdapter = moshi.adapter(OtaReleaseManifest::class.java)
  private val payloadAdapter = moshi.adapter(PatchPackPayload::class.java)

  fun isValidRepoSlug(slug: String): Boolean =
    Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$").matches(slug.trim())

  suspend fun checkForUpdatesOnLaunchIfDue(language: AppLanguage): OtaCheckStatus? {
    val prefs = preferencesRepository.preferencesFlow.first()
    if (!prefs.autoCheckOtaOnLaunch || !isValidRepoSlug(prefs.otaRepoSlug)) return null
    val now = System.currentTimeMillis()
    if ((now - prefs.lastOtaCheckMs) < OTA_LAUNCH_THROTTLE_MS) return null
    val res = checkAndVerifyLatestRelease(language = language)
    return if (res is OtaCheckStatus.Error) null else res
  }

  suspend fun checkAndVerifyLatestRelease(
    repoSlugOverride: String? = null,
    publicKeyOverride: String? = null,
    language: AppLanguage = AppLanguage.ES,
  ): OtaCheckStatus =
    withContext(Dispatchers.IO) {
      val prefs = preferencesRepository.preferencesFlow.first()
      val slug = (repoSlugOverride ?: prefs.otaRepoSlug).trim()
      val pubKey = (publicKeyOverride ?: prefs.otaPublicKeyBase64).trim()

      if (!isValidRepoSlug(slug)) {
        return@withContext OtaCheckStatus.Error(
          if (language == AppLanguage.ES) "Indica el repositorio de GitHub con el formato usuario/repositorio antes de comprobar la actualización OTA"
          else "Primero ingrese un repositorio de GitHub en formato propietario/repositorio."
        )
      }
      if (pubKey.isBlank()) {
        return@withContext OtaCheckStatus.Error(
          if (language == AppLanguage.ES) "Indica la clave pública ECDSA (Base64 / PEM) para verificar la firma digital antes de actualizar"
          else "Configure una clave pública ECDSA (Base64/PEM) para verificar firmas OTA."
        )
      }

      try {
        val source =
          fetchRawSource(slug)
            ?: when (val rel = fetchReleaseSource(slug, language)) {
              is ReleaseLookup.Found -> rel.source
              is ReleaseLookup.Failed -> return@withContext OtaCheckStatus.Error(rel.message)
            }
        val manifest = source.manifest
        preferencesRepository.setLastOtaCheck(System.currentTimeMillis(), source.tag)

        val currentPatch = prefs.activePatchLabel
        if (isUpToDate(manifest, currentPatch, prefs.lastAppliedOtaPackVersion)) {
          return@withContext OtaCheckStatus.UpToDate(currentPatch, source.tag)
        }

        val packBytes = fetchBytes(source.packUrl)
        val sigCheck =
          EcdsaSignatureVerifier.verifyPack(
            packBytes = packBytes,
            expectedSha256Hex = manifest.packSha256,
            signatureBase64 = manifest.packSignatureBase64,
            publicKeyPemOrBase64 = pubKey,
          )
        if (sigCheck.isFailure) {
          val reason = sigCheck.exceptionOrNull()?.message ?: "Invalid signature"
          return@withContext OtaCheckStatus.Error(
            if (language == AppLanguage.ES) "Paquete OTA rechazado: la verificación de la firma digital ha fallado ($reason)"
            else "Paquete OTA rechazado: falla en la verificación de firma digital ($reason).\nEl paquete"
          )
        }

        val rawPackJson = String(packBytes, StandardCharsets.UTF_8)
        val rawPayload =
          payloadAdapter.fromJson(rawPackJson)
            ?: return@withContext OtaCheckStatus.Error("Failed to parse OTA PatchPack JSON.")

        val currentChamps = gameDataRepository.champions.first()
        val currentItems = gameDataRepository.items.first()
        val currentRunes = gameDataRepository.runes.first()
        val currentSpells = gameDataRepository.spells.first()
        val currentMatchups = gameDataRepository.matchupRules.first()

        val merged =
          PatchDeltaMerger.merge(
            payload = rawPayload,
            existingChampions = currentChamps,
            existingItems = currentItems,
            existingRunes = currentRunes,
            existingSpells = currentSpells,
            existingMatchups = currentMatchups,
          )
        if (merged.unknownDeltaErrors.isNotEmpty()) {
          return@withContext OtaCheckStatus.Error(
            if (language == AppLanguage.ES) "El paquete OTA contiene identificadores no válidos:\n${merged.unknownDeltaErrors.joinToString("\n")}"
            else "OTA hace referencia a ID desconocidos:\n${merged.unknownDeltaErrors.joinToString("\n")}"
          )
        }
        val payload = merged.payload

        val validation =
          validator.validate(
            payload = payload,
            existingChampions = currentChamps,
            existingItems = currentItems,
            existingRunes = currentRunes,
            existingSpells = currentSpells,
            existingMatchups = currentMatchups,
          )
        if (!validation.isValid) {
          return@withContext OtaCheckStatus.Error(
            if (language == AppLanguage.ES) "El paquete OTA no ha superado la validación de datos:\n${validation.errors.joinToString("\n")}"
            else "Error en el paquete OTA PatchDataValidator:\n${validación.errores.joinToString("\n")}"
          )
        }

        val diff =
          PatchDiffBuilder.compute(
            currentPatchVersion = currentPatch,
            existingChampionIds = currentChamps.map { it.id }.toSet(),
            existingItemIds = currentItems.map { it.id }.toSet(),
            existingRuneIds = currentRunes.map { it.id }.toSet(),
            existingMatchupIds = currentMatchups.map { it.id }.toSet(),
            incoming = payload,
          )

        OtaCheckStatus.UpdateReady(
          VerifiedOtaDownload(
            releaseTag = source.tag,
            releaseUrl = source.htmlUrl,
            manifest = manifest,
            rawPackJson = rawPackJson,
            payload = payload,
            validation = validation,
            diff = diff,
            signatureVerified = true,
          )
        )
      } catch (e: Exception) {
        OtaCheckStatus.Error(
          if (language == AppLanguage.ES) "No se pudo comprobar la actualización OTA: ${e.localizedMessage ?: e::class.simpleName}"
          else "Error en la comprobación OTA: ${e.localizedMessage ?: e::class.simpleName}"
        )
      }
    }

  suspend fun applyVerifiedOtaPack(
    download: VerifiedOtaDownload,
    language: AppLanguage,
  ): OtaCheckStatus =
    withContext(Dispatchers.IO) {
      gameDataRepository.capturePatchRollbackSnapshot()
      when (val res = gameDataRepository.importPatchJson(download.rawPackJson, replaceExisting = false)) {
        is ImportResult.Success -> {
          preferencesRepository.setLastAppliedOtaPackVersion(download.manifest.packVersion)
          OtaCheckStatus.Applied(patchVersion = res.patchVersion, snapshotCaptured = true)
        }
        is ImportResult.Invalid ->
          OtaCheckStatus.Error(
            if (language == AppLanguage.ES) "No se pudo importar la actualización OTA: ${res.message}"
            else "Error al aplicar OTA: ${res.message}"
          )
      }
    }

  private class OtaSource(
    val tag: String,
    val htmlUrl: String,
    val manifest: OtaReleaseManifest,
    val packUrl: String,
  )

  private sealed interface ReleaseLookup {
    class Found(val source: OtaSource) : ReleaseLookup
    class Failed(val message: String) : ReleaseLookup
  }

  private fun fetchRawSource(slug: String): OtaSource? {
    val manifestUrl = rawManifestUrl(slug)
    val manifest =
      try {
        manifestAdapter.fromJson(fetchString(manifestUrl, acceptJson = false))
      } catch (_: Exception) {
        null
      } ?: return null
    val packUrl = resolvePackUrl(manifestUrl, manifest.packFileName) ?: return null
    return OtaSource(
      tag = "raw#${manifest.packVersion}",
      htmlUrl = "https://github.com/$slug/tree/main/$RAW_PACK_DIR",
      manifest = manifest,
      packUrl = packUrl,
    )
  }

  private fun fetchReleaseSource(slug: String, language: AppLanguage): ReleaseLookup {
    val releaseJson = fetchString("https://api.github.com/repos/$slug/releases/latest", acceptJson = true)
    val release =
      releaseAdapter.fromJson(releaseJson) ?: return ReleaseLookup.Failed("Empty GitHub release metadata.")
    val manifestAsset =
      release.assets.firstOrNull {
        it.name.equals(OTA_MANIFEST_FILE_DEFAULT, ignoreCase = true) ||
          it.name.endsWith("manifest.json", ignoreCase = true)
      }
        ?: return ReleaseLookup.Failed(
          if (language == AppLanguage.ES) "No se encontró el archivo $OTA_MANIFEST_FILE_DEFAULT en la versión ${release.tagName}"
          else "Falta el recurso $OTA_MANIFEST_FILE_DEFAULT en la versión ${release.tagName}."
        )
    val manifest =
      manifestAdapter.fromJson(fetchString(manifestAsset.browserDownloadUrl, acceptJson = false))
        ?: return ReleaseLookup.Failed("Invalid OTA manifest JSON.")
    val packAsset =
      release.assets.firstOrNull { it.name.equals(manifest.packFileName, ignoreCase = true) }
        ?: return ReleaseLookup.Failed(
          "Missing pack asset '${manifest.packFileName}' in release ${release.tagName}."
        )
    return ReleaseLookup.Found(
      OtaSource(release.tagName, release.htmlUrl, manifest, packAsset.browserDownloadUrl)
    )
  }

  companion object {
    const val RAW_PACK_DIR = "data-pack/wrai"

    fun rawManifestUrl(slug: String): String =
      "https://raw.githubusercontent.com/${slug.trim()}/main/$RAW_PACK_DIR/manifest.json"

    fun resolvePackUrl(manifestUrl: String, packFileName: String): String? {
      val name = packFileName.trim()
      if (name.isEmpty()) return null
      val resolved = manifestUrl.toHttpUrlOrNull()?.resolve(name) ?: return null
      return if (resolved.isHttps) resolved.toString() else null
    }

    fun isUpToDate(manifest: OtaReleaseManifest, activePatch: String, lastAppliedPackVersion: Int): Boolean =
      if (lastAppliedPackVersion > 0) {
        manifest.packVersion <= lastAppliedPackVersion
      } else {
        manifest.patchVersion.equals(activePatch, ignoreCase = true) && manifest.packVersion <= 1
      }
  }

  private fun fetchString(url: String, acceptJson: Boolean): String {
    val builder = Request.Builder().url(url).get()
    if (acceptJson) {
      builder.addHeader("Accept", "application/vnd.github+json")
      builder.addHeader("User-Agent", "RiftWise/1.0")
    }
    httpClient.newCall(builder.build()).execute().use { resp ->
      if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}: ${resp.message}")
      return resp.body?.string().orEmpty()
    }
  }

  private fun fetchBytes(url: String): ByteArray {
    val req = Request.Builder().url(url).addHeader("User-Agent", "RiftWise/1.0").get().build()
    httpClient.newCall(req).execute().use { resp ->
      if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}: ${resp.message}")
      return resp.body?.bytes() ?: ByteArray(0)
    }
  }
}
