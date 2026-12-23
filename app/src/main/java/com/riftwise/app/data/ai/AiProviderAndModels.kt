package com.riftwise.app.data.ai

enum class AiProviderId(
  val labelEn: String,
  val labelES: String,
  val shortLabel: String,
  val requiresApiKey: Boolean,
) {
  AUTO_POOL(
    labelEn = "Auto (grupo BYOK inteligente)",
    labelES = "Auto (Pool BYOK inteligente)",
    shortLabel = "Auto",
    requiresApiKey = false,
  ),
  GOOGLE_AI_STUDIO(
    labelEn = "Google AI Studio (clave gratuita)",
    labelES = "Google AI Studio (Clave gratis)",
    shortLabel = "AI Studio",
    requiresApiKey = true,
  ),
  GROQ(
    labelEn = "Groq LPU (clave API gratuita)",
    labelES = "Groq LPU (Clave API gratis)",
    shortLabel = "Groq",
    requiresApiKey = true,
  ),
  OPENROUTER(
    labelEn = "OpenRouter (: clave API gratuita)",
    labelES = "OpenRouter (Clave API :free)",
    shortLabel = "OpenRouter",
    requiresApiKey = true,
  ),
}

data class AiModelSpec(
  val id: String,
  val provider: AiProviderId,
  val remoteModelId: String,
  val displayName: String,
  val shortBadge: String,
  val descTh: String,
  val descEn: String,
  val supportsText: Boolean = true,
  val supportsVision: Boolean = false,
)

data class ExternalApiKeyStatus(
  val hasGroqKey: Boolean = false,
  val hasOpenRouterKey: Boolean = false,
  val hasAiStudioKey: Boolean = false,
  val groqPreview: String = "",
  val openRouterPreview: String = "",
  val aiStudioPreview: String = "",
) {
  fun hasKeyFor(provider: AiProviderId): Boolean =
    when (provider) {
      AiProviderId.GROQ -> hasGroqKey
      AiProviderId.OPENROUTER -> hasOpenRouterKey
      AiProviderId.GOOGLE_AI_STUDIO -> hasAiStudioKey
      AiProviderId.AUTO_POOL -> configuredExternalCount > 0
    }

  fun previewFor(provider: AiProviderId): String =
    when (provider) {
      AiProviderId.GROQ -> groqPreview
      AiProviderId.OPENROUTER -> openRouterPreview
      AiProviderId.GOOGLE_AI_STUDIO -> aiStudioPreview
      AiProviderId.AUTO_POOL -> ""
    }

  val configuredExternalCount: Int
    get() = listOf(hasGroqKey, hasOpenRouterKey, hasAiStudioKey).count { it }
}

data class ApiKeyTestResult(
  val isValid: Boolean,
  val message: String,
)

object AiModelCatalog {
  const val AUTO_MODEL_ID = "auto"

  val AUTO_SPEC =
    AiModelSpec(
      id = AUTO_MODEL_ID,
      provider = AiProviderId.AUTO_POOL,
      remoteModelId = "auto",
      displayName = "Auto Smart BYOK Pool",
      shortBadge = "Auto",
      descTh = "Elige automáticamente modelos BYOK disponibles y cambia de respaldo ante límites 429.",
      descEn = "Selecciona automáticamente modelos BYOK saludables y recurre a límites 429.",
      supportsText = true,
      supportsVision = true,
    )

  val AI_STUDIO_FLASH =
    AiModelSpec(
      id = "aistudio:gemini-3.5-flash-lite",
      provider = AiProviderId.GOOGLE_AI_STUDIO,
      remoteModelId = "gemini-3.5-flash-lite",
      displayName = "Gemini 3.5 Flash-Lite (AI Studio)",
      shortBadge = "3.5 Lite",
      descTh = "Modelo principal Free Tier para coaching de texto y Live Vision en Google AI Studio.",
      descEn = "Entrenamiento de texto de nivel gratuito principal y Live Vision a través de Google AI Studio.",
      supportsText = true,
      supportsVision = true,
    )

  val AI_STUDIO_FLASH_LITE =
    AiModelSpec(
      id = "aistudio:gemini-3.6-flash",
      provider = AiProviderId.GOOGLE_AI_STUDIO,
      remoteModelId = "gemini-3.6-flash",
      displayName = "Gemini 3.6 Flash (AI Studio)",
      shortBadge = "3.6 Flash",
      descTh = "Gemini 3.6 Flash rápido y equilibrado para visión y coaching en AI Studio.",
      descEn = "Gemini 3.6 Flash rápido y equilibrado para visión y entrenamiento a través de AI Studio.",
      supportsText = true,
      supportsVision = true,
    )

