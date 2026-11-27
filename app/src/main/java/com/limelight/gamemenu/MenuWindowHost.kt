package com.limelight.gamemenu

import android.app.Dialog
import android.os.Build

/**
 * Marks the in-stream menu windows when the menu is hosted on a second display.
 *
 * A dialog built from a display-scoped context is still added with TYPE_APPLICATION, which has no
 * valid window token on a secondary display: the system rejects it with BadTokenException on
 * Android 13 (measured on an AYN Thor). The presentation window type is what a second display
 * accepts, so every menu window switches to it while the menu lives away from the stream.
 */
object MenuWindowHost {

    /** WindowManager.LayoutParams.TYPE_PRESENTATION is hidden API; this is its documented value. */
    private const val PRESENTATION_WINDOW_TYPE = 2037

    /** Display currently hosting the menu, or null when the menu uses the activity display. */
    @Volatile
    var hostDisplayId: Int? = null

    val isHostedOnSecondDisplay: Boolean
        get() = hostDisplayId != null

    /**
     * Applies the second-display window type to [dialog]. Must run before the dialog is shown;
     * it is a no-op for a menu that lives on the activity display.
     */
    fun applyTo(dialog: Dialog) {
        if (hostDisplayId == null) return
        // Display-scoped windows and the presentation window type exist from Android 11 on.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        dialog.window?.setType(PRESENTATION_WINDOW_TYPE)
    }
}
