package com.khangtm.pokepoke.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import com.khangtm.pokepoke.ui.designsystem.PokeIcons

/**
 * Coil image. While loading, on error and when [url] is null the background is `surfaceContainerHigh`; on error or
 * when [url] is null a Pokéball icon (color `outline`) is shown in the center. Once the image is loaded there is no
 * background (the backend's images are transparent PNGs, a box behind them looks wrong).
 */
@Composable
fun RemoteImage(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
) {
    var failed by remember(url) { mutableStateOf(false) }
    var loaded by remember(url) { mutableStateOf(false) }
    Box(
        modifier = if (url != null && loaded) modifier else modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = contentDescription,
                modifier = Modifier.matchParentSize(),
                contentScale = contentScale,
                onState = {
                    failed = it is AsyncImagePainter.State.Error
                    loaded = it is AsyncImagePainter.State.Success
                },
            )
        }
        if (url == null || failed) {
            Icon(
                imageVector = PokeIcons.Pokeball,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline,
            )
        }
    }
}
