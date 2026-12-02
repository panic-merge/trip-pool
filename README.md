# TripPool

TripPool is an Android app for sharing original-quality trip photos and videos directly between friends' phones. It works without internet, without accounts and without cloud storage, so nothing is compressed or lost on the way.

Built for COMP 206, Department of Computer Science and Engineering, Kathmandu University.

Team: Sankalpa Adhikari, Sauhard Bajracharya, Dilasha Baral, Shayuna Basnet, Anshu Bhandari.

## The problem

After a trip, everyone has part of the photos. Sending them through chat apps shrinks the quality, and cloud albums need internet, accounts and storage space. TripPool lets friends who are physically together swap the full-quality originals phone to phone.

## How it works

1. One person creates a trip. The app shows a QR code and a text join code.
2. Friends join in person by scanning the QR code or typing the code.
3. Each person picks the photos and videos they want to share.
4. When two phones are near each other, they check that both belong to the same trip, compare their file lists, and send only the files the other phone is missing. Large files are sent in chunks and can resume if the connection drops.
5. Every received file is checked with SHA-256 to make sure it arrived intact, then saved to the phone's gallery (Pictures/TripPool and Movies/TripPool). One gallery inside the app shows everything in the trip.

## Features

Core:
- Create and join a trip with a QR code or text code
- Pick photos and videos to share
- Find nearby friends over Google Nearby Connections
- Trip membership check using HMAC, so only people who joined can sync
- Compare file lists and transfer only missing originals
- Resumable chunked transfer with SHA-256 verification
- Save received files to the gallery with MediaStore
- One combined gallery for the whole trip
- Foreground service so syncing continues while the app is in the background

Planned if time allows:
- Share by date range
- Auto-share new photos
- Automatic retry of interrupted syncs

Not included: internet sync, iOS, cloud storage, editing, removing members.

## Tech stack

- Kotlin and Jetpack Compose (Material 3)
- Navigation Compose, MVVM, Coroutines and Flow
- Hilt for dependency injection
- Room and DataStore for local storage
- Google Nearby Connections for phone-to-phone transfer
- CameraX and ML Kit to scan QR codes, ZXing to create them
- Coil for images
- kotlinx.serialization and WorkManager

Minimum Android version is 10 (API 29). Google Play Services is required. The wireless features need two or more real phones, since emulators cannot test them.

## Architecture

The app uses a layered structure: UI (Compose screens and view models), domain (plain Kotlin logic for trips, crypto, protocol and sync), data (Room, MediaStore, secure storage) and transport (Nearby Connections). The domain layer has no Android code, so it can be unit tested on a normal JVM.

## Security

- The QR code or join code carries a secret shared in person. Anyone who sees it can join, so it should be shared only with people on the trip.
- No media is sent until both phones pass the HMAC check.
- The trip secret is stored encrypted with an Android Keystore key.
- Everything received from another phone is validated before it is used.
- The app does not request the INTERNET permission.

## Building

Open the project in Android Studio, or use the command line:

```
./gradlew testDebugUnitTest
./gradlew assembleDebug
./gradlew installDebug
```

On Windows, use `gradlew.bat` instead of `./gradlew`.

## Status

The project is in early development. The project setup and app theme are done, and the sharing features are being built.
