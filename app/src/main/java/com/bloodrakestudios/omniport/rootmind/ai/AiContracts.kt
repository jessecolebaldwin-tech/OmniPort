package com.bloodrakestudios.omniport.rootmind.ai
enum class AiProviderKind { LOCAL, CLOUD }
data class AiMessage(val role: String, val content: String)
data class AiRequest(val messages: List<AiMessage>, val maxOutputTokens: Int = 700, val temperature: Double = 0.2)
data class AiResponse(val provider: AiProviderKind, val model: String, val text: String)
interface AiProvider {
 val kind: AiProviderKind
 val modelName: String
 suspend fun isAvailable(): Boolean
 suspend fun generate(request: AiRequest): AiResponse
}
interface LocalModelRuntime {
 suspend fun isReady(): Boolean
 suspend fun complete(request: AiRequest): String
}
class LocalAiProvider(private val runtime: LocalModelRuntime, override val modelName: String = "on-device") : AiProvider {
 override val kind = AiProviderKind.LOCAL
 override suspend fun isAvailable() = runtime.isReady()
 override suspend fun generate(request: AiRequest): AiResponse {
  check(isAvailable()) { "Local model is not installed or ready." }
  return AiResponse(kind, modelName, runtime.complete(request))
 }
}
interface SecretProvider {
 suspend fun getCloudApiKey(): String?
}
data class CloudEndpointConfig(val baseUrl: String, val model: String, val allowCloud: Boolean)
