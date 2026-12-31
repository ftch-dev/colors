# <img src="docs/logo.svg" width="32" align="absmiddle" alt="ftch.dev"> playground

A real library to try [ftch.dev](https://ftch.dev) with: moving gradients for Compose Multiplatform, on Android,
iOS, desktop and the web.

![The six palettes](docs/palettes.png)

## Why it exists

You can see what ftch.dev does without a library of your own, and without an account. Add the release to an app,
switch to a pull request with other colors, and go back:

```sh
ftch add @ftch/colors
ftch add @ftch/colors:pr-2
ftch add @ftch/colors
```

The page `ftch.dev/try` shows these steps with pictures, and a daily test runs them against the real service.

> [!NOTE]
> Nothing is published yet. The package, the page and the daily test come with the first release of ftch.

## The library

```kotlin
GradientButton("Continue", onClick = { save() })
```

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

## Development

It needs Java 17 or newer.

```sh
./gradlew :sample:run
./gradlew :colors:jvmTest
```
