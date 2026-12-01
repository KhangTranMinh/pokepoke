package com.khangtm.pokepoke.debugtool

import androidx.lifecycle.ViewModel
import com.khangtm.pokepoke.core.common.AppInfo
import com.khangtm.pokepoke.core.common.AppVersion
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
internal class DebugHomeViewModel @Inject constructor(appInfo: AppInfo) : ViewModel() {
    val version: AppVersion = appInfo.version
}
