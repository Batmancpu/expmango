package io.github.batmancpu.mangosample

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.batmancpu.mangoglass.SourceKey
import io.github.batmancpu.mangoglass.compose.*

class SampleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val scene=rememberGlassHost(1)
            val key=SourceKey(1,1)
            var checked by rememberSaveable { mutableStateOf(false) }
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().glassSource(scene,key).background(Color(0xff244c76))) {
                    BasicText("Independent consumer",Modifier.padding(24.dp))
                }
                Column(Modifier.align(Alignment.Center).padding(24.dp)) {
                    GlassToggle(scene,key,10,checked,{ checked=it })
                    BasicText(if (checked) "Enabled" else "Disabled")
                }
            }
        }
    }
}
