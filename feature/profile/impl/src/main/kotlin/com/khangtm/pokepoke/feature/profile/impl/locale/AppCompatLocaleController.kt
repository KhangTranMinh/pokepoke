package com.khangtm.pokepoke.feature.profile.impl.locale

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.khangtm.pokepoke.feature.profile.impl.domain.AppLanguage
import com.khangtm.pokepoke.feature.profile.impl.domain.AppLocaleController
import javax.inject.Inject

/** Stores the language with `AppCompatDelegate` (persisted by the AppCompat auto-store service). Call on the main thread. */
internal class AppCompatLocaleController @Inject constructor() : AppLocaleController {

    override fun current(): AppLanguage = fromTags(AppCompatDelegate.getApplicationLocales().toLanguageTags())

    override fun set(language: AppLanguage) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(toTags(language)))
    }

    internal companion object {
        fun toTags(language: AppLanguage): String = when (language) {
            AppLanguage.SYSTEM -> ""
            AppLanguage.ENGLISH -> "en"
            AppLanguage.VIETNAMESE -> "vi"
        }

        fun fromTags(tags: String): AppLanguage = when (tags.substringBefore(',').substringBefore('-').lowercase()) {
            "en" -> AppLanguage.ENGLISH
            "vi" -> AppLanguage.VIETNAMESE
            else -> AppLanguage.SYSTEM
        }
    }
}
