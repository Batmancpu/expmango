package io.github.batmancpu.mangoglass.compose

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import android.graphics.RectF
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.IntOffset
import io.github.batmancpu.mangoglass.*

/** Apply to the scroll viewport once. The host supplies residual-only edge strength. */
fun Modifier.glassEdge(pose: EdgePose, bandPx: Float, top: Boolean, tint: Color): Modifier =
    drawWithContent {
        drawContent()
        val alpha=EdgeMotion.veil(0f,bandPx,pose.strength)
        if (alpha > 0f) {
            val band=bandPx.coerceAtMost(size.height)
            val start=if (top) 0f else size.height-band
            val end=if (top) band else size.height
            drawRect(Brush.verticalGradient(
                if (top) listOf(tint.copy(alpha=alpha),Color.Transparent)
                else listOf(Color.Transparent,tint.copy(alpha=alpha)),startY=start,endY=end),
                topLeft=Offset(0f,start),size=androidx.compose.ui.geometry.Size(size.width,band))
        }
    }

/** The host places one heading and supplies its consumed scroll offset. */
fun Modifier.pinnedHeading(consumedPx: Float, travelPx: Float): Modifier = graphicsLayer {
    translationY = if (travelPx.isFinite() && travelPx > 0 && consumedPx.isFinite())
        consumedPx.coerceIn(0f,travelPx) else 0f
}

/** One editor slot remains mounted throughout. Focus is requested once after geometry settles. */
@Composable
fun GlassSearch(
    scene: GlassSceneState, source: SourceKey, id: Long,
    anchor: Region, field: Region, progress: Float, opening: Boolean, editorId: Long,
    imeReady: Boolean, onOpen: () -> Unit, onFocusEditor: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable BoxScope.() -> Unit, editor: @Composable BoxScope.() -> Unit,
) {
    require(anchor.valid && field.valid)
    val handoff = remember(editorId) { SearchHandoff(editorId) }
    val focus by rememberUpdatedState(onFocusEditor)
    val p=if (progress.isFinite()) progress.coerceIn(0f,1f) else 0f
    LaunchedEffect(opening,p,imeReady,handoff) {
        if (opening) {
            if (handoff.phase != SearchHandoff.Phase.Opening && handoff.phase != SearchHandoff.Phase.Editing) handoff.open()
            if (handoff.geometry(p,imeReady)) focus()
        } else if (p == 0f) handoff.returned() else handoff.close()
    }
    val density=LocalDensity.current
    fun mix(a: Float,b: Float)=a+(b-a)*p
    val b=Region(mix(anchor.left,field.left),mix(anchor.top,field.top),
        mix(anchor.right,field.right),mix(anchor.bottom,field.bottom))
    var origin by remember { mutableStateOf(0f to 0f) }
    val lens=remember { GlassLens() }
    val rect=remember { RectF() }
    Box(modifier.fillMaxSize().onGloballyPositioned {
        val at=it.positionInWindow(); origin=at.x to at.y
    }.drawWithContent {
        val frame=FrameKey(scene.id,0,System.nanoTime())
        val lease=if (scene.sources.resolve(source,id,b) != null) scene.provider?.acquire(source,b,frame) else null
        try {
            val canvas=drawContext.canvas.nativeCanvas
            canvas.save()
            try {
                canvas.translate(-origin.first,-origin.second)
                rect.set(b.left,b.top,b.right,b.bottom)
                scene.recordRender(lens.drawLease(canvas,rect,b.radius,lease,material=Material.Clear))
            } finally { canvas.restore() }
        } finally { lease?.close() }
        drawContent()
    }) {
        Box(Modifier.absoluteOffset { IntOffset((b.left-origin.first).toInt(),(b.top-origin.second).toInt()) }
            .size(with(density) { (b.right-b.left).toDp() },with(density) { (b.bottom-b.top).toDp() })
            .graphicsLayer { alpha=(1f-p/.55f).coerceIn(0f,1f) }
            .then(if (p == 0f) Modifier.clickable(onClick=onOpen) else Modifier),content=icon)
        Box(Modifier.absoluteOffset { IntOffset((field.left-origin.first).toInt(),(field.top-origin.second).toInt()) }
            .size(with(density) { (field.right-field.left).toDp() },with(density) { (field.bottom-field.top).toDp() })
            .graphicsLayer { alpha=((p-.7f)/.3f).coerceIn(0f,1f) }
            .then(if (p < .92f || !opening) Modifier.clearAndSetSemantics {} else Modifier),content=editor)
        if (p < .92f || !opening) Box(Modifier.absoluteOffset {
            IntOffset((field.left-origin.first).toInt(),(field.top-origin.second).toInt())
        }.size(with(density) { (field.right-field.left).toDp() },with(density) { (field.bottom-field.top).toDp() })
            .clickable(indication=null,interactionSource=remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) {})
    }
}
