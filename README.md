# Cleartune modernized (1.7.2-modern)

Rebuild of Cleartune 1.5.1 (com.bitcount.cleartune, versionCode 16) so it
installs and runs on current Android (built/targeted at API 37, Android 17;
minSdk 26).

## Why the original would not work

- `targetSdkVersion 16` — modern Android refuses to install apps targeting
  below API 23.
- Its pitch detection and pitch-pipe synthesis lived in
  `lib/armeabi/libcleartune.so`, a 32-bit ARMv5 native library. Current
  Pixels are 64-bit-only and cannot load it at all.
- No runtime `RECORD_AUDIO` permission request, no `android:exported`
  flags, deprecated screen wake lock, no edge-to-edge handling.

## What was done

- Decompiled resources with apktool and Java with jadx; temperaments,
  notations and settings are preserved.
- 1.6.0 modernized the UI: responsive dark layout (replacing the fixed
  320x460 canvas), a labeled Tuner/Tone mode switch, labeled Start/Stop
  and Lock controls, and a large note/cents/frequency readout.
- 1.7.0 restyled that UI as a skeuomorphic physical instrument: brushed
  gunmetal faceplate with corner screws, engraved brass nameplate,
  machined push-buttons with pilot lamps, an analog cents meter under
  glass (cream dial, red/green zones), an inset amber LCD readout, and
  a large machined-brass note disc — notes engraved around its outer
  edge, knurled rim, only the top arc visible through the panel cutout.
  All rendering is procedural (Canvas + gradient/vector drawables, static
  faces cached in bitmaps); no new image assets. Pitch detection and
  tone synthesis are unchanged.
- 1.7.1 fixes disc lighting from device feedback: sheen/highlights are
  drawn in screen space so they stay put while the brass disc rotates
  beneath them, and the note at top dead center is emphasized with an
  illuminated window and glowing label that ramps smoothly as notes
  pass the index line.
- 1.7.2: the engraved model legend tracks the version — CT-xyz for
  version x.y.z (this build reads CT-172), derived from versionName at
  runtime so future bumps update it automatically.
- Replaced the native library with pure Java:
  - `PitchDetector.java` — FFT-autocorrelation (NSDF / McLeod-style)
    pitch detection, 25–4000 Hz, tested on synthetic harmonic tones
    (sub-cent accuracy; silence/noise rejected by clarity + level gates).
  - `Tuner.java` — same API/delegate contract as the original; honors
    calibration, temperament offsets, locked-note mode and needle damping.
    Uses the UNPROCESSED mic source when available (no AGC mangling).
  - `PitchPipe.java` — sine/triangle/square/sawtooth synthesis via a
    modern `AudioTrack`, phase-continuous with click-free fades.
- Manifest: targetSdk 37, exported flags, runtime mic permission,
  `FLAG_KEEP_SCREEN_ON` instead of the wake lock (WAKE_LOCK permission
  dropped), system-bar insets on every activity for edge-to-edge.

## Install note

This build is signed with a new key (the original developer key is not
available), so Android will not install it over an existing Cleartune
install. Uninstall the old app first; its settings/custom temperaments
will not carry over.

## Rebuild

`./build.sh` (uses the JDK/Android SDK under `tools/`, aapt2 + javac + d8,
no Gradle). Signing key: `cleartune.keystore` (password in build.sh) —
keep it if you want future rebuilds to install as updates to this one.
