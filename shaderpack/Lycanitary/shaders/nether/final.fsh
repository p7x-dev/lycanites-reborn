#version 120

#define LYCA_NETHER
#define CAVE_DARKNESS 0.34 // [0.0 0.12 0.22 0.34 0.42 0.52] Deepen low-light caves and ancient ruins
#define SOFT_BLOOM 0.18 // [0.0 0.10 0.18 0.26 0.34] Small halo around bright pixels
#define WATER_TINT 0.24 // [0.0 0.12 0.24 0.36 0.48] Underwater color grading
#define VIGNETTE 0.12 // [0.0 0.06 0.12 0.18 0.24] Cinematic edge shading
#define END_DARKNESS 0.34 // [0.12 0.24 0.34 0.44 0.54] Reduce the flat brightness of the End
#define NETHER_DUSK 0.20 // [0.0 0.10 0.20 0.30 0.40] Add a warmer Nether grade
#define KRAKEN_DREAD 0.36 // [0.12 0.24 0.36 0.48 0.60] Darken and warm the Kraken interior

#include "/lib/grade.glsl"
