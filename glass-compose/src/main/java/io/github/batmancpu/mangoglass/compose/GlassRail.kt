package io.github.batmancpu.mangoglass.compose

import android.graphics.RectF
import android.graphics.Paint
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.IntOffset
import io.github.batmancpu.mangoglass.*

/** Root overlay. The host supplies measured window-space poses and owns navigation state. */
@Composable
fun GlassRail(
    scene: GlassSceneState, source: SourceKey, id: Long, pose: RailPose,
    onSelect: (Long) -> Unit, modifier: Modifier = Modifier,
    onPreview: (Float?) -> Unit = {},
    cellModifier: (Long) -> Modifier = { Modifier },
    isSelected: (Long) -> Boolean = { it == pose.committed },
    cell: @Composable BoxScope.(Long, Boolean) -> Unit,
) {
    var origin by remember { mutableStateOf(0f to 0f) }
    val lens = remember { GlassLens() }
    val rect = remember { RectF() }
    val outline = remember { android.graphics.Path() }
    val part = remember { android.graphics.Path() }
    val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    val clip = remember { Path() }
    var tick by remember { mutableLongStateOf(0L) }
    var time by remember { mutableLongStateOf(0L) }
    // A changing host pose invalidates the sample even when the source itself is stationary.
    LaunchedEffect(pose) { withFrameNanos { time = it; tick++ } }
    val density = LocalDensity.current
    val currentPose by rememberUpdatedState(pose)
    val select by rememberUpdatedState(onSelect)
    val preview by rememberUpdatedState(onPreview)
    fun place(r: Region): Modifier = Modifier.absoluteOffset {
        IntOffset((r.left-origin.first).toInt(),(r.top-origin.second).toInt())
    }.size(with(density) { (r.right-r.left).toDp() },with(density) { (r.bottom-r.top).toDp() })
    fun Modifier.railDrag(key: Long): Modifier = pointerInput(scene,id,key) {
        awaitEachGesture {
            val down=awaitFirstDown(requireUnconsumed=false)
            val hit=currentPose.cells.firstOrNull { it.key == key && it.alpha >= .5f } ?: return@awaitEachGesture
            val left=hit.bounds.left
            val x=down.position.x+left
            val y=down.position.y+hit.bounds.top
            if (!hit.bounds.contains(x,y)) return@awaitEachGesture
            var dragging=false
            var index=0f
            fun indexAt(px: Float): Float {
                val cells=currentPose.cells
                if (cells.size == 1) return 0f
                val ascending=cells.first().bounds.centerX < cells.last().bounds.centerX
                for (i in 0 until cells.lastIndex) {
                    val a=cells[i].bounds.centerX; val b=cells[i+1].bounds.centerX
                    if (px in minOf(a,b)..maxOf(a,b) && a != b) return i+((px-a)/(b-a)).coerceIn(0f,1f)
                }
                return if ((px<cells.first().bounds.centerX)==ascending) 0f else cells.lastIndex.toFloat()
            }
            try {
                while (true) {
                    val change=awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                    if (change.isConsumed) break
                    val dx=change.position.x-down.position.x
                    if (!dragging && kotlin.math.abs(dx)>viewConfiguration.touchSlop) dragging=true
                    if (dragging) {
                        index=indexAt(change.position.x+left)
                        preview(index)
                        change.consume()
                    }
                    if (!change.pressed) {
                        if (dragging) select(currentPose.cells[index.toInt().let { (index+.5f).toInt() }.coerceIn(0,currentPose.cells.lastIndex)].key)
                        break
                    }
                }
            } finally { if (dragging) preview(null) }
        }
    }
    Box(modifier.fillMaxSize().onGloballyPositioned {
        val p=it.positionInWindow(); origin=p.x to p.y
    }.drawWithContent {
        val frame = FrameKey(scene.id,tick,time)
        fun drawRegion(b: Region, radius: Float) {
            val lease = if (scene.sources.resolve(source,id,b) != null) scene.provider?.acquire(source,b,frame) else null
            try {
                val canvas=drawContext.canvas.nativeCanvas
                canvas.save()
                try {
                    canvas.translate(-origin.first,-origin.second)
                    rect.set(b.left,b.top,b.right,b.bottom)
                    scene.recordRender(lens.drawLease(canvas,rect,radius,lease))
                } finally { canvas.restore() }
            } finally { lease?.close() }
        }
        val visible=pose.cells.filter { it.alpha >= .5f }
        if (visible.isNotEmpty()) {
            val group=Region(visible.minOf { it.bounds.left },visible.minOf { it.bounds.top },
                visible.maxOf { it.bounds.right },visible.maxOf { it.bounds.bottom })
            outline.reset()
            fun add(b: Region, radius: Float) {
                part.reset()
                part.addRoundRect(b.left,b.top,b.right,b.bottom,radius,radius,android.graphics.Path.Direction.CW)
                if (outline.isEmpty) outline.addPath(part) else outline.op(part,android.graphics.Path.Op.UNION)
            }
            add(group,group.radius)
            pose.bridge?.let { add(it,it.radius) }
            if (pose.bridge != null) pose.detached?.let { add(it,it.radius) }
            val canvas=drawContext.canvas.nativeCanvas
            canvas.save()
            try {
                canvas.translate(-origin.first,-origin.second)
                canvas.save()
                try {
                    canvas.clipPath(outline)
                    outline.computeBounds(rect,true)
                    val bounds=Region(rect.left,rect.top,rect.right,rect.bottom)
                    val lease=if (scene.sources.resolve(source,id,bounds) != null) scene.provider?.acquire(source,bounds,frame) else null
                    try { scene.recordRender(lens.drawLease(canvas,rect,group.radius,lease)) }
                    finally { lease?.close() }
                } finally { canvas.restore() }
                paint.style=Paint.Style.STROKE
                paint.strokeWidth=1f
                paint.color=0x66ffffff
                canvas.drawPath(outline,paint)
            } finally { canvas.restore() }
        }
        if (pose.bridge == null) pose.detached?.let { drawRegion(it,it.radius) }
        drawRegion(pose.selected,pose.selected.radius)
        drawContent()
    }) {
        val cells = pose.cells + listOfNotNull(pose.detached?.let { RailCell(RailPose.SEARCH_KEY,it) })
        cells.forEach { c ->
            key(c.key) {
                Box(place(c.bounds).graphicsLayer { alpha=c.alpha }.then(cellModifier(c.key))
                    .then(if (c.alpha < .5f) Modifier.clearAndSetSemantics {} else Modifier.semantics { selected = isSelected(c.key) })
                    .then(if (c.alpha >= .5f) Modifier.railDrag(c.key) else Modifier)
                    .clickable(enabled=c.alpha >= .5f) { onSelect(c.key) }, contentAlignment = androidx.compose.ui.Alignment.Center) {
                    cell(c.key,false)
                }
                val b = c.bounds
                val intersection = Region(maxOf(b.left,pose.selected.left),maxOf(b.top,pose.selected.top),
                    minOf(b.right,pose.selected.right),minOf(b.bottom,pose.selected.bottom))
                if (intersection.valid) {
                    Box(place(b).graphicsLayer { alpha=c.alpha }.clearAndSetSemantics {}.drawWithContent {
                        clip.reset()
                        val l=pose.selected.left-b.left; val t=pose.selected.top-b.top
                        clip.addRoundRect(androidx.compose.ui.geometry.RoundRect(l,t,
                            pose.selected.right-b.left,pose.selected.bottom-b.top,
                            androidx.compose.ui.geometry.CornerRadius(pose.selected.radius)))
                        clipPath(clip) { this@drawWithContent.drawContent() }
                    },contentAlignment = androidx.compose.ui.Alignment.Center) { cell(c.key,true) }
                }
            }
        }
    }
}
