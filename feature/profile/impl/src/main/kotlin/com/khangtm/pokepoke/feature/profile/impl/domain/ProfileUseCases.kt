package com.khangtm.pokepoke.feature.profile.impl.domain

import com.khangtm.pokepoke.core.common.AppInfo
import com.khangtm.pokepoke.core.common.AppResult
import com.khangtm.pokepoke.core.common.AppVersion
import javax.inject.Inject

internal fun interface GetAppLanguageUseCase {
    operator fun invoke(): AppResult<AppLanguage>
}

internal fun interface SetAppLanguageUseCase {
    operator fun invoke(language: AppLanguage): AppResult<Unit>
}

internal fun interface GetAppVersionUseCase {
    operator fun invoke(): AppResult<AppVersion>
}

// The controller and AppInfo do not throw (layers.md section 1), so these always succeed.
internal class GetAppLanguageUseCaseImpl @Inject constructor(
    private val controller: AppLocaleController,
) : GetAppLanguageUseCase {
    override fun invoke(): AppResult<AppLanguage> = AppResult.Success(controller.current())
}

internal class SetAppLanguageUseCaseImpl @Inject constructor(
    private val controller: AppLocaleController,
) : SetAppLanguageUseCase {
    override fun invoke(language: AppLanguage): AppResult<Unit> {
        controller.set(language)
        return AppResult.Success(Unit)
    }
}

internal class GetAppVersionUseCaseImpl @Inject constructor(
    private val appInfo: AppInfo,
) : GetAppVersionUseCase {
    override fun invoke(): AppResult<AppVersion> = AppResult.Success(appInfo.version)
}
