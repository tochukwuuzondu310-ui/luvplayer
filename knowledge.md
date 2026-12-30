# Project: LuvPlayer (working name) – Android video player

## Goal
An offline-first Android player combining the best of VLC (plays almost anything,
network streams), MX Player (gestures, lock, subtitles), mpv (quality, speed
control) and Next Player (clean Material 3 UI).

## Stack (do not change without asking)
- Kotlin, Jetpack Compose, Material 3, single activity, MVVM
- Media3 ExoPlayer + MediaSession
- FFmpeg decoders: io.github.anilbeesetti:nextlib-media3ext
  (its version MUST match the Media3 version; check its README/releases first)
- Room (history, resume position), DataStore (settings), MediaStore (library)
- minSdk 26, targetSdk = latest stable, Gradle Kotlin DSL + version catalog
- Licence: GPL-3.0 (required by nextlib)

## Architecture
- `player/PlayerEngine` interface; `ExoEngine` implements it.
  UI never touches ExoPlayer directly, so an mpv engine can be added later.
- Packages: data/, player/, ui/library/, ui/player/, ui/settings/

## Rules
- Do ONE phase at a time, then stop and report.
- Look up current library versions; never guess an API or version.
- No ads, analytics or accounts. No secrets in the repo.
- Builds run in GitHub Actions; do not assume a local Android SDK.
- A phase is done only when the CI build and unit tests pass.
- Do not copy source files from other players without telling me and keeping
  their licence header.
- Ask before deleting files or adding a new dependency.
