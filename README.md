# Gesture Scroll BD

Android app prototype using the front camera and MediaPipe Hand Landmarker to detect upward palm movement and send a swipe through Android Accessibility Service.

## Gesture behavior
- Front camera, one hand.
- Upward palm movement triggers a swipe up.
- Downward movement never triggers a swipe; it only resets the movement reference.
- 1.4 second cooldown prevents repeated swipes.
- Camera starts only after the user taps Start; a persistent notification contains Stop.
- Accessibility permission is required.

## Build APK on GitHub
1. Open the Actions tab.
2. Select **Build Android APK** and choose **Run workflow**, or push a commit to main.
3. Wait for the workflow to complete.
4. Download **GestureScrollBD-debug-apk** from Artifacts.
5. Extract the artifact ZIP on Android and install the APK.

## Notes
Initial implementation; test on a real device. Android vendor battery restrictions may affect background camera operation. Start the camera service while the app is visible, then switch to TikTok. Android displays a camera privacy indicator while the camera is active.
