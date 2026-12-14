package com.katarem.yourvitality.data.activity

/** Intent actions of step tracking. */
object StepIntents {
    /** Sent by the daily step reading alarm to [StepReadingReceiver]. */
    const val ACTION_STEP_READING_DUE = "com.katarem.yourvitality.action.STEP_READING_DUE"

    /** The instant the daily reading alarm was due, in epoch milliseconds. */
    const val EXTRA_DUE_AT_EPOCH_MS = "com.katarem.yourvitality.extra.DUE_AT_EPOCH_MS"
}
