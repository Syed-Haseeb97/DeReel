# Unplug

Unplug is a native Android app starter. The current app is a single placeholder screen; social features and a backend are not implemented yet.

## Build

Install JDK 17 and Android SDK 37, then run:

```sh
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Release signing

Release builds use the debug signing config when `keystore.properties` is absent. To create a release key locally:

```sh
keytool -genkeypair -v -keystore unplug-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias unplug
```

Create a local, untracked `keystore.properties` file with these entries (use the passwords and alias chosen for your key):

```properties
storeFile=unplug-release.jks
storePassword=YOUR_STORE_PASSWORD
keyAlias=unplug
keyPassword=YOUR_KEY_PASSWORD
```

Keep the keystore and its passwords private. Do not commit either file.
