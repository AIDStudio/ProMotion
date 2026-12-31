package hu.aidstudio.promotion.ui.editor

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerInputScope
import hu.aidstudio.promotion.editor.EditorState
import hu.aidstudio.promotion.editor.FaceMode
import hu.aidstudio.promotion.editor.FreehandMode
import hu.aidstudio.promotion.editor.DrawingMode
import hu.aidstudio.promotion.editor.TrackMode
import hu.aidstudio.promotion.ios.Drawn
import hu.aidstudio.promotion.editor.runTracking
import hu.aidstudio.promotion.ios.Logic
import hu.aidstudio.promotion.ios.screenScope
import kotlinx.coroutines.cancel
import hu.aidstudio.promotion.ui.editor.panels.Pad
import kotlin.math.hypot

private suspend fun PointerInputScope.tapped(onTap: (Offset) -> Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        var up = false
        var moved = false
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (hypot(change.position.x - down.position.x, change.position.y - down.position.y) > viewConfiguration.touchSlop) moved = true
            if (!change.pressed) { up = true; break }
        }
        if (up && !moved) onTap(down.position)
    }
}

class FreehandPad(val state: EditorState, val mode: FreehandMode, slim: Boolean, density: Float) : Pad(density) {
    private val live = FreehandLive(state, mode, scope, { pointer.size }) { Drawn.buzz(state, HapticFeedbackType.LongPress) }
    override val logic = Logic { FreehandSession(live) }

    init {
        live.popover = slim
        pointer.listen { canvasGestures(state, { live.frame() }) { fingers -> if (fingers == 2 && state.canUndo) state.undo() else if (fingers == 3 && state.canRedo) state.redo() } }
        pointer.listen { with(live) { hovering() } }
        pointer.listen { with(live) { drawing() } }
    }

    fun slim(on: Boolean) { live.popover = on }

    override fun draw(scope: DrawScope) = with(live) { scope.paint() }
}

class TrackPad(val state: EditorState, val mode: TrackMode, density: Float) : Pad(density) {
    init { pointer.listen { trackGestures(state, mode) } }

    override fun draw(scope: DrawScope) = scope.drawTrack(state, mode, trackView(state, mode, pointer.size))
}

class FacePad(val state: EditorState, val mode: FaceMode, density: Float) : Pad(density) {
    private val box = ObjectBox()
    private val context = android.content.Desk.context
    override val logic = Logic { if (!mode.objects) FaceLooking(state, mode) }

    init {
        if (mode.objects) pointer.listen { objectGestures(state, mode, box, { trackView(state, mode, pointer.size) }, context, scope) }
        else pointer.listen { tapped { tap -> faceTapped(state, mode, trackView(state, mode, pointer.size), tap, context, scope) } }
    }

    override fun draw(scope: DrawScope) {
        if (mode.objects) scope.drawObjectBox(state, box) else scope.drawFaces(state, mode, trackView(state, mode, pointer.size))
    }
}

class DrawingHost(val state: EditorState, val mode: DrawingMode) {
    private val session = Logic {
        if (mode !is hu.aidstudio.promotion.editor.PointMode) DrawingSession(state, mode)
        if (mode is TrackMode) TrackSession(mode)
        if (mode is FaceMode) FaceSession(state, mode)
    }

    fun faceTitle(): String = (mode as? FaceMode)?.let { state.engine.effects.value.find(if (it.objects) hu.aidstudio.promotion.editor.OBJECT_EFFECT else hu.aidstudio.promotion.editor.FACE_EFFECT)?.name }.orEmpty()

    private val scope = screenScope()

    fun track(resume: Boolean) { (mode as? TrackMode)?.let { state.runTracking(android.content.Desk.context, it, scope, resume) } }

    fun cancelJob() {
        (mode as? TrackMode)?.job?.cancel()
        (mode as? FaceMode)?.job?.cancel()
    }

    fun start() { session.start() }

    fun stop() {
        session.stop()
        scope.cancel()
    }
}
