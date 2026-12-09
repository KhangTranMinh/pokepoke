package com.khangtm.pokepoke.feature.push.impl.notification

import android.content.Context
import android.graphics.Bitmap
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** The app's Coil [SingletonImageLoader] (same client and cache as the screens); a notification needs a software bitmap. */
internal class CoilNotificationImageLoader @Inject constructor(
    @ApplicationContext private val context: Context,
) : NotificationImageLoader {

    override suspend fun load(url: String): Bitmap? {
        val request = ImageRequest.Builder(context).data(url).allowHardware(false).build()
        return (SingletonImageLoader.get(context).execute(request) as? SuccessResult)?.image?.toBitmap()
    }
}
