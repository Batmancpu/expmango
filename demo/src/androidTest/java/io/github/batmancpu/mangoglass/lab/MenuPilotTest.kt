package io.github.batmancpu.mangoglass.lab

import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MenuPilotTest {
    @Test fun opensScrollsAndCommitsOneAction() {
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        fun node(text: String): AccessibilityNodeInfo {
            repeat(100) {
                val found = automation.rootInActiveWindow?.findAccessibilityNodeInfosByText(text)
                    ?.firstOrNull { it.isClickable || it.parent?.isClickable == true }
                if (found != null) return if (found.isClickable) found else found.parent
                Thread.sleep(50)
            }
            throw AssertionError("Missing accessible action: $text")
        }
        ActivityScenario.launch(MenuLabActivity::class.java).use {
            assertTrue(node("List").performAction(AccessibilityNodeInfo.ACTION_CLICK))
            val action = node("Action 1")
            assertTrue(action.performAction(AccessibilityNodeInfo.ACTION_CLICK))
            var selected = false
            repeat(100) {
                selected = automation.rootInActiveWindow?.findAccessibilityNodeInfosByText("selected: Action 1")?.isNotEmpty() == true
                if (!selected) Thread.sleep(50)
            }
            assertTrue(selected)
        }
    }
}
