# SoarLite GL

OpenGL 3.3 edition for Minecraft 26.3, Java 25, Fabric Loader 0.20.1 and Fabric API. This edition uses native 26.3 networking without ViaFabricPlus. Existing GLFW key bindings reset to SDL defaults; reassign custom keys in settings. Select OpenGL before starting the client. Vulkan is unsupported. Built from [Eatgrapes/SoarClient-fork](https://github.com/Eatgrapes/SoarClient-fork/tree/8353766ae81b7f7419f2e41f44cd34b566f4da8a) under MIT. Run `bash gradlew build` in this checkout. Original project notes follow.

## Minecraft Settings UI (8.0.5)

Settings → Appearance provides custom accent, panel, card and text colors (RGB sliders or HEX), light/dark presets, panel/card opacity, wallpaper dimming, image selection and PNG/JPG/JPEG import. Apply keeps a live color preview; Cancel/Esc restores the previous theme. Preferences persist in `soar/config/appearance.properties`. If the Android file chooser is unavailable, copy images into `soar/Background` and cycle the Wallpaper setting.

Wallpaper everywhere replaces menu/list backgrounds in Singleplayer, Multiplayer, Options and other Minecraft menus, behind their existing controls. Images fill the screen without stretching (edges can be cropped). The main menu uses the same selected image; turn Wallpaper everywhere off to retain vanilla backgrounds elsewhere. Settings also has a draggable scrollbar with a wider touch hit area. CI checks all nine categories, scrollbar geometry, color cancellation/persistence, opacity limits and wallpaper aspect ratios. In-game Android touch/rendering still needs manual verification.

8.0.4 fixes the unclickable Settings controls (use Minecraft 26.3's SDL mouse constants), aligns text using baselines rather than top-left coordinates, and shares layout geometry between rendering and hit testing. CI covers scaled control bounds, scrolled/clipped rows and text rendering inside button bounds. These checks do not replace an in-game Android test.

The Minecraft Options button in the main menu and pause menu opens SoarLite's native OpenGL settings UI. It includes category navigation, cross-category search, Controls/Mouse tabs, live toggles/sliders, keyboard navigation, scrolling and saving to Minecraft's own options. Video settings delegate to Sodium when installed. Language, key bindings and resource pack management open their full Minecraft screens and return to Settings. General → All Minecraft settings provides the original screen for additional options and mod integrations.

Visual reference: the OneClient settings in [Novz1221/PolyPlus-Lite](https://github.com/Novz1221/PolyPlus-Lite). This is an independent Java/OpenGL implementation, not a port of its GPL Kotlin/Compose source or assets. Layout and renderer checks run in GitHub Actions; pixel-perfect parity and in-game/Android behavior have not been verified.

## Updating from older builds

Remove older SoarLite / SoarClient JARs from the launcher's active instance `mods` folder before installing `SoarLite-GL-8.0.5+mc26.3.jar`. Keep only one Soar client installed. A crash mentioning `MixinLivingEntity` and `@Shadow field swingTime` indicates obsolete mixin bytecode: the current source no longer declares that field. CI checks the packaged class for the removed swing fields; this is not an in-game compatibility test.

## SoarClient-Fork
- This is not an official SoarClient repository
- If you want to see the original Soar repository, please go to the [SoarClient repo](https://www.github.com/Soar-Client/SoarClient) 
- it is a SoarClient's fork 
- We will add more Modules and support

# License
- **When you use this client, it will automatically be considered as your agreement to the MIT License**
- **If you want to use this client to record videos or make modifications, please include a link to the source repository**
  
# Update stopped(I guess)

## Build Instructions 

### Prerequisites 

- **Java 25** or higher
- **Git** (for cloning the repository

## Build Commands 
#### Linux/macOS:
```bash
# Clone the repository  
git clone https://github.com/Eatgrapes/SoarClient-fork.git  
cd SoarClient-fork  
  
# Grant execute permission  
chmod +x gradlew  
  
# Build the project  
./gradlew build
```
#### Windows:
```bash
# Clone the repository  
git clone https://github.com/Eatgrapes/SoarClient-fork.git  
cd SoarClient-fork  
  
# Build the project  
gradlew.bat build
```
### Build Output 

After building, the JAR files will be located in the **build/libs/** directory 


