/*
 * Copyright (C) 2026 SupeChicken666 <me@supechicken666.dev>
 *
 * SPDX-License-Identifier: GPL-3.0-or-later
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package dev.supechicken666.droidgestures

import kotlinx.serialization.Serializable

@Serializable
data class WindowTilerAction(
    override val fingerCount: Int,
    override val gestureType: GestureType
) : GestureAction() {
    override val baseActionType get() = Type.KEYBIND
    override val actionType     get() = Type.WIN_TILER

    override fun apply(service: IGestureService?) {
        val keys = when (gestureType) {
            GestureType.SWIPE_UP,
            GestureType.SWIPE_LEFT -> arrayOf("META_LEFT", "LEFT_BRACKET")
            else                   -> arrayOf("META_LEFT", "RIGHT_BRACKET")
        }

        service?.setGestureAction(fingerCount, gestureType.ordinal, baseActionType.ordinal, keys)
    }

    override fun getStatusText()  = description
    override fun getEditorValue() = ""

    companion object : Metadata {
        override val description    = "Tile window to left/right in desktop"
        override val configBoxLabel = ""
        override val configBoxHint  = ""
    }
}
