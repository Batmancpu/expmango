package io.github.batmancpu.mangoglass.compose

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.*
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.batmancpu.mangoglass.*
import kotlin.math.roundToInt

/** A single accessible range control. Drag preview commits once on release. */
@Composable
fun GlassSlider(scene: GlassSceneState, source: SourceKey, id: Long, value: Float,
    onValueChange: (Float) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    onPreview: (Float) -> Unit = {}, physicalAxis: Boolean = false) {
    GlassTrack(scene,source,id,value,onValueChange,modifier,enabled,onPreview,physicalAxis,false)
}

@Composable
fun GlassToggle(scene: GlassSceneState, source: SourceKey, id: Long, checked: Boolean,
    onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    GlassTrack(scene,source,id,if (checked) 1f else 0f, { onCheckedChange(it>=.5f) },
        modifier,enabled,{},false,true)
}

@Composable
private fun GlassTrack(scene: GlassSceneState, source: SourceKey, id: Long, value: Float,
    onValueChange: (Float) -> Unit, modifier: Modifier, enabled: Boolean,
    onPreview: (Float) -> Unit, physicalAxis: Boolean, toggle: Boolean) {
    val rtl=LocalLayoutDirection.current == LayoutDirection.Rtl && !physicalAxis
    val density=LocalDensity.current
    val radius=with(density) { 12.dp.toPx() }
    val motion=remember(id) { ControlMotion(value) }
    val commit by rememberUpdatedState(onValueChange)
    val report by rememberUpdatedState(onPreview)
    var preview by remember(id) { mutableFloatStateOf(ControlMotion.unit(value)) }
    var dragging by remember(id) { mutableStateOf(false) }
    var overshoot by remember(id) { mutableFloatStateOf(0f) }
    LaunchedEffect(value) {
        motion.sync(value)
        if (!dragging) { preview=motion.preview; overshoot=0f }
    }
    DisposableEffect(motion) { onDispose { motion.cancel() } }
    BoxWithConstraints(Modifier.heightIn(min=48.dp).fillMaxWidth(),contentAlignment=Alignment.CenterStart) {
        val width=constraints.maxWidth.toFloat()
        val start=radius
        val end=(width-radius).coerceAtLeast(start+1f)
        val input=Modifier.pointerInput(id,enabled,rtl,width) {
            if (!enabled) return@pointerInput
            try {
                awaitEachGesture {
                    val down=awaitFirstDown(requireUnconsumed=false)
                    if (!motion.down(down.position.x,start,end,rtl)) return@awaitEachGesture
                    dragging=true; preview=motion.preview; overshoot=motion.overshoot
                    report(preview)
                    var accepted=false
                    var moved=false
                    try {
                        while (true) {
                            val change=awaitPointerEvent().changes.firstOrNull { it.id==down.id } ?: break
                            if (change.isConsumed) break
                            val dx=kotlin.math.abs(change.position.x-down.position.x)
                            val dy=kotlin.math.abs(change.position.y-down.position.y)
                            if (!moved && dy>viewConfiguration.touchSlop && dy>dx) break
                            if (dx>viewConfiguration.touchSlop) moved=true
                            preview=motion.move(change.position.x,start,end,rtl)
                            overshoot=motion.overshoot
                            report(preview)
                            if (!change.pressed) { accepted=true; break }
                            if (moved) change.consume()
                        }
                    } finally {
                        val result=motion.up(accepted)
                        if (result != null) commit(if (toggle) { if (if (!moved) value<.5f else ControlMotion.toggle(result,0f)) 1f else 0f } else result)
                        dragging=false; preview=motion.preview; overshoot=0f
                    }
                }
            } finally { motion.cancel(); dragging=false; preview=motion.preview; overshoot=0f }
        }
        val accessible=Modifier.semantics {
            if (!enabled) disabled()
            if (toggle) {
                role=Role.Switch
                toggleableState=if (value>=.5f) ToggleableState.On else ToggleableState.Off
                if (enabled) onClick { commit(if (value>=.5f) 0f else 1f); true }
            } else {
                progressBarRangeInfo=ProgressBarRangeInfo(ControlMotion.unit(value),0f..1f)
                if (enabled) setProgress { commit(ControlMotion.unit(it)); true }
            }
        }.onKeyEvent { event ->
            if (!enabled || event.type != KeyEventType.KeyDown) false else {
                val delta=when(event.key) {
                    Key.DirectionRight -> if (rtl) -.05f else .05f
                    Key.DirectionLeft -> if (rtl) .05f else -.05f
                    Key.DirectionUp -> .05f
                    Key.DirectionDown -> -.05f
                    else -> 0f
                }
                if (delta==0f) false else { commit(ControlMotion.unit(value+delta)); true }
            }
        }.focusable(enabled)
        Box(modifier.fillMaxWidth().height(48.dp).then(accessible).then(input)) {
            Canvas(Modifier.fillMaxSize()) {
                val y=size.height/2
                val half=4.dp.toPx()
                val p=if (rtl) 1f-preview else preview
                val x=start+(end-start)*p
                drawRoundRect(Color.Gray.copy(alpha=.3f),Offset(start,y-half),Size(end-start,half*2),CornerRadius(half))
                val l=if (rtl) x else start
                val r=if (rtl) end else x
                if (r>l) drawRoundRect(Color(0xff68aaff),Offset(l,y-half),Size(r-l,half*2),CornerRadius(half))
            }
            val p=if (rtl) 1f-preview else preview
            Box(Modifier.absoluteOffset { IntOffset((start+(end-start)*p-radius).roundToInt(),0) }
                .align(Alignment.CenterStart).size(24.dp)
                .graphicsLayer { scaleX=1f+kotlin.math.abs(overshoot); scaleY=1f-kotlin.math.abs(overshoot) }
                .glassPress(scene,id,source,12.dp))
        }
    }
}

/** Measured segments share the rail lens and expose a single selection per cell. */
@Composable
fun GlassSegments(scene: GlassSceneState, source: SourceKey, id: Long, count: Int, selected: Int,
    onSelect: (Int) -> Unit, modifier: Modifier = Modifier,
    cell: @Composable BoxScope.(Int, Boolean) -> Unit) {
    require(count>0 && selected in 0 until count)
    val rtl=LocalLayoutDirection.current == LayoutDirection.Rtl
    var bounds by remember { mutableStateOf<Region?>(null) }
    var preview by remember { mutableStateOf<Float?>(null) }
    Box(modifier.fillMaxWidth().heightIn(min=48.dp).onGloballyPositioned {
        val p=it.positionInWindow()
        if (it.size.width>0 && it.size.height>0) bounds=Region(p.x,p.y,p.x+it.size.width,p.y+it.size.height)
    }) {
        bounds?.let { b ->
            val w=(b.right-b.left)/count
            val cells=(0 until count).map { i ->
                val left=if (rtl) b.right-(i+1)*w else b.left+i*w
                RailCell(i.toLong(),Region(left,b.top,left+w,b.bottom))
            }
            val index=(preview ?: selected.toFloat()).coerceIn(0f,(count-1).toFloat())
            val a=cells[index.toInt()].bounds
            val z=cells[kotlin.math.ceil(index).toInt()].bounds
            val t=index-index.toInt()
            val selectedRect=Region(a.left+(z.left-a.left)*t,a.top,a.right+(z.right-a.right)*t,a.bottom)
            GlassRail(scene,source,id,RailPose(selectedRect,cells,0f,null,null,selected.toLong()),
                onSelect={ onSelect(it.toInt()) },onPreview={ preview=it }) { key,active -> cell(key.toInt(),active) }
        }
    }
}
