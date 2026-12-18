#define LYCA_ATMOSPHERE 0.78 // [0.35 0.55 0.78 0.92 1.0] Strength of the Lycanites atmosphere grading
#define LYCA_CAVE_DARKNESS 0.52 // [0.25 0.40 0.52 0.64 0.74] Deeper shadows in caves and ruins
#define LYCA_END_DARKNESS 0.42 // [0.20 0.32 0.42 0.54 0.66] Darker, colder End
#define LYCA_NETHER_DUSK 0.48 // [0.18 0.32 0.48 0.62 0.76] Warmer Nether haze
#define LYCA_KRAKEN_DREAD 0.74 // [0.25 0.45 0.62 0.74 0.88] Kraken interior dread
#define LYCA_WATER_DEPTH 0.56 // [0.20 0.38 0.56 0.72 0.88] Deeper underwater tint
#define LYCA_VIGNETTE 0.24 // [0.06 0.14 0.24 0.34 0.46] Darken screen edges

void LycaApplyWorldGrade(inout vec3 color, vec2 uv) {
    float eyeLight = float(max(eyeBrightness.x, eyeBrightness.y)) / 240.0;
    float cave = 1.0 - smoothstep(0.035, 0.46, eyeLight);
    float farHaze = smoothstep(0.90, 0.998, texture2D(depthtex0, uv).r);
    color *= 1.0 - cave * LYCA_CAVE_DARKNESS * LYCA_ATMOSPHERE;
    color = mix(color, color * vec3(0.68, 0.78, 1.08), cave * 0.28 * LYCA_ATMOSPHERE);

#ifdef LYCA_END
    float luminance = dot(color, vec3(0.2126, 0.7152, 0.0722));
    vec3 cold = mix(color, vec3(luminance) * vec3(0.62, 0.72, 1.12), 0.46 * LYCA_ATMOSPHERE);
    color = mix(cold, vec3(0.10, 0.13, 0.22), farHaze * 0.38 * LYCA_ATMOSPHERE);
    color *= 1.0 - LYCA_END_DARKNESS * LYCA_ATMOSPHERE;
#endif

#ifdef LYCA_NETHER
    color = mix(color, color * vec3(1.28, 0.72, 0.56), LYCA_NETHER_DUSK * LYCA_ATMOSPHERE);
    color = mix(color, vec3(0.27, 0.10, 0.09), farHaze * 0.18 * LYCA_ATMOSPHERE);
#endif

#ifdef LYCA_KRAKEN
    float pulse = 0.5 + 0.5 * sin(frameTimeCounter * 1.35);
    color = mix(color, color * vec3(0.56, 0.79, 0.90), LYCA_KRAKEN_DREAD * 0.46 * LYCA_ATMOSPHERE);
    color = mix(color, color * vec3(1.15, 0.48, 0.43), LYCA_KRAKEN_DREAD * (0.10 + pulse * 0.09) * LYCA_ATMOSPHERE);
#endif

    if (isEyeInWater == 1) {
        vec3 deepWater = color * vec3(0.34, 0.66, 0.94);
        color = mix(color, deepWater, LYCA_WATER_DEPTH * LYCA_ATMOSPHERE);
    }

    vec2 aspectUv = (uv - 0.5) * vec2(viewWidth / max(viewHeight, 1.0), 1.0);
    float edge = smoothstep(0.15, 0.78, length(aspectUv));
    color *= 1.0 - edge * LYCA_VIGNETTE * LYCA_ATMOSPHERE;
}
