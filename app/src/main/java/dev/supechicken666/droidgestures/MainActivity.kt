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

import android.content.Context
import android.os.Bundle
import android.util.Log

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.SerializationException

import rikka.shizuku.Shizuku

val Context.dataStore by preferencesDataStore(name = "GestureSettings")

class MainActivity : ComponentActivity() {
    private var shizukuConnected by mutableStateOf(false)
    private var shizukuAuthorized by mutableStateOf(false)
    private var gestureService by mutableStateOf<IGestureService?>(null)

    private var statusMessage by mutableStateOf("Unable to connect to Shizuku (is Shizuku installed?)")
    private var actionBtnText by mutableStateOf("Authorize")

    fun applySavedSettings(ctx: Context, scope: CoroutineScope) {
        if (gestureService == null) return;

        scope.launch {
            gestureService?.clearGestureAction();

            for ((k, v) in ctx.dataStore.data.first().asMap()) {
                if (v is String) {
                    try {
                        Log.i("DroidGestures", "Applying action for gesture ${k.name}")
                        Json.decodeFromString<GestureAction>(v).apply(gestureService);
                    } catch (e: SerializationException) {
                        Log.e("DroidGestures", "Failed to decode JSON for gesture ${k.name}: $e")
                    }
                }
            }
        }
    }

    fun onActionBtnClick(ctx: Context, scope: CoroutineScope) {
        when {
            !shizukuAuthorized -> {
                Shizuku.requestPermission(ShizukuWrapper.PERMISSION_REQUEST_CODE)
            }
            gestureService == null -> {
                ShizukuWrapper.bindGestureService()
            }
            else -> {
                ShizukuWrapper.unbindGestureService()
            }
        }
    }

