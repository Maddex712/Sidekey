# Sidekey setup and troubleshooting

[Download the APK](https://github.com/Maddex712/Sidekey/releases/latest/download/Sidekey.apk) · [Default controls](../README.md#controls) · [Troubleshooting](#troubleshooting)

Sidekey runs on Android 8 or newer. The global shortcut requires a physical button that Android delivers as Back or Home. A swipe from the edge of the screen does not trigger it. AYN Thor and Odin 3 have dedicated hardware controls. On other handhelds, available settings depend on the firmware.

![Sidekey’s interactive walkthrough with practice brightness and volume sliders](walkthrough.png)

## First launch

Open the APK on the handheld and follow Android’s install prompts. Launch **Sidekey** and select **Start tour**. You can use touch or the D-pad and A. If you leave midway, the tour resumes at the last step. **Skip tour** opens settings. Select **Walkthrough** at the top of the app to replay it.

Go to **Button access** and enable Sidekey in Android Accessibility. Depending on your firmware, Sidekey may be listed under downloaded or installed apps. Return to Sidekey and select **Open controls → Try it**. Once the panel opens, press B to close it, then try double-tapping Back from a game.

## Access and privacy

Enable the features you want. Sidekey handles button recognition on the device. The Android accessibility service does not request access to the contents of other apps’ screens.

| Access | What it enables |
| --- | --- |
| **Button access** | Receives physical key events and displays the panel. Sidekey handles Back and Home shortcuts locally. Disabling the service stops the overlay and restores Android’s button handling. |
| **Brightness access** | Lets Sidekey modify system settings for the main brightness slider. |
| **Nearby devices** | Bluetooth discovery, pairing and device names. On older Android versions, discovery can require location access. |
| **Shizuku** | Elevated access for supported hardware settings, network management, running tasks, recording and some monitor readings. |
| **ClusterTune** | Reads saved profiles and CPU limits and applies the selected preset through ClusterTune. Review the permissions in its approval prompt. |

When you open Recent apps through Sidekey, it checks window names to turn on controller actions only in Android’s overview. With game profiles enabled, it also checks the foreground app name to apply your presets. It stores your assignments and preferences locally. Wi-Fi credentials go to Android’s Wi-Fi service. Recordings and screenshots can include notifications or information from other apps. Check them before sharing.

## Shizuku

1. Install [Shizuku](https://shizuku.rikka.app/) and follow its [start guide](https://shizuku.rikka.app/guide/setup/) for your device. On Android 11 or newer, wireless debugging is one option.
2. When Shizuku reports that it is running, open **Sidekey → Integrations → Shizuku**. Select **Authorize** and review the request.
3. Reopen the panel and select **Hardware**. On Thor and Odin 3, look for **Performance**, **Fan** and the refresh rates reported by the main display.

If you started Shizuku through debugging, start it again after a restart. Changing networks or turning Wi-Fi off interrupts wireless debugging. Use USB debugging when testing network changes from a computer.

## Button shortcuts

Double-tap **Back** to open Sidekey. Hold **Back** to show Recent apps. One tap goes back. Home keeps its normal behavior unless you assign another action to it.

In **Sidekey → Button shortcuts**, choose **Open Sidekey**, **Recent apps** or an action under **More actions**. Recent apps accepts only a double tap, triple tap or hold of Back, or **Off**. Sidekey asks before swapping or moving an assigned shortcut.

- **Home + Back** works in either order. Hold the first button down while pressing the second.
- **Tap interval** defaults to 330 ms. A single press on a multi-tap binding waits for that interval before Sidekey sends the Android Back or Home action. If double and triple taps share a button, the double tap also waits for a possible third tap.
- **Hold duration** defaults to 550 ms. Both values are in **Shortcut timing**.

If you need a faster single Back response, assign the panel to **Hold Back** and remove other multi-tap bindings on Back. Some games use their own button behavior. If you need the original behavior, clear the affected assignments.

### Recent apps

Hold Back or open **Tools → Switch apps → Recent apps**. Press **← / →** to move between cards, **A** to open one, **X** to dismiss one, or **B** to leave. Dismissing a card works like swiping it away. If the guide shows **X Needs Shizuku**, [start Shizuku and authorize Sidekey](#shizuku). A may also require it on older versions of Android.

Open at least two apps to try browsing. On Android 14 and later, Sidekey also handles D-pads that send joystick input. You can tilt the left stick to move one card, then return it to center before moving again. Sidekey only requests joystick input while the supported overview is active.

The extra buttons work when Android opens a dedicated Quickstep or System UI overview. If your launcher uses its own switcher, use its native controls. After a minute without button input, reopen Recent apps to reactivate Sidekey’s controls.

## Game profiles

Set the game up while it is running. **Tools → Game profile** saves the performance and fan modes and, when recognized, the active ClusterTune preset. Check the app name before saving. Games sharing a launcher package may share one profile.

To use CPU presets, first create them in [ClusterTune](https://github.com/AurelioB/ClusterTune) and configure its execution backend. In **Sidekey → Integrations → ClusterTune presets**, select **Import**, review the ClusterTune prompt and return to Sidekey. Use **Refresh** after changing presets. Sidekey displays the CPU limits in MHz. If no preset is recognized, the game profile keeps your current CPU limits.

To change a rule, adjust the controls in the game and select **Update profile**. To remove one, use **Remove profile** or **Sidekey → Integrations → Game profiles**. Removing a rule stops future applications. It does not undo the settings already applied. Choose the hardware modes and CPU preset you want afterward. Separate per-app rules in ClusterTune can override manual selections.

## Wireless devices

**Connections → Wi-Fi** shows nearby and saved networks. Select a network, enter a password if prompted, then select **Connect**. Choose **Scan again** to refresh. Android may limit repeated scans or require its own settings for enterprise and older security types.

**Connections → Bluetooth** shows paired and discoverable devices. Put the accessory into pairing mode, select it and choose **Pair**. Complete any Android confirmation prompt. Once paired, select it to connect or disconnect. Accessories that need a companion app may still require it.

The **Radio power** section turns Wi-Fi or Bluetooth on and off. Use the rows under **Browse** to see devices without changing power.

## Troubleshooting

| Symptom | What to try |
| --- | --- |
| The panel works from setup but the shortcut does nothing | Check **Button access**, test with the physical button, and pause other key remappers. Try a different binding. |
| Android blocks Accessibility for a downloaded app | Verify the APK came from this repository. If Android offers **Allow restricted settings** in Sidekey’s app info menu, review the warning before enabling it. |
| The game flashes behind the panel | On Android 12 or newer, select **Appearance → Panel background → Tinted glass**, then close and reopen the panel. Live blur depends on the device’s compositor. |
| Brightness changes back | Check **Brightness access** and whether automatic brightness or the device’s own performance software is adjusting it. |
| Hardware opens Quick Settings | Check that Shizuku is running and Sidekey is authorized. Reopen the panel. |
| A setting does not stick | Firmware can tie fan mode to performance. Set performance first and the fan last. Only supported refresh rates appear. |
| The monitor shows a dash | If you see **Shizuku unavailable**, start Shizuku and authorize Sidekey. Battery power works independently. With Shizuku connected, try **Show during play** and resume the game. FPS counts recent frames presented by the app and can differ from game logic speed. A dash means Android did not expose recent frame timings or a readable CPU temperature. Estimated runtime changes with load. |
| Capture is blank | Some games and protected screens restrict capture. Try another app to check whether the issue is game-specific. |
| A network or accessory is missing | Check radio power, Nearby devices permission for Bluetooth and Shizuku for Wi-Fi. Let the scan finish before refreshing. |

If the issue persists, [open a report](https://github.com/Maddex712/Sidekey/issues/new?template=bug.yml). Include your model, Android and firmware versions, Sidekey version and steps to reproduce. Remove network names, addresses, pairing codes and notifications from screenshots.

## Updates

Download **Sidekey.apk** from the [latest release](https://github.com/Maddex712/Sidekey/releases/latest) and install it over the existing copy. Matching signing identities let Android keep your settings. If Android reports a package conflict, check whether your existing copy was built with a different key before uninstalling. Uninstalling removes local preferences and game profiles.

If you used a Home shortcut for Recent apps, check **Button shortcuts** after updating. Sidekey chooses the first free Back gesture in the order hold, double tap, triple tap. If all three are assigned, Recent apps stays off until you choose one.

Starting with 0.13.1, Android 9 and newer use a dedicated release key. The APK includes the signing history so Android can update earlier official installs in place. Android 8 and 8.1 continue to use the original certificate. If an update fails, keep Sidekey installed and report the Android version and error message.
