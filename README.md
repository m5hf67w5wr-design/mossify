# Mossify

A small Fabric mod for Minecraft 26.4 that gradually weathers common cobblestone and stone-brick building blocks into their vanilla mossy variants.

## What it changes

- Cobblestone -> Mossy Cobblestone
- Cobblestone Wall -> Mossy Cobblestone Wall
- Stone Bricks -> Mossy Stone Bricks
- Stone Brick Stairs -> Mossy Stone Brick Stairs
- Stone Brick Slab -> Mossy Stone Brick Slab
- Stone Brick Wall -> Mossy Stone Brick Wall

Rain, nearby water, and nearby moss/mossy blocks increase the chance of weathering.

## Requirements

- Minecraft 26.4
- Fabric Loader 0.20.1+
- Fabric API 0.169.4+26.4
- Java 25

## GitHub build

The included GitHub Actions workflow builds with Java 25 and Gradle 9.8.2.

After the repository is pushed to GitHub, open the repository's **Actions** tab, choose **Build Mossify**, and run the workflow if it has not already started automatically. When it finishes, download the artifact named `Mossify-1.0.1-Minecraft-26.4-Fabric`.

Inside the downloaded artifact is `mossify-1.0.1.jar`. Put that jar in the `mods` folder of your Minecraft 26.4 Fabric instance, together with Fabric API.

## Local build

With Java 25 and Gradle 9.8.2 installed:

    gradle build

The mod jar will be created at:

    build/libs/mossify-1.0.1.jar
