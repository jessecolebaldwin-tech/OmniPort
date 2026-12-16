package com.bloodrakestudios.omniport.rootmind.ai
enum class AiRoutingMode { LOCAL_ONLY, CLOUD_ONLY, LOCAL_FIRST, ASK_BEFORE_CLOUD }
data class AiRoutingPolicy(val mode: AiRoutingMode = AiRoutingMode.LOCAL_FIRST, val cloudConsentForThisRequest: Boolean = false)
class HybridAiRouter(private val local: AiProvider?, private val cloud: AiProvider?) {
 suspend fun generate(request: AiRequest, policy: AiRoutingPolicy): AiResponse {
  suspend fun localResult(): AiResponse? =
   local?.takeIf { it.kind == AiProviderKind.LOCAL && it.isAvailable() }?.generate(request)
  suspend fun cloudResult(): AiResponse {
   check(policy.cloudConsentForThisRequest) { "Cloud use requires explicit consent for this request." }
   val provider = cloud?.takeIf { it.kind == AiProviderKind.CLOUD && it.isAvailable() }
    ?: error("Cloud provider is not configured or available.")
   return provider.generate(request)
  }
  return when (policy.mode) {
   AiRoutingMode.LOCAL_ONLY -> localResult() ?: error("Local model unavailable; cloud fallback disabled.")
   AiRoutingMode.CLOUD_ONLY -> cloudResult()
   AiRoutingMode.ASK_BEFORE_CLOUD -> localResult() ?: cloudResult()
   AiRoutingMode.LOCAL_FIRST -> localResult() ?: cloudResult()
  }
 }
}
