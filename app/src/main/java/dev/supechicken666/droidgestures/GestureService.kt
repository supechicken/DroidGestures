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

import kotlin.system.exitProcess

class GestureService : IGestureService.Stub() {
    @Synchronized external fun start(): Unit
    @Synchronized external fun stop(): Unit

    @Synchronized override external fun clearGestureAction(): Unit
    @Synchronized override external fun setGestureAction(
        fingerCount: Int,
        gestureType: Int,
        actionType: Int,
        actionArgs: Array<String>
    ): Unit

    init {
        System.loadLibrary("droidgestures")
        start()
    }

    @Synchronized
    override fun destroy() {
        try {
            stop()
        } finally {
            exitProcess(0)
        }
    }

    @Synchronized
    override fun restart() {
        stop()
        start()
    }
}
