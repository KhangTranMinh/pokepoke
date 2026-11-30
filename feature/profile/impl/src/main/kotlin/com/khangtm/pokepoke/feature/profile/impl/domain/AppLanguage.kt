package com.khangtm.pokepoke.feature.profile.impl.domain

/** Language the app UI is shown in; [SYSTEM] follows the device setting. */
internal enum class AppLanguage { SYSTEM, ENGLISH, VIETNAMESE }

/** Reads and changes the per-app language. The real one wraps `AppCompatDelegate`; tests use a fake. */
internal interface AppLocaleController {
    fun current(): AppLanguage
    fun set(language: AppLanguage)
}
