package com.katarem.yourvitality.domain.activity

import com.katarem.yourvitality.domain.profile.Sex
import com.katarem.yourvitality.domain.profile.UserProfile

/**
 * Net kcal burned by measured activity, on top of the resting energy the calorie target already includes.
 *
 * - Walking: distance (steps × stride) × weight × 0.5 kcal per kg and km, with the stride estimated from the height
 *   (× 0.415 for men, × 0.413 for women).
 * - Strength training: (MET 3.5 − 1) × weight × hours, with 2 minutes per set (work and rest). MET 3.5 is moderate
 *   resistance training in the Compendium of Physical Activities; the resting MET is subtracted.
 */
object ActivityEnergy {
    private const val WALKING_NET_KCAL_PER_KG_KM = 0.5
    private const val MALE_STRIDE_PER_HEIGHT = 0.415
    private const val FEMALE_STRIDE_PER_HEIGHT = 0.413
    private const val CM_PER_KM = 100_000.0
    private const val STRENGTH_TRAINING_MET = 3.5
    private const val RESTING_MET = 1.0
    private const val MINUTES_PER_SET = 2.0
    private const val MINUTES_PER_HOUR = 60.0

    fun walkingKcal(
        steps: Int,
        profile: UserProfile,
    ): Double {
        val strideFactor =
            when (profile.sex) {
                Sex.MALE -> MALE_STRIDE_PER_HEIGHT
                Sex.FEMALE -> FEMALE_STRIDE_PER_HEIGHT
            }
        val distanceKm = steps * profile.heightCm * strideFactor / CM_PER_KM
        return distanceKm * profile.weightKg * WALKING_NET_KCAL_PER_KG_KM
    }

    fun strengthTrainingKcal(
        sets: Int,
        profile: UserProfile,
    ): Double {
        val hours = sets * MINUTES_PER_SET / MINUTES_PER_HOUR
        return (STRENGTH_TRAINING_MET - RESTING_MET) * profile.weightKg * hours
    }
}
