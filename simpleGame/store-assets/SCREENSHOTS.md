# GRAVITY WELL - Store Screenshots

## Requirements

- **Quantity**: 5-8 screenshots
- **Sizes**:
  - Phone: 1080x1920 px (portrait) or 1920x1080 px (landscape)
  - Tablet: 2560x1600 px (landscape)
  - Optional: 16:9 aspect ratio for banner-style

## Screenshot Plan

### 1. Main Menu (Showcase Title & UI)
```
Content:
- Game title "GRAVITY WELL" prominently displayed
- Pulsing play button (showing animation frame)
- Settings icon visible
- Clean, minimal UI

Caption: "One tap to master gravity"

Visual Focus:
- Title typography
- Color scheme (teal/coral/yellow)
- Empty space showing the game's simplicity
```

### 2. Gameplay - Basic Mechanics
```
Content:
- Particle in orbital path around gravity well
- Gravity field lines visible
- Trail effect behind particle
- Score counter at top

Caption: "Tap to reverse gravity - navigate through cosmic fields"

Visual Focus:
- Central particle
- Circular orbital path
- Gravity well with field effect
- Motion blur trail
```

### 3. Gameplay - Obstacles
```
Content:
- Multiple obstacles on screen (static, moving, rotating)
- Player narrowly avoiding an obstacle
- Streak counter showing combo
- Screen shake effect (freeze-frame impact)

Caption: "Dodge obstacles, build your streak"

Visual Focus:
- Obstacle variety (different colors for types)
- Near-miss tension
- Streak multiplier UI
- Dynamic particle position
```

### 4. Gameplay - Combo/Collectibles
```
Content:
- Collectible star being grabbed
- 5x+ streak active
- Confetti particle effect
- High score notification

Caption: "Chain combos for massive points"

Visual Focus:
- Collectible star shape
- Multi-color confetti burst
- Score increment animation
- Glowing effect on collectible
```

### 5. Multiple Gravity Wells
```
Content:
- 3+ gravity wells with different orbital paths
- Complex particle trajectory
- Field overlap effects
- Challenging late-game sector

Caption: "Master competing gravitational fields"

Visual Focus:
- Multiple gravity wells (attract/repel types)
- Figure-8 or spiral trajectory
- Field line visualization
- Sector indicator showing high level
```

### 6. Game Over & High Score
```
Content:
- Game over screen
- Final score prominently displayed
- "New High Score!" badge
- Play again button
- Distance traveled metric

Caption: "Push for the high score"

Visual Focus:
- Score typography
- Achievement badge
- Clean restart UI
- Statistics summary
```

### 7. Settings & Customization
```
Content:
- Settings panel open
- Accessibility options visible (colorblind modes)
- High contrast mode toggle
- Sound/music controls

Caption: "Accessible to everyone"

Visual Focus:
- Clean settings UI
- Colorblind mode options
- Toggle switches
- Material Design components
```

### 8. Performance Stats (Power User Shot)
```
Content:
- FPS counter showing 60
- Particle count high (50+ active)
- No frame drops
- Smooth motion blur trail

Caption: "Optimized for 60fps gameplay"

Visual Focus:
- Technical excellence
- Heavy scene without lag
- Particle effects
- Performance stability
```

## Screenshot Generation

### Using Android Emulator

```bash
# List connected devices
adb devices

# Capture screenshot
adb shell screencap -p /sdcard/screen.png
adb pull /sdcard/screen.png ./screenshots/gameplay_1.png

# Alternative: Direct capture
adb exec-out screencap -p > screenshots/gameplay_1.png
```

### Using Compose Testing (Automated)

```kotlin
@Test
fun captureMainMenuScreenshot() {
    composeTestRule.setContent {
        GameTheme {
            MainMenuScreen(
                onStartGame = {},
                onNavigateToSettings = {}
            )
        }
    }

    // Wait for animations
    composeTestRule.waitForIdle()

    // Capture screenshot
    val bitmap = composeTestRule.captureToImage()
    File("screenshots/main_menu.png").writeBitmap(bitmap)
}
```

### Manual Capture Checklist

For each screenshot:
- [ ] Device in airplane mode (no status bar notifications)
- [ ] Full battery icon or charging
- [ ] Clean status bar (time only, no notifications)
- [ ] Navigation bar hidden (immersive mode)
- [ ] Screen brightness at 50%
- [ ] No reflections/glare
- [ ] High-resolution device (Pixel 6+ recommended)
- [ ] Night mode disabled (light mode for clarity)

## Screenshot Enhancement

### Image Processing Script

```kotlin
fun enhanceScreenshot(source: File, output: File) {
    val image = loadImage(source)

    // Add device frame
    val framed = addPhoneFrame(
        image = image,
        frameColor = Color(0xFF1A1A2E),
        frameRadius = 32f
    )

    // Add caption overlay
    val captioned = addCaption(
        image = framed,
        text = "One tap to master gravity",
        position = Offset(0f, image.height * 0.85f),
        style = TextStyle(
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    )

    // Save output
    saveImage(captioned, output)
}
```

### Frame Template

Create a consistent phone frame overlay:
- Rounded corners (32dp radius)
- Subtle shadow (elevation 8dp)
- 2-3px border (teal accent)
- Reflection gradient (optional, for polish)

## Localization

### For International Markets

Consider creating localized screenshots:
- **English**: Primary (US, UK, AU, CA)
- **Spanish**: Mexico, Spain
- **Japanese**: Japan
- **Korean**: South Korea
- **German**: Germany, Austria
- **French**: France

Use Google Play Console's localized store listing feature.

## A/B Testing

Prepare 2-3 variations of the first 2 screenshots:
- **Variation A**: Focus on mechanics (show gameplay)
- **Variation B**: Focus on aesthetics (show visuals)
- **Variation C**: Focus on simplicity (minimal UI)

Track conversion rates and optimize.

## Final Checklist

- [ ] All 5-8 screenshots captured
- [ ] Consistent aspect ratio across all images
- [ ] No UI bugs or glitches visible
- [ ] Caption text is legible and compelling
- [ ] Screenshots showcase unique selling points
- [ ] Device frames or clean edges (choose one style)
- [ ] Optimized file size (< 500KB each)
- [ ] Validated on Google Play Console preview
