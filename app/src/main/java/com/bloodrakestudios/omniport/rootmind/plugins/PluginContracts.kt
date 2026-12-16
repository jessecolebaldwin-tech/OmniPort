package com.bloodrakestudios.omniport.rootmind.plugins
import com.bloodrakestudios.omniport.rootmind.OperationRisk
data class PluginManifest(
 val id: String, val displayName: String, val version: String, val description: String,
 val requestedCapabilities: Set<String>, val maximumRisk: OperationRisk,
 val requiresNetwork: Boolean = false, val enabledByUser: Boolean = false
) {
 init {
  require(id.matches(Regex("[a-z][a-z0-9_.-]{2,63}")))
  require(displayName.isNotBlank() && version.isNotBlank() && requestedCapabilities.isNotEmpty())
 }
}
data class PluginRequest(val pluginId: String, val capability: String, val resourceScope: String, val input: Map<String, String> = emptyMap())
data class PluginResult(val success: Boolean, val summary: String, val output: Map<String, String> = emptyMap())
/** Never pass Activity, Context, raw shell, unrestricted file handles, or secrets to plugins. */
interface RootMindPlugin {
 val manifest: PluginManifest
 suspend fun execute(request: PluginRequest, host: PluginHost): PluginResult
}
interface PluginHost {
 suspend fun readDeviceFact(key: String): String?
 suspend fun requestCapability(pluginId: String, capability: String, scope: String): Boolean
 fun recordAudit(pluginId: String, capability: String, summary: String)
}
