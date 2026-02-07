# GRAVITY WELL - Feature Graphic

## Specifications

- **Dimensions**: 1024x500 px (2.048:1 aspect ratio)
- **Format**: PNG or JPG (no transparency)
- **Purpose**: Featured in Google Play Store promotions
- **Safe Zone**: Center 50% (avoid critical content near edges)

## Design Concept

### Theme: "Cosmic Orbital Dance"

```
Layout:
┌────────────────────────────────────────────────────┐
│  [G]           ORBITAL PATH           [PARTICLE]    │ ← Top band
│                                                      │
│    ╱────────╲                                      │
│   ╱          ╲     Gravity Well                     │
│  │    ⚫     │        ◉                            │
│   ╲          ╲     ╱  ◉  ╲                         │
│    ╲──────────╲   ◉        ◉                       │ ← Center band
│                 ╲  ◉      ◉  ╲                     │   (safe zone)
│                  ◉            ◉                    │
│                   ╲  ◉      ◉  ╲                   │
│                    ◉            ○                  │
│                     ╲ GRAVITY WELL ○╲              │
│                       One Tap.                  │ ← Bottom band
│                     ─────────────────               │
└────────────────────────────────────────────────────┘
```

### Visual Elements

#### 1. Title & Tagline (Center)
```
Position: Center-left (30% from left, 40% from top)

Title:
- Text: "GRAVITY WELL"
- Font: Bold sans-serif (Roboto Bold or custom)
- Size: ~80pt
- Color: White (#FFFFFF)
- Style: Clean, geometric, slight letter-spacing

Tagline:
- Text: "One tap. Infinite orbits."
- Font: Regular/Light
- Size: ~32pt
- Color: Teal (#4ECDC4)
- Position: Below title, 20pt gap
```

#### 2. Hero Orbital Visualization (Right)
```
Position: Center-right (50% from right, 50% from top)

Elements:
- Primary gravity well: Large circle (◉)
  - Radius: ~120px
  - Color: Gradient teal (#4ECDC4 → #2AB7B0)
  - Effect: Subtle glow, field lines

- Secondary wells: Smaller circles (○)
  - Radius: ~60px each
  - Color: Coral (#FF6B6B) for variety
  - Position: Scattered in orbital pattern

- Orbital paths: Curved lines (╱╲)
  - Stroke: 8-12px width
  - Color: Semi-transparent white
  - Style: Smooth bezier curves

- Particle: Bright dot (●)
  - Radius: ~16px
  - Color: Yellow (#FFE66D) with glow
  - Trail: 4-5 segments, fading opacity
```

#### 3. Background
```
Gradient: Vertical
- Top: Deep space blue (#0D1B2A)
- Middle: Dark purple-blue (#1B263B)
- Bottom: Slightly lighter (#2D3E5E)

Stars: Sc randomly
- Count: 20-30 small dots
- Size: 2-4px
- Color: White, varying opacity (0.3-0.7)
- Position: Background layer, no clustering

Effect: Subtle radial gradient from center
- Purpose: Draw focus to center content
- Color: White overlay, 10% opacity, 400px radius
```

## Color Palette

```
Primary:
- Deep Space: #0D1B2A
- Cosmic Blue: #1B263B
- Starlight: #2D3E5E

Accent:
- Teal: #4ECDC4
- Coral: #FF6B6B
- Yellow: #FFE66D

Text:
- White: #FFFFFF
- Light Gray: #E0E0E0
```

## Layout Guide

### Safe Zones (x, y, width, height)

```
Full Canvas: (0, 0, 1024, 500)

Critical Content Zone:
- x: 256, y: 125
- width: 512, height: 250
- Purpose: Title, tagline, hero element

Avoid Near Edges:
- Top 50px: May be cropped
- Bottom 50px: May be cropped
- Left 50px: May be cropped
- Right 50px: May be cropped
```

## Compose Implementation

