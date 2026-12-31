package hu.aidstudio.promotion.ui.editor

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import hu.aidstudio.promotion.editor.EditorState
import hu.aidstudio.promotion.platform.PlatformFeatures

private val EditorState.covered: Boolean get() = effectBrowserOpen || presetsOpen || mediaBrowserOpen || toolOpen != 0

internal fun Modifier.stillLayer(state: EditorState, movesInPlayback: Boolean = false): Modifier = graphicsLayer {
    if (PlatformFeatures.stillLayers && (state.covered || (state.playing && !movesInPlayback))) compositingStrategy = CompositingStrategy.Offscreen
}
