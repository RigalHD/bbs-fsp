**BBS FSP** is an unofficial addon for [BBS FS](https://modrinth.com/mod/bbs-fs). It lets you paint pixel art right over your films, and it loads Blockbench projects with every texture and animation they have.

> BBS FSP is not made by the authors of BBS (McHorse) or BBS FS (Wemppy). Please report its bugs [here](https://github.com/RigalHD/bbs-fsp/issues), not to them.

## Canvas clip

A camera clip that puts layers of pixel art over the film, frame by frame.

- Paint straight in the film preview, on a grid that lines up with the picture.
- Brushes: pencil, marker, gradient, dither and spray; square, circle, diamond, horizontal and vertical shapes; size, softness, opacity and density.
- Three layers out of the box: over the whole frame, behind entities, and behind blocks.
- Frames with a strip of thumbnails and a faint preview of the previous frame (onion skin).
- An eyedropper that picks any colour in BBS's menus and the preview, Alt+click to pick from the canvas, recent colours and swatches.
- The painting shows up in the world, in the preview and in the exported video.

## Graffiti form

A picture that lives in the scene like any other form: move it, turn it, parent it and animate it.

- A full-screen paint editor over the scene. The brush lands on the graffiti wherever it stands, even while you fly the camera with `F`.
- Pixel art keyframes: each keyframe is a whole drawn frame, so the graffiti can be animated frame by frame.
- Tools: brush, eraser, fill, line, rectangle, ellipse, blur, move, pipette, layers, undo and redo.
- Glowing paint with a halo. With [IRLights](https://modrinth.com/mod/irlights) installed, glowing paint also lights up the blocks and models around it.
- An "unlit" mode that ignores the world's lighting.

## Blockbench projects as BBS models

Put a `.bbmodel` (or an Animated Java `.ajblueprint`) into its own folder in `config/bbs/assets/models/`, for example `config/bbs/assets/models/train/train.bbmodel`, and it shows up in the model list.

- **Every texture of the project is its own material**, so each face shows the texture Blockbench gave it, just like in Blockbench. The textures are saved next to the model, where you can repaint or swap them.
- **The project's animations become the model's animations**: position, rotation and scale, Molang, and linear, smooth (Catmull-Rom), Bézier and step keyframes. An animation called `idle` plays by itself.
- Cubes, rotated cubes, mesh elements, box UV and per-face UV are supported.

## Requirements

- [Fabric Loader](https://fabricmc.net/) and [Fabric API](https://modrinth.com/mod/fabric-api)
- [BBS FS](https://modrinth.com/mod/bbs-fs) 2.6.x or 2.7. Each file is built for one BBS FS series, so pick the one that matches yours (the file name says which, for example `bbs-fsp-0.3.10+bbs2.7-1.21.1.jar` is for BBS FS 2.7 on Minecraft 1.21.1).

| Minecraft | BBS FS 2.6.x | BBS FS 2.7 |
|---|---|---|
| 1.20.1 | ✓ | ✓ |
| 1.20.4 | ✓ | ✓ |
| 1.21.1 | ✓ | ✓ |
| 1.21.11 | ✓ | ✓ |

Install it on the client. On a server that runs BBS FS, install it there too, so films with canvas clips and graffiti are saved with them.

## Languages

English, Русский, Українська, Deutsch, Français, Español, Português, Polski, Türkçe, Magyar, 简体中文, 繁體中文, 한국어, Tiếng Việt, ไทย, Bahasa Indonesia, العربية, اردو. The addon follows the language chosen in BBS's settings.

## Links

- Source code and bug reports: [GitHub](https://github.com/RigalHD/bbs-fsp)
- License: MIT
