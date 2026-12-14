# Changelog

## 0.4.0

- NeoForge 1.21.1 build (BBS FS 2.7).
- References: right click in the replay editor's viewport → "Add reference" places a picture, GIF or video from the new `assets/reference` folder in the scene. It can stand where it is, in front of a chosen model or behind it (in steps), and is only seen while the replays are edited: never in the camera editor, the render or the export.
- Graffiti: depth binding puts the picture in front of or behind a chosen model, in steps, so it doesn't cover every model in the scene.
- Graffiti: blur, glow and light set in the paint editor apply only to what is painted after the change; earlier strokes keep theirs (each such layer is marked "fx").
- Graffiti light: light comes from the painted pixels themselves (light detail and softness), the world around it is lit more evenly, and light can fall on everything, only blocks or only models.
- Graffiti light types: normal, foggy, negative, cartoon (comic) and blurring.
- Glowing paint in BBS's texture editor: "Glowing layer" in the add-layer menu, or "Make glowing" in a layer's context menu. Saving `skin.png` also writes `skin_glow.png`, and a model wearing the texture shows that paint at full brightness in the dark.
- Curve clip: sky and weather channels next to the time of day: sun angle (X rotation), the moon instead of the sun, moon phase, sky, sun and moon colours, and new weather besides BBS's own rain: storm, snow, fog, blizzard and sandstorm.

## 0.3.10

- New icon: the BBS FSP graffiti logo.

## 0.3.9

- The mod now has an icon, its author and links to its source code and bug tracker (shown in Mod Menu).

## 0.3.8

- Minecraft 1.21.1 support (BBS FS 2.6.x and 2.7).

## 0.3.7

- Minecraft 1.20.1 build for BBS FS 2.6.x.

## 0.3.6

- Minecraft 1.20.1 support (BBS FS 2.7).

## 0.3.5

- Animations of Blockbench and Animated Java projects become the model's animations: position, rotation and scale, Molang, linear, Catmull-Rom, Bézier and step keyframes. An animation called `idle` plays by itself.

## 0.3.4

- Blockbench projects (`.bbmodel`, Animated Java `.ajblueprint`) load as BBS models, with every texture of the project as its own material.

## 0.3.3

- Graffiti: an "unlit" mode that ignores the world's lighting.
- Graffiti: pixel art can be copied with its pixels.
- Graffiti: animated graffiti stays within its bounds.

## Earlier

- Canvas clip: pixel art layers painted over films, with brushes, eyedropper, layers and frames.
- Graffiti form with its paint editor, pixel art keyframes and glowing paint.
