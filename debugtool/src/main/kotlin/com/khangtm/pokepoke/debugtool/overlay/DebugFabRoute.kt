package com.khangtm.pokepoke.debugtool.overlay

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.khangtm.pokepoke.core.storage.api.KeyValueStore
import com.khangtm.pokepoke.debugtool.R
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val KEY_SIDE_RIGHT = "fab_side_right"
private const val KEY_Y_PERMILLE = "fab_y_permille"
private const val DEFAULT_Y_PERMILLE = 600

/**
 * Bug button: drag to move, release to snap to the nearest side edge (position saved in [positionStore]),
 * tap to open the tool, long press to hide it until the activity is created again.
 */
@Composable
internal fun DebugFab(positionStore: KeyValueStore, onOpen: () -> Unit, onHide: () -> Unit) {
    val sizePx = with(LocalDensity.current) { FAB_SIZE.toPx() }
    val scope = rememberCoroutineScope()
    var rightSide by remember { mutableStateOf(true) }
    var yFraction by remember { mutableFloatStateOf(DEFAULT_Y_PERMILLE / 1000f) }
    var dragging by remember { mutableStateOf<Offset?>(null) }

    LaunchedEffect(positionStore) {
        rightSide = (positionStore.observeInt(KEY_SIDE_RIGHT).first() ?: 1) == 1
        yFraction = (positionStore.observeInt(KEY_Y_PERMILLE).first() ?: DEFAULT_Y_PERMILLE) / 1000f
    }

    BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars)) {
        val maxX = (constraints.maxWidth - sizePx).coerceAtLeast(0f)
        val maxY = (constraints.maxHeight - sizePx).coerceAtLeast(0f)
        val resting = Offset(if (rightSide) maxX else 0f, yFraction * maxY)
        val position by rememberUpdatedState(dragging ?: resting)

        SmallFloatingActionButton(
            onClick = onOpen,
            modifier = Modifier
                .offset { IntOffset(position.x.roundToInt(), position.y.roundToInt()) }
                .size(FAB_SIZE)
                .pointerInput(Unit) { detectTapGestures(onLongPress = { onHide() }) }
                .pointerInput(maxX, maxY) {
                    detectDragGestures(
                        onDragStart = { dragging = position },
                        onDragCancel = { dragging = null },
                        onDragEnd = {
                            val end = dragging ?: position
                            rightSide = end.x + sizePx / 2 > maxX / 2
                            yFraction = if (maxY > 0f) (end.y / maxY).coerceIn(0f, 1f) else 0f
                            dragging = null
                            scope.launch {
                                positionStore.putInt(KEY_SIDE_RIGHT, if (rightSide) 1 else 0)
                                positionStore.putInt(KEY_Y_PERMILLE, (yFraction * 1000).roundToInt())
                            }
                        },
                    ) { change, amount ->
                        change.consume()
                        val from = dragging ?: position
                        dragging = Offset((from.x + amount.x).coerceIn(0f, maxX), (from.y + amount.y).coerceIn(0f, maxY))
                    }
                },
        ) {
            Icon(painterResource(R.drawable.ic_bug_report), contentDescription = stringResource(R.string.debugtool_fab_description))
        }
    }
}

private val FAB_SIZE = 48.dp
