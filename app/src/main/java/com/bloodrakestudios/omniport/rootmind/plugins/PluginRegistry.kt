package com.bloodrakestudios.omniport.rootmind.plugins
/** In-process opt-in registry. This is not a sandbox for untrusted third-party code. */
class PluginRegistry {
 private val plugins = linkedMapOf<String, RootMindPlugin>()
 @Synchronized fun register(plugin: RootMindPlugin) {
  require(plugin.manifest.enabledByUser) { "Plugin must be explicitly enabled by the user." }
  require(plugin.manifest.id !in plugins) { "Plugin ID already registered." }
  plugins[plugin.manifest.id] = plugin
 }
 @Synchronized fun unregister(pluginId: String): Boolean = plugins.remove(pluginId) != null
 @Synchronized fun find(pluginId: String): RootMindPlugin? = plugins[pluginId]
 @Synchronized fun installedManifests(): List<PluginManifest> = plugins.values.map { it.manifest }
}
