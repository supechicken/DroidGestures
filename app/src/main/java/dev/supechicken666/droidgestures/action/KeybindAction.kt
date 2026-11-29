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
data class KeybindAction(
    override val fingerCount: Int,
    override val gestureType: GestureType,
    val          keys:        List<String>
) : GestureAction() {
    override val baseActionType get() = Type.KEYBIND
    override val actionType     get() = Type.KEYBIND

    override fun apply(service: IGestureService?) {
        service?.setGestureAction(fingerCount, gestureType.ordinal, baseActionType.ordinal, keys.toTypedArray())
    }

    override fun getStatusText()  = "$description: ${getEditorValue()}"
    override fun getEditorValue() = keys.joinToString("+")

    companion object : Metadata {
        override val description    = "Inject keyboard shortcut"
        override val configBoxLabel = "Keys to inject"

        override val configBoxHint =
            "Key names separated by plus sign, e.g. META_LEFT+LEFT_BRACKET\n\n" +
            "List of available keyboard shortcuts can be found at:\n" +
            "https://gist.github.com/supechicken/36543736dd67dc823bc91033fdad89fd"
    }
}