```kotlin
@Composable
fun FeatureGraphic(
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier.size(1024.dp, 500.dp)
    ) {
        val width = size.width
        val height = size.height

        // Background gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF0D1B2A),
                    Color(0xFF1B263B),
                    Color(0xFF2D3E5E)
                )
            ),
            size = size
        )

        // Stars
        repeat(25) {
            val x = Random.nextFloat() * width
            val y = Random.nextFloat() * height
            val radius = Random.nextFloat() * 4.dp.toPx() + 2.dp.toPx()
            val alpha = Random.nextFloat() * 0.4f + 0.3f

            drawCircle(
                color = Color.White.copy(alpha = alpha),
                radius = radius,
                center = Offset(x, y)
            )
        }

        // Center glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.1f),
                    Color.Transparent
                )
            ),
            radius = 400.dp.toPx(),
            center = Offset(width / 2, height / 2)
        )

        // Orbital paths
        drawOrbitalPaths(Offset(width * 0.7f, height * 0.5f))

        // Gravity wells
        drawGravityWell(Offset(width * 0.7f, height * 0.5f))
        drawSecondaryWells(Offset(width * 0.7f, height * 0.5f))

        // Particle with trail
        drawParticleWithTrail(
            position = Offset(width * 0.85f, height * 0.35f),
            velocity = Offset(-200f, 100f)
        )
    }
}

private fun DrawScope.drawOrbitalPaths(center: Offset) {
    // Primary orbit
    drawArc(
        color = Color.White.copy(alpha = 0.3f),
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = false,
        style = Stroke(width = 12.dp.toPx()),
        size = Size(200.dp.toPx(), 200.dp.toPx()),
        topLeft = Offset(center.x - 100.dp.toPx(), center.y - 100.dp.toPx())
    )

    // Secondary orbit
    drawArc(
        color = Color.White.copy(alpha = 0.2f),
        startAngle = 45f,
        sweepAngle = 270f,
        useCenter = false,
        style = Stroke(width = 8.dp.toPx()),
        size = Size(140.dp.toPx(), 140.dp.toPx()),
        topLeft = Offset(center.x - 70.dp.toPx(), center.y - 70.dp.toPx())
    )
}

private fun DrawScope.drawGravityWell(center: Offset) {
    // Glow effect
    drawCircle(
        color = Color(0xFF4ECDC4).copy(alpha = 0.3f),
        radius = 70.dp.toPx(),
        center = center
    )

    // Main well
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF4ECDC4),
                Color(0xFF2AB7B0)
            )
        ),
        radius = 60.dp.toPx(),
        center = center
    )

    // Field lines
    for (i in 0 until 8) {
        val angle = i * 45f
        val rad = Math.toRadians(angle.toDouble()).toFloat()
        val start = center + Offset(cos(rad) * 60.dp.toPx(), sin(rad) * 60.dp.toPx())
        val end = center + Offset(cos(rad) * 100.dp.toPx(), sin(rad) * 100.dp.toPx())

        drawLine(
            color = Color.White.copy(alpha = 0.2f),
            start = start,
            end = end,
            strokeWidth = 2.dp.toPx()
        )
    }
}
```

## Text Implementation

```kotlin
private fun DrawScope.drawTitleAndTagline() {
    // Title
    drawIntoCanvas { canvas ->
        val textPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = 80.dp.toPx()
            typeface = android.graphics.Typeface.create(
                "sans-serif",
                android.graphics.Typeface.BOLD
            )
            isAntiAlias = true
        }

        canvas.nativeCanvas.drawText(
            "GRAVITY WELL",
            256.dp.toPx(),
            200.dp.toPx(),
            textPaint
        )
    }

    // Tagline
    drawIntoCanvas { canvas ->
        val taglinePaint = android.graphics.Paint().apply {
            color = android.graphics.Color.parseColor("#4ECDC4")
            textSize = 32.dp.toPx()
            typeface = android.graphics.Typeface.create(
                "sans-serif",
                android.graphics.Typeface.NORMAL
            )
            isAntiAlias = true
        }

        canvas.nativeCanvas.drawText(
            "One tap. Infinite orbits.",
            256.dp.toPx(),
            250.dp.toPx(),
            taglinePaint
        )
    }
}
```

## Export Checklist

- [ ] Resolution is exactly 1024x500 px
- [ ] File size is under 1MB
- [ ] Critical content is in safe zone
- [ ] No transparency (use solid background)
- [ ] Colors are vibrant and eye-catching
- [ ] Title is legible at small sizes
- [ ] Overall design is cohesive and professional
- [ ] Previewed on multiple devices (phone, tablet, desktop)

## Alternative Designs

### Option B: Particle Focus
```
Close-up on particle with motion blur
Title at bottom left
Orbital trails fading into background
More dynamic, action-oriented
```

### Option C: Minimalist
```
Single gravity well, centered
Small particle in orbit
Large typography: "GRAVITY"
" WELL" below in different color
Very clean, Apple-style aesthetic
```

### Option D: Dark & Dramatic
```
Nearly black background
Single bright teal gravity well
Particle trail in bright colors
High contrast, eye-catching
```

## Testing

Preview in Google Play Console:
1. Upload to Play Console
2. Use "Store Listing" preview
3. Check on phone, tablet, and desktop
4. Ensure no critical content is cropped
5. Verify color and contrast are appealing
