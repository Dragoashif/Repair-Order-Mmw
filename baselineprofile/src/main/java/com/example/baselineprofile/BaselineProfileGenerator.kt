package com.example.baselineprofile

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import java.util.regex.Pattern
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Generates a Baseline Profile and Startup Profile for [PACKAGE_NAME] covering app launch,
 * scrolling the Orders list down/up 5 times, and opening an order card detail screen.
 *
 * Generate on a connected rooted/userdebug device or Gradle Managed Device:
 *   ./gradlew :app:generateReleaseBaselineProfile
 *
 * Verify frame timing on a release build:
 *   1. Install the release APK:
 *      adb install -r app/build/outputs/apk/release/app-release.apk
 *   2. Scroll the Orders list vigorously.
 *   3. Inspect frame render timings:
 *      adb shell dumpsys gfxinfo com.aistudio.repairorders.mmwpnr framestats
 */
@RunWith(AndroidJUnit4::class)
@RequiresApi(Build.VERSION_CODES.P)
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generateOrdersScrollBaselineProfile() {
        rule.collect(
            packageName = PACKAGE_NAME,
            includeInStartupProfile = true
        ) {
            pressHome()
            startActivityAndWait()

            dismissAuthIfPresent(device)

            val listSelector = By.res("orders_list")
            val ordersList = device.wait(Until.findObject(listSelector), 10_000)
                ?: device.wait(Until.findObject(By.scrollable(true)), 3_000)

            if (ordersList != null) {
                settleMargins(ordersList)
                repeat(5) {
                    flingDown(ordersList, device)
                    flingUp(ordersList, device)
                }
            }

            val firstOrderCard =
                device.wait(Until.findObject(By.res(Pattern.compile("order_card_.*"))), 5_000)
                    ?: device.findObject(By.textContains("RO-"))
            if (firstOrderCard != null) {
                firstOrderCard.click()
                device.waitForIdle()
                device.pressBack()
                device.waitForIdle()
            }
        }
    }

    private fun dismissAuthIfPresent(device: UiDevice) {
        val offlineButton =
            device.wait(Until.findObject(By.res("continue_offline_button")), 2_000)
                ?: device.findObject(By.textContains("Continue Offline"))
        if (offlineButton != null) {
            offlineButton.click()
            device.waitForIdle()
        }
    }

    private fun settleMargins(scrollable: UiObject2) {
        scrollable.setGestureMargin(scrollable.visibleBounds.width() / 6)
    }

    private fun flingDown(scrollable: UiObject2, device: UiDevice) {
        scrollable.fling(Direction.DOWN)
        device.waitForIdle()
    }

    private fun flingUp(scrollable: UiObject2, device: UiDevice) {
        scrollable.fling(Direction.UP)
        device.waitForIdle()
    }

    companion object {
        private const val PACKAGE_NAME = "com.aistudio.repairorders.mmwpnr"
    }
}
