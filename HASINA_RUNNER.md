# Hasina Run!

A small, satirical 3D endless runner for Android. It is a separate app module inside this repository; the existing Tenda F3 Manager app is left untouched.

## Gameplay
- Three lanes through a stylised Dhaka metro corridor.
- Swipe left/right to change lanes.
- Swipe up to jump over orange barriers.
- Swipe down to slide under red gates.
- Dodge metro trains and collect coins.
- Speed gradually increases during each run.
- Runs entirely offline using native OpenGL ES 2.0; no game assets or network connection are required.

## Build an APK
Pushes to the `hasina-runner` branch start the **Build Hasina Runner APK** GitHub Actions workflow. You can also run it manually from the Actions tab.

The workflow runs:
```bash
gradle :runner:assembleDebug --no-daemon
```

The installable debug APK is uploaded as the `Hasina-Runner-APK` artifact. Open the completed workflow run in GitHub Actions, expand Artifacts, and download that ZIP.

## Project
- `runner/`: standalone Android application.
- `app/`: the pre-existing Tenda F3 Manager app.
