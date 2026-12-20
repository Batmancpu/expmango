package io.github.batmancpu.mangoglass.compose

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import android.graphics.RectF
import io.github.batmancpu.mangoglass.*

/** Own one scene per host. Sources are registered explicitly outside floating controls. */
@Stable
class GlassSceneState internal constructor(
    val id: Long, val sources: SourceRegistry, val provider: SourceProvider?,
) {
    private val controls = mutableMapOf<Long, PressController>()
    private val bounds = mutableMapOf<Long, Region>()
    private val poses = mutableStateMapOf<Long, ScenePose>()
    private var tick = 0L
    var running by mutableStateOf(false)
        private set
    @Volatile var lastRenderLive: Boolean = false
        private set
    internal fun recordRender(live: Boolean) { lastRenderLive = live }
    private var reduced = false
    internal fun policy(value: Boolean) {
        reduced = value
        controls.values.forEach { it.setReducedMotion(value) }
    }
    internal fun layout(id: Long, rect: Region) {
        bounds[id] = rect
        if (id !in controls) {
            controls[id] = PressController(reduced)
            running = true
        }
    }
    internal fun input(id: Long, event: GlassInput): Boolean {
        val rect = bounds[id] ?: return false
        val accepted = controls[id]?.input(event, rect) == true
        if (accepted) running = true
        return accepted
    }
    internal fun cancel(id: Long) {
        controls[id]?.cancel(CancelReason.PointerLost)
        if (controls.containsKey(id)) running = true
    }
    internal fun remove(id: Long) {
        controls.remove(id)?.cancel(CancelReason.Disposed)
        bounds.remove(id); poses.remove(id)
    }
    internal fun stop() {
        controls.values.forEach { it.cancel(CancelReason.HostPaused) }
        running = false
    }
    internal fun frame(time: Long) {
        val key = FrameKey(id, ++tick, time)
        var unsettled = false
        controls.forEach { (id, control) ->
            val pose = control.advance(key)
            poses[id] = pose
            if (!pose.settled) unsettled = true
        }
        running = unsettled
    }
    internal fun pose(id: Long): ScenePose? = poses[id]
    internal fun rect(id: Long): Region? = bounds[id]
}

@Composable
fun rememberGlassScene(
    id: Long, sources: SourceRegistry, provider: SourceProvider?, reducedMotion: Boolean = false,
): GlassSceneState {
    val scene = remember(id, sources, provider) { GlassSceneState(id, sources, provider) }
    SideEffect { scene.policy(reducedMotion) }
    DisposableEffect(scene) { onDispose { scene.stop() } }
    LaunchedEffect(scene, scene.running) {
        while (scene.running) withFrameNanos { scene.frame(it) }
    }
    return scene
}

/** Draws behind host content. The host keeps click semantics and action ownership. */
fun Modifier.glassPress(
    scene: GlassSceneState, id: Long, source: SourceKey, radius: Dp,
    fallback: Int = 0xff30343b.toInt(),
): Modifier = composed {
    val lens = remember(scene, id) { GlassLens() }
    val rect = remember(scene, id) { RectF() }
    val density = LocalDensity.current
    val radiusPx = with(density) { radius.toPx() }
    DisposableEffect(scene, id) { onDispose { scene.remove(id) } }
    this.onGloballyPositioned { coordinates ->
        val p = coordinates.positionInWindow()
        scene.layout(id, Region(p.x, p.y, p.x + coordinates.size.width, p.y + coordinates.size.height))
    }.pointerInput(scene, id) {
        try {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val b = scene.rect(id) ?: return@awaitEachGesture
                fun send(kind: GlassInput.Kind, x: Float, y: Float, ms: Long) =
                    scene.input(id, GlassInput(down.id.value, b.left+x, b.top+y, ms*1_000_000, kind))
                if (!send(GlassInput.Kind.Down, down.position.x, down.position.y, down.uptimeMillis)) return@awaitEachGesture
                while (true) {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                    if (change == null || change.isConsumed) { scene.cancel(id); break }
                    send(if (change.pressed) GlassInput.Kind.Move else GlassInput.Kind.Up,
                        change.position.x, change.position.y, change.uptimeMillis)
                    if (!change.pressed) break
                }
            }
        } finally { scene.cancel(id) }
    }.drawWithContent {
        val b = scene.rect(id)
        val pose = scene.pose(id)
        if (b != null && b.valid) {
            val registration = scene.sources.resolve(source, id, b)
            val lease = if (registration != null && pose != null) scene.provider?.acquire(source, b, pose.frame) else null
            try {
                val valid = lease?.takeIf { it.key == source && it.frame == pose?.frame &&
                    it.windowToSource == registration?.windowToSource }
                val canvas = drawContext.canvas.nativeCanvas
                canvas.save()
                try {
                    canvas.translate(-b.left, -b.top)
                    rect.set(b.left, b.top, b.right, b.bottom)
                    scene.recordRender(lens.drawLease(canvas, rect, radiusPx, valid, pose?.lensPose() ?: Pose(),
                        pose?.fingerX ?: b.centerX, pose?.fingerY ?: b.centerY, pose?.light ?: 0f,
                        fallback = fallback))
                } finally { canvas.restore() }
            } finally { lease?.close() }
        }
        drawContent()
    }
}
