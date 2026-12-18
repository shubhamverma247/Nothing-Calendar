package com.dotfield.dotcal.ui

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ModalOverlayGestureDeviceTest {
    private lateinit var device: UiDevice

    @Before
    fun launchGestureHost() {
        device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        device.executeShellCommand(
            "am start -W -n com.dotfield.dotcal/.ui.ModalOverlayGestureTestActivity",
        )
        assertTrue(device.wait(Until.hasObject(By.text("Overlay test item 0")), TIMEOUT_MS))
    }

    @After
    fun returnHome() {
        device.pressHome()
    }

    @Test
    fun scrollableChildReceivesVerticalDrag() {
        device.swipe(
            device.displayWidth / 2,
            device.displayHeight * 3 / 4,
            device.displayWidth / 2,
            device.displayHeight / 4,
            20,
        )

        assertTrue(device.wait(Until.hasObject(By.text("Overlay test item 15")), TIMEOUT_MS))
    }

    @Test
    fun overlayPreventsTouchThroughToBackground() {
        device.click(device.displayWidth - 24, device.displayHeight - 24)

        assertTrue(device.wait(Until.hasObject(By.text("Observed background taps 0")), TIMEOUT_MS))
    }

    private companion object {
        const val TIMEOUT_MS = 5_000L
    }
}
