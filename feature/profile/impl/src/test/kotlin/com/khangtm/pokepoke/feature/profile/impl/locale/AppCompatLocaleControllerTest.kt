package com.khangtm.pokepoke.feature.profile.impl.locale

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.khangtm.pokepoke.feature.profile.impl.domain.AppLanguage
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// API 33+ forwards to LocaleManager only while an AppCompat activity exists; before that the delegate keeps it in memory.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [32])
class AppCompatLocaleControllerTest {

    private val controller = AppCompatLocaleController()

    @After
    fun reset() {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())
    }

    @Test
    fun `no application locale means SYSTEM`() {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())

        assertEquals(AppLanguage.SYSTEM, controller.current())
    }

    @Test
    fun `set then current round-trips every language`() {
        AppLanguage.entries.forEach { language ->
            controller.set(language)

            assertEquals(language, controller.current())
        }
    }

    @Test
    fun `set writes the matching language tag`() {
        controller.set(AppLanguage.VIETNAMESE)
        assertEquals("vi", AppCompatDelegate.getApplicationLocales().toLanguageTags())

        controller.set(AppLanguage.ENGLISH)
        assertEquals("en", AppCompatDelegate.getApplicationLocales().toLanguageTags())

        controller.set(AppLanguage.SYSTEM)
        assertEquals("", AppCompatDelegate.getApplicationLocales().toLanguageTags())
    }

    @Test
    fun `tags map to languages`() {
        assertEquals(AppLanguage.SYSTEM, AppCompatLocaleController.fromTags(""))
        assertEquals(AppLanguage.ENGLISH, AppCompatLocaleController.fromTags("en"))
        assertEquals(AppLanguage.ENGLISH, AppCompatLocaleController.fromTags("en-US"))
        assertEquals(AppLanguage.VIETNAMESE, AppCompatLocaleController.fromTags("vi"))
        assertEquals(AppLanguage.VIETNAMESE, AppCompatLocaleController.fromTags("vi-VN,en"))
        assertEquals(AppLanguage.SYSTEM, AppCompatLocaleController.fromTags("fr"))
    }
}
