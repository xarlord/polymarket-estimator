# Android Indie Game - Research Findings

**Project**: Simple yet engaging Android game

---

## Game Design Research

### Engagement & Retention Mechanics
**KEY FINDINGS**:
- **73% player drop-off after Day 1** - Early retention is critical
- **Instant restart (<1 second)** is mandatory for "just one more try" psychology
- **Dopamine frequency**: Reward every 5-10 seconds of gameplay
- **Session sweet spot**: 30 seconds to understand, 5 minutes to enjoy
- **Streak systems**: 7-day login rewards create habit loops

**Key Patterns Identified**:
1. **Flappy Bird**: Masocore precision - "I can beat my score" + "That was unfair"
2. **Vampire Survivors**: Constant dopamine stream through power fantasy escalation
3. **Crossy Road**: Forward progress curiosity + character unlock motivation
4. **Alto's Odyssey**: Flow state immersion + daily challenges
5. **Among Us**: Social deduction novelty + role/group variety

### Core Mechanics Analysis
**Universal Retention Mechanics (2025)**:
- Instant Clarity: Players must immediately understand the game
- Quick restart capabilities: Zero friction retry
- Short engagement loops: 30s-5min sessions
- Progressive disclosure: Unlock mechanics over time
- Variable content: Procedural generation ensures freshness
- Balanced difficulty: Easy to learn, hard to master

### Competitive Landscape
**Market Gaps Identified**:
- Physics-based endless runners are underrepresented
- No dominant "gravity reversal" game exists
- Rhythm-action endless runner is underserved on mobile
- Perspective manipulation games are rare in hyper-casual
- Color-switching survival games have room for innovation

**Differentiation Opportunities**:
- Unique input methods (gravity reversal, world rotation)
- Audio-visual sync feedback chains
- Strategic depth in simple mechanics
- Social/viral potential through shareable moments

---

## Technical Research

### Android Development Best Practices
**Completed** - See TECHNICAL_ARCHITECTURE.md

**Key Decisions:**
- Kotlin 2.1.0 with Coroutines and Flow
- Jetpack Compose for declarative UI
- Hilt for dependency injection
- Clean Architecture with clear layer separation

### Testing Strategies for Games
**Completed** - See TESTING_COVERAGE_PLAN.md

**Key Findings:**
- Domain layer: 95-100% coverage (pure unit tests)
- Data layer: 80-90% coverage (unit + integration)
- Presentation: 70-85% coverage (ViewModel unit + UI tests)
- Test pyramid: 60% unit, 20% UI, 10% integration, 5% E2E, 5% gameplay

### Architecture Patterns
**Completed** - Clean Architecture + MVI

**Structure:**
- Domain: Pure business logic, no Android dependencies
- Data: Repositories + DataSources (Room, DataStore)
- Presentation: ViewModels + Compose UI screens

---

## User Research

### Target Audience
*To be defined...*

### Pain Points in Existing Games
*To be researched...*

### Success Metrics
*To be defined...*

---

## Agent Consultations

### Game Designer Agent
**Completed** - GAME_CONCEPTS.md created

**Recommendation: GRAVITY WELL**
- One-tap orbital mechanics with gravity reversal
- "Flappy Bird meets orbital physics"
- 10-12 week development timeline
- HIGH viral potential and technical feasibility

**Key Findings:**
- 73% player drop-off after Day 1
- Instant restart (<1 second) mandatory
- Dopamine frequency: Reward every 5-10 seconds
- Session sweet spot: 30 seconds to understand, 5 minutes to enjoy

**Alternative Concepts Analyzed:**
1. ECHO CHAIN - Rhythm-synchronized chain reactions
2. SHADOW PIVOT - Perspective manipulation endless runner
3. TEMPO SWIPE - Rhythm-based movement endless runner
4. COLOR CATCH - Color-switching survival game

### Android/Kotlin Developer Agent
**Completed** - Technical Architecture Document Created

**Key Findings:**
- Framework: Jetpack Compose + Canvas API (over libGDX due to testing challenges)
- Architecture: Clean Architecture with MVI pattern
- Testing: JUnit 5 + MockK + Turbine + Compose Testing
- Coverage: 95-100% domain, 80-90% data, 70-85% presentation
- CI/CD: GitHub Actions with JaCoCo coverage enforcement

**Documentation:**
- TECHNICAL_ARCHITECTURE.md - Complete technical specification
- TESTING_COVERAGE_PLAN.md - Detailed testing implementation guide

### Indie Game UI Designer Agent
**Completed** - UI/UX Design consultation

**Recommendation: "Voxel Pop" Visual Style**
- Playful, blocky voxel characters with vibrant colors
- Crossy Road-inspired aesthetic
- Universal appeal, stands out on store
- Highly shareable characters

**Key Design Principles:**
- First 3 seconds rule: Immediate playability
- One-handed design: Thumb-only reachability
- Juice over graphics: Satisfying feedback > pretty graphics
- Accessibility first: Colorblind/one-handed constraints from day 1
- Teach through play: No tutorials, only discoverable mechanics

**Core Screens Defined:**
1. Main Menu - Immediate play access with pulsing PLAY button
2. Game Screen - Distraction-free gameplay with minimal HUD
3. Pause/Settings - Semi-transparent overlay for quick breaks
4. Results/Reward - Celebration + progression + retention hook
5. Progression/Meta-Game - Unlockables grid with Zeigarnik effect

**Feedback System ("Juice"):**
- Visual: Scale animations, particle bursts, screen shake
- Haptic: Light taps (10ms) for buttons, patterns for achievements
- Audio: Short punchy SFX, adaptive music layers

**Accessibility Checklist:**
- Color contrast 4.5:1 minimum
- Colorblind modes (protanopia, deuteranopia)
- Touch targets 48x48dp minimum
- One-handed play zone (bottom 50% of screen)

---

**Last Updated**: 2026-02-06
**Status**: All agent consultations complete. Ready for concept approval.
