# Lycanitary

Lycanitary is an optional Iris shader pack for Minecraft 1.21.1. Its source is in `shaderpack/Lycanitary/`; the pack is self-contained and adds one low-cost final-color pass. Iris is not a required mod dependency.

## First pass

- Deepens low-light caves, including the Ancient City, using the player's sampled eye light.
- Gives the End a cooler grade, lower exposure and restrained distance haze.
- Warms the Nether and gives the Kraken interior a pulsing red cast.
- Adds a four-neighbor soft glow around bright pixels. Existing emissive creature model parts and the new luminous ores can catch it.
- Exposes Low, Medium and High profiles, plus separate atmosphere sliders.

The shader does not yet isolate entity or block pixels into separate masks. Bloom is therefore shared by all bright surfaces rather than targeted at a named boss or ore. Ancient City spaces use the cave treatment, not a structure-specific switch. The extra pass uses four nearby screen samples only when glow is enabled; Low turns it off.

## Base and distribution

This first version uses original GLSL and does not bundle or modify Complementary Reimagined or Photon. Complementary's current license permits modified packs only under conditions including a retained license, visible credit and a significantly different look. Photon's license restricts redistribution of derivative packs on Modrinth and CurseForge without written permission. We can revisit either base if the pack's distribution target and license requirements are settled.

References: [Complementary source and license](https://github.com/ComplementaryDevelopment/ComplementaryReimagined), [Photon license](https://github.com/sixthsurge/photon/blob/main/LICENSE), [Iris shader documentation](https://shaders.properties/current/reference/).

## Next pass

1. Add material-aware masks for the three Lycanites ores and boss emissive surfaces.
2. Add sculk pulses and more readable path accents for the Ancient City and Kraken interior.
3. Profile Low, Medium and High in game with Iris in the End, Ancient City, Nether and Kraken dimension.
4. Package a release zip after the Iris in-game pass is clean.
