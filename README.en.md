# NodeFlow

> One APK for Android phones and tablets — draw flowcharts with your finger or stylus on an endless canvas. Fully offline, no account, no ads, no network permission.

[![GitHub release](https://img.shields.io/github/v/release/sorooy/NodeFlow?color=7C3AED&label=release)](https://github.com/sorooy/NodeFlow/releases/latest)
[![License: MIT](https://img.shields.io/badge/License-MIT-7C3AED.svg)](LICENSE)
[![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B-3DDC84?logo=android&logoColor=white)](#install)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2-7F52FF?logo=kotlin&logoColor=white)](#tech-stack)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4)](#tech-stack)
[![GitHub stars](https://img.shields.io/github/stars/sorooy/NodeFlow?style=social)](https://github.com/sorooy/NodeFlow/stargazers)

**English** | [简体中文](README.md)

Tired of flowchart tools that force you to sign up, sync everything to the cloud, or are unusable on a phone? NodeFlow is a lightweight, offline-first flowchart editor built for Android phones and tablets with Kotlin and Jetpack Compose.

Everything is just four moves: **New → Drag nodes → Connect → Export**.

## Screenshots

| Editor (phone portrait) | Node style panel |
| --- | --- |
| ![Editor](docs/screenshots/editor-canvas.jpg) | ![Node property panel](docs/screenshots/editor-node-panel.jpg) |
| Endless canvas with dot grid, zoom percentage and +/- zoom pill | Fill / border / text palettes, size steps, alignment and shape switch |

## Why NodeFlow

- **Endless canvas** — pan and draw in any direction, pinch-zoom from 25% to 400%, one-tap *Fit* to recenter everything.
- **Smart guides** — dragging a node snaps lightly to the edges and centers of nearby nodes, with purple dashed guides so diagrams look tidy without pixel-hunting.
- **Phone-first, tablet-friendly** — the same APK adapts to portrait phones, landscape tablets and styluses.
- **Offline & private** — no network permission. Diagrams and thumbnails live only in the app's private storage; nothing is uploaded anywhere.
- **Ready to use** — export crisp PNG (2x, up to 2048 px), scalable SVG, or JSON for backup and migration. Import JSON back to keep editing.
- **Full editing comfort** — undo / redo (up to 100 steps), auto-layout, built-in templates, multi-line text alignment, four themes (System / Light / Dark / Purple), Chinese & English UI, smart unsaved-change protection and file management.

## Perfect for

Workflows, approval flows, decision branches, org charts, SOP / onboarding docs, project planning, personal checklists, retrospectives, and presentation slides.

## Install

Download the latest `NodeFlow-v0.2.1.apk` from **GitHub Releases**:
**https://github.com/sorooy/NodeFlow/releases/latest**

- Requires Android 8.0+ (minSdk 26); one APK for phones and tablets; Android only for now.
- Copy the APK to your device, open it and allow installing from unknown sources when prompted.
- Gitee mirror: https://gitee.com/op00007/NodeFlow/releases/latest

## FAQ

**Does it upload my diagrams?** No. The app has no network permission; files stay in private app storage. Uninstalling removes them, so export a backup of important diagrams first.

**How do I move diagrams to a new device?** ⋮ → Settings → Data backup & migration → export JSON, then import it on the new device.

**Is it free?** Yes — free, no ads, no registration.

## Tech stack

- Kotlin + Jetpack Compose (Material 3), single Activity, state-driven UI
- minSdk 26 / targetSdk 37 / compileSdk 37, package `com.nodeflow.app`
- Official AndroidX libraries only (`core-ktx`, `activity-compose`, Compose UI, `material3`, `material-icons-core`) + built-in `org.json`; no third-party network, database or image libraries
- No network permission; exports go through the system Storage Access Framework
- Build with JDK 17 + Android SDK 37:

  ```bash
  ./gradlew :app:assembleDebug     # debug APK
  ./gradlew :app:assembleRelease   # release APK (signed with local keystore.properties)
  ```

Docs: [PRD.md](PRD.md) · [ARCHITECTURE.md](ARCHITECTURE.md) · [RULES.md](RULES.md) · [TODO.md](TODO.md)

## Support the project

If NodeFlow saves you a sign-up or draws your first diagram offline, please:

- ⭐ **Star** this repository so more people looking for an offline flowchart tool can find it;
- 🐛 open an [Issue](https://github.com/sorooy/NodeFlow/issues) for bugs or ideas;
- 🔀 fork and send a PR to make it better;
- 📤 share it with a colleague or friend who draws flowcharts.

## License

[MIT](LICENSE)
