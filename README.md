# Freelook (Stein Loader — Minecraft 1.8.9)

Zero-delay Freelook mod built on the SteinMod template.

## Features

- **Zero-delay activation**: Reads key/mouse state on `FrameStart`, `KeyInput.Post`, and `MouseInput.Post` (no 50ms tick lag).
- **The key**: Supports keyboard keys and mouse buttons, with `Hold to look around` or `Press to turn on and off` (toggle) mode.
- **Camera**: `Third person, behind`, `Keep the current view`, `Third person, front`, or `First person`.
- **Invert up and down / Invert left and right**: Independent pitch and yaw inversion.
- **Hide the crosshair while looking around**: Hides the crosshair via `GuiIngameMixin` while active.
- **Keep crosshair on head**: Keeps the crosshair visible and centered on the player's head in third person.
- **Smooth camera movement**: Frame-rate-independent exponential smoothing while looking around.
- **Smooth enter**: Smoothly zooms out from first person into third person when activating Freelook (inverse of Smooth return).
- **Smooth return**: Smoothly interpolates camera angle and distance back to the player's view when released.
- **Yaw / Pitch sensitivity**: Independent sensitivity multipliers (`0.1x` – `3.0x`).
- **Restore defaults**: Built-in Panel reset button, persisted in `config/freelook.json`.

## Build & Install

With Gradle (Java 25 or newer):

```sh
./gradlew build         # -> build/libs/Freelook.steinmod   (Windows: gradlew build)
./gradlew installMod    # build and copy into .minecraft/mods
```
