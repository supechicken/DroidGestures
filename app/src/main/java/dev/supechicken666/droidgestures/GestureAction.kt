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

enum class GestureType {
    UNKNOWN,
    SWIPE_UP,
    SWIPE_DOWN,
    SWIPE_LEFT,
    SWIPE_RIGHT,
}

@Serializable
sealed class GestureAction {
    enum class Type(val configurable: Boolean, val metadata: Metadata) {
        // Basic types
        DEFAULT     (false, GestureAction       ),
        KEYBIND     (true,  KeybindAction       ),
        SHELL_CMD   (true,  ShellCommandAction  ),
        WIN_SWITCHER(false, WindowSwitcherAction),

        // Add-on types that are based on basic types
        WORKSPACE_SWITCHER(false, WorkspaceSwitcherAction),
        WIN_TILER         (false, WindowTilerAction);

        companion object {
            fun getDescriptions() = entries.map { it.metadata.description }
            fun getEnumFromDescription(desc: String) =
                entries.firstOrNull { it.metadata.description == desc } ?: DEFAULT
        }
    }

    interface Metadata {
        val description:    String get() = "Default (handled by Android)"
        val configBoxLabel: String get() = ""
        val configBoxHint:  String get() = ""
    }

    abstract val fingerCount:    Int
    abstract val gestureType:    GestureType
    abstract val baseActionType: Type
    abstract val actionType:     Type

    abstract fun apply(service: IGestureService?): Unit
    abstract fun getStatusText(): String

    open fun getEditorValue() = ""

    companion object : Metadata
}
