# ShelfWise — Library Manager

A lightweight Android library-management app built with **Java, XML layouts, SQLite, and AndroidX DrawerLayout**. It is designed as a semester project demonstrating common Android UI, navigation, and local-storage concepts without a backend.

## Features

- Local sign-up and login with salted PBKDF2 password hashes.
- Personal book collection stored in SQLite; a sample collection is created for each new account.
- Available and borrowed books shown in separate tabs using `ListView` and a custom adapter.
- Add and edit books; long-press a row for the context menu, or use its popup menu for edit, delete, and borrow/return actions.
- Options menu and side navigation drawer provide Home, About, Settings, and Logout.
- Settings can sort the collection alphabetically.
- Local session preference keeps the signed-in user logged in between launches.

## Open in Android Studio

1. Clone this repository and open its root directory in Android Studio.
2. Allow Gradle sync to download the Android Gradle Plugin and AndroidX DrawerLayout dependency.
3. Use a device or emulator with Android 6.0 (API 23) or newer, then run the `app` configuration.
4. Create an account on the welcome screen and sign in to explore the seeded collection.

The project targets Android API 35 and uses Java 11. No external service or account is required.

## Project structure

```text
app/src/main/java/com/example/shelfwise/   Activities, SQLite helper, model, adapter
app/src/main/res/layout/                  XML screens and book row
app/src/main/res/values/                  App strings, colors, theme
```

## Storage and privacy note

All account and book data stays in the app's local SQLite database. This is a classroom demonstration, not production authentication: anyone with device-level access to the app data may be able to inspect it. Use a unique password and do not enter a real or reused credential.

## Repository

https://github.com/syedrazi0033-creator/library-management-android
