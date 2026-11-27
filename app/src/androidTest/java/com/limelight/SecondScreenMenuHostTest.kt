package com.limelight

import android.app.Presentation
import android.content.Context
import android.content.Intent
import android.hardware.display.DisplayManager
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.activity.ComponentDialog
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.limelight.gamemenu.MenuWindowHost
import com.limelight.utils.AppActionSheet
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Proves which window type can host the in-stream menu on a second display (AYN Thor and other
 * dual-screen devices). A plain TYPE_APPLICATION dialog is rejected with BadTokenException, so the
 * menu has to be built either as a Presentation or as a presentation-type window.
 */
@RunWith(AndroidJUnit4::class)
class SecondScreenMenuHostTest {

    /** WindowManager.LayoutParams.TYPE_PRESENTATION is @hide, so name the value here. */
    private val presentationWindowType = 2037

    @Test
    fun presentationTypeDialogLandsOnTheSecondDisplay() {
        withSecondDisplay { activity, display, displayId ->
            val dialog = ComponentDialog(
                activity.createDisplayContext(display),
                R.style.GameMenuDialogStyle
            )
            dialog.window?.setType(presentationWindowType)
            dialog.setContentView(FrameLayout(dialog.context))
            dialog.show()
            try {
                assertWindowOnDisplay(activity, displayId, "presentation-type dialog")
            } finally {
                dialog.dismiss()
            }
        }
    }

    @Test
    fun actionSheetFollowsTheMenuDisplay() {
        withSecondDisplay { activity, display, displayId ->
            MenuWindowHost.hostDisplayId = displayId
            val sheet = try {
                AppActionSheet.show(
                    context = activity.createDisplayContext(display),
                    title = "Second screen",
                    actions = listOf(AppActionSheet.Action(id = 1, title = "Option")),
                    onAction = {}
                )
            } finally {
                MenuWindowHost.hostDisplayId = null
            }
            try {
                assertWindowOnDisplay(activity, displayId, "action sheet")
            } finally {
                sheet.dismiss()
            }
        }
    }

    private fun assertWindowOnDisplay(activity: HelpActivity, displayId: Int, what: String) {
        // `window windows` is the dump that carries each window's own mDisplayId;
        // `window displays` only describes display state and never lists windows.
        val dump = shell("dumpsys window windows")
        File(activity.getExternalFilesDir(null), "window_dump.txt").writeText(dump)

        val onDisplay = windowsOnDisplay(dump, displayId)
        assertTrue(
            "$what must be added to display $displayId; windows there were: $onDisplay",
            onDisplay.any { it.contains("com.limelight") }
        )
    }

    /** Window blocks (name + attrs) belonging to [displayId]. */
    private fun windowsOnDisplay(dump: String, displayId: Int): List<String> =
        dump.split("Window #").drop(1).filter {
            Regex("mDisplayId=$displayId\\b").containsMatchIn(it)
        }

    private fun withSecondDisplay(
        block: (activity: HelpActivity, display: android.view.Display, displayId: Int) -> Unit
    ) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.R)
        val displays = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        val virtual = checkNotNull(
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
                    block(activity, virtual.display, virtual.display.displayId)
                }
            }
        } finally {
            virtual.release()
        }
    }

    private fun shell(command: String): String {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val pfd: ParcelFileDescriptor = instrumentation.uiAutomation.executeShellCommand(command)
        return ParcelFileDescriptor.AutoCloseInputStream(pfd).use { it.readBytes().decodeToString() }
    }
}
