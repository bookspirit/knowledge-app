/*
 * Copyright 2026 bookspirit
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package io.github.bookspirit.knowledge.ui

import android.os.ParcelFileDescriptor
import android.view.WindowManager
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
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
        val keepAwakeBase = object : Statement() {
            override fun evaluate() {
                val instrumentation = InstrumentationRegistry.getInstrumentation()
                val activities = mutableListOf<android.app.Activity>()
                instrumentation.runOnMainSync {
                    activities += ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)
                    activities.forEach { it.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
                }
                try {
                    base.evaluate()
                } finally {
                    instrumentation.runOnMainSync {
                        activities.forEach { it.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
                    }
                }
            }
        }
        val composeStatement = delegate.apply(keepAwakeBase, description)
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
