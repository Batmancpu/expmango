package io.github.batmancpu.mangoglass.lab

import androidx.activity.ComponentActivity
import android.os.Bundle
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.batmancpu.mangoglass.*
import io.github.batmancpu.mangoglass.compose.*

/** Synthetic menu pilot. No external content, network or production signing. */
class MenuLabActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bitmap = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
        val c = Canvas(bitmap)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawColor(0xff182644.toInt())
        for (y in 0 until 512 step 16) for (x in 0 until 512 step 16) {
            p.color = if ((x/16+y/16)%2 == 0) 0xff527bc4.toInt() else 0xff243653.toInt()
            c.drawRect(x.toFloat(),y.toFloat(),x+16f,y+16f,p)
        }
        p.color = 0xffffb848.toInt()
        p.strokeWidth = 3f
        for (x in 0 until 512 step 64) c.drawLine(x.toFloat(),0f,x.toFloat(),512f,p)
        val shader = BitmapShader(bitmap, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        val key = SourceKey(1,1)
        val extent = Region(0f,0f,10000f,10000f)
        val sources = SourceRegistry().apply { register(SourceRegistration(key,extent,SceneTransform())) }
        val provider = object : SourceProvider {
            override fun acquire(key: SourceKey, regionPx: Region, frame: FrameKey): SampleLease =
                object : ShaderSampleLease(key,frame,extent,SceneTransform(),shader) {
                    override fun release() {}
                }
            override fun invalidate(key: SourceKey) {}
        }
        setContentView(ComposeView(this).apply {
            setContent {
                val scene = rememberGlassScene(1,sources,provider)
                var anchor by remember { mutableStateOf<Region?>(null) }
                var root by remember { mutableStateOf<Region?>(null) }
                var open by remember { mutableStateOf(false) }
                var owner by remember { mutableStateOf(false) }
                var selected by remember { mutableStateOf("None") }
                val density = LocalDensity.current
                Box(Modifier.fillMaxSize().onGloballyPositioned {
                    val w = it.positionInWindow()
                    root = Region(w.x,w.y,w.x+it.size.width,w.y+it.size.height)
                }) {
                    ComposeCanvas(Modifier.fillMaxSize()) {
                        val canvas = drawContext.canvas.nativeCanvas
                        canvas.save()
                        val r = root
                        if (r != null) canvas.translate(-r.left,-r.top)
                        val paint = Paint().apply { this.shader = shader }
                        canvas.drawRect(0f,0f,10000f,10000f,paint)
                        canvas.restore()
                    }
                    BasicText("Menu pilot · selected: $selected", Modifier.padding(20.dp),
                        style = TextStyle(color = Color.White, fontSize = 18.sp))
                    Row(Modifier.align(androidx.compose.ui.Alignment.BottomEnd).padding(20.dp)
                        .size(112.dp,48.dp).alpha(if (owner) 0f else 1f)
                        .onGloballyPositioned {
                            val w = it.positionInWindow()
                            anchor = Region(w.x,w.y,w.x+it.size.width,w.y+it.size.height)
                        }.glassPress(scene,7,key,24.dp)) {
                        listOf("More","List").forEach { label ->
                            Box(Modifier.weight(1f).fillMaxHeight().semantics { contentDescription = if (label == "List") "Open menu" else "Open actions" }.clickable(enabled = !owner, role = Role.Button) {
                                owner = true; open = true
                            }, contentAlignment = androidx.compose.ui.Alignment.Center) {
                                BasicText(label, style = TextStyle(color = Color.White, fontSize = 14.sp))
                            }
                        }
                    }
                    val a = anchor
                    val r = root
                    if (a != null && r != null && a.valid && r.valid) {
                        val width = with(density) { 220.dp.toPx() }.coerceAtMost(r.right-r.left-16f)
                        val height = with(density) { 300.dp.toPx() }.coerceAtMost(r.bottom-r.top-16f)
                        val dest = Region(r.right-width-16f, (a.top-height-8f).coerceAtLeast(r.top+8f),
                            r.right-16f, (a.top-height-8f).coerceAtLeast(r.top+8f)+height)
                        val trigger = Region(a.centerX,a.top,a.right,a.bottom)
                        GlassMenu(scene,key,8,a,trigger,dest,with(density) { 24.dp.toPx() },
                            open,"Menu", { open = false }, { owner = false }, anchorContent = {
                                Row(Modifier.fillMaxSize()) {
                                    listOf("More","List").forEach { label ->
                                        Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                                            BasicText(label, style = TextStyle(color = Color.White, fontSize = 14.sp))
                                        }
                                    }
                                }
                            }) {
                            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp)) {
                                for (i in 1..30) {
                                    Box(Modifier.fillMaxWidth().height(48.dp).semantics { contentDescription = "Choose action $i" }.clickable {
                                        selected = "Action $i"; open = false
                                    }, contentAlignment = androidx.compose.ui.Alignment.CenterStart) {
                                        BasicText("Action $i", style = TextStyle(color = Color.White, fontSize = 16.sp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        })
    }
}
