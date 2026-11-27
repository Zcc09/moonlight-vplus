package com.limelight

import android.content.Context
import android.hardware.display.DisplayManager
import android.view.Display

/**
 * Resolves the display used to host the in-stream menu on dual-screen devices.
 *
 * Dual-screen handhelds (AYN Thor, Surface Duo, LG dual screens, ...) expose the second panel as a
 * regular [Display]. Moving the menu there keeps the stream visible while the menu is open, which is
 * what the second panel is for on those devices.
 *
 * The display that is currently rendering the stream is never a candidate: hosting the menu on top
 * of the stream would hide exactly what the user wants to keep watching. When the stream was sent to
 * the secondary panel ("send stream to external display"), the menu therefore falls back to the
 * primary display, which is where it would have appeared anyway.
 */
object MenuDisplayResolver {

    /**
     * The facts about a display that decide whether it can host the menu. Kept free of Android
     * types so the selection rule stays unit-testable.
     */
    internal data class Candidate(
        val displayId: Int,
        val isValid: Boolean,
        val isPrivate: Boolean,
        val isOff: Boolean
    )

    /**
     * Returns the display that should host the menu for a stream rendered on [streamDisplayId], or
     * null when the device has no usable second display (single-screen phones).
     */
    fun resolve(context: Context, streamDisplayId: Int): Display? {
        val displayManager =
            context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager ?: return null

        // Presentation displays are the ones that can host app windows (this is the same list used
        // to pick the external stream display), so prefer them and fall back to every other display
        // to cover OEMs that do not tag the second internal panel as a presentation display.
        val presentation = displayManager.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)
        val candidates = (presentation + displayManager.getDisplays()).distinctBy { it.displayId }

        val chosenId = choose(candidates.map(::candidateOf), streamDisplayId) ?: return null
        return candidates.firstOrNull { it.displayId == chosenId }
    }

    /**
     * Pure selection rule: the first usable display that is not showing the stream, preferring a
     * secondary panel over the built-in one while preserving the caller's ordering (presentation
     * displays first) inside each group.
     */
    internal fun choose(candidates: List<Candidate>, streamDisplayId: Int): Int? =
        candidates
            .filter { candidate ->
                candidate.isValid &&
                    candidate.displayId != streamDisplayId &&
                    // Private displays are overlay windows and app-owned virtual displays; they
                    // cannot host another app's windows.
                    !candidate.isPrivate &&
                    !candidate.isOff
            }
            .sortedBy { if (it.displayId == Display.DEFAULT_DISPLAY) 1 else 0 }
            .firstOrNull()
            ?.displayId

    private fun candidateOf(display: Display) = Candidate(
        displayId = display.displayId,
        isValid = display.isValid,
        isPrivate = (display.flags and Display.FLAG_PRIVATE) != 0,
        isOff = display.state == Display.STATE_OFF
    )
}
