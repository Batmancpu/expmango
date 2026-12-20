package io.github.batmancpu.mangoglass.lab

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.batmancpu.mangoglass.*
import io.github.batmancpu.mangoglass.compose.*

/** Offline rail, scroll and editor fixture. All coordinates are measured in window pixels. */
class RailLabActivity : ComponentActivity() {
    @Volatile internal var glassScene: GlassSceneState? = null
    internal var sourceEnabled by mutableStateOf(true)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val scene=rememberGlassHost(19)
            SideEffect { glassScene=scene }
            val density=LocalDensity.current
            val key=SourceKey(19,1)
            var window by remember { mutableStateOf<Region?>(null) }
            var compact by remember { mutableStateOf(false) }
            val collapse by animateFloatAsState(if (compact) 1f else 0f, label="collapse")
            var selected by remember { mutableLongStateOf(0) }
            var preview by remember { mutableStateOf<Float?>(null) }
            var search by remember { mutableStateOf(false) }
            val searchProgress by animateFloatAsState(if (search) 1f else 0f,label="search")
            var query by remember { mutableStateOf("") }
            val focus=remember { FocusRequester() }
            val keyboard=LocalSoftwareKeyboardController.current
            val scroll=rememberScrollState()
            val edge=remember { EdgeMotion(32f) }
            var edgePose by remember { mutableStateOf(edge.pose()) }
            var flingGeneration by remember { mutableIntStateOf(0) }
            val connection=remember(edge) {
                object : NestedScrollConnection {
                    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                        edgePose=edge.scroll(-consumed.y,-available.y)
                        return Offset.Zero
                    }
                    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                        edge.fling(-available.y); flingGeneration++
                        return Velocity.Zero
                    }
                }
            }
            LaunchedEffect(flingGeneration) {
                if (flingGeneration > 0) {
                    var last=withFrameNanos { it }
                    repeat(120) {
                        val now=withFrameNanos { it }
                        edgePose=edge.advance((now-last)/1e9f); last=now
                    }
                }
            }
            BackHandler(search) { keyboard?.hide(); search=false }
            Box(Modifier.fillMaxSize().onGloballyPositioned {
                val p=it.positionInWindow(); window=Region(p.x,p.y,p.x+it.size.width,p.y+it.size.height)
            }) {
                Box(Modifier.fillMaxSize().then(if (sourceEnabled) Modifier.glassSource(scene,key) else Modifier)) {
                Canvas(Modifier.fillMaxSize()) {
                    drawRect(Color(0xff182644))
                    val step=24.dp.toPx()
                    var y=0f
                    var row=0
                    while (y<size.height) {
                        var x=0f; var col=0
                        while (x<size.width) {
                            drawRect(if ((row+col)%2==0) Color(0xff527bc4) else Color(0xff243653),
                                Offset(x,y),androidx.compose.ui.geometry.Size(step,step))
                            x+=step; col++
                        }
                        y+=step; row++
                    }
                }
                Column(Modifier.fillMaxSize().glassEdge(edgePose,with(density){48.dp.toPx()},true,Color.Black)) {
                    BasicText("Rail pilot",Modifier.padding(20.dp),style=TextStyle(color=Color.White,fontSize=22.sp))
                    Column(Modifier.weight(1f).nestedScroll(connection).verticalScroll(scroll).padding(20.dp)) {
                        repeat(40) { BasicText("Synthetic row $it",Modifier.padding(12.dp),style=TextStyle(color=Color.White,fontSize=16.sp)) }
                    }
                    BasicText("Toggle collapse",Modifier.semantics { contentDescription="Toggle collapse" }.clickable { compact=!compact }.padding(20.dp),
                        style=TextStyle(color=Color.White,fontSize=18.sp))
                    Spacer(Modifier.height(76.dp))
                }
                }
                window?.let { r ->
                    fun px(v: Int)=with(density){ v.dp.toPx() }
                    val y=r.bottom-px(64)
                    val start=r.left+px(12)
                    val cellWidth=((r.right-r.left-px(88))/3).coerceAtLeast(1f)
                    val cells=(0..2).map { i -> RailCell(i.toLong(),Region(start+i*cellWidth,y,start+(i+1)*cellWidth-px(4),y+px(48))) }
                    val compactRect=Region(start,y,start+px(112),y+px(48))
                    val searchRest=Region(r.right-px(64),y,r.right-px(16),y+px(48))
                    val detached=Region(r.right-px(56),y,r.right-px(8),y+px(48))
                    val pose=RailMotion.pose(cells,selected,preview ?: selected.toFloat(),collapse,compactRect,searchRest,detached)
                    GlassRail(scene,key,20,pose,{ if (it==RailPose.SEARCH_KEY) search=true else selected=it },
                        onPreview={ preview=it }) { id, active ->
                        if (id != RailPose.SEARCH_KEY) BasicText(listOf("Home","Movies","Shows")[id.toInt()],
                            style=TextStyle(color=if (active) Color.Cyan else Color.White,fontSize=13.sp))
                    }
                    val field=Region(r.left+px(12),r.top+px(12),r.right-px(12),r.top+px(64))
                    GlassSearch(scene,key,21,searchRest,field,searchProgress,search,42,true,
                        onOpen={ search=true },onFocusEditor={ focus.requestFocus(); keyboard?.show() },
                        icon={ Box(Modifier.fillMaxSize().semantics { contentDescription="Open search" },contentAlignment=Alignment.Center) {
                            BasicText("⌕",style=TextStyle(color=Color.White,fontSize=24.sp))
                        } },
                        editor={
                            Box(Modifier.fillMaxSize().background(Color(0xff30343b)).padding(12.dp),
                                contentAlignment=Alignment.CenterStart) {
                                BasicTextField(query,{ query=it },Modifier.fillMaxWidth().focusRequester(focus)
                                    .semantics { contentDescription="Search editor" },
                                    textStyle=TextStyle(color=Color.White,fontSize=18.sp),singleLine=true)
                            }
                        })
                }
            }
        }
    }
}
