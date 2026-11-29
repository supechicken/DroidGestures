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

#include <filesystem>
#include <memory>
#include <optional>
#include <jni.h>

#include "AndroidKeycode.h"
#include "GestureAction.h"
#include "GestureProcesser.h"
#include "InputDevice.h"
#include "Log.h"

#include "action/KeybindAction.h"
#include "action/ShellCommandAction.h"
#include "action/WindowSwitcherAction.h"

static std::optional<GestureProcesser> gestureProcesser;

static void getTouchpadDevice(std::shared_ptr<InputDevice>& device) {
    device = std::make_shared<InputDevice>();

    for (const auto& node : std::filesystem::directory_iterator("/dev/input")) {
        if (!node.is_character_file()) continue;

        if (device->openDevice(node.path()) != 0) {
            device->closeDevice();
            continue;
        }

        if (device->isTouchpad()) {
            Log::info("Touchpad found: {}", node.path().string());
            return;
        }

        device->closeDevice();
    }

    if (device->fd == -1) {
        Log::err("No valid touchpad device found");
        device = nullptr;
        return;
    }
}

static auto jStringToCharPtr(JNIEnv* env, jstring jstr) {
    auto deleter = [env, jstr](const char* cstr) {
        env->ReleaseStringUTFChars(jstr, cstr);
        env->DeleteLocalRef(jstr);
    };

    const char* cstr = jstr ? env->GetStringUTFChars(jstr, nullptr) : nullptr;
    return std::unique_ptr<const char, decltype(deleter)>(cstr, deleter);
}

extern "C" JNIEXPORT void JNICALL Java_dev_supechicken666_droidgestures_GestureService_start(
    JNIEnv* /* env */,
    jobject /* this */
) {
    std::shared_ptr<InputDevice> device;
    getTouchpadDevice(device);

    if (device) gestureProcesser.emplace(device).start();
}

extern "C" JNIEXPORT void JNICALL Java_dev_supechicken666_droidgestures_GestureService_stop(
    JNIEnv* /* env */,
    jobject /* this */
) {
    if (gestureProcesser.has_value()) gestureProcesser.reset();
}

extern "C" JNIEXPORT void JNICALL Java_dev_supechicken666_droidgestures_GestureService_clearGestureAction(
    JNIEnv* /* env */,
    jobject /* this */
) {
    if (gestureProcesser.has_value()) gestureProcesser.value().customGestures.activeActions.clear();
}

extern "C" JNIEXPORT void JNICALL Java_dev_supechicken666_droidgestures_GestureService_setGestureAction(
    JNIEnv*      env,
    jobject      /* this */,
    jint         fingerCount,
    jint         gestureType,
    jint         actionType,
    jobjectArray actionArgs
) {
    if (!gestureProcesser.has_value() || !actionArgs) return;
    auto& activeActions = gestureProcesser.value().customGestures.activeActions;

    std::shared_ptr<GestureAction> newAction = nullptr;

    switch (static_cast<GestureAction::Type>(actionType)) {
        case GestureAction::Type::DEFAULT: {
            Log::warn("Empty action provided");
            return;
        }
        case GestureAction::Type::KEYBIND: {
            auto action = new KeybindAction(
                fingerCount,
                static_cast<GestureType>(gestureType),
                static_cast<GestureAction::Type>(actionType)
            );

            // Convert every key name into keycodes
            for (int i = 0; i < env->GetArrayLength(actionArgs); i++) {
                auto keyName = jStringToCharPtr(env, reinterpret_cast<jstring>(env->GetObjectArrayElement(actionArgs, i)));

                if (auto it = kAndroidKeycode.find(keyName.get()); it != kAndroidKeycode.end()) {
                    action->keys.emplace_back(it->second);
                } else {
                    Log::warn("Invalid key: {}", keyName.get());
                }
            }

            newAction.reset(action);
            break;
        }
        case GestureAction::Type::SHELL_CMD: {
            auto action = new ShellCommandAction(
                fingerCount,
                static_cast<GestureType>(gestureType),
                static_cast<GestureAction::Type>(actionType)
            );

            if (env->GetArrayLength(actionArgs) != 1) {
                Log::err("Too many/little argument, must be one only");
                return;
            }

            auto command = jStringToCharPtr(env, reinterpret_cast<jstring>(env->GetObjectArrayElement(actionArgs, 0)));
            action->command = command.get();

            newAction.reset(action);
            break;
        }
        case GestureAction::Type::WIN_SWITCHER: {
            auto action = new WindowSwitcherAction(
                fingerCount,
                static_cast<GestureType>(gestureType),
                static_cast<GestureAction::Type>(actionType)
            );

            newAction.reset(action);
            break;
        }
    }

    activeActions.emplace_back(newAction);
    Log::info("Action set for {}-finger gesture ({}), new length = {}",
              fingerCount, static_cast<int>(gestureType), activeActions.size());
}
