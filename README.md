# colors

Moving gradients for Compose Multiplatform: a button and a modifier.

```kotlin
GradientButton(onClick = { save() }) {
    Text("Continue")
}
```

Any surface can have the same gradient:

```kotlin
Box(Modifier.size(320.dp, 180.dp).gradient(Palette.Ember))
```

## Looks

| Look | What it draws |
| --- | --- |
| `Look.Flow` | Colors that drift into each other and follow the pointer |
| `Look.Dots` | A halftone of small squares that part around the pointer |
| `Look.Edge` | A dark surface with light that runs along its border |

```kotlin
GradientButton(onClick = {}, look = Look.Dots, palette = Palette.Reef) {
    Text("Continue")
}
```

## Palettes

`Lagoon`, `Ember`, `Meadow`, `Peony`, `Reef` and `Frost`. Your own one takes two or more colors:

```kotlin
val brand = Palette(0xFF17B8B0, 0xFFFFDC8C, 0xFFFF7D5C)
```

`Text` inside the button picks a color that is readable on the palette. For other content, use `contentColor`.

## Good to know

- It runs on Android 7 (API 24) and newer, on the desktop, on iOS and in the browser (Wasm).
- It needs Compose Foundation and nothing else.
- A frame only draws. Nothing is composed or laid out again.
- It rests while nobody can see it.
- It holds still if Android, iOS or the browser asks for less motion. Java can't read that setting on macOS and Windows.

## Try it

```sh
./gradlew run
```

This opens the sample in a window. It needs Java 17 or newer.

## Work on it

```sh
./gradlew :colors:jvmTest
./gradlew :pictures:draw
```
