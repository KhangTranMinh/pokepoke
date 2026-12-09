package com.khangtm.pokepoke.ui.common

import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.dp
import coil3.ColorImage
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImagePainter
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import coil3.request.ErrorResult
import com.khangtm.pokepoke.ui.designsystem.PokeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** `RemoteImage` paints `surfaceContainerHigh` behind the image only while it loads or has failed (T25f). */
@OptIn(ExperimentalTestApi::class, ExperimentalCoilApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RemoteImageBackgroundTest {

    private var placeholder = Color.Unspecified

    @Composable
    private fun Subject(handler: AsyncImagePreviewHandler, url: String?) {
        PokeTheme {
            placeholder = MaterialTheme.colorScheme.surfaceContainerHigh
            CompositionLocalProvider(
                LocalInspectionMode provides true,
                LocalAsyncImagePreviewHandler provides handler,
            ) {
                RemoteImage(url = url, contentDescription = null, modifier = Modifier.size(64.dp).testTag(TAG))
            }
        }
    }

    /** The color of a corner pixel, which the centered Pokéball icon never covers. */
    private fun ComposeUiTest.cornerColor(): Int =
        onNodeWithTag(TAG).captureToImage().toPixelMap()[2, 2].toArgb()

    private fun transparentImage() = AsyncImagePreviewHandler { ColorImage(color = 0x00000000) }

    @Test
    fun `a loaded image has no background`() = runComposeUiTest {
        setContent { Subject(transparentImage(), "https://example.com/a.png") }
        waitForIdle()
        assertNotEquals(placeholder.toArgb(), cornerColor())
    }

    @Test
    fun `a loading image has the placeholder background`() = runComposeUiTest {
        setContent {
            Subject(AsyncImagePreviewHandler { _, _ -> AsyncImagePainter.State.Loading(painter = null) }, "https://example.com/a.png")
        }
        waitForIdle()
        assertEquals(placeholder.toArgb(), cornerColor())
    }

    @Test
    fun `a failed image has the placeholder background`() = runComposeUiTest {
        val failing = AsyncImagePreviewHandler { _, request ->
            AsyncImagePainter.State.Error(
                painter = null,
                result = ErrorResult(image = null, request = request, throwable = IllegalStateException("x")),
            )
        }
        setContent { Subject(failing, "https://example.com/a.png") }
        waitForIdle()
        assertEquals(placeholder.toArgb(), cornerColor())
    }

    @Test
    fun `a null url has the placeholder background`() = runComposeUiTest {
        setContent { Subject(transparentImage(), null) }
        waitForIdle()
        assertEquals(placeholder.toArgb(), cornerColor())
    }

    private companion object {
        const val TAG = "image"
    }
}
