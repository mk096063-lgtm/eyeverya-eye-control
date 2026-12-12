# EYEVERYA – EYE CONTROL (Native Android Studio Project)

Hands-free smartphone eye-control application built natively for Android in Kotlin using **CameraX**, **Google ML Kit Face Detection**, local **Y-plane iris-centroid gaze estimation**, **9-point regularized polynomial calibration**, **One-Euro adaptive filtering**, **WindowManager floating cursor**, and **Android Accessibility Service**.

## Architecture Overview

1. **Camera Pipeline (`vision/CameraGazeAnalyzer.kt`)**
   - Uses `CameraX` (`LENS_FACING_FRONT`, `STRATEGY_KEEP_ONLY_LATEST`) on a dedicated background single-thread executor.
   - Battery-aware throttling lowers processing rate when tracking is paused or no face is visible for >3 seconds.
   - Always closes `ImageProxy` frames cleanly and releases camera resources via `LifecycleService`.

2. **Genuine Gaze Estimation (`vision/IrisGazeEstimator.kt`)**
   - Does **not** treat raw head pose or face bounding box as gaze.
   - Step 1: Google ML Kit extracts 16-point eye contours (`FaceContour.LEFT_EYE`, `FaceContour.RIGHT_EYE`), eye-open probabilities, and 3D head Euler angles (`rotX`, `rotY`, `rotZ`).
   - Step 2: Extracts each eye's Region of Interest (ROI) directly from the CameraX Y-plane luminance buffer, rejects specular corneal glare and eyelid margins, and computes a dark-iris weighted centroid normalized relative to inner/outer eye corners and eyelid aperture.
   - Step 3: Combines binocular iris ratios with head pose into a 10-dimensional quadratic gaze feature vector.
   - Step 4: Evaluates ambient luminance and inter-ocular distance to report lighting warnings or device hardware limitations (`vision/DeviceCapabilityChecker.kt`).

3. **Nine-Point Calibration (`vision/CalibrationEngine.kt`)**
   - Collects trimmed gaze samples across a 3×3 screen target grid (9 points), discarding initial saccade frames and IQR outliers.
   - Solves Tikhonov-regularized Ridge Regression `(XᵀX + λI)⁻¹ Xᵀy` via partial-pivoting Gaussian elimination in pure Kotlin.
   - Computes real residual RMS error in pixels and normalized screen percentage and stores calibration strictly locally in `SharedPreferences`.

4. **Floating Cursor & Dwell Clicking (`overlay/`, `control/`)**
   - Renders an adjustable-size cyan/blue reticle (`FloatingCursorView`) with a 360° circular dwell countdown arc on top of other apps via `WindowManager` (`TYPE_APPLICATION_OVERLAY`).
   - Smoothed with a 2D One-Euro Filter (`vision/OneEuroFilter.kt`) for jitter-free fixation and responsive saccades.
   - Enforces click cooldown and movement re-arming hysteresis to prevent accidental repeated clicks, plus configurable Double-Click mode and optional audio confirmation.
   - Always displays a draggable `EmergencyDockView` with physical **STOP**, **Pause/Resume**, **Auto-Click ON/OFF**, and quick navigation buttons, supplemented by foreground notification Stop controls and Volume-Down emergency stop.

5. **Full Phone Control (`service/EyeControlAccessibilityService.kt`)**
   - Performs only permitted Android accessibility actions: Single Click, Double Click, Scroll Up, Scroll Down, Home, Back, and Recent Apps.
   - Sets `canRetrieveWindowContent="false"` and omits `INTERNET` permission in `AndroidManifest.xml` for strict local privacy.

## Building an Installable APK in Android Studio

> Note: APK compilation requires the Android SDK and JDK 17 on a local developer machine or CI runner.

1. Open the `android-project/` directory in **Android Studio Ladybug (2024.2+)** or newer.
2. Allow Android Studio to sync Gradle dependencies (`CameraX 1.4.0`, `ML Kit Face Detection 16.1.7`, `Material 1.12.0`).
3. Run unit tests:
   ```bash
   ./gradlew testDebugUnitTest
   ```
4. Build a debug APK:
   ```bash
   ./gradlew assembleDebug
   ```
   Output APK: `app/build/outputs/apk/debug/app-debug.apk`
5. Install onto a physical Android 8.0+ (API 26+) device with a front camera (real eye tracking requires physical front camera optics and adequate front lighting):
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
