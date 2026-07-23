# mecon-components

Shared Compose Desktop components for Mecon-family applications.

The repository currently owns the piano keyboard used by both:

- `rhody/ui` — the playable instrument keyboard dock.
- `music-theory-frontend` — the keyboard attached to the piano roll.

Both consumers use a Gradle composite build, so local edits here are compiled
directly into each application. There is no copied source to keep in sync.

## Coordinates

```kotlin
implementation("com.mecon:mecon-components")
```

For local development, add this repository with `includeBuild(...)` in the
consumer's `settings.gradle.kts`. The build can also be published to Maven Local:

```powershell
gradle publishToMavenLocal
```

## Components

- `Keyboard` — complete playable dock with range strip and performance wheels.
- `PianoRollKeyboard` — scrollable/zoomable keybed for a Canvas piano roll.
- `PianoKeyboardColors` — the shared keyboard palette.
