package io.github.batmancpu.mangoglass.compose

import android.graphics.RectF
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.unit.dp
import io.github.batmancpu.mangoglass.*

/** A host-owned action with a stable hit target and a single accessible click. */
@Composable
fun GlassButton(
    scene: GlassSceneState, id: Long, source: SourceKey, onClick: () -> Unit,
    modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier.glassPress(scene, id, source, 24.dp)
        .clickable(enabled = enabled, role = Role.Button, onClick = onClick), content = content)
}

/** Place in the same full-window host as the anchor. Bounds are window pixels.
 * Keep this composable present during exit. The host hides the source while [expanded]
 * and until [onReturned] fires, retaining its layout space. */
@Composable
fun GlassMenu(
    scene: GlassSceneState, source: SourceKey, id: Long,
    anchor: Region, trigger: Region, destination: Region, radiusPx: Float,
    expanded: Boolean, title: String, onDismiss: () -> Unit, onReturned: () -> Unit,
    reducedMotion: Boolean = false, anchorContent: @Composable BoxScope.() -> Unit = {},
    content: @Composable BoxScope.() -> Unit,
) {
    BackHandler(enabled = expanded, onBack = onDismiss)
    val progress = remember { Animatable(0f) }
    val returned by rememberUpdatedState(onReturned)
    val dismiss by rememberUpdatedState(onDismiss)
    var origin by remember { mutableStateOf(0f to 0f) }
    val path = remember(anchor, trigger, destination, radiusPx) {
        MenuTrajectory(anchor, trigger, destination, radiusPx)
    }
    val lens = remember { GlassLens() }
    val rect = remember { RectF() }
    val clip = remember { Path() }
    var frame by remember { mutableStateOf(FrameKey(scene.id, 0, 0)) }
    LaunchedEffect(expanded, reducedMotion) {
        if (reducedMotion) progress.snapTo(if (expanded) 1f else 0f)
        else progress.animateTo(if (expanded) 1f else 0f,
            spring(dampingRatio = .86f, stiffness = 420f), initialVelocity = progress.velocity)
        if (!expanded) returned()
    }
    LaunchedEffect(progress.isRunning, expanded) {
        if (progress.isRunning || expanded) {
            var tick = 0L
            while (progress.isRunning || (expanded && progress.value < .999f)) {
                withFrameNanos { frame = FrameKey(scene.id, ++tick, it) }
            }
        }
    }
    if (!expanded && progress.value == 0f) return
    val density = LocalDensity.current
    Box(Modifier.fillMaxSize().onGloballyPositioned {
        val p = it.positionInWindow()
        origin = p.x to p.y
    }) {
        Box(Modifier.fillMaxSize().clickable(
            indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
            onClick = dismiss,
        ))
        val width = with(density) { (destination.right - destination.left).toDp() }
        val height = with(density) { (destination.bottom - destination.top).toDp() }
        Box(Modifier.fillMaxSize().drawWithContent {
            val pose = path.at(progress.value)
            val b = pose.bounds
            val dx = origin.first
            val dy = origin.second
            rect.set(b.left-dx, b.top-dy, b.right-dx, b.bottom-dy)
            clip.reset()
            clip.addRoundRect(RoundRect(rect.left, rect.top, rect.right, rect.bottom,
                CornerRadius(pose.radius, pose.radius)))
            val registration = scene.sources.resolve(source, id, b)
            val lease = if (registration != null) scene.provider?.acquire(source, b, frame) else null
            try {
                val shader = (lease as? ShaderSampleLease)?.takeIf {
                    it.key == source && it.frame == frame && it.windowToSource == registration?.windowToSource
                }?.shader
                val canvas = drawContext.canvas.nativeCanvas
                canvas.save()
                try {
                    canvas.translate(-dx, -dy)
                    lens.drawMaterial(canvas, android.graphics.RectF(b.left, b.top, b.right, b.bottom),
                        pose.radius, shader, opaque = shader == null, material = Material.Regular,
                        softnessPx = with(density) { 12.dp.toPx() })
                } finally { canvas.restore() }
            } finally { lease?.close() }
            clipPath(clip) { this@drawWithContent.drawContent() }
        }) {
            // The source glyphs remain on the one moving shell until the rows take over.
            Box(Modifier.offset {
                androidx.compose.ui.unit.IntOffset((anchor.left-origin.first).toInt(), (anchor.top-origin.second).toInt())
            }.size(with(density) { (anchor.right-anchor.left).toDp() },
                with(density) { (anchor.bottom-anchor.top).toDp() })
                .graphicsLayer { alpha = (1f-progress.value/.4f).coerceIn(0f,1f) }
                .clearAndSetSemantics {}, content = anchorContent)
            Box(Modifier.offset {
                androidx.compose.ui.unit.IntOffset((destination.left-origin.first).toInt(), (destination.top-origin.second).toInt())
            }.size(width, height).graphicsLayer { alpha = path.at(progress.value).rowsAlpha }
                .then(if (expanded && progress.value >= .995f) Modifier.semantics { paneTitle = title }
                    else Modifier.clearAndSetSemantics { })) {
                content()
                if (!expanded || progress.value < .995f) {
                    Box(Modifier.fillMaxSize().clickable(indication = null,
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) {})
                }
            }
        }
    }
}

/** A single-action popover uses the same contour and dismissal protocol. */
@Composable
fun GlassPopover(
    scene: GlassSceneState, source: SourceKey, id: Long,
    anchor: Region, trigger: Region, destination: Region, radiusPx: Float,
    expanded: Boolean, title: String, onDismiss: () -> Unit, onReturned: () -> Unit,
    content: @Composable BoxScope.() -> Unit,
) = GlassMenu(scene, source, id, anchor, trigger, destination, radiusPx, expanded,
    title, onDismiss, onReturned, content = content)
