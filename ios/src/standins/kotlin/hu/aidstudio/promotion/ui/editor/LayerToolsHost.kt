package hu.aidstudio.promotion.ui.editor

import android.widget.Toast
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import hu.aidstudio.promotion.R
import hu.aidstudio.promotion.ai.AiAction
import hu.aidstudio.promotion.ai.AiTools
import hu.aidstudio.promotion.editor.EditorState
import hu.aidstudio.promotion.editor.canScreenshot
import hu.aidstudio.promotion.editor.screenshotFrame
import hu.aidstudio.promotion.ios.Logic
import hu.aidstudio.promotion.model.Layer
import hu.aidstudio.promotion.ui.editor.panels.rememberModelFacts
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class LayerToolsHost(val state: EditorState, private val scope: CoroutineScope, properties: () -> Unit, cameraMoves: () -> Unit, captions: () -> Unit) {
    private val context = android.content.Desk.context
    val ai = AiTools(context, state, scope)
    private var shooting by mutableStateOf(false)
    private var posable by mutableStateOf(false)
    private var own by mutableStateOf(emptyList<ToolButtonUi>())
    private val acts = TileActs(properties, cameraMoves, captions, { ai.apply(AiAction.Reverse) }, ::screenshot)
    private val logic = Logic {
        val layer = state.selectedLayer
        CompositionLocalProvider(LocalEditorScope provides scope) {
            own = rememberToolButtons(state, layer)
            posable = layer?.kind == "model" && rememberModelFacts(layer)?.bones?.isNotEmpty() == true
        }
    }

    fun start() { logic.start() }
    fun stop() = logic.stop()

    fun rows(layer: Layer?) = toolRows(state, layer, acts)
    fun more(layer: Layer?) = moreTools(state, layer, acts, posable, ai.running != null, shooting, own)

    private fun say(text: Int) = Toast.makeText(context, context.getString(text), Toast.LENGTH_SHORT).show()

    private fun screenshot() {
        if (!state.canScreenshot(state.selected)) return say(R.string.screenshot_outside)
        shooting = true
        scope.launch {
            val done = try { state.screenshotFrame(context, scope) } catch (e: CancellationException) { throw e } catch (_: Exception) { false } finally { shooting = false }
            say(if (done) R.string.screenshot_saved else R.string.screenshot_failed)
        }
    }
}
