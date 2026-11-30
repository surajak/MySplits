# MySplits

Split group expenses on Android. Built with Kotlin, Jetpack Compose, Room, Firebase Realtime Database, and Material 3.

## Features

- **Material 3 UI** with dynamic color on Android 12+
- **Multiple groups and members** - create and manage multiple expense groups
- **Weighted splits and multiple payers** per expense
- **Category tags** - automatic category detection from expense title (Food, Transport, Groceries, Rent, Utilities, Shopping, Entertainment, Health, Travel, General)
- **Settlement suggestions** - see who owes whom
- **PDF export** - export expense reports
- **Offline-first** with Room local database and optional online sync
- **Anonymous sign-in** via Firebase Authentication
- **Invite-code and QR-code group joining**
- **Category badges** - visual category icons on every expense
- **Auto-payer distribution** - total amount auto-distributes across selected payers
- **Expense detail view** - view payer breakdown and shared amounts per person

## Download

Get the latest release APK from **[Releases](https://github.com/surajak/MySplits/releases)**.

## Build locally

1. Clone the repository.
2. Create a Firebase project with Realtime Database and Anonymous Authentication enabled.
3. Download `google-services.json` and place it in `app/`. The file is gitignored.
4. Paste `firebase/database.rules.json` into Realtime Database > Rules and publish.
5. Open the project in Android Studio, or run `./gradlew assembleDebug`.

CI injects `google-services.json` from the `GOOGLE_SERVICES_JSON` GitHub secret. See [SECURITY.md](SECURITY.md) before changing credentials.

## Sync a group

1. Open a group and go to **Group Info**.
2. Turn on **Sync online**. The app generates a six-character join code and a private remote ID.
3. Tap **QR Code** or **Share** to send the join code.
4. Other users tap **Join** on the group list and enter the code.

Changes from any device update the other devices in real time. The join code is a bearer token; share it only with trusted people.

## Screenshots

![Expenses list](screenshots/expenses%20list.png)
![Group info](screenshots/Group%20info.png)
![Add member](screenshots/Add%20Member.png)
![Add expense](screenshots/Add%20Expenses%20single%20payee.png)
![Multiple payers](screenshots/Add%20Expenses%20multiple%20payee.png)
![Settlement](screenshots/settlement%20suggestion.png)

## Security

Read [SECURITY.md](SECURITY.md) for the credential-rotation and database-rules steps.

## License

MIT License