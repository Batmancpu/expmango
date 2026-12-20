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
            val toggleBounds=android.graphics.Rect().also { find("Power control").getBoundsInScreen(it) }
            assertTrue("Caller width constrains the shared switch",toggleBounds.width()<rootBounds.width()/2)
            assertTrue("Switch preserves its touch height",toggleBounds.height()>0)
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
    @Test fun artworkReplacesDuringHeldControl() {
        val instrument=InstrumentationRegistry.getInstrumentation()
        val ui=instrument.uiAutomation
        fun locate(label: String): AccessibilityNodeInfo? {
            fun walk(n: AccessibilityNodeInfo): AccessibilityNodeInfo? {
                if (n.text?.toString()==label || n.contentDescription?.toString()==label) return n
                for (i in 0 until n.childCount) n.getChild(i)?.let(::walk)?.let { return it }
                return null
            }
            return ui.rootInActiveWindow?.let(::walk)
        }
        fun await(label: String): AccessibilityNodeInfo {
            repeat(200) { locate(label)?.let { return it }; Thread.sleep(50) }
            error("Missing $label")
        }
        ActivityScenario.launch(ControlLabActivity::class.java).use {
            await("Artwork 1")
            val swap=await("Swap artwork")
            assertTrue(swap.performAction(AccessibilityNodeInfo.ACTION_CLICK))
            val bounds=android.graphics.Rect().also { await("Volume control").getBoundsInScreen(it) }
            assertFalse(bounds.isEmpty)
            val down=android.os.SystemClock.uptimeMillis()
            fun touch(action: Int, x: Float) {
                val e=android.view.MotionEvent.obtain(down,android.os.SystemClock.uptimeMillis(),
                    action,x,bounds.exactCenterY(),0)
                try { assertTrue(ui.injectInputEvent(e,true)) } finally { e.recycle() }
            }
            touch(android.view.MotionEvent.ACTION_DOWN,bounds.exactCenterX())
            try {
                touch(android.view.MotionEvent.ACTION_MOVE,bounds.right-4f)
                await("Artwork 2")
                assertNotNull(await("Volume control"))
            } finally { touch(android.view.MotionEvent.ACTION_UP,bounds.right-4f) }
            assertNotNull(await("Artwork 2"))
        }
    }

}
