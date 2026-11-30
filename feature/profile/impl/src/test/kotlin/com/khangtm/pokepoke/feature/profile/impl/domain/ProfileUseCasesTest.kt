package com.khangtm.pokepoke.feature.profile.impl.domain

import com.khangtm.pokepoke.core.common.AppInfo
import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.core.common.AppVersion
import org.junit.Assert.assertEquals
import org.junit.Test

class ProfileUseCasesTest {

    private class FakeLocaleController(var language: AppLanguage = AppLanguage.SYSTEM) : AppLocaleController {
        override fun current() = language
        override fun set(language: AppLanguage) {
            this.language = language
        }
    }

    private val controller = FakeLocaleController(AppLanguage.VIETNAMESE)

    @Test
    fun `get language returns the current language`() {
        assertEquals(AppResult.Success(AppLanguage.VIETNAMESE), GetAppLanguageUseCaseImpl(controller)())
    }

    @Test
    fun `set language applies it to the controller`() {
        val result = SetAppLanguageUseCaseImpl(controller)(AppLanguage.ENGLISH)

        assertEquals(AppResult.Success(Unit), result)
        assertEquals(AppLanguage.ENGLISH, controller.language)
    }

    @Test
    fun `get version returns the app version`() {
        val info = object : AppInfo {
            override val version = AppVersion("1.2.3", 45)
        }

        assertEquals(AppResult.Success(AppVersion("1.2.3", 45)), GetAppVersionUseCaseImpl(info)())
    }
}
