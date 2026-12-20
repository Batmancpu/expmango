package io.github.batmancpu.mangoglass.lab

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.batmancpu.mangoglass.SourceKey
import io.github.batmancpu.mangoglass.compose.*

class ControlLabActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val scene=rememberGlassHost(42)
            var generation by remember { mutableLongStateOf(1L) }
            var swapRequest by remember { mutableIntStateOf(0) }
            LaunchedEffect(swapRequest) {
                if (swapRequest > 0) {
                    kotlinx.coroutines.delay(1200)
                    generation++
                }
            }
            val key=SourceKey(42,generation)
            var volume by remember { mutableFloatStateOf(.35f) }
            var enabled by remember { mutableStateOf(false) }
            var segment by remember { mutableIntStateOf(0) }
            var sheet by remember { mutableStateOf(false) }
            val scroll=rememberScrollState()
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().glassSource(scene,key)) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawRect(if (generation % 2L == 1L) Color(0xff17253c) else Color(0xff512341))
                        val step=24.dp.toPx()
                        var y=0f; var row=0
                        while (y<size.height) {
                            var x=0f; var col=0
                            while (x<size.width) {
                                drawRect(if ((row+col)%2==0) (if (generation % 2L == 1L) Color(0xff466aa8) else Color(0xffc85c80)) else Color(0xff273e63),
                                    Offset(x,y),Size(step,step))
                                x+=step; col++
                            }
                            y+=step; row++
                        }
                    }
                }
                Column(Modifier.fillMaxWidth().padding(20.dp).statusBarsPadding(),
                    verticalArrangement=Arrangement.spacedBy(10.dp)) {
                    BasicText("Control lab",style=TextStyle(color=Color.White,fontSize=22.sp))
                    BasicText("Volume",style=TextStyle(color=Color.White))
                    GlassSlider(scene,key,51,volume,{ volume=it },Modifier.semantics { contentDescription="Volume control" })
                    BasicText("Power",style=TextStyle(color=Color.White))
                    androidx.compose.foundation.layout.Row(verticalAlignment=Alignment.CenterVertically) {
                        BasicText("Compact switch",Modifier.weight(1f),style=TextStyle(color=Color.White))
                        GlassToggle(scene,key,52,enabled,{ enabled=it },
                            Modifier.width(52.dp).semantics { contentDescription="Power control" })
                    }
                    GlassSegments(scene,key,53,3,segment,{ segment=it },Modifier.semantics { contentDescription="Segments" }) { i,active ->
                        Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) {
                            BasicText(listOf("One","Two","Three")[i],style=TextStyle(color=if (active) Color.Cyan else Color.White))
                        }
                    }
                    BasicText("Artwork $generation",style=TextStyle(color=Color.White))
                    BasicText("Swap artwork",Modifier.clickable { swapRequest++ }.padding(12.dp),style=TextStyle(color=Color.White))
                    BasicText("Open sheet",Modifier.clickable { sheet=true }.padding(16.dp),style=TextStyle(color=Color.White))
                }
                if (sheet) GlassSheet(scene,key,54,"Control sheet",{ sheet=false },{ scroll.canScrollBackward }) {
                    Column(Modifier.fillMaxWidth().verticalScroll(scroll).padding(20.dp)) {
                        BasicText("Sheet content",style=TextStyle(color=Color.White,fontSize=20.sp))
                        repeat(30) { BasicText("Row $it",Modifier.padding(12.dp),style=TextStyle(color=Color.White)) }
                    }
                }
            }
        }
    }
}
