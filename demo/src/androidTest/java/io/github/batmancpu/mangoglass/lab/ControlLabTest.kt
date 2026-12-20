package io.github.batmancpu.mangoglass.lab

import android.os.Bundle
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test

class ControlLabTest {
    @Test fun controlsAndModalTransfer() {
        val instrument=InstrumentationRegistry.getInstrumentation()
        val ui=instrument.uiAutomation
        fun find(label: String): AccessibilityNodeInfo {
            fun walk(n: AccessibilityNodeInfo): AccessibilityNodeInfo? {
                if (n.contentDescription?.toString()==label || n.text?.toString()==label) return n
                for (i in 0 until n.childCount) n.getChild(i)?.let(::walk)?.let { return it }
                return null
            }
            repeat(160) {
                ui.rootInActiveWindow?.let(::walk)?.let { return it }
                Thread.sleep(50)
            }
            throw AssertionError("Missing $label")
        }
        ActivityScenario.launch(ControlLabActivity::class.java).use {
            find("Control lab")
            val segmentBounds=android.graphics.Rect().also { find("One").getBoundsInScreen(it) }
            val rootBounds=android.graphics.Rect().also { checkNotNull(ui.rootInActiveWindow).getBoundsInScreen(it) }
            assertTrue("Segment stays within a compact control",segmentBounds.height()<rootBounds.height()/3)
            val volume=generateSequence(find("Volume control")) { it.parent }.take(4)
                .firstOrNull { it.actionList.contains(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS) }
                ?: error("No adjustable range")
            assertTrue(volume.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.id,Bundle().apply {
                putFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE,.8f)
            }))
            val power=generateSequence(find("Power control")) { it.parent }.take(4)
                .firstOrNull { it.isCheckable || it.isClickable } ?: error("No toggle")
            assertTrue(power.performAction(AccessibilityNodeInfo.ACTION_CLICK))
            val open=find("Open sheet")
            assertTrue(open.performAction(AccessibilityNodeInfo.ACTION_CLICK))
            assertTrue(find("Sheet content").isVisibleToUser)
            instrument.sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
            assertTrue(find("Open sheet").isVisibleToUser)
        }
    }
}
