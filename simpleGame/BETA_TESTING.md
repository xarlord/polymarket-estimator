# GRAVITY WELL - Beta Testing Checklist

## Pre-Beta Preparation

### Build Distribution
- [ ] Generate release APK (`./gradlew assembleStandardRelease`)
- [ ] Verify APK size is under 50MB
- [ ] Test APK installation on fresh device
- [ ] Create internal testing track on Google Play Console
- [ ] Upload APK to internal testing
- [ ] Create testing opt-in link

### Performance Baseline
- [ ] Establish 60fps target on reference device (Pixel 6)
- [ ] Measure frame time p50, p95, p99
- [ ] Document battery drain (15 min play session)
- [ ] Test on low-end device (Android 8.0+, 2GB RAM)
- [ ] Test on high-end device (Android 14+, 8GB RAM)
- [ ] Verify startup time (< 3 seconds cold start)

### Accessibility Testing
- [ ] Test with TalkBack enabled
- [ ] Verify all elements have semantic labels
- [ ] Test colorblind modes (protanopia, deuteranopia, tritanopia)
- [ ] Verify high contrast mode
- [ ] Test font scaling (80%, 100%, 150%)
- [ ] Verify WCAG AA contrast ratios

### Crash Reporting Setup
```kotlin
// Firebase Crashlytics setup (optional but recommended)
dependencies {
    implementation(platform("com.google.firebase:firebase-bom:32.7.0"))
    implementation("com.google.firebase:firebase-crashlytics")
}

// Application.kt
class GravityWellApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        Firebase.crashlytics.apply {
            setCrashlyticsCollectionEnabled(true)
            setUserId("beta-tester-${UUID.randomUUID()}")
        }
    }
}
```

---

## Beta Tester Instructions

### Welcome Email Template

```
Subject: Welcome to GRAVITY WELL Beta Testing!

Hello [Name],

Thank you for joining the GRAVITY WELL beta test! Your feedback will help us
create the best possible experience.

GETTING STARTED:
1. Download the app: [Google Play Opt-In Link]
2. Install and launch the game
3. Play for at least 15 minutes (explore all features)

TESTING FOCUS AREAS:
• One-tap gameplay - is it responsive?
• 60fps performance - does it run smoothly?
• Difficulty curve - is it too easy/hard?
• Accessibility - do colorblind modes work for you?

REPORTING BUGS:
Please use this form: [Google Form Link]
Include: Device model, Android version, screenshot (if possible)

FEEDBACK FORM:
Share your thoughts: [Feedback Form Link]
Session length, fun factor, what you'd improve

Beta test ends: [Date]
Prize for top testers: [Incentive]

Thank you for helping us make GRAVITY WELL amazing!
- The Gravity Well Team
```

---

## Test Scenarios

### Core Gameplay
- [ ] **Basic Controls**: Tap to reverse gravity, verify immediate response
- [ ] **Orbital Mechanics**: Enter orbit around gravity well
- [ ] **Obstacle Avoidance**: Successfully dodge 10 obstacles in a row
- [ ] **Combo System**: Collect 5 stars consecutively
- [ ] **Game Over**: Collision detection works correctly
- [ ] **Restart**: Instant restart works after game over

### Progression
- [ ] **Sector Transition**: Reach sector 3+
- [ ] **Difficulty Scaling**: Obstacles increase in density
- [ ] **High Score**: Save and retrieve high score
- [ ] **Distance Tracking**: Distance metric increments correctly
- [ ] **Streak System**: Streak multiplier applies correctly

### UI/UX
- [ ] **Main Menu**: Play button pulses correctly
- [ ] **Settings Menu**: Toggle accessibility options
- [ ] **Results Screen**: Score displays correctly
- [ ] **Navigation**: Back buttons work on all screens
- [ ] **One-Handed Play**: Comfortably play with thumb

### Persistence
- [ ] **High Score Persistence**: Save survives app close
- [ ] **Settings Persistence**: Accessibility mode survives restart
- [ ] **Game State**: Resume game after backgrounding
- [ ] **Daily Pattern**: New pattern appears each day

### Performance
- [ ] **Frame Rate**: Sustains 60fps for 10 minutes
- [ ] **Memory Usage**: No leaks over 30 minutes
- [ ] **Battery Drain**: < 10% per 30 minutes
- [ ] **Thermal**: No excessive heating
- [ ] **Startup Time**: Cold start < 3 seconds

### Accessibility
- [ ] **TalkBack**: Screen reader announces game state changes
- [ ] **Protanopia**: Colors are distinguishable
- [ ] **Deuteranopia**: Colors are distinguishable
- [ ] **Tritanopia**: Colors are distinguishable
- [ ] **High Contrast**: All elements visible
- [ ] **Font Scaling**: UI scales correctly at 150%

---

## Device Testing Matrix

### Target Devices (Must Test)

| Device | Android Version | RAM | Screen Size | Status |
|--------|----------------|-----|-------------|--------|
| Pixel 6 | 14 | 8GB | 6.4" | [ ] |
| Pixel 4a | 13 | 6GB | 5.8" | [ ] |
| Samsung Galaxy S21 | 13 | 8GB | 6.2" | [ ] |
| Samsung Galaxy A12 | 11 | 4GB | 6.5" | [ ] |
| Moto G Power | 10 | 4GB | 6.6" | [ ] |

