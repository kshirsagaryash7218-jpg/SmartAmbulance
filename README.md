# Smart Ambulance

Smart Ambulance is an Android application prototype for coordinating ambulance
location, hospital routing, and nearby-vehicle alerts. It provides separate
workflows for ambulance teams and drivers.

> **Notice:** This project is a prototype for demonstration and development.
> It is not a certified emergency-response system and must not be used to
> dispatch or coordinate real emergency services.

## Features

- Register and sign in as an ambulance team or a vehicle driver.
- Show ambulance location on a Google Map and send location updates to a
  backend service.
- Request the fastest nearby hospital and display a route to it.
- Let a driver monitor vehicle location in the background using a foreground
  location service.
- Check vehicle location and direction with the backend and show an alert when
  an ambulance is approaching.

## Technology

- Kotlin and Jetpack Compose
- Firebase Authentication and Cloud Firestore
- Google Maps Compose and Google Play location services
- Retrofit for communication with the backend REST API
- Gradle Kotlin DSL

## Requirements

- Android Studio with the Android SDK required by this project
- A Java Development Kit compatible with the project's Android Gradle Plugin
- A Google Maps API key
- A Firebase project configured for Android
- The companion backend API running and reachable from the device or emulator

The app's minimum Android version is API 29 (Android 10).

## Setup

1. Clone this repository and open its folder in Android Studio.
2. In the Firebase console, create or select a Firebase project, add an Android
   app with application ID `com.smartambulance.app`, and enable the Firebase
   services used by the app. Download its `google-services.json` file into the
   `app/` directory.
3. Add your Google Maps key to the root `local.properties` file:

   ```properties
   MAPS_API_KEY=YOUR_GOOGLE_MAPS_API_KEY
   ```

   Android Studio normally creates `local.properties` for the local SDK path;
   add the Maps key there without removing that SDK setting.
4. Configure the backend URL in
   [`RetrofitClient.kt`](app/src/main/java/com/smartambulance/app/RetrofitClient.kt).
   The URL must point to a reachable backend and end with `/`. For an Android
   emulator connecting to a backend on the development computer, use the
   emulator's host address (commonly `10.0.2.2`) and the backend port. A physical
   phone must use an address it can reach on the network.
5. Sync the project with Gradle in Android Studio, then run the `app`
   configuration on an Android device or emulator. Grant location and
   notification permissions when prompted.

The Firebase configuration and local Maps key are intentionally excluded from
Git by `.gitignore`. Do not commit credentials or unrestricted API keys.

## Backend API

The Android client currently expects these endpoints:

| Method | Path | Purpose |
| --- | --- | --- |
| `POST` | `/ambulance/location` | Send ambulance location, speed, heading, and emergency status |
| `POST` | `/vehicle/check` | Check whether a vehicle should receive an ambulance alert |
| `GET` | `/hospitals/fastest` | Find the fastest nearby hospital |
| `GET` | `/route` | Retrieve route geometry between two coordinates |

These endpoints are implemented by a separate backend, which is not included in
this repository. Make sure its request and response formats match the Android
models in `app/src/main/java/com/smartambulance/app/ApiModels.kt`.

## Build and test

From the project root in PowerShell:

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat test
```

## Configuration and security notes

- The backend URL is currently set in the Android source rather than loaded
  from a build setting. Change it for your environment before running the app.
- The manifest currently permits cleartext HTTP traffic for development.
  Configure HTTPS and review network security before any production use.
- Restrict the Google Maps key to the required Android app and APIs.
- This application handles location data. Use test data and obtain appropriate
  consent when evaluating it.
