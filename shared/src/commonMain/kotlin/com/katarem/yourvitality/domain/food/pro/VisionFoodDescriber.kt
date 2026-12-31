package com.katarem.yourvitality.domain.food.pro

/**
 * Asks the on-device vision-language model about a photo. [image] is a JPEG. Main-safe: implementations move
 * the work off the caller's thread and run one request at a time.
 */
fun interface VisionFoodDescriber {
    suspend fun describe(
        image: ByteArray,
        prompt: String,
    ): String
}
