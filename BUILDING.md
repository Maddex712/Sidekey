# Building Sidekey

[Install the ready-made APK](https://github.com/Maddex712/Sidekey/releases/latest) if you only want to run Sidekey.

Use JDK 17 or 21, Android SDK platform 34 and build tools 34.0.0. Set `ANDROID_HOME` or put `sdk.dir` in a local `local.properties` file. The project includes the Gradle wrapper.

### Android build

```sh
./gradlew assemblePreview lintPreview
adb install -r build/outputs/apk/preview/Sidekey-preview.apk
```

On Windows use `.\gradlew.bat assemblePreview lintPreview`. The preview variant disables debugging and uses the builder’s local Android debug certificate. An APK signed on another machine generally cannot update an installed release. Use a separate test device or Android user if you need to preserve existing settings. Keep signing keys private.

### Signed releases

Use the same Android SDK and Python 3.9 or later. The publishing machine needs the original signer in `~/.android/debug.keystore` and the dedicated release files in `~/.android/Sidekey/` (`Sidekey.p12`, `release.pass` and `sidekey.lineage`). Keep the keys and password private and backed up outside Git. Never recreate a missing key.

```sh
./gradlew assembleRelease lintRelease
python sign_release.py "$ANDROID_HOME"
```

Pass the Android SDK directory as the last argument. Publish only `build/distribution/Sidekey.apk` after a successful run. The script verifies the APK and checks the expected signer across Android versions. Android 8 and 8.1 use the original v2 signature. Android 9 and newer use the dedicated v3 signer with a proof of rotation from the original certificate.

### Button recognition tests

Run these from the repository root with the same JDK on the path for both commands.

```sh
javac -d build/checks src/main/java/dev/maddex/sidekey/BackGesture.java src/main/java/dev/maddex/sidekey/RecentsSession.java checks/BackGestureTest.java checks/RecentsSessionTest.java
java -ea -cp build/checks dev.maddex.sidekey.BackGestureTest
java -ea -cp build/checks dev.maddex.sidekey.RecentsSessionTest
```

For a device check, use real hardware buttons. Injected Android key events can bypass the accessibility filter. Check an ordinary single tap, the assigned gesture, a canceled hold, closing with B, and screen lock.

### Integration boundaries

- `Keys` owns the accessibility window. `BackGesture` recognizes sequences using input timestamps. `Panel` and `Dashboard` handle navigation and pinned controls.
- `Bridge` connects to the Shizuku service. Keep `IControl` and `Control` restricted to specific operations. Increment the user-service version in `Bridge` when changing the interface.
- `Tuning` reads profiles and active limits from ClusterTune. `GameRules` watches app changes only when profiles exist. Check the foreground package before applying settings.
- Use USB debugging when testing wireless power switches. Changing Wi-Fi can end a wireless debugging session.
