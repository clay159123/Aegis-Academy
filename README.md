# Aegis Academy

A turn-based management game set in the Aegis Ops 2.0 universe. You are Superintendent of the
Aegis Senior Military Academy: shape the curriculum, develop cadets from Plebe to Firstie, appoint
corps leaders, settle command dilemmas, and commission graduates into Aegis Command.

Offline, no sign-in. Progress is saved on the device (Room).

## Round 1: playable core

- **Weekly turns.** 12-week Fall and Spring semesters. Midterm Inspection in week 6, final exams in
  week 12, and Commissioning Week at the end of Spring.
- **Command.** Treasury, Prestige, Honor and Corps Morale; a weekly ledger; briefings after every
  week; Command Dilemmas that must be settled before the week can advance; the Commissioning Ledger.
- **Academics.** A Curriculum Designer: 25 weekly hours across five pillars and an Academic Rigor
  setting, with projected gains and fatigue.
- **Corps.** 64 cadets in four classes and four companies, each with five service attributes,
  morale, fatigue, demerits and academic standing. Cadet dossiers, weekly mentoring, and the First
  Captain and Company Commander billets.
- **Cadet portraits.** Faces adapted from Aegis Ops, wearing a first-pass academy dress tunic with
  class-year shoulder boards.

Still to come: Campus zones and upgrades, Staff & Faculty training, the Uniform Studio, academy
awards and ribbons, and varsity sports.

## Code layout

- `domain/`: pure Kotlin game rules, tested on the JVM.
  - `AcademySimulationEngine`: the weekly turn (deterministic from the saved seed).
  - `AcademyActions`: the player's orders between turns.
  - `Dilemmas`, `CadetFactory`, `StarterAcademy`, `model/AcademyModels`.
- `data/local/`: Room database and repository.
- `ui/`: Compose screens (`Command`, `Academics`, `Corps`), the theme, and the portrait art.

## Building and testing locally

Needs JDK 17+ and the Android SDK (platform 36). AI Studio supplies the signing keystore; for a local
build create a `debug.keystore` in the project root (it is git-ignored):

```bash
keytool -genkeypair -keystore debug.keystore -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
```

```bash
gradle :app:testDebugUnitTest :app:assembleDebug
```

`ScreenshotTest` renders each screen to `app/build/screens/` for visual checks.