  val AI_STUDIO_FLASH_3_8 =
    AiModelSpec(
      id = "aistudio:gemini-3.8-flash",
      provider = AiProviderId.GOOGLE_AI_STUDIO,
      remoteModelId = "gemini-3.8-flash",
      displayName = "Gemini 3.8 Flash (AI Studio)",
      shortBadge = "3.8 Flash",
      descTh = "El último Gemini 3.8 Flash para análisis profundo y Live Vision en AI Studio.",
      descEn = "Último Gemini 3.8 Flash para análisis profundo y Live Vision en AI Studio.",
      supportsText = true,
      supportsVision = true,
    )

  val GROQ_LLAMA_70B =
    AiModelSpec(
      id = "groq:openai/gpt-oss-120b",
      provider = AiProviderId.GROQ,
      remoteModelId = "openai/gpt-oss-120b",
      displayName = "GPT OSS 120B (Groq)",
      shortBadge = "Groq 120B",
      descTh = "Sólido razonamiento táctico a alta velocidad en Groq LPU (Plan gratis).",
      descEn = "Fuerte razonamiento táctico a velocidades rápidas de Groq LPU (Plan gratuito).",
      supportsText = true,
      supportsVision = false,
    )

  val GROQ_LLAMA_8B =
    AiModelSpec(
      id = "groq:openai/gpt-oss-20b",
      provider = AiProviderId.GROQ,
      remoteModelId = "openai/gpt-oss-20b",
      displayName = "GPT OSS 20B (Groq)",
      shortBadge = "Groq 20B",
      descTh = "Modelo 20B de latencia ultrabaja (~1000 tps) en Groq Plan gratis.",
      descEn = "Modelo 20B de latencia ultrabaja (~1000 tps) en el plan Groq Free.",
      supportsText = true,
      supportsVision = false,
    )

  val GROQ_LLAMA4_SCOUT =
    AiModelSpec(
      id = "groq:qwen/qwen3.8-27b",
      provider = AiProviderId.GROQ,
      remoteModelId = "qwen/qwen3.8-27b",
      displayName = "Qwen 3.8 27B Vision (Groq)",
      shortBadge = "Qwen3.8 VL",
      descTh = "Qwen 3.8 27B multimodal de alta velocidad en Groq LPU (imágenes de hasta 20 MB).",
      descEn = "Qwen 3.8 27B multimodal de alta velocidad en Groq LPU (hasta 20 MB de imágenes).",
      supportsText = true,
      supportsVision = true,
    )

  val OPENROUTER_FREE =
    AiModelSpec(
      id = "openrouter:openrouter/free",
      provider = AiProviderId.OPENROUTER,
      remoteModelId = "openrouter/free",
      displayName = "OpenRouter Free Router (:free)",
      shortBadge = "OR Auto",
      descTh = "Router oficial de modelos gratuitos de OpenRouter ($0 entrada y salida).",
      descEn = "Enrutador de modelos gratuitos oficial de OpenRouter ($0 aviso y finalización).",
      supportsText = true,
      supportsVision = true,
    )

  val OPENROUTER_GEMMA_FREE =
    AiModelSpec(
      id = "openrouter:google/gemma-4-31b-it:free",
      provider = AiProviderId.OPENROUTER,
      remoteModelId = "google/gemma-4-31b-it:free",
      displayName = "Gemma 4 31B (:free)",
      shortBadge = "Gemma 4",
      descTh = "Modelo multimodal Google Gemma 4 31B gratuito vía OpenRouter.",
      descEn = "Modelo multimodal Google Gemma 4 31B gratuito vía OpenRouter.",
      supportsText = true,
      supportsVision = true,
    )

  val OPENROUTER_NEMOTRON_VL_FREE =
    AiModelSpec(
      id = "openrouter:nvidia/nemotron-3.5-super-vl:free",
      provider = AiProviderId.OPENROUTER,
      remoteModelId = "nvidia/nemotron-3.5-super-vl:free",
      displayName = "Nemotron 3.5 Super VL (:free)",
      shortBadge = "Nemotron VL",
      descTh = "Modelo multimodal NVIDIA Nemotron 3.5 Super VL gratuito en OpenRouter.",
      descEn = "Modelo multimodal NVIDIA Nemotron 3.5 Super VL gratuito en OpenRouter.\nModelo",
      supportsText = true,
      supportsVision = true,
    )

