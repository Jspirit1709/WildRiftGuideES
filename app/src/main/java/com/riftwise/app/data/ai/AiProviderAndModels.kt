package com.riftwise.app.data.ai

enum class AiProviderId(
  val labelEn: String,
  val labelTh: String,
  val shortLabel: String,
  val requiresApiKey: Boolean,
) {
  AUTO_POOL(
    labelEn = "Auto (Smart BYOK Pool)",
    labelTh = "อัตโนมัติ (สลับโมเดลจาก Key ที่ตั้งไว้)",
    shortLabel = "Auto",
    requiresApiKey = false,
  ),
  GOOGLE_AI_STUDIO(
    labelEn = "Google AI Studio (Free Key)",
    labelTh = "Google AI Studio (ใส่ Key ฟรี)",
    shortLabel = "AI Studio",
    requiresApiKey = true,
  ),
  GROQ(
    labelEn = "Groq LPU (Free API Key)",
    labelTh = "Groq LPU (ใส่ Key ฟรี • เร็วมาก)",
    shortLabel = "Groq",
    requiresApiKey = true,
  ),
  OPENROUTER(
    labelEn = "OpenRouter (:free API Key)",
    labelTh = "OpenRouter (ใส่ Key ฟรี • รวมโมเดล :free)",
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
      descTh = "เลือกโมเดลจาก API Key ที่ตั้งค่าไว้อัตโนมัติ และสลับหนี 429 ให้ทันที",
      descEn = "Automatically picks healthy BYOK models and falls back on 429 limits.",
      supportsText = true,
      supportsVision = true,
    )

  val AI_STUDIO_FLASH =
    AiModelSpec(
      id = "aistudio:gemini-2.5-flash",
      provider = AiProviderId.GOOGLE_AI_STUDIO,
      remoteModelId = "gemini-2.5-flash",
      displayName = "Gemini 2.5 Flash (AI Studio)",
      shortBadge = "2.5 Flash",
      descTh = "แม่นยำทั้งข้อความและภาพ Live Vision ผ่าน Google AI Studio Key",
      descEn = "Balanced text coaching and Live Vision via Google AI Studio API key.",
      supportsText = true,
      supportsVision = true,
    )

  val GROQ_LLAMA_70B =
    AiModelSpec(
      id = "groq:llama-3.3-70b-versatile",
      provider = AiProviderId.GROQ,
      remoteModelId = "llama-3.3-70b-versatile",
      displayName = "Llama 3.3 70B (Groq)",
      shortBadge = "Groq 70B",
      descTh = "วิเคราะห์แผนไทย/อังกฤษละเอียดและเร็วมากด้วย Groq LPU",
      descEn = "Strong tactical reasoning at ultra-fast Groq LPU speeds.",
      supportsText = true,
      supportsVision = false,
    )

  val GROQ_LLAMA_8B =
    AiModelSpec(
      id = "groq:llama-3.1-8b-instant",
      provider = AiProviderId.GROQ,
      remoteModelId = "llama-3.1-8b-instant",
      displayName = "Llama 3.1 8B Instant (Groq)",
      shortBadge = "Groq 8B",
      descTh = "เร็วสุดขีด โควตาต่อนาทีสูง เหมาะถามสั้น ๆ หน้าล็อบบี้",
      descEn = "Ultra-low-latency 8B model with generous free rate limits.",
      supportsText = true,
      supportsVision = false,
    )

  val OPENROUTER_FREE =
    AiModelSpec(
      id = "openrouter:meta-llama/llama-3.3-70b-instruct:free",
      provider = AiProviderId.OPENROUTER,
      remoteModelId = "meta-llama/llama-3.3-70b-instruct:free",
      displayName = "Llama 3.3 70B (:free)",
      shortBadge = "OR Free",
      descTh = "โมเดลฟรีผ่าน OpenRouter พร้อม fallback อัตโนมัติ",
      descEn = "Free community model routed via OpenRouter.",
      supportsText = true,
      supportsVision = false,
    )

  val AI_STUDIO_FLASH_LITE =
    AiModelSpec(
      id = "aistudio:gemini-2.5-flash-lite",
      provider = AiProviderId.GOOGLE_AI_STUDIO,
      remoteModelId = "gemini-2.5-flash-lite",
      displayName = "Gemini 2.5 Flash-Lite (AI Studio)",
      shortBadge = "2.5 Lite",
      descTh = "รุ่นประหยัดและเร็วมากสำหรับสแกนภาพและข้อความผ่าน AI Studio",
      descEn = "Fast, lightweight Gemini 2.5 Flash-Lite via Google AI Studio.",
      supportsText = true,
      supportsVision = true,
    )

  val GROQ_LLAMA4_SCOUT =
    AiModelSpec(
      id = "groq:meta-llama/llama-4-scout-17b-16e-instruct",
      provider = AiProviderId.GROQ,
      remoteModelId = "meta-llama/llama-4-scout-17b-16e-instruct",
      displayName = "Llama 4 Scout Vision (Groq)",
      shortBadge = "Scout Vision",
      descTh = "โมเดล Vision ความเร็วสูงบน Groq LPU",
      descEn = "High-speed multimodal Llama 4 Scout on Groq LPU.",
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
      GROQ_LLAMA_70B,
      GROQ_LLAMA_8B,
      GROQ_LLAMA4_SCOUT,
      OPENROUTER_FREE,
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
    allKnownModels().firstOrNull { it.id == id }?.let { return it }
    val idx = id.indexOf(':')
    if (idx > 0 && idx < id.length - 1) {
      val prefix = id.substring(0, idx).lowercase()
      val remoteId = id.substring(idx + 1)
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
            remoteId.contains("vision", ignoreCase = true) ||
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
      descTh = "โมเดลจาก ${provider.shortLabel}",
      descEn = "Model from ${provider.shortLabel}",
      supportsText = true,
      supportsVision = supportsVision,
    )
  }
}

typealias CoachErrorKind = com.riftwise.app.ai.CoachErrorKind
typealias CoachSpeechController = com.riftwise.app.ai.CoachSpeechController
typealias CoachStreamEvent = com.riftwise.app.ai.CoachStreamEvent
typealias LiveScreenPhase = com.riftwise.app.ai.LiveScreenPhase