### Minimum Spec Device
| Device | Android Version | RAM | Screen Size | Status |
|--------|----------------|-----|-------------|--------|
| Redmi 9A | 10 | 2GB | 6.5" | [ ] |

---

## Bug Report Template

### Google Form Questions

1. **Email Address** (for follow-up)
2. **Device Model** (e.g., "Pixel 6")
3. **Android Version** (e.g., "Android 14")
4. **Bug Category** (dropdown)
   - Performance (lag, crashes)
   - Gameplay (mechanics, difficulty)
   - UI/UX (navigation, visibility)
   - Accessibility (colorblind, screen reader)
   - Other

5. **Severity** (dropdown)
   - Critical: App crashes or unusable
   - High: Major feature broken
   - Medium: Minor issue, workaround exists
   - Low: Cosmetic or small inconvenience

6. **Steps to Reproduce**
   - What were you doing?
   - What did you expect?
   - What happened instead?

7. **Screenshot** (optional upload)

8. **Frequency**
   - First time?
   - Happens every time?
   - Happens sometimes?

---

## Feedback Survey

### Google Form Questions

#### Gameplay
1. **How fun is GRAVITY WELL?** (1-5 scale)
2. **How difficult is the game?** (Too Easy / Just Right / Too Hard)
3. **How long did you play in one session?** (Under 5 min / 5-15 min / 15-30 min / 30+ min)
4. **Did you understand the controls immediately?** (Yes / No)
5. **What keeps you playing?** (open-ended)

#### Performance
6. **Did the game run smoothly?** (Yes / No / Sometimes)
7. **Did you experience any lag or frame drops?** (Yes / No)
8. **How was battery life?** (Excellent / Good / Fair / Poor)

#### Accessibility
9. **Did you use accessibility features?** (Yes / No)
10. **If yes, which ones?** (Colorblind mode / High contrast / Font scaling)
11. **Were they effective?** (1-5 scale)

#### Overall
12. **Would you recommend GRAVITY WELL to a friend?** (Yes / No / Maybe)
13. **What would make you play more?** (open-ended)
14. **What's your favorite thing about the game?** (open-ended)
15. **What should we improve?** (open-ended)

---

## Performance Targets

### Frame Rate
- **Target**: 60fps sustained
- **Acceptable**: 55fps average
- **Failure**: < 45fps for > 5 seconds

### Frame Time (percentiles)
- **p50**: < 16.6ms (60fps)
- **p95**: < 25ms (40fps)
- **p99**: < 33ms (30fps)

### Memory
- **Idle**: < 100MB
- **Peak**: < 200MB
- **No leaks**: + < 10MB over 30 minutes

### Battery
- **Drain**: < 15% per 30 minutes
- **Temperature**: No thermal throttling

### Startup
- **Cold Start**: < 3 seconds
- **Warm Start**: < 1 second
- **Hot Start**: < 0.5 seconds

---

## Bug Priority System

### P0 - Critical (Blocker)
- App crashes on launch
- Save data corruption
- Unplayable performance (< 30fps)
- Security vulnerability

### P1 - High (Major)
- Feature completely broken
- Frequent crashes (> 10% users)
- Severe performance drop
- Accessibility completely broken

### P2 - Medium (Minor)
- Feature partially broken
- Occasional crashes (< 5% users)
- Minor performance issues
- Workaround exists

### P3 - Low (Cosmetic)
- Visual glitch
- Typo
- Small inconvenience
- Nice-to-have improvement

---

## Success Criteria

### Beta Passes If:
- [ ] No P0 bugs
- [ ] < 5 P1 bugs
- [ ] Average fun rating ≥ 4/5
- [ ] 60fps on ≥ 80% of target devices
- [ ] Accessibility features work for ≥ 90% of testers

### Beta Fails If:
- Any P0 bug
- > 10 P1 bugs
- Average fun rating < 3/5
- < 60fps on > 50% of target devices
- Critical accessibility broken

---

## Post-Beta Actions

1. **Triage Bugs**
   - Create GitHub issues for each confirmed bug
   - Prioritize by P0 → P1 → P2 → P3
   - Assign to developers

2. **Analyze Feedback**
   - Quantitative: Aggregate survey scores
   - Qualitative: Identify common themes
   - Create improvement backlog

3. **Performance Review**
   - Compare frame time percentiles
   - Identify devices needing optimization
   - Update profiler thresholds if needed

4. **Accessibility Audit**
   - Test each colorblind mode failure
   - Fix TalkBack announcements
   - Verify WCAG AA compliance

5. **Release Decision**
   - If success criteria met → Proceed to launch
   - If critical issues found → Fix and re-beta
   - If major issues found → Extend beta

---

## Timeline

| Milestone | Duration |
|-----------|----------|
| Beta build preparation | 2 days |
| Tester recruitment | 3 days |
| Testing period | 7 days |
| Bug triage and fixes | 5 days |
| Regression testing | 3 days |
| **Total** | **~3 weeks** |
