package com.bloodrakestudios.omniport.rootmind.ai

import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import java.io.File
import java.util.concurrent.Executors
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.withContext

/**
 * LiteRT-LM local runtime. Model files are selected by the user and stored in app-private filesDir.
 * One dedicated thread owns the engine and conversation for their entire lifecycle.
 */
class LiteRtLocalModelRuntime(
    private val modelFile: File,
    private val cacheDirectory: File
) : LocalModelRuntime, AutoCloseable {
    private val executor = Executors.newSingleThreadExecutor()
    private val dispatcher = executor.asCoroutineDispatcher()
    private var engine: Engine? = null
    private var conversation: Conversation? = null

    override suspend fun isReady(): Boolean = withContext(dispatcher) {
        modelFile.isFile && modelFile.length() > 0L && engine != null && conversation != null
    }

    suspend fun initialize(): Boolean = withContext(dispatcher) {
        if (!modelFile.isFile || modelFile.length() == 0L) return@withContext false
        if (engine != null && conversation != null) return@withContext true
        var candidate: Engine? = null
        try {
            candidate = Engine(
                EngineConfig(
                    modelPath = modelFile.absolutePath,
                    backend = Backend.CPU(),
                    cacheDir = cacheDirectory.absolutePath
                )
            )
            candidate.initialize()
            val chat = candidate.createConversation(
                ConversationConfig(systemInstruction = Contents.of("You are ROOT//MIND, a helpful, privacy-conscious assistant running locally on this device."))
            )
            engine = candidate
            conversation = chat
            true
        } catch (e: Exception) {
            try { candidate?.close() } catch (_: Exception) {}
            throw e
        }
    }

    override suspend fun complete(request: AiRequest): String = withContext(dispatcher) {
        check(engine != null && conversation != null) { "Load a .litertlm model before using local AI." }
        val latestUserMessage = request.messages.lastOrNull {
            it.role.equals("user", ignoreCase = true)
        } ?: request.messages.lastOrNull() ?: error("The request contains no messages.")
        // LiteRT-LM Conversation already retains prior turns. Sending the full transcript
        // again here would duplicate context on every local request.
        conversation!!.sendMessageAsync(latestUserMessage.content).let { flow ->
            val answer = StringBuilder()
            flow.collect { chunk -> answer.append(chunk.toString()) }
            answer.toString()
        }
    }

    override fun close() {
        executor.execute {
            try { conversation?.close() } catch (_: Exception) {}
            conversation = null
            try { engine?.close() } catch (_: Exception) {}
            engine = null
            dispatcher.close()
            executor.shutdown()
        }
    }
}
