# GRAVITY WELL - Launcher Icons

## Adaptive Icon Specifications

Google Play requires adaptive icons with the following layers:

### Foreground Layer (108x108 dp safe zone)
- **Dimensions**: 512x512 px (xxxhdpi)
- **Safe Zone**: 66% circular mask (centered)
- **Content**: Gravity Well game logo

#### Logo Design
```
Primary Element:
- Stylized "G" letter forming an orbital path
- Particle at the end of the orbital trail
- Circular motion suggesting gravity well

Colors:
- Primary: #4ECDC4 (teal) - outer orbital ring
- Secondary: #FF6B6B (coral) - particle dot
- Accent: #FFE66D (yellow) - gravity well center

Style:
- Thick stroke (12-16dp) for visibility
- Smooth curves, geometric precision
- Subtle gradient for depth (top-left light, bottom-right shadow)
```

### Background Layer (108x108 dp)
- **Dimensions**: 512x512 px (xxxhdpi)
- **Content**: Solid color with subtle gradient

#### Background Design
```
Primary Color:
- Deep space blue: #1A1A2E (bottom)
- Slightly lighter: #16213E (top)
- Subtle vertical gradient

Alternative Options:
- Pure black for maximum contrast
- Dark purple gradient: #1A1A2E → #2D1B4E
```

### Monochrome Icon (Required for Android 13+)
- **Dimensions**: 512x512 px (xxxhdpi)
- **Content**: Foreground logo in white only
- **Style**: Flat, single color, no gradients

## Icon Generation Script

### Kotlin/Compose Approach

```kotlin
// Use Coil ImageRequest to generate icons programmatically
fun generateLauncherIcons(
    context: Context,
    foregroundColor: Color = Color(0xFF4ECDC4),
    backgroundColor: Color = Color(0xFF1A1A2E)
) {
    val iconSize = 512
    val imageBitmap = ImageBitmap(iconSize, iconSize)

    drawIntoCanvas(imageBitmap) { canvas ->
        // Draw background
        canvas.drawRect(
            Rect(0f, 0f, iconSize.toFloat(), iconSize.toFloat()),
            Paint().apply { color = backgroundColor }
        )

        // Draw orbital "G"
        val center = Offset(iconSize / 2f, iconSize / 2f)
        val radius = iconSize * 0.3f

        // Outer ring
        canvas.drawCircle(
            center = center,
            radius = radius,
            paint = Paint().apply {
                color = foregroundColor
                style = PaintingStyle.Stroke(width = 32f)
                alpha = 1f
            }
        )

        // Particle dot
        canvas.drawCircle(
            center = Offset(center.x + radius, center.y),
            radius = 32f,
            paint = Paint().apply { color = Color(0xFFFF6B6B) }
        )

        // Gravity well center
        canvas.drawCircle(
            center = center,
            radius = 48f,
            paint = Paint().apply { color = Color(0xFFFFE66D) }
        )
    }

    // Save to file
    saveIcon(imageBitmap, context.filesDir.resolve("ic_launcher_foreground.png"))
}
```

## Output Directories

```bash
# Foreground layer
app/src/main/res/mipmap-anydpi-v26/ic_launcher_foreground.xml
app/src/main/res/drawable/ic_launcher_foreground.xml

# Background layer
app/src/main/res/mipmap-anydpi-v26/ic_launcher_background.xml
app/src/main/res/drawable/ic_launcher_background.xml

# Legacy icons (for pre-Oreo)
app/src/main/res/mipmap-mdpi/ic_launcher.png (48x48)
app/src/main/res/mipmap-hdpi/ic_launcher.png (72x72)
app/src/main/res/mipmap-xhdpi/ic_launcher.png (96x96)
app/src/main/res/mipmap-xxhdpi/ic_launcher.png (144x144)
app/src/main/res/mipmap-xxxhdpi/ic_launcher.png (192x192)
```

## XML Resources

### ic_launcher_foreground.xml
```xml
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <group android:scaleX="0.5"
        android:scaleY="0.5"
        android:translateX="27"
        android:translateY="27">
        <!-- Orbital ring -->
        <path
            android:fillColor="#4ECDC4"
            android:pathData="M54,10 m-44,0 a44,44 0 1,1 88,0 a44,44 0 1,1 -88,0"
            android:strokeWidth="8"
            android:strokeColor="#4ECDC4"/>
        <!-- Particle -->
        <circle
            android:fillColor="#FF6B6B"
            android:cx="98"
            android:cy="54"
            android:r="6"/>
        <!-- Gravity center -->
        <circle
            android:fillColor="#FFE66D"
            android:cx="54"
            android:cy="54"
            android:r="10"/>
    </group>
</vector>
```

### ic_launcher_background.xml
```xml
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <path
        android:fillColor="#1A1A2E"
        android:pathData="M0,0 L108,0 L108,108 L0,108 Z"/>
</vector>
```

## Google Play Store Icon (512x512 px)

For the Play Store listing, create a high-fidelity version:
- Full 512x512 px canvas
- Same design as adaptive foreground
- Higher detail (anti-aliasing, subtle effects)
- Export as PNG with transparency

## Testing Checklist

- [ ] Icon looks good on all Android versions (5-14+)
- [ ] Foreground and background layers align properly
- [ ] Monochrome icon is clear and recognizable
- [ ] Icon is visible on both light and dark wallpapers
- [ ] Icon is legible at small sizes (notification bar)
- [ ] Icon follows Material Design guidelines
- [ ] No trademark issues
