package com.katarem.yourvitality.data.food.pro

import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Content
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.katarem.yourvitality.domain.food.pro.VisionFoodDescriber
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Asks the downloaded Gemma model about a photo with LiteRT-LM (see ADR 0005). The engine loads the model on the first
 * question and stays loaded; every question is answered in a new conversation, so one photo never affects the next.
 */
class LiteRtLmFoodDescriber(
    private val model: AndroidProFoodModel,
    private val dispatcher: CoroutineDispatcher,
) : VisionFoodDescriber {
    // The engine answers one question at a time and is created on the first one.
    private val mutex = Mutex()
    private var engine: Engine? = null

    override suspend fun describe(
        image: ByteArray,
        prompt: String,
    ): String =
        mutex.withLock {
            withContext(dispatcher) {
                val loaded = engine ?: createEngine().also { engine = it }
                loaded.createConversation(ConversationConfig()).use { conversation ->
                    val answer =
                        conversation.sendMessage(
                            Contents.of(Content.ImageBytes(image), Content.Text(prompt)),
                        )
                    answer.contents.contents
                        .filterIsInstance<Content.Text>()
                        .joinToString("") { it.text }
                }
            }
        }

    private fun createEngine(): Engine =
        Engine(
            EngineConfig(
                modelPath = model.modelPath(),
                backend = Backend.CPU(),
                visionBackend = Backend.CPU(),
                maxNumImages = 1,
            ),
        ).also { it.initialize() }
}
