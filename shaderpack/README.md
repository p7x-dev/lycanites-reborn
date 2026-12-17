# Lycanitary

Standalone, lightweight Iris shader pack for Minecraft 1.21.1. The GLSL is authored for this project and does not bundle Complementary or Photon files.

## Install

Zip the contents of `Lycanitary/` (so `shaders/` and `pack.mcmeta` are at the archive root), place the zip in `.minecraft/shaderpacks`, then select **Lycanitary** in Iris. Iris is optional for the mod itself and is required only to load this shader pack.

## Current effects

- Darkens low-light caves and ruins using the player's sampled eye light.
- Gives the End a cooler, darker grade and a restrained distance haze.
- Adds a warm grade to the Nether and a pulsing red cast inside `lycanitesmobs:kraken_interior`.
- Adds a small five-sample screen-space glow around bright pixels. This is a low-cost highlight, not per-entity lighting.
- Provides Low, Medium and High option profiles. Medium is the default.

## Limits

This first pass is a final-color shader. It does not yet identify Lycanites entities or ores as separate render layers, so boss rims and ore-only bloom still need a later geometry pass. Ancient City areas receive the cave treatment rather than a structure-specific override. Test the pack with Iris before shipping it as a release asset.
