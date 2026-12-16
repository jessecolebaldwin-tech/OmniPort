package com.bloodrakestudios.omniport.rootmind.ai
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** OpenAI-compatible Chat Completions adapter. Endpoint must be HTTPS; keys are never hardcoded. */
class CloudChatCompletionsProvider(
 private val config: CloudEndpointConfig,
 private val secrets: SecretProvider,
 private val connectTimeoutMs: Int = 12000,
 private val readTimeoutMs: Int = 45000
) : AiProvider {
 override val kind = AiProviderKind.CLOUD
 override val modelName: String get() = config.model
 override suspend fun isAvailable(): Boolean =
  config.allowCloud && config.baseUrl.startsWith("https://") &&
   config.model.isNotBlank() && !secrets.getCloudApiKey().isNullOrBlank()

 override suspend fun generate(request: AiRequest): AiResponse = withContext(Dispatchers.IO) {
  require(config.allowCloud) { "Cloud AI is disabled by the user." }
  require(config.baseUrl.startsWith("https://")) { "Cloud endpoint must use HTTPS." }
  val apiKey = secrets.getCloudApiKey()?.takeIf { it.isNotBlank() }
   ?: error("Cloud API key has not been configured.")
  val body = JSONObject()
   .put("model", config.model)
   .put("max_tokens", request.maxOutputTokens.coerceIn(1, 2048))
   .put("temperature", request.temperature.coerceIn(0.0, 1.0))
   .put("messages", JSONArray().apply {
    request.messages.forEach { put(JSONObject().put("role", it.role).put("content", it.content)) }
   })
  val connection = (URL(config.baseUrl.trimEnd('/') + "/chat/completions").openConnection() as HttpURLConnection).apply {
   requestMethod = "POST"; connectTimeout = connectTimeoutMs; readTimeout = readTimeoutMs
   doOutput = true
   setRequestProperty("Content-Type", "application/json")
   setRequestProperty("Authorization", "Bearer $apiKey")
  }
  try {
   connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
   val status = connection.responseCode
   val stream = if (status in 200..299) connection.inputStream else connection.errorStream
   val responseText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
   check(status in 200..299) { "Cloud provider returned HTTP $status." }
   val text = JSONObject(responseText).getJSONArray("choices").getJSONObject(0)
    .getJSONObject("message").optString("content")
   check(text.isNotBlank()) { "Cloud provider returned an empty response." }
   AiResponse(kind, config.model, text)
  } finally { connection.disconnect() }
 }
}
