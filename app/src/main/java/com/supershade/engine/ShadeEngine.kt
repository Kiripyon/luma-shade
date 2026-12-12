package com.supershade.engine

import android.view.View

/**
 * Experimental shade rendering engines (branch experimental/native-shade-engine).
 *
 *  FULL_COMPOSE  – the complete 1.2 shade (default, all features).
 *  PROTO_COMPOSE – A: minimal prototype in Compose (same content as B/C).
 *  PROTO_VIEWS   – B: minimal prototype in plain Android Views + RecyclerView.
 *  PROTO_SURFACE – C: B's view hierarchy hosted in a SurfaceControlViewHost and moved with
 *                  SurfaceControl transactions (no app redraw per motion frame).
 *
 * The prototypes share content, colours and the ShadeMotionController so they can be
 * compared like for like.
 */
enum class ShadeEngine(val id: String, val label: String) {
    FULL_COMPOSE("full", "Full shade (Compose)"),
    PROTO_COMPOSE("compose", "Prototype A — Compose"),
    PROTO_VIEWS("views", "Prototype B — Native Views"),
    PROTO_SURFACE("surface", "Prototype C — SurfaceControl");

    companion object {
        fun fromId(id: String?): ShadeEngine = entries.firstOrNull { it.id == id } ?: FULL_COMPOSE
    }
}

/** Non-Compose engine content hosted in the overlay window. */
interface ShadeEngineContent {
    /** Root view added to the overlay window. */
    val rootView: View
    /** View whose frames represent the shade (for diagnostics frame tracking). */
    val frameView: View
    /** Embedded windows (SurfaceControlViewHost) take input focus on touch; that is not a dismissal. */
    val tolerateFocusLoss: Boolean get() = false
    fun onShown()
    fun onHidden()
    fun release()
}
