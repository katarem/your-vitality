package com.katarem.yourvitality.domain.food.pro

/**
 * The Pro food model: a vision-language model the app downloads after the user accepts (see ADR 0005). It is not
 * bundled in the APK, and it is only kept while the app is installed.
 */
object ProFoodModelSpec {
    const val FILE_NAME = "gemma-4-E2B-it.litertlm"

    /** Public repository, no account needed. The download is checked against [SHA256] before it is used. */
    const val DOWNLOAD_URL =
        "https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/resolve/main/gemma-4-E2B-it.litertlm"
    const val SHA256 = "3bbd6af6e175fec302cf1a0ebbbf13a0dd15a446215e20abec980042d9f27415"
    const val SIZE_BYTES = 2_481_831_936L
}
