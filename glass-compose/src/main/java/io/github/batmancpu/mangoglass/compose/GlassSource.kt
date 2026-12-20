package io.github.batmancpu.mangoglass.compose

import android.annotation.TargetApi
import android.graphics.RenderNode
import android.os.Build
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import io.github.batmancpu.mangoglass.*

/** Create one host per independent screen. Place glassSource on the base, with controls as siblings. */
@Composable
fun rememberGlassHost(id: Long, reducedMotion: Boolean = false): GlassSceneState {
    val registry = remember(id) { SourceRegistry() }
    val provider = remember(id) {
        if (Build.VERSION.SDK_INT >= 33) NodeSourceProvider() else null
    }
    return rememberGlassScene(id, registry, provider, reducedMotion)
}

@TargetApi(33)
private class SourceRecorder(val key: SourceKey, val scene: GlassSceneState) {
    val node = RenderNode("MangoGlassBase")
    var bounds = Region(0f,0f,0f,0f)
    fun place(b: Region) {
        bounds = b
        scene.sources.register(SourceRegistration(key,b,SceneTransform(tx = -b.left, ty = -b.top)))
        (scene.provider as? NodeSourceProvider)?.register(key,NodeSource(node,b))
    }
    fun dispose() {
        scene.sources.remove(key)
        (scene.provider as? NodeSourceProvider)?.invalidate(key)
        node.discardDisplayList()
    }
}

/** Record base drawing once, then replay it normally. Never wrap the floating controls. */
fun Modifier.glassSource(scene: GlassSceneState, key: SourceKey): Modifier = composed {
    if (Build.VERSION.SDK_INT < 33) return@composed this
    val recorder = remember(scene,key) { SourceRecorder(key,scene) }
    DisposableEffect(recorder) { onDispose { recorder.dispose() } }
    this.onGloballyPositioned {
        val p = it.positionInWindow()
        if (it.size.width > 0 && it.size.height > 0)
            recorder.place(Region(p.x,p.y,p.x+it.size.width,p.y+it.size.height))
    }.drawWithContent {
        val native = drawContext.canvas.nativeCanvas
        val width = size.width.toInt()
        val height = size.height.toInt()
        if (!native.isHardwareAccelerated || width <= 0 || height <= 0) {
            drawContent()
        } else {
            recorder.node.setPosition(0,0,width,height)
            val recording = recorder.node.beginRecording(width,height)
            val old = drawContext.canvas
            try {
                drawContext.canvas = Canvas(recording)
                drawContent()
            } finally {
                drawContext.canvas = old
                recorder.node.endRecording()
            }
            native.drawRenderNode(recorder.node)
        }
    }
}
