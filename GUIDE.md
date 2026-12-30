# Build guide (Ubuntu + Freebuff)

## 1. Setup (once)
```bash
sudo apt update && sudo apt install -y nodejs npm git adb
npm config set prefix ~/.npm-global
echo 'export PATH=$HOME/.npm-global/bin:$PATH' >> ~/.bashrc && source ~/.bashrc
npm install -g freebuff
node -v   # needs 18+
```

## 2. Project
```bash
mkdir -p ~/luvplayer/.github/workflows && cd ~/luvplayer
# copy knowledge.md here and build.yml into .github/workflows/
git init -b main
```
Create an EMPTY repo on GitHub called `luvplayer`, then:
```bash
git remote add origin https://github.com/tochukwuuzondu310-ui/luvplayer.git
freebuff
```
(GitHub will ask for a personal access token with repo + workflow access, not
your password.)

## 3. Prompts – paste one at a time

**Phase 0 – skeleton**
> Read knowledge.md. Create the Android project skeleton with Gradle wrapper,
> version catalog, .gitignore and an empty Compose screen. Keep the existing
> .github/workflows/build.yml. Commit a debug-only keystore and use it for debug
> builds so each new CI APK installs over the last. Then list the versions you
> chose and where you verified them. Stop.

**Phase 1 – library**
> Phase 1: request video permission correctly for each Android version. List
> videos from MediaStore by folder, with thumbnail, duration, size, search and
> sort. Handle permission denied and empty states. Stop when done.

**Phase 2 – playback**
> Phase 2: add PlayerEngine and ExoEngine with NextRenderersFactory. Full-screen
> player: play/pause, seek, next/previous, rotation, resume position, audio
> track picker, open videos from other apps (VIEW intent). Playback must survive
> rotation. Add unit tests for resume logic. Stop.

**Phase 3 – MX-style gestures**
> Phase 3: left-half swipe = brightness, right-half = volume, horizontal = seek
> with preview time, double-tap sides = ±10s, long-press = 2x while held, pinch
> = zoom, screen lock, aspect modes. Gestures must not conflict with system
> edge swipes. Stop.

**Phase 4 – subtitles and audio**
> Phase 4: embedded and external SRT/ASS/VTT, file picker, sync offset, size,
> colour, encoding choice. Audio boost and speed 0.25x–4x. Tell me honestly which
> ASS styling Media3 cannot render. Stop.

**Phase 5 – VLC-style extras**
> Phase 5: network stream URL (HTTP, HLS, DASH, RTSP), picture-in-picture,
> background audio with notification controls, playlists, history. Stop.

**Phase 6 – polish and release**
> Phase 6: settings (decoder HW/SW, theme, gesture toggles), dynamic colour,
> clear error messages for unsupported files, R8 release build signed using
> GitHub secrets (never committed). Give me the steps to add the secrets.

**Later (optional) – mpv engine**
> Propose a plan to add MpvEngine behind PlayerEngine using a maintained libmpv
> Android library. Compare APK size and licence. Do not code until I approve.

## 4. After every phase
```bash
git add -A && git commit -m "phase N" && git push -u origin main
```
GitHub → Actions → open the run → download the APK → unzip → install on phone
(or `adb install -r app-debug.apk`). Test, then continue.

**If the build fails**, paste this with the log:
> CI failed. Here is the log. Find the root cause, explain it in two lines, fix
> only that, and do not downgrade or remove features to make it pass.

**If the app crashes**, run `adb logcat -b crash` and paste the output.

## 5. Test checklist
MP4, MKV (HEVC), AVI, 10-bit video, AC3/DTS audio, external .srt, rotate during
playback, incoming call, screen off, reopen to resume.
