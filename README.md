# FIX LAG — Android Gaming Network Optimizer

**Play Smoother. Win Better.**

## Requirements for Android Studio
- **Android Studio** (Meerkat / Narwhal or newer with AGP 9.1+ support)
- **JDK 17** (configured automatically by Gradle / Android Studio)
- **Android SDK 36** (`compileSdk = 36.1`, `targetSdk = 36`, `minSdk = 24`)

## Opening & Building Locally in Android Studio
1. Clone this repository from GitHub (or download as ZIP) and open the root folder in Android Studio.
2. Let Gradle sync finish.
3. Optional — to test your personal WireGuard VPN server locally, create a `.env` file in the project root (already ignored by Git — **never commit it**) containing:
   ```properties
   WG_TEST_PRIVATE_KEY=YOUR_WIREGUARD_PRIVATE_KEY
   ```
4. Build or run on a device:
   ```bash
   ./gradlew assembleDebug
   ```
5. Run local unit tests:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```

## Project Structure
- `app/src/main/java/com/example/MainActivity.kt` — Edge-to-edge host, Navigation Compose routes, automatic `VpnService.prepare()` permission prompt on first entry, Android 13+ notification permission flow, and RTL support.
- `app/src/main/java/com/example/fixlag/vpn/FixLagVpnService.kt` — Foreground `VpnService` powered by official WireGuard `GoBackend` (`1.0.20260102`, 16 KB page-size aligned), `ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE`, split tunneling, DNS leak protection, and real handshake verification.
- `app/src/main/java/com/example/fixlag/data/` — Room database, DataStore preferences, Firestore user/server repositories, network latency monitor, Game Booster (`WifiManager.WIFI_MODE_FULL_LOW_LATENCY` + RAM readout), and Game Focus (Do Not Disturb).
- `app/src/main/java/com/example/fixlag/engine/` — Smart routing, failover hysteresis, server health monitor, traffic optimizer, and connectivity watcher.
- `app/src/main/java/com/example/fixlag/auth/` — Google Sign-In via Jetpack Credential Manager + Firebase Auth.
- `app/src/main/java/com/example/fixlag/ui/` — Material 3 Compose screens, components, theme, localization (`English` / `العربية` / `Français`), and ViewModel.

## Important Security Notes
- Never commit `.env`, `debug.keystore`, `*.jks`, or any WireGuard `PrivateKey` to GitHub.
- `google-services.json` and `firebase_applet_config.xml` connect to the Firebase project configured for this app (users should authenticate via Google Sign-In for Firestore access).
- Paid subscriptions require server-side Google Play Billing verification, and multi-user production VPN access requires a dedicated backend to provision per-user WireGuard keys.
