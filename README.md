# Mossify

A lightweight Fabric mod for Minecraft 26.4 that makes stone builds age naturally over time.

## v1.2.0 features

- Moss weathering uses the original v1.0.1 speed by default.
- Cobblestone and stone-brick variants can become mossy.
- Stone Bricks can independently become Cracked Stone Bricks.
- Cracking is not a prerequisite for moss. A normal stone brick can become mossy directly, or it can crack first and later become mossy.
- Vines can occasionally appear on suitable exposed vertical faces.
- Moss, cracking, and vines can each be enabled/disabled and sped up/slowed down independently.

## Configuration

After launching the game once with Mossify v1.2.0, edit:

`config/mossify.properties`

Default values:

```
enableMoss=true
mossSpeedMultiplier=1.0
enableCracking=true
crackSpeedMultiplier=1.0
enableVines=true
vineSpeedMultiplier=1.0
```

For each speed multiplier:
- `1.0` = default speed
- `0.5` = half speed
- `2.0` = double speed
- `0.0` = effectively disabled

Restart Minecraft after editing the config.

## Requirements

- Minecraft 26.4
- Fabric Loader 0.20.1+
- Fabric API 0.169.4+26.4
- Java 25
