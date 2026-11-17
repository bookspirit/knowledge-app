package io.github.bookspirit.knowledge.ui

import android.os.ParcelFileDescriptor
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.runner.Description
import org.junit.runners.model.Statement

/**
 * Bring the blank test host to the foreground before ActivityScenario launches it,
 * waking the screen first so a display timeout cannot make windows non-displayed mid-run.
 * Some OEM devices block that launch from an otherwise background instrumentation
 * process. Shell launch is scoped to the test APK's target; no app-op changes needed.
 */
fun createDeviceComposeRule(): ComposeContentTestRule = ForegroundComposeRule(createComposeRule())

private class ForegroundComposeRule(
    private val delegate: ComposeContentTestRule,
) : ComposeContentTestRule by delegate {
    override fun apply(base: Statement, description: Description): Statement {
        val composeStatement = delegate.apply(base, description)
        return object : Statement() {
            override fun evaluate() {
                val instrumentation = InstrumentationRegistry.getInstrumentation()
                val packageName = instrumentation.targetContext.packageName
                require(packageName.matches(Regex("[A-Za-z0-9_.]+")))
                shell(instrumentation, "input keyevent KEYCODE_WAKEUP")
                shell(instrumentation, "wm dismiss-keyguard")
                val command = "am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n $packageName/androidx.activity.ComponentActivity"
                val output = shell(instrumentation, command)
                check("Status: ok" in output) { "Could not foreground test host: $output" }
                composeStatement.evaluate()
            }
        }
    }

    private fun shell(instrumentation: android.app.Instrumentation, command: String): String =
        ParcelFileDescriptor.AutoCloseInputStream(
            instrumentation.uiAutomation.executeShellCommand(command),
        ).bufferedReader().use { it.readText() }
}
