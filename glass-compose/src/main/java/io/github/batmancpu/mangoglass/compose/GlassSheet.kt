package io.github.batmancpu.mangoglass.compose

import androidx.activity.ExperimentalActivityApi
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.focusable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import android.graphics.RectF
import io.github.batmancpu.mangoglass.*
import kotlinx.coroutines.CancellationException
import kotlin.math.roundToInt

/** Root-owned material; the source must exclude this surface. */
fun Modifier.glassSurface(scene: GlassSceneState, source: SourceKey, id: Long,
    radius: androidx.compose.ui.unit.Dp, material: Material = Material.Regular): Modifier = composed {
    val lens=remember { GlassLens() }
    val rect=remember { RectF() }
    val density=LocalDensity.current
    var bounds by remember { mutableStateOf<Region?>(null) }
    onGloballyPositioned {
        val p=it.positionInWindow()
        if (it.size.width>0 && it.size.height>0) bounds=Region(p.x,p.y,p.x+it.size.width,p.y+it.size.height)
    }.drawWithContent {
        val b=bounds
        if (b!=null && b.valid) {
            val frame=FrameKey(scene.id,0,System.nanoTime())
            val registration=scene.sources.resolve(source,id,b)
            val lease=if (registration!=null) scene.provider?.acquire(source,b,frame) else null
            try {
                val canvas=drawContext.canvas.nativeCanvas
                canvas.save()
                try {
                    canvas.translate(-b.left,-b.top)
                    rect.set(b.left,b.top,b.right,b.bottom)
                    scene.recordRender(lens.drawLease(canvas,rect,with(density) { radius.toPx() },lease,
                        material=material,shadow=true))
                } finally { canvas.restore() }
            } finally { lease?.close() }
        }
        drawContent()
    }
}

/** A modal in the host window. Nested children receive scroll after the sheet expands. */
@OptIn(ExperimentalActivityApi::class)
@Composable
fun GlassSheet(scene: GlassSceneState, source: SourceKey, id: Long, title: String,
    onDismiss: () -> Unit, childCanScrollBackward: () -> Boolean,
    modifier: Modifier = Modifier, reducedMotion: Boolean = false,
    initiallyExpanded: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    val dismiss by rememberUpdatedState(onDismiss)
    val childAtOffset by rememberUpdatedState(childCanScrollBackward)
    val focus=remember { FocusRequester() }
    BoxWithConstraints(modifier.fillMaxSize()) {
        val travel=(constraints.maxHeight*.35f).coerceAtLeast(1f)
        val motion=remember(travel) { SheetMotion(travel,initiallyExpanded) }
        var target by remember(motion) { mutableFloatStateOf(motion.offset) }
        var direct by remember(motion) { mutableStateOf(false) }
        val offset by animateFloatAsState(target,if (direct || reducedMotion) snap() else spring(dampingRatio=.85f,stiffness=400f),
            label="Sheet detent")
        fun settle(velocity: Float) {
            motion.settle(velocity)
            target=motion.offset
            direct=false
        }
        val nested=remember(motion) {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    val consumed=motion.drag(available.y,childAtOffset())
                    if (consumed!=0f) { direct=true; target=motion.offset }
                    return Offset(0f,consumed)
                }
                override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                    val dy=motion.drag(available.y,childAtOffset())
                    if (dy!=0f) { direct=true; target=motion.offset }
                    return Offset(0f,dy)
                }
                override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                    settle(available.y)
                    return Velocity.Zero
                }
            }
        }
        PredictiveBackHandler { events ->
            motion.beginBack()
            try {
                events.collect { event ->
                    motion.backProgress(event.progress); direct=true; target=motion.offset
                }
                motion.finishBack(); target=motion.offset; dismiss()
            } catch (cancel: CancellationException) {
                motion.cancelBack(); target=motion.offset; direct=false
                throw cancel
            }
        }
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha=.42f)).clickable(
            interactionSource=remember { MutableInteractionSource() },indication=null,onClick=dismiss))
        val drag=rememberDraggableState { delta ->
            motion.drag(delta,false); direct=true; target=motion.offset
        }
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(.91f)
            .offset { IntOffset(0,offset.roundToInt()) }
            .glassSurface(scene,source,id,28.dp)
            .clip(RoundedCornerShape(topStart=28.dp,topEnd=28.dp))
            .background(Color(0xff292b30).copy(alpha=.35f+.45f*(1f-offset/travel).coerceIn(0f,1f)))
            .semantics { paneTitle=title }.nestedScroll(nested)) {
            Box(Modifier.fillMaxWidth().height(48.dp).focusRequester(focus).focusable()
                .draggable(drag,Orientation.Vertical,onDragStopped={ settle(it) }),
                contentAlignment=Alignment.Center) {
                Box(Modifier.size(32.dp,4.dp).background(Color.LightGray,RoundedCornerShape(2.dp)))
            }
            content()
        }
        LaunchedEffect(Unit) { focus.requestFocus() }
    }
}

/** One uniformly scaled painter clipped to the interpolated visible crop. */
@Composable
fun SharedSurface(from: Region, to: Region, progress: Float, imageWidth: Float, imageHeight: Float,
    radiusFrom: Float, radiusTo: Float, modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit) {
    val b=SharedSurfaceMotion.bounds(from,to,progress) ?: return
    val scale=SharedSurfaceMotion.coverScale(imageWidth,imageHeight,b) ?: return
    val density=LocalDensity.current
    var origin by remember { mutableStateOf(0f to 0f) }
    val p=ControlMotion.unit(progress)
    val radius=with(density) { (radiusFrom+(radiusTo-radiusFrom)*p).coerceAtLeast(0f).toDp() }
    Box(modifier.fillMaxSize().onGloballyPositioned { val at=it.positionInWindow(); origin=at.x to at.y }) {
        Box(Modifier.absoluteOffset { IntOffset((b.left-origin.first).roundToInt(),(b.top-origin.second).roundToInt()) }
            .size(with(density) { (b.right-b.left).toDp() },with(density) { (b.bottom-b.top).toDp() })
            .clip(RoundedCornerShape(radius)),contentAlignment=Alignment.Center) {
            Box(Modifier.wrapContentSize(unbounded=true).requiredSize(
                with(density) { (imageWidth*scale).toDp() },with(density) { (imageHeight*scale).toDp() }),
                content=content)
        }
    }
}
