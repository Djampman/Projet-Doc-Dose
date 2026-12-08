# Doc&Dose

An offline Android university project for Malek Ghozzi and Akram Loussaif, TP6 / LGLSI3. The starter opens two French sections and creates the local database. The add buttons open starter screens. Data entry, lists and stock transactions are the team's feature work.

## Start here

1. Open **this directory** in Android Studio (the one containing `settings.gradle.kts`). Let Gradle sync. Use Studio’s bundled JDK and install Android SDK Platform 37 if prompted. The first sync on a new computer may need Internet.
2. Select an emulator or device running API 24 or later. Run **app**. Switch between **Médicaments** and **Rendez-vous**, open each add screen and return using Back.
3. From this directory in PowerShell, build with `.\gradlew.bat assembleDebug`. If the terminal selects a different or missing JDK, set `$env:JAVA_HOME` to your Android Studio installation's `jbr` directory. The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`.
4. Follow the [team guide](docs/Team-guide.pdf) for GitHub setup, an equal-effort roadmap, database conventions, tests and submission. The [original brief](docs/Cahier-des-charges.pdf) is in French. Akram can copy the [teammate prompt](docs/Akram-prompt.txt) after accepting the invite and cloning.

## Six-week roadmap

| Week | Malek | Akram | Exit check |
| --- | --- | --- | --- |
| 1 | Establish main and private remote, invite Akram, map the seven rules | Accept, clone, run, turn the brief into acceptance cases | Both can run the same starter commit |
| 2 | Sketch Dose rows and form, review schema and stock transitions | Sketch Doc rows and form, agree date/time representation and sample data | One agreed schema and a sketch for each module |
| 3 | Implement medication add, today list, edit, delete and restock | Implement appointment add, validation and upcoming list | One working add-to-list flow per person |
| 4 | Implement confirm, undo, low-stock alert and guard insufficient stock | Finish appointment edit/delete, handle edge cases and verify ordering | Feature PRs reviewed and merged |
| 5 | Integrate Dose, review Doc, fix transaction or refresh defects | Run cross-module checks, review Dose, fix Doc defects | Offline and restart walkthrough passes |
| 6 | Build and install the submission APK, rehearse Dose | Finish illustrated user guide and test record, rehearse Doc | Both sign off on the source, APK, original brief and user guide |

## File ownership

- **Malek** owns `tn.docanddose.dose`, `dose_*.xml`, shared `MainActivity`, `data/AppDatabase.java` and build settings.
- **Akram** owns `tn.docanddose.doc`, `doc_*.xml`, acceptance records and the illustrated end-user guide.
- Both review changes to shared files. The home screen calls the selected section's `refresh()` on selection and on resume. Each form can return with `finish()`. The table definitions live in one helper. Keep column names aligned with the guide.

## First two branches

Malek starts `feature/dose-add-list`. Akram starts `feature/doc-add-list`. Each person branches from updated `main`, commits a small working feature, pushes their branch, and opens a pull request. The teammate builds and reviews before merge. Use fictional records in screenshots and tests.
