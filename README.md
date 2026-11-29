# Folio

An offline Android wallet for bank details. Save the account title, number, and optional Pakistani IBAN once, then copy individual fields or share the full details through WhatsApp.

**Developed by Azhan Masood.** Tested on a Samsung Galaxy S24 Ultra running Android 17.

[Download the signed APK](https://github.com/AzhanXOXO/folio-android/releases/download/v1.0.0/Folio.apk)

## Using Folio

1. Swipe the welcome slider to open your wallet.
2. Tap **Add account**, select the provider, and enter your account details.
3. Choose **Copy details** or **WhatsApp**. In WhatsApp, select the recipient and review the message before sending.

Folio supports Easypaisa, JazzCash, UBL, Meezan Bank, HBL, SadaPay, and NayaPay. You can save multiple accounts, feature a frequently used account, and switch between light and pitch-black themes.

## Project structure

| Path | Contents |
| --- | --- |
| `app/src/main/java/pk/azhanmasood/folio/MainActivity.java` | Android activity, encrypted storage, clipboard, and share intents |
| `app/src/main/assets/` | HTML, CSS, JavaScript, typeface, and provider artwork |
| `app/src/main/res/` | Android theme and launcher icon |

Account records are encrypted with AES-GCM using a key held in Android Keystore. The app requires no internet permission. Bank details leave the app when you copy them or choose a sharing destination.

## Build a development APK

Open the project in Android Studio with Android SDK Platform 37 installed, then run the **app** configuration. From a terminal with a full JDK 17 or newer and the Android SDK configured, run the Gradle wrapper.

```sh
./gradlew assembleDebug
```

On Windows, run `gradlew.bat assembleDebug`. The development APK is created at `app/build/outputs/apk/debug/app-debug.apk` and installs alongside the release as `pk.azhanmasood.folio.debug`.

## Credits

Provider names and marks belong to their respective owners. DM Sans is distributed under the SIL Open Font License included in [FONT-LICENSE.txt](app/src/main/assets/FONT-LICENSE.txt).
