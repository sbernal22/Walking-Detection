package com.example.detectorcelular

import android.content.Context

object AppPreferences {
    private const val FILE = "detector_preferences"
    private const val KEY_ONBOARDING_DONE = "onboarding_done"

    fun isOnboardingDone(context: Context): Boolean =
        preferences(context).getBoolean(KEY_ONBOARDING_DONE, false)

    fun setOnboardingDone(context: Context) {
        preferences(context).edit().putBoolean(KEY_ONBOARDING_DONE, true).apply()
    }

    private fun preferences(context: Context) =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
}
