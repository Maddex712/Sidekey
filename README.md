<p align="center">
  <img src="docs/sidekey.svg" width="96" alt="Sidekey icon">
</p>

<h1 align="center">Sidekey</h1>

<p align="center">Double-tap Back to adjust brightness, volume, cooling and performance while you play on an Android handheld.</p>

<p align="center">
  <a href="https://github.com/Maddex712/Sidekey/stargazers"><img src="https://img.shields.io/github/stars/Maddex712/Sidekey?label=Stars&amp;logo=github" alt="Stars"></a>
  <a href="https://github.com/Maddex712/Sidekey/releases"><img src="https://img.shields.io/github/downloads/Maddex712/Sidekey/total?label=Downloads&amp;color=brightgreen" alt="Downloads"></a>
  <a href="https://github.com/Maddex712/Sidekey/releases/latest"><img src="https://img.shields.io/github/v/release/Maddex712/Sidekey?label=Release" alt="Latest release"></a>
</p>

<p align="center">
  <a href="https://github.com/Maddex712/Sidekey/releases/latest/download/Sidekey.apk"><img src="https://img.shields.io/badge/Download-Sidekey-008CFF?style=for-the-badge" alt="Download Sidekey APK"></a>
  <a href="https://discord.gg/vTEKP8wpQm"><img src="https://img.shields.io/badge/Discord-Join%20us-5865F2?style=for-the-badge&amp;logo=discord&amp;logoColor=white" alt="Join the WiiDS Discord"></a>
  <a href="https://buymeacoffee.com/maddex712"><img src="https://img.shields.io/badge/Buy%20Me%20a%20Coffee-Maddex712-FFDD00?style=for-the-badge&amp;logo=buymeacoffee&amp;logoColor=black" alt="Buy Me a Coffee"></a>
</p>

<p align="center">
  <a href="#get-started">Quick start</a> ·
  <a href="#controls">Controls</a> ·
  <a href="docs/GUIDE.md">Setup guide</a> ·
  <a href="https://github.com/Maddex712/Sidekey/releases/latest">Release notes</a>
</p>

<div align="center">

Android 8+ &nbsp; · &nbsp; Touch and controller &nbsp; · &nbsp; Built for AYN Thor and Odin 3

<img src="docs/sidekey.gif" width="960" alt="Sidekey on Odin 3. The right-hand panel opens Hardware, moves through performance, fan and refresh rate, then shows Tools.">

<sub>The live panel over Sidekey’s built-in walkthrough on an Odin 3. <a href="controls.png">View a still image</a></sub>

</div>

Sidekey puts brightness, media volume, cooling, performance presets and wireless devices in a panel over your game. Use the D-pad and face buttons, or reach over and drag a slider. Hold Home to switch apps.

## Get started

1. [Download Sidekey.apk](https://github.com/Maddex712/Sidekey/releases/latest/download/Sidekey.apk) on your handheld, install it and open **Sidekey**. If Android asks, allow installs from the browser or file manager you used.
2. Follow the walkthrough. Try dimming the mountain scene with the practice slider. Your screen brightness stays the same.
3. Choose **Open Accessibility** and enable **Sidekey**. Back in the app, choose **Open live panel** or double-tap the physical Back button. You can revisit these steps under **Walkthrough**.
4. Choose **Brightness access** if you want to change screen brightness. For fan modes, performance and refresh rate, follow the [Shizuku setup](docs/GUIDE.md#shizuku).

**Start with just the shortcut.** Opening the panel, adjusting media volume and using Recent apps work without Shizuku. Hardware controls depend on the device and firmware. The game can keep running while the panel is open.

## Controls

| Button | Default action |
| --- | --- |
| Double-tap **Back** | Open Sidekey |
| Hold **Home** | Show Android’s Recent apps |
| ↑ / ↓ | Move between controls |
| ← / → | Adjust a slider or change a setting |
| **A** | Select a row or cycle a hardware setting |
| **B** or **Back** | Go back one page, or close the main panel |
| Tap **×** or outside the panel | Close from any page |

In the app, open **Button shortcuts** to use a hold, double tap, triple tap or Home + Back. **More actions** adds shortcuts for screenshots, recording, app switching and mute. [See gesture timing and single-press behavior](docs/GUIDE.md#button-shortcuts).

## Set up a game

<p align="center">
  <img src="hardware.png" width="30%" alt="Hardware controls with High performance, Smart cooling and 120 Hz selected">
  &nbsp;
  <img src="tuning.png" width="30%" alt="Four imported ClusterTune profiles and the active CPU limits">
  &nbsp;
  <img src="tools.png" width="30%" alt="Tools menu with Monitor, Game profile, app switching, capture and mute">
</p>

1. With the game in front, open **Hardware**. Choose a performance mode, set the refresh rate, then pick **Quiet**, **Smart** or **Sport**. Set the fan last because changing performance can also change cooling.
2. If you use [ClusterTune](https://github.com/AurelioB/ClusterTune), import your presets and pick one in the **ClusterTune** row. The profile names in the screenshot are examples.
3. Open **Tools → Game profile**. Check the app name and save the settings. Sidekey reapplies the performance mode, fan mode and recognized ClusterTune preset when the app returns to the foreground.

Refresh rate stays separate. **Settings remain in effect after you leave the game.** [Manage saved profiles](docs/GUIDE.md#game-profiles)

## While you play

| Open | What you can do |
| --- | --- |
| **Tools → Monitor** | Check presented FPS, CPU and battery temperatures, battery power and estimated runtime. Choose **Show during play** to pin the readout. |
| **Connections** | Browse saved and nearby Wi-Fi networks, enter a password, or find and pair Bluetooth devices. Power switches are separate. |
| **Tools → Switch apps** | Bring a running app forward or open Android’s overview. |
| **Tools → Screenshot** | Close the panel and capture the screen. |
| **Tools → Screen recording** | Save up to three minutes of silent video in `Movies/Sidekey`. Reopen Tools to stop early. |
| **Tools → Mute** | Silence or restore media sound. |

## Make it yours

<p align="center">
  <img src="buttons.png" width="46%" alt="Choosing between Back and Home gestures">
  &nbsp;
  <img src="colors.png" width="46%" alt="Separate swatches for the panel, buttons and icons with hue and intensity sliders">
</p>

**Appearance → Panel layout** lets you move a favorite control to the top, reorder rows and hide the ones you rarely use. Hidden controls stay accessible in Tools.

**Appearance → Colors** gives the panel, buttons and icons independent colors. For clear dark glass with purple controls and white icons, choose **Reset colors**. To fine-tune one row, tap its label or press **A**, then adjust hue and intensity.

## Help and project links

- [Setup, permissions and privacy](docs/GUIDE.md#access-and-privacy) · [Troubleshooting](docs/GUIDE.md#troubleshooting) · [Updating](docs/GUIDE.md#updates)
- [Report a problem](https://github.com/Maddex712/Sidekey/issues/new?template=bug.yml) · [Build from source](BUILDING.md) · [Third-party notices](docs/NOTICES.md)

Sidekey is an independent project by [Maddex712](https://github.com/Maddex712). Thanks to the developers of [Shizuku](https://shizuku.rikka.app/) and [ClusterTune](https://github.com/AurelioB/ClusterTune).
