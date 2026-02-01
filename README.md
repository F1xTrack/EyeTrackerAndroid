# 👁️ Android Eye Tracker

Experimental real-time eye tracking application for Android built with **Jetpack Compose** and **MediaPipe**.

This project demonstrates how to control an on-screen cursor using only your eyes, utilizing the front-facing camera. It implements a **Homography-based calibration** system to handle off-center cameras (common on modern smartphones) and perspective distortion.

![Kotlin](https://img.shields.io/badge/Kotlin-1.9.0-purple?logo=kotlin)
![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material3-blue?logo=android)
![MediaPipe](https://img.shields.io/badge/AI-MediaPipe%20Iris-green)

## ✨ Features

*   **Real-time Iris Tracking:** Uses Google's MediaPipe Face Mesh to detect iris landmarks with high precision.
*   **Smart Calibration (Homography):** Instead of simple linear mapping, we use a **Perspective Transformation Matrix (PolyToPoly)**. This maps the irregular quadrilateral of your eye movement to the rectangular screen, correcting for:
    *   Device rotation.
    *   Off-center camera placement (e.g., OnePlus, Samsung).
    *   Perspective distortion.
*   **Jitter Reduction:** Implements the **One Euro Filter** (1€ Filter) to smooth out noise while maintaining low latency during fast eye movements.
*   **Material Expressive UI:** Dark theme with "Electric Blue" and "Safety Orange" accents.
*   **Privacy First:** All processing happens **on-device**. No images are sent to the cloud.

## 🛠️ Tech Stack

*   **Language:** Kotlin
*   **UI:** Jetpack Compose (Material 3)
*   **Camera:** CameraX (ImageAnalysis)
*   **Vision:** MediaPipe Tasks Vision (Face Landmarker)
*   **Math:** Android Graphics Matrix (for Homography), Vector Algebra
*   **Architecture:** MVVM

## 🚀 How to Run

1.  Clone this repository.
2.  Open in **Android Studio**.
3.  Connect an Android device (Physical device recommended, emulators have no camera).
4.  Run the app.

## 🎯 How to Use

1.  **Grant Permissions:** Allow camera access when prompted.
2.  **Calibration:**
    *   A pulsating orange circle will appear.
    *   **Look at the circle** and **TAP anywhere** on the screen.
    *   Repeat this for all 5 points (Corners + Center).
    *   *Tip:* Keep your head relatively still during calibration.
3.  **Tracking:**
    *   After calibration, a blue cursor will appear.
    *   It follows your gaze.
    *   If the tracking drifts, simply restart the app to recalibrate.

## 🧠 How it Works

### 1. Relative Eye Gaze
Instead of estimating the 3D gaze vector (which requires complex camera intrinsics), we calculate the **Relative Iris Position**. We determine where the iris is relative to the eye corners (Left, Right, Top, Bottom). This gives us a normalized coordinate (0.0 to 1.0) inside the eye itself.

### 2. Homography Mapping
Mapping the eye coordinates directly to the screen is inaccurate because the camera sees the face at an angle.
We solve this using a **Homography Matrix**. By collecting 4 calibration points, we calculate a transformation matrix that maps the *Eye Coordinate System* to the *Screen Coordinate System*, effectively "straightening" the perspective.

```kotlin
// Simplified logic
calibrationMatrix.setPolyToPoly(
    srcPoints, // Eye Ratios (from calibration)
    0, 
    dstPoints, // Screen Corners (0,0 to width,height)
    0, 
    4
)
```

## 🤝 Contributing

Pull requests are welcome! If you have ideas for better smoothing algorithms or support for blinking gestures (clicks), feel free to fork.

## 📄 License

MIT License.