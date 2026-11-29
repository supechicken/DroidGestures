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
data class ShellCommandAction(
    override val fingerCount: Int,
    override val gestureType: GestureType,
    val          command:     String
) : GestureAction() {
    override val baseActionType get() = Type.SHELL_CMD
    override val actionType     get() = Type.SHELL_CMD

    override fun apply(service: IGestureService?) {
        service?.setGestureAction(fingerCount, gestureType.ordinal, baseActionType.ordinal, arrayOf(command))
    }

    override fun getStatusText()  = "$description: $command"
    override fun getEditorValue() = command

    companion object : Metadata {
        override val description    = "Run shell command"
        override val configBoxLabel = "Shell command to run"
        override val configBoxHint  = "Shell syntax is supported"
    }
}
