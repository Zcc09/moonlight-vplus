package com.limelight

import android.content.Context
import android.content.Intent
import android.hardware.display.DisplayManager
import android.net.Uri
import android.widget.FrameLayout
import androidx.activity.ComponentDialog
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Proves the mechanism behind the second-screen menu (AYN Thor and other dual-screen devices) on a
 * real device: a dialog built from a display-scoped context is added to that display, which is what
 * lets the in-stream menu live on the second panel while the stream keeps the built-in one.
 */
@RunWith(AndroidJUnit4::class)
class SecondScreenMenuHostTest {

    @Test
    fun dialogBuiltFromDisplayContextLandsOnThatDisplay() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val displays = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        assumeTrue(displays.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION).isEmpty())

        val secondary = checkNotNull(
            displays.createVirtualDisplay(
                "Second screen menu",
                640,
                480,
                160,
                null,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_PUBLIC or
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY or
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_PRESENTATION
            )
        )

        try {
            val intent = Intent(context, HelpActivity::class.java).setData(Uri.parse("about:blank"))
            ActivityScenario.launch<HelpActivity>(intent).use { scenario ->
                scenario.onActivity { activity ->
                    val displayContext = activity.createDisplayContext(secondary)
                    val dialog = ComponentDialog(displayContext, R.style.GameMenuDialogStyle)
                    dialog.setContentView(FrameLayout(displayContext))
                    dialog.show()

                    val instrumentation = InstrumentationRegistry.getInstrumentation()
                    val windowDisplays = instrumentation.uiAutomation.windows.map { it.displayId }
                    assertTrue(
                        "Menu window must be added to display ${secondary.displayId}, saw " +
                            windowDisplays,
                        windowDisplays.contains(secondary.displayId)
                    )

                    dialog.dismiss()
                }
            }
        } finally {
            secondary.release()
        }
    }
}
