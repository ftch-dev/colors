# colors

Moving gradients for Compose Multiplatform: a button and a modifier. The colors drift into each other and
follow the pointer.

```kotlin
GradientButton(onClick = { save() }) {
    Text("Continue")
}
```

Any surface can have the same gradient:

```kotlin
Box(Modifier.size(320.dp, 180.dp).gradient(Palette.Ember))
```

## Palettes

`Lagoon`, `Ember`, `Meadow`, `Peony`, `Reef` and `Frost`:

```kotlin
GradientButton(onClick = {}, palette = Palette.Reef) {
    Text("Continue")
}
```

Your own one takes two or more colors:

```kotlin
val brand = Palette(0xFF17B8B0, 0xFFFFDC8C, 0xFFFF7D5C)
```

`Text` inside the button picks a color that is readable on the palette. For icons and other
content, use `contentColor`.

## Good to know

- It is made for Android 7 (API 24) and newer, the desktop, iOS and the browser (Wasm).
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
./gradlew :pictures:draw --args="$PWD/build/pictures"
```
