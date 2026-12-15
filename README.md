# Aura Analyzer (Kotlin + Jetpack Compose)

Human Presence & Aura Visualization app with three ways to start a scan:

| Mode | Starts when | Real measurements |
|------|-------------|-------------------|
| Touch | A thumb is held on the pad (8 s) | contact time, touch pressure, finger steadiness, phone stillness, magnetic field + variation |
| Camera | ML Kit detects a face for 3 frames (7 s of face time) | face-in-frame %, smile %, eyes open %, head stillness, scene brightness, light warmth |
| Nearby | Proximity sensor reports "near" (6 s) — or manual start | time near, ambient light, light drop on approach, magnetic field + variation, stillness |

Each result is split into two clearly labelled parts:
- **Physical measurements** — real sensor values.
- **Symbolic aura interpretation** — aura tone (Positive / Neutral / Low-Negative), strength, energy level and two aura colors, produced by transparent rules in `domain/AuraEngine.kt` (every color shows which measurement drove it). It is a visualization, not a measurement of a spiritual aura, character or health.

**Live aura camera:** ML Kit selfie segmentation finds the person's outline every frame (`sensors/HaloBuilder.kt` turns it into a wide aura cloud + bright rim). `ui/scan/camera/AuraGlow.kt` draws it over the preview in the live aura colours — Good aura glows strong, Bad aura is dimmer and flickers. When the scan finishes an aura photo is saved with the person's history entry; the capture button saves one to the gallery (Pictures/AuraAnalyzer).

History is stored only on the phone (DataStore), with search, scan-type filter, rename and delete.

## Structure
```
app/src/main/java/com/sushma/auraanalyzer/
  AuraApp.kt                 app container (repo, sensors, recorder)
  MainActivity.kt            navigation
  data/                      models + HistoryRepository (DataStore JSON)
  domain/                    AuraEngine (rules), ScanRecorder
  sensors/                   SensorHub (flows), FaceFrameAnalyzer (CameraX + ML Kit)
  ui/common/                 theme-aware components: orb, glass card, rings, labels
  ui/home, ui/scan/{touch,camera,nearby}, ui/result, ui/history
```

Run on a real phone — emulators don't have real proximity/magnetic sensors or face input.
# Aura-Analyzer
# Aura-Analyzer
