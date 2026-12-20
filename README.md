# My Kitchen - Android Recipe Book

An academic Android application for managing personal recipes, developed as part of an Android development course at Holon Institute of Technology (HIT).

The app has a Hebrew user interface and works locally without a Firebase account.

## Features

- Create, edit and organize recipes by category.
- Save favorites, recipe links and photos.
- Match recipes against available ingredients and view missing ingredients.
- Open web searches in a browser and save recipe links manually.
- Store recipes locally in SQLite.
- Optional Firebase email/password authentication and cloud backup/restore via HTTPS REST APIs.

## Technologies

- Java 17 and Android SDK
- XML layouts and native Android UI
- SQLite
- Firebase Authentication and Realtime Database (REST APIs)
- Gradle 8.9 / Android Gradle Plugin 8.7.3

## Getting started

1. Open the repository folder in Android Studio.
2. Install Android SDK Platform 35 and select JDK 17 for Gradle.
3. Sync the Gradle project.
4. Run the app on an Android emulator or device with Android 8.0 (API 26) or later.

The local recipe features do not require cloud configuration.

## Optional cloud backup

Create your own Firebase project, enable Email/Password Authentication and create a Realtime Database in locked mode. Apply the per-user access rules in `firebase/database.rules.json`. In the app's account and backup screen, enter your Firebase Web API key and HTTPS database URL, then create or sign in to your own account.

The original test project's connection settings are intentionally not included.

## Project structure

- `app/src/main/java/com/maor/recipebook/` - application logic, models, storage and cloud client.
- `app/src/main/res/` - Android layouts, strings and styles.
- `firebase/database.rules.json` - per-user database access rules.
- `tests/IngredientMatcherTest.java` - standalone ingredient matching tests.

## Known limitations

Ingredient matching uses normalized exact names, not synonyms or quantities. Web search opens the browser; recipe links are saved manually. Cloud backups are manual and do not include image files. Local recipes are shared across accounts on the same device. The app is an academic project, not a production service.
