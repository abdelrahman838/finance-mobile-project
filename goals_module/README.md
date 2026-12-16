# Goals module

The Flutter side of MobileFinance: savings goals, embedded in the Kotlin app.

## Run it on its own

Needs Flutter 3.50.3 or newer.

```bash
cd goals_module
flutter pub get
flutter run
flutter analyze
flutter test
```

## Where code goes

| Folder | Contents |
|---|---|
| `lib/data/` | Goal models, `GoalRepository` and its implementations |
| `lib/bridge/` | (to add) MethodChannel to the Kotlin app |
| `lib/ui/screens/` | One file per screen |
| `lib/ui/widgets/` | Widgets shared between screens |
| `lib/ui/theme/` | Colors and theme matching the Kotlin app |

Import Material widgets from `package:material_ui/material_ui.dart`. This
Flutter version generates projects with that package instead of
`package:flutter/material.dart`.

Don't commit `.android/` or `.ios/`. Flutter generates them.
