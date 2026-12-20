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
        automation.serviceInfo = automation.serviceInfo.apply {
            flags = flags or android.accessibilityservice.AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS
        }
        fun node(label: String): AccessibilityNodeInfo {
            fun find(n: AccessibilityNodeInfo): AccessibilityNodeInfo? {
                if (n.contentDescription?.toString() == label) {
                    return generateSequence(n) { it.parent }.take(4).firstOrNull { it.isEnabled && it.isClickable }
                }
                for (i in 0 until n.childCount) n.getChild(i)?.let(::find)?.let { return it }
                return null
            }
            repeat(150) {
                automation.rootInActiveWindow?.let(::find)?.let { return it }
                Thread.sleep(50)
            }
            fun dump(n: AccessibilityNodeInfo, depth: Int): String =
                " ".repeat(depth) + "${n.className} text=${n.text} desc=${n.contentDescription} click=${n.isClickable}\n" +
                    (0 until n.childCount).mapNotNull { n.getChild(it)?.let { child -> dump(child, depth+1) } }.joinToString("")
            throw AssertionError("Missing accessible action: $label; tree=" + automation.rootInActiveWindow?.let { dump(it,0) })
        }
        ActivityScenario.launch(MenuLabActivity::class.java).use { scenario ->
            assertTrue(node("Open menu").performAction(AccessibilityNodeInfo.ACTION_CLICK))
            if (android.os.Build.VERSION.SDK_INT >= 33) {
                var live = false
                repeat(100) {
                    scenario.onActivity { live = it.glassScene?.lastRenderLive == true }
                    if (!live) Thread.sleep(30)
                }
                assertTrue("The recorded Compose source must render through the live effect", live)
            }
            val action = node("Choose action 1")
            assertTrue(action.performAction(AccessibilityNodeInfo.ACTION_CLICK))
            fun hasSelection(n: AccessibilityNodeInfo): Boolean {
                if (n.text?.toString()?.contains("selected: Action 1") == true) return true
                return (0 until n.childCount).any { n.getChild(it)?.let(::hasSelection) == true }
            }
            var selected = false
            repeat(100) {
                selected = automation.rootInActiveWindow?.let(::hasSelection) == true
                if (!selected) Thread.sleep(50)
            }
            assertTrue("The selected action must be reflected by the host", selected)
        }
    }
}
