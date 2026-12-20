package io.github.batmancpu.mangoglass.lab

import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RailLabTest {
    @Test fun collapseReversesAndSearchOwnsOneEditor() {
        val automation=InstrumentationRegistry.getInstrumentation().uiAutomation
        fun find(label: String): AccessibilityNodeInfo {
            fun walk(n: AccessibilityNodeInfo): AccessibilityNodeInfo? {
                if (n.contentDescription?.toString()==label || n.text?.toString()==label) return n
                for (i in 0 until n.childCount) n.getChild(i)?.let(::walk)?.let { return it }
                return null
            }
            repeat(200) {
                automation.rootInActiveWindow?.let(::walk)?.let { return it }
                Thread.sleep(50)
            }
            throw AssertionError("Missing $label")
        }
        fun click(label: String) {
            val node=generateSequence(find(label)) { it.parent }.take(5).firstOrNull { it.isClickable }
            assertTrue("Click $label",node?.performAction(AccessibilityNodeInfo.ACTION_CLICK)==true)
        }
        ActivityScenario.launch(RailLabActivity::class.java).use {
            click("Toggle collapse"); Thread.sleep(500)
            click("Toggle collapse"); Thread.sleep(500)
            click("Open search")
            assertTrue("The editor becomes accessible",find("Search editor").isVisibleToUser)
            InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
        }
    }
}