    @Composable
    fun createGestureItem(ctx: Context, fingerCount: Int, type: GestureType) {
        val scope         = rememberCoroutineScope()
        val actionKeyName = "${fingerCount}_FINGER_${type.name}"
        val direction     = when (type) {
            GestureType.UNKNOWN     -> ""
            GestureType.SWIPE_UP    -> "up"
            GestureType.SWIPE_DOWN  -> "down"
            GestureType.SWIPE_LEFT  -> "left"
            GestureType.SWIPE_RIGHT -> "right"
        }

        var showDialog by rememberSaveable { mutableStateOf(false) }
        val customAction by remember(type) {
            ctx.dataStore.data
                .map { p -> p[stringPreferencesKey(actionKeyName)] }
                .distinctUntilChanged()
                .map { json ->
                    runCatching {
                        Json.decodeFromString<GestureAction>(json ?: "")
                    }.getOrNull()
                }
        }.collectAsState(initial = null)

        ListItem(
            supportingContent = {
                Text(customAction?.getStatusText() ?: "Default (handled by Android)")
            },
            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceBright),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceBright)
                .clickable { showDialog = true }
        ) {
            Text("Swipe $direction")
        }

        if (showDialog) {
            var dropdownExpanded by remember { mutableStateOf(false) }
            var selectedActionDescription by rememberSaveable(customAction) {
                mutableStateOf(customAction?.actionType?.metadata?.description ?: GestureAction.description)
            }
            val selectedActionType = GestureAction.Type.getEnumFromDescription(selectedActionDescription)
            var customArgsEditorValue by rememberSaveable(customAction, selectedActionType) {
                mutableStateOf(
                    if (customAction?.actionType == selectedActionType) {
                        customAction?.getEditorValue() ?: ""
                    } else {
                        ""
                    }
                )
            }

            AlertDialog(
                onDismissRequest = { showDialog = false },
                title            = { Text("Action for $fingerCount-finger swipe $direction") },
                text             = {
                    Column {
                        ExposedDropdownMenuBox(
                            expanded         = dropdownExpanded,
                            onExpandedChange = { dropdownExpanded = it },
                        ) {
                            OutlinedTextField(
                                enabled       = false,
                                readOnly      = true,
                                value         = selectedActionDescription,
                                shape         = RoundedCornerShape(15.dp),
                                onValueChange = {},
                                label         = { Text("Action type") },
                                trailingIcon  = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded)
                                },
                                colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(
                                    disabledTextColor         = MaterialTheme.colorScheme.onSurface,
                                    disabledBorderColor       = MaterialTheme.colorScheme.outline,
                                    disabledLabelColor        = MaterialTheme.colorScheme.onSurfaceVariant,
                                    disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                            )

                            ExposedDropdownMenu(
                                expanded         = dropdownExpanded,
                                shape            = RoundedCornerShape(15.dp),
                                modifier         = Modifier.heightIn(max = 200.dp),
                                onDismissRequest = { dropdownExpanded = false }
                            ) {
                                GestureAction.Type.getDescriptions().forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option) },
                                        onClick = {
                                            selectedActionDescription = option
                                            dropdownExpanded = false
                                        },
                                        contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                                    )
                                }
                            }
                        }

                        if (selectedActionType.configurable) {
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedTextField(
                                value          = customArgsEditorValue,
                                label          = { Text(selectedActionType.metadata.configBoxLabel) },
                                supportingText = { Text(selectedActionType.metadata.configBoxHint) },
                                onValueChange  = { customArgsEditorValue = it },
                                textStyle      = TextStyle(fontFamily = FontFamily.Monospace),
                                shape          = RoundedCornerShape(15.dp),
                                modifier       = Modifier.fillMaxWidth(),
                                singleLine     = true
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        // Save changes
                        scope.launch {
                            ctx.dataStore.edit { settings ->
                                when (selectedActionType) {
                                    GestureAction.Type.DEFAULT -> {
                                        settings.remove(stringPreferencesKey(actionKeyName))
                                    }
                                    GestureAction.Type.KEYBIND -> {
                                        val action = KeybindAction(fingerCount, type, customArgsEditorValue.split("+").filterNot(String::isEmpty))
                                        settings[stringPreferencesKey(actionKeyName)] = Json.encodeToString<GestureAction>(action)
                                    }
                                    GestureAction.Type.SHELL_CMD -> {
                                        val action = ShellCommandAction(fingerCount, type, customArgsEditorValue)
                                        settings[stringPreferencesKey(actionKeyName)] = Json.encodeToString<GestureAction>(action)
                                    }
                                    GestureAction.Type.WIN_SWITCHER -> {
                                        val action = WindowSwitcherAction(fingerCount, type)
                                        settings[stringPreferencesKey(actionKeyName)] = Json.encodeToString<GestureAction>(action)
                                    }
                                    GestureAction.Type.WORKSPACE_SWITCHER -> {
                                        val action = WorkspaceSwitcherAction(fingerCount, type)
                                        settings[stringPreferencesKey(actionKeyName)] = Json.encodeToString<GestureAction>(action)
                                    }
                                    GestureAction.Type.WIN_TILER -> {
                                        val action = WindowTilerAction(fingerCount, type)
                                        settings[stringPreferencesKey(actionKeyName)] = Json.encodeToString<GestureAction>(action)
                                    }
                                }
                            }
                            applySavedSettings(ctx, scope)
                        }

                        if (selectedActionType == GestureAction.Type.DEFAULT) {
                            Log.i("DroidGestures", "Action unset for $fingerCount-finger swipe $direction")
                        } else {
                            Log.i("DroidGestures", "Configured action for $fingerCount-finger swipe $direction")
                        }

                        showDialog = false
                    }) { Text("Done") }
                }
            )
        }
    }

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)

        ShizukuWrapper.registerListeners()

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                ShizukuWrapper.statusChangeFlow().collect { (connected, authorized, service) ->
                    shizukuConnected  = connected
                    shizukuAuthorized = authorized
                    gestureService    = service

                    statusMessage = when {
                        gestureService != null -> "DroidGesture service is running"
                        shizukuAuthorized      -> "DroidGesture service stopped"
                        shizukuConnected       -> "Shizuku permission denied"
                        else                   -> "Unable to connect to Shizuku (is Shizuku installed?)"
                    }

                    actionBtnText = when {
                        gestureService != null -> "Stop"
                        shizukuAuthorized      -> "Start"
                        else                   -> "Authorize"
                    }

                    if (gestureService != null) applySavedSettings(this@MainActivity, lifecycleScope)
                }
            }
        }

		setContent {
			val ctx         = LocalContext.current
			val colorScheme = when {
				isSystemInDarkTheme() -> dynamicDarkColorScheme(ctx)
				else -> dynamicLightColorScheme(ctx)
			}

			MaterialTheme(colorScheme = colorScheme) {
				Surface(
					modifier = Modifier.fillMaxSize(),
					color    = MaterialTheme.colorScheme.surfaceContainer
				) {
					Column(
                        modifier = Modifier
                            .safeDrawingPadding()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp)
                    ) {
						Surface(
							shape        = RoundedCornerShape(20.dp),
							color        = MaterialTheme.colorScheme.secondaryContainer,
							contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
							modifier     = Modifier.fillMaxWidth(),
						) {
							Row(
                                verticalAlignment = Alignment.CenterVertically,
								modifier          = Modifier.fillMaxWidth().padding(16.dp)
							) {
								Text(text = statusMessage)
								Spacer(modifier = Modifier.weight(1f))
								Button(
                                    enabled = shizukuConnected,
									onClick = { onActionBtnClick(ctx, lifecycleScope) }
								) { Text(actionBtnText) }
							}
						}

						(3..4).forEach { i ->
						    Spacer(modifier = Modifier.height(12.dp))
                            Column {
                                Text(
                                    text     = "Actions for $i-finger swipe",
                                    style    = MaterialTheme.typography.labelMedium,
                                    color    = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(8.dp)
                                )
							    Surface(
								    shape    = RoundedCornerShape(20.dp),
								    color    = androidx.compose.ui.graphics.Color.Transparent,
							        modifier = Modifier.fillMaxWidth()
							    ) {
								    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
									    createGestureItem(ctx, i, GestureType.SWIPE_UP)
									    createGestureItem(ctx, i, GestureType.SWIPE_DOWN)
									    createGestureItem(ctx, i, GestureType.SWIPE_LEFT)
									    createGestureItem(ctx, i, GestureType.SWIPE_RIGHT)
								    }
							    }
                            }
						}
					}
				}
			}
		}
	}

	override fun onDestroy() {
		ShizukuWrapper.unregisterListeners()
		super.onDestroy()
	}
}
