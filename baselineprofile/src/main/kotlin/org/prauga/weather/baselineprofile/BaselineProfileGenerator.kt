// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Walks through the app on a phone with a saved place, or adds one first. */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule val rule = BaselineProfileRule()

    @Test
    fun generate() =
        rule.collect(
            packageName = "org.prauga.weather",
            maxIterations = ITERATIONS,
            stableIterations = 2,
            includeInStartupProfile = true,
        ) {
            pressHome()
            startActivityAndWait()
            addPlaceIfNone()
            open("Compare sources")
            open("Settings")
            scrollForecast()
        }

    private fun MacrobenchmarkScope.addPlaceIfNone() {
        val add = device.wait(Until.findObject(By.text("Add a place")), SHORT_MILLIS) ?: return
        add.click()
        val field = device.wait(Until.findObject(By.clazz("android.widget.EditText")), LONG_MILLIS)
        field.click()
        field.text = "Bergen"
        device.wait(Until.findObject(By.text("Vestland, Norway")), LONG_MILLIS).click()
        device.wait(Until.hasObject(By.text("Tomorrow")), LONG_MILLIS)
    }

    private fun MacrobenchmarkScope.scrollForecast() {
        val list = device.wait(Until.findObject(By.scrollable(true)), LONG_MILLIS) ?: return
        list.setGestureMargin(device.displayWidth / 5)
        repeat(2) { list.fling(Direction.DOWN) }
        repeat(2) { list.fling(Direction.UP) }
    }

    private fun MacrobenchmarkScope.open(page: String) {
        device.wait(Until.findObject(By.desc("Menu")), LONG_MILLIS).click()
        device.wait(Until.findObject(By.text(page)), LONG_MILLIS).click()
        // The page's own title; the menu that had the same words is gone by then.
        device.wait(Until.gone(By.desc("Menu")), LONG_MILLIS)
        device.pressBack()
        check(device.wait(Until.hasObject(By.desc("Menu")), LONG_MILLIS)) { "Not back from $page" }
    }

    private companion object {
        const val ITERATIONS = 4
        const val SHORT_MILLIS = 2_000L
        const val LONG_MILLIS = 10_000L
    }
}
