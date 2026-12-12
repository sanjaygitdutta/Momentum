# Momentum FX — Real-Time Superpower VFX Studio

Next-generation Android superpower VFX video creator built with **Kotlin**, **Jetpack Compose**, **CameraX**, **OpenGL ES 3.0**, and **Jetpack Media3**.

## What's Included in Phase 1

- **12 Real-Time Procedural GPU Superpower Shaders** (`VfxShaderSource.kt`):
  - Inferno Palm (Fireball + rising embers), Thunder Surge (Lightning Ball + jagged arcs), Plasma Saber (Laser Sword + swing trail), Arcane Mandala (Magic Circle), Cosmic Planet (3D spinning planet with Fresnel halo), Hyper Laser Eyes, Supernova Blast (shockwave refraction), Spark Ring Portal, Cyber Neon Aura (Sobel edge glow), Quantum Glitch, Cinematic Storm Rain, Aurora Snowfall.
- **Hollywood Realism Passes**:
  - Interactive radial glow light spill onto footage
  - Impact camera shake & shockwave UV refraction
  - Depth-aware compositing (`Behind You` / `Wrap Around` / `In Front`)
  - 5 one-tap cinematic Color LUTs (`Blockbuster`, `Cyberpunk`, `Dark Arcane`, `Anime Hyper`, `Sci-Fi Cold`)
  - Interactive live **Before / After Split-Screen Slider**
- **Dual Creation Workflows**:
  - **Quick Magic Camera**: Live CameraX viewfinder rendered through OpenGL ES 3.0 with toggleable on-screen shooting guides, 3s countdown, live color/glow/shake customizer, tactile haptics, and synchronized SFX.
  - **Director Studio**: Import multiple gallery videos of any length, trim, split at playhead, reorder, adjust speed (`0.35×` slow-motion to `2×`), choose VFX transitions, stack up to 5 simultaneous VFX layers, pin motion keyframes, mix 3 audio tracks, and save non-destructive drafts.
- **WYSIWYG Hardware Export & Direct Phone Gallery Save**:
  - Shared OpenGL ES 3.0 shader pipeline plugged directly into **Jetpack Media3 `Transformer`** (`MomentumGlEffect`) + procedurally synthesized synchronized WAV superpower SFX (`VfxAudioSynthesizer`).
  - Saves exported MP4s directly to Phone Gallery (`Movies/MomentumFX/`) via Android `MediaStore`, plus 1-tap sharing to TikTok, Instagram, YouTube Shorts, WhatsApp, Facebook, and more.
- **Trust-First Settings**:
  - Generous free tier, upfront Free/Pro labels, opt-in free trial unlock, optional one-time Lifetime option, and a 1-tap **"Manage or Cancel Subscription"** link directly to Google Play.

## Building & Testing

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```