  val OPENROUTER_FREE_ROUTER: AiModelSpec
    get() = OPENROUTER_FREE

  val ALL_MODELS =
    listOf(
      AUTO_SPEC,
      AI_STUDIO_FLASH,
      AI_STUDIO_FLASH_LITE,
      AI_STUDIO_FLASH_3_8,
      GROQ_LLAMA_70B,
      GROQ_LLAMA_8B,
      GROQ_LLAMA4_SCOUT,
      OPENROUTER_FREE,
      OPENROUTER_GEMMA_FREE,
      OPENROUTER_NEMOTRON_VL_FREE,
    )

  val externalProviders: List<AiProviderId> =
    listOf(AiProviderId.GROQ, AiProviderId.OPENROUTER, AiProviderId.GOOGLE_AI_STUDIO)

  private val dynamicModels = java.util.concurrent.CopyOnWriteArrayList<AiModelSpec>()

  fun setDynamicModels(specs: List<AiModelSpec>) {
    dynamicModels.clear()
    dynamicModels.addAll(specs.filter { it.id != AUTO_MODEL_ID })
  }

  fun allKnownModels(): List<AiModelSpec> =
    (ALL_MODELS + dynamicModels).distinctBy { it.id }

  fun findById(id: String?): AiModelSpec {
    if (id.isNullOrBlank()) return AUTO_SPEC
    val migratedId =
      when (id) {
        "aistudio:gemini-2.5-flash" -> AI_STUDIO_FLASH.id
        "aistudio:gemini-2.5-flash-lite" -> AI_STUDIO_FLASH_LITE.id
        "groq:llama-3.3-70b-versatile" -> GROQ_LLAMA_70B.id
        "groq:llama-3.1-8b-instant" -> GROQ_LLAMA_8B.id
        "groq:meta-llama/llama-4-scout-17b-16e-instruct" -> GROQ_LLAMA4_SCOUT.id
        "openrouter:meta-llama/llama-3.3-70b-instruct:free" -> OPENROUTER_FREE.id
        else -> id
      }
    allKnownModels().firstOrNull { it.id == migratedId }?.let { return it }
    val idx = migratedId.indexOf(':')
    if (idx > 0 && idx < migratedId.length - 1) {
      val prefix = migratedId.substring(0, idx).lowercase()
      val remoteId = migratedId.substring(idx + 1)
      val provider =
        when (prefix) {
          "groq" -> AiProviderId.GROQ
          "openrouter" -> AiProviderId.OPENROUTER
          "aistudio", "google_ai_studio" -> AiProviderId.GOOGLE_AI_STUDIO
          else -> null
        }
      if (provider != null) {
        val supportsVision =
          provider == AiProviderId.GOOGLE_AI_STUDIO ||
            remoteId == "openrouter/free" ||
            remoteId.contains("vision", ignoreCase = true) ||
            remoteId.contains("vl", ignoreCase = true) ||
            remoteId.contains("omni", ignoreCase = true) ||
            remoteId.contains("gemma-4", ignoreCase = true) ||
            remoteId.contains("qwen3.8", ignoreCase = true) ||
            remoteId.contains("scout", ignoreCase = true) ||
            remoteId.contains("maverick", ignoreCase = true)
        return buildDynamicSpec(
          provider = provider,
          remoteModelId = remoteId,
          supportsVision = supportsVision,
        )
      }
    }
    return AUTO_SPEC
  }

  fun buildDynamicSpec(
    provider: AiProviderId,
    remoteId: String = "",
    remoteModelId: String = remoteId,
    displayName: String? = null,
    supportsVision: Boolean = false,
  ): AiModelSpec {
    val actualRemoteId = if (remoteModelId.isNotBlank()) remoteModelId else remoteId
    val actualDisplayName = displayName?.takeIf { it.isNotBlank() } ?: actualRemoteId
    return AiModelSpec(
      id = "${provider.name.lowercase()}:$actualRemoteId",
      provider = provider,
      remoteModelId = actualRemoteId,
      displayName = actualDisplayName,
      shortBadge = provider.shortLabel,
      descTh = "Modelo de ${provider.shortLabel}",
      descEn = "de ${provider.shortLabel}",
      supportsText = true,
      supportsVision = supportsVision,
    )
  }
}

typealias CoachErrorKind = com.riftwise.app.ai.CoachErrorKind
typealias CoachSpeechController = com.riftwise.app.ai.CoachSpeechController
typealias CoachStreamEvent = com.riftwise.app.ai.CoachStreamEvent
typealias LiveScreenPhase = com.riftwise.app.ai.LiveScreenPhase


