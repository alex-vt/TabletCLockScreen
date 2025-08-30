# Tablet CLock Screen

Clock "mini-app" for Android 13. Shows a full-screen 24h clock and weather when the device is locked and connected to power.

Features:
- Full-screen clock shows up when device is locked and connected to power
- Hides when unlocked or disconnected from power
- Auto-restart
- Weather: current temperature °C on the top left
- Weather: rain/snow icon if any now
- Weather: if no rain/snow now, but expected within 3 hours, then that's shown on the top right

<img src="example.png" width=400/>

## Build & install

### Requirements

* Java
* Android SDK

### Configure

#### Weather API setup (optional):

* Create, or put lines to `secrets.properties` in the project's root folder:

```
OPEN_WEATHER_MAP_API_KEY=<OpenWeatherMap API key>
WEATHER_LATITUDE=<latitude>
WEATHER_LONGITUDE=<longitude>
```

> For OpenWeatherMap API key info, see https://openweathermap.org/api

_If weather isn't configured, it will simply not be retrieved and shown. It will also not show if cannot connect to the weather provider._

#### App signing setup

* Put your `keystore.jks` to the project's root folder for signing the app.
* Create, or put lines to `secrets.properties` in the project's root folder with `keystore.jks` credentials:

```
SIGNING_KEYSTORE_LOCATION=keystore.jks
SIGNING_KEYSTORE_PASSWORD=<password>
SIGNING_KEY_ALIAS=<alias>
SIGNING_KEY_PASSWORD=<password>
```

_If signing isn't configured, you can still build the app with `./gradlew app:assembleDebug`._


### Install on ADB connected device:

```
./gradlew app:installRelease
```

### Build installable APK:

```
./gradlew app:assembleRelease
```

Then install `app/build/outputs/apk/release/app-release.apk` on Android device.

### App settings

* In the "App info" system settings for the app, check the "Appear on top" permission for the app to be able to show automatically.
* Start the app at least once to enable its further automatic operation.

## License

[MIT](LICENSE) license
