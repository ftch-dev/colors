# playground

`colors` is a small Compose Multiplatform library with moving gradients: a button and a modifier. They follow
the pointer and run on Android, iOS, desktop and the web.

```kotlin
GradientButton("Continue", onClick = { save() })
```

## Usage

A button with your own content, such as an icon:

```kotlin
GradientButton(onClick = { save() }, palette = Palette.Ember) {
    Icon(Icons.Default.Check, contentDescription = null, tint = Palette.Ember.contentColor)
    Text("Save", color = Palette.Ember.contentColor)
}
```

The same gradient on anything else:

```kotlin
Box(Modifier.size(320.dp, 180.dp).gradient(Palette.Reef, RoundedCornerShape(16.dp)))
```

There are six palettes: `Lagoon`, `Ember`, `Meadow`, `Peony`, `Reef` and `Frost`. Your own takes two or more
colors:

```kotlin
val Harbor = Palette(0xFF2C7DFF, 0xFF2CE0C8, 0xFFE6FBD0)
```

## Accessibility

- Text has a contrast of at least 4.5:1 on all six palettes.
- The keyboard shows a focus ring.
- The gradient stands still if the system asks for less motion. Java can't read that setting on macOS and Windows.

## Project structure

| Folder | Content |
| --- | --- |
| `colors` | The library. Its public API is in `dev.ftch.colors`, everything else in `dev.ftch.colors.internal`. |
| `sample` | A desktop app that uses it. |

## Development

It needs Java 17 or newer.

```sh
./gradlew :sample:run
./gradlew :colors:jvmTest
```
