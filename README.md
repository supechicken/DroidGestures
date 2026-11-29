# DroidGestures
Rootless multi-touch touchpad gesture customization for Android/Googlebook OS

[Demonstration video on YouTube](https://youtu.be/j03SasxoMzU)

## Features
- Remap 3/4-finger swipes in any direction to ADB commands/keyboard shortcuts
- Customize specific gestures while keeping Android's native gestures
- Trigger an Alt-Tab style window switcher and scrub across open windows without lifting fingers
- Suppress Android built-in touchpad gestures completely if needed

## Installation
- [Shizuku](https://github.com/rikkaapps/shizuku) is required for running this utility (use [my fork](https://github.com/supechicken/Shizuku4Googlebook) if you are using Googlebook OS)
- Download latest APK from [Releases](https://github.com/supechicken/DroidGestures/releases) page of this project
- Open DroidGestures and authorize Shizuku permission (restart Shizuku app if it stucks on pairing screen)
- Click <kbd>Start</kbd> to start DroidGestures daemon, configure gesture actions on demand
- Custom gestures should start working now, as long as the daemon is running

## Roadmap
- Auto-start on system boot
- TODO

## How it works
This app grabs exclusive access to the touchpad device (with `EVIOCGRAB` ioctl) via Shizuku, analyzes touch events with libinput, suppresses axis updates if necessary and reports filtered events back to Android with Linux's uinput mechanism.

## License
This project including all of its source files is released under the terms of [GNU General Public License (version 3 or later)](http://www.gnu.org/licenses/gpl.txt).
