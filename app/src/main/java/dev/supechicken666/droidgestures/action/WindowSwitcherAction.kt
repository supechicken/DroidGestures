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
data class WindowSwitcherAction(
    override val fingerCount: Int,
    override val gestureType: GestureType
) : GestureAction() {
    override val baseActionType get() = Type.WIN_SWITCHER
    override val actionType     get() = Type.WIN_SWITCHER

    override fun apply(service: IGestureService?) {
        service?.setGestureAction(fingerCount, gestureType.ordinal, baseActionType.ordinal, emptyArray<String>())
    }

    override fun getStatusText() = description

    companion object : Metadata {
        override val description = "Trigger Alt-Tab style window switcher"
    }
}
