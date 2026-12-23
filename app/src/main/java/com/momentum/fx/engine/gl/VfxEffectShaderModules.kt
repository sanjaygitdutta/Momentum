package com.momentum.fx.engine.gl

/**
 * Modular per-effect GLSL ES 3.00 shader library (all 37 VFX engines).
 * Compiling only activeEffectIds shrinks fragment shaders 8x-12x (~220 lines vs ~2,180 lines),
 * eliminating PowerVR GE8320 / Mali shader-compiler ANR hangs on Moto E32 & mid-range Android GPUs.
 */
internal object VfxEffectShaderModules {

    val functionsById: Map<Int, String> = mapOf(
        0 to """
// 0: Hollywood Cinema Fire Engine v2 — Filamentary Curl-Noise Plasma, Semi-Transparent Gas, 22 Streaked Embers,
//    Full-Body Silhouette Inferno & Full-Scene Background Wall of Fire!
FireballSample fxPalmFireballPhysical(
    vec2 p,
    float t,
    vec3 col,
    vec3 col2,
    vec2 gravityDir,
    vec2 handVel,
    float ignition
) {
    FireballSample res;
    res.fireRgb = vec3(0.0);
    res.smokeRgb = vec3(0.0);
    res.smokeAlpha = 0.0;
    res.flameAlpha = 0.0;
    res.bloomMask = 0.0;

    // Coherent multi-frequency firelight flicker (13Hz + 23Hz + 6.5Hz) shared by core & 3D room/finger relighting
    float flicker = 0.87 + 0.10 * sin(t * 13.7) + 0.07 * sin(t * 23.3 + 1.4) + 0.05 * cos(t * 6.5);
    res.flicker = flicker;

    float ign = clamp(ignition, 0.36, 1.35);

    // Align flame coordinate frame to oppose real Earth gravity (-uGravity = UP toward real sky!)
    vec2 downDir = (length(gravityDir) > 0.001) ? normalize(gravityDir) : vec2(0.0, 1.0);
    vec2 upDir = -downDir;
    vec2 rightDir = vec2(-upDir.y, upDir.x);

    // Project pixel into gravity frame: gx = horizontal across palm, gy = vertical height ABOVE palm
    float gx = dot(p, rightDir);
    float gy = dot(p, upDir);

    // 60FPS GPU Early-Exit Bounding Box: skips ~86% of empty screen pixels instantaneously!
    if (abs(gx) > 0.48 || gy < -0.24 || gy > 0.88) {
        return res;
    }

    // Aerodynamic wind/inertia bend opposite real 2D hand velocity (whips flame tips when waving hand!)
    float velRight = dot(handVel, rightDir);
    float velUp = dot(handVel, upDir);
    float heightAboveBase = max(gy + 0.08, 0.0);
    float bend = clamp(velRight, -1.8, 1.8) * 0.25 * (heightAboveBase * heightAboveBase * 3.8 + heightAboveBase * 0.72);
    gx += bend;
    float heightStretch = clamp(1.0 - velUp * 0.14, 0.78, 1.30) * mix(0.64, 1.16, clamp((ign - 0.35) / 0.85, 0.0, 1.0));

    vec2 fp = vec2(gx, gy / max(heightStretch, 0.55));

    // === 1. MULTI-SCALE FILAMENTARY CURL-NOISE PLASMA (NO FLAT WHITE BLOB!) ===
    float temperature = 0.0;
    float flameDensity = 0.0;
    float heartDist = 1.0;
    vec3 fireEmit = vec3(0.0);

    if (abs(fp.x) < 0.32 && fp.y > -0.18 && fp.y < 0.58) {
        vec2 scrollSlow = vec2(0.0, -t * 3.10);
        vec2 scrollFast = vec2(sin(t * 1.9) * 0.42, -t * 6.35);

        vec2 curl1 = curlNoise(fp * 4.8 + scrollSlow);
        vec2 curl2 = curlNoise(fp * 10.6 + curl1 * 0.44 + scrollFast);

        float riseFactor = smoothstep(-0.07, 0.34, fp.y);
        vec2 advected = fp + curl1 * (0.044 + 0.098 * riseFactor) + curl2 * (0.018 + 0.044 * riseFactor);

        // Tapered organic silhouette with turbulent licking upper tongues
        float verticalMask = smoothstep(-0.12, -0.015, advected.y) * smoothstep(0.46, 0.01, advected.y);
        float taperWidth = mix(0.118, 0.016, smoothstep(-0.06, 0.39, advected.y)) * (0.86 + 0.22 * ign);
        float radialDist = abs(advected.x) / max(taperWidth, 0.008);

        // High-frequency ridged filaments carve REAL darker orange/crimson pockets INSIDE the fire!
        float turbA = fbm(advected * vec2(7.8, 5.4) + vec2(0.0, -t * 4.7));
        float turbB = fbm2(advected * vec2(17.5, 12.2) + curl1 * 0.62 + vec2(0.0, -t * 8.4));
        float turbFine = noise2D(advected * vec2(32.0, 22.0) + curl2 * 0.8 + vec2(0.0, -t * 12.0));

        float ridge = 1.0 - abs(turbB * 2.0 - 1.0);
        float ridgeSharp = pow(clamp(ridge, 0.0, 1.0), 1.65);
        float fineFilaments = pow(clamp(1.0 - abs(turbFine * 2.0 - 1.0), 0.0, 1.0), 1.5);

        // Volumetric body shape with hollow internal turbulence (prevents solid flat white polygon!)
        float flameEnvelope = max(0.0, 1.0 - radialDist * radialDist) * verticalMask;
        float internalPockets = mix(0.46, 1.06, turbA * 0.62 + ridgeSharp * 0.38);
        float rawTemp = flameEnvelope * internalPockets
            + (ridgeSharp * 0.34 + fineFilaments * 0.16 - 0.18) * smoothstep(1.38, 0.10, radialDist) * verticalMask;

        // Detached dancing gas tongues licking upward above the main flame
        float wispMask = smoothstep(0.08, 0.25, fp.y) * smoothstep(0.52, 0.20, fp.y) * smoothstep(0.19, 0.015, abs(advected.x));
        float detachedLick = smoothstep(0.52, 0.86, turbA * 0.50 + ridgeSharp * 0.50) * wispMask * 0.72;

        // Compact filamentary plasma spine at base (only tight core ridges reach incandescent yellow-white!)
        vec2 heartP = vec2(fp.x * 1.35, (fp.y - 0.012) * 1.55);
        heartDist = length(heartP + curl1 * 0.022 + curl2 * 0.008);
        float spineMod = 0.58 + 0.55 * ridgeSharp;
        float heartBoost = exp(-heartDist * 22.0) * spineMod * (0.65 + 0.25 * ign) * flicker;

        temperature = clamp(rawTemp * (0.76 + 0.22 * ign) + detachedLick + heartBoost * 0.44, 0.0, 1.0);

        // Semi-transparent optical gas density: thin wisps stay translucent so real fingers/shirt show through!
        flameDensity = smoothstep(0.12, 0.56, temperature) * (0.55 + 0.45 * smoothstep(0.25, 0.85, turbA + ridgeSharp * 0.4));
        res.flameAlpha = clamp(flameDensity * 0.88, 0.0, 0.92);

        vec3 flameColor = blackbodyFire(temperature, col, col2);
        // Subtle cyan-blue hot hydrocarbon base fringe right where flame meets palm!
        float blueBase = exp(-length(vec2(fp.x * 9.5, (fp.y + 0.055) * 14.0)) * 2.2) * smoothstep(0.22, 0.65, flameDensity) * 0.22;
        vec3 baseGasCol = mix(vec3(0.18, 0.42, 1.0), col2, 0.35);

        float intensityScale = (0.76 + 0.48 * temperature * temperature) * flicker * mix(0.62, 1.08, clamp(ign, 0.35, 1.25));
        fireEmit = flameColor * flameDensity * intensityScale + baseGasCol * blueBase * flicker;

        // Soft warm optical camera-lens halation wrapping naturally around the fire
        float lensHalo = exp(-heartDist * 5.2) * 0.16 * flicker * ign;
        fireEmit += blackbodyFire(0.46, col, col2) * lensHalo;
    }

    // === 2. LIGHT TRANSLUCENT WARM HEAT HAZE (NEVER paints dark black smoke over user's face!) ===
    if (gy > 0.02 && gy < 0.72 && abs(gx) < 0.32) {
        vec2 smokeP = vec2(gx * 0.88 + bend * 0.48, gy - 0.04);
        vec2 smokeCurl = curlNoise(smokeP * 4.2 + vec2(0.0, -t * 1.75));
        vec2 smokeAdv = smokeP + smokeCurl * (0.055 + 0.095 * smoothstep(0.0, 0.58, smokeP.y));

        float smokeRise = smoothstep(0.04, 0.22, smokeAdv.y) * smoothstep(0.62, 0.18, smokeAdv.y);
        float smokeWidth = mix(0.11, 0.22, smoothstep(0.04, 0.54, smokeAdv.y));
        float smokeRad = smoothstep(smokeWidth, smokeWidth * 0.20, abs(smokeAdv.x));
        float smokeFbm = fbm2(smokeAdv * vec2(6.5, 5.2) + vec2(0.0, -t * 2.25));
        float smokeBillow = smoothstep(0.42, 0.82, smokeFbm) * smokeRise * smokeRad;

        float smolderBoost = mix(1.20, 0.75, clamp((ign - 0.38) / 0.70, 0.0, 1.0));
        // Subtle warm translucent wisps only (max 16%) so the user's face & background stay 100% clear!
        float smokeAlpha = clamp(smokeBillow * 0.16 * smolderBoost * (1.0 - flameDensity * 0.85), 0.0, 0.16);

        float distFromCore = length(vec2(gx, gy - 0.06));
        float underLight = exp(-distFromCore * 3.4) * (0.60 + 0.40 * smokeFbm) * flicker * ign;
        vec3 warmHaze = vec3(0.18, 0.14, 0.12);
        vec3 underLitTint = blackbodyFire(0.48, col, col2) * 0.82;
        res.smokeRgb = mix(warmHaze, underLitTint, clamp(underLight * 0.92, 0.25, 0.90));
        res.smokeAlpha = smokeAlpha;
    }

    // === 3. 22 STREAKED BALLISTIC EMBERS & RISING GLOWING ASH FLAKES ===
    vec3 embers = vec3(0.0);
    float sparkBloom = 0.0;
    for (int i = 0; i < 22; i++) {
        float fi = float(i);
        float seed = hash12(vec2(fi * 13.7, 4.9));
        float speedRate = 0.38 + seed * 0.68;
        float life = fract(t * speedRate + hash12(vec2(fi * 7.3, 19.1)));

        float launchX = (hash12(vec2(fi * 3.1, 8.7)) - 0.5) * 0.19;
        float launchY = -0.04 + hash12(vec2(fi * 9.7, 1.3)) * 0.09;
        float swirlX = sin(life * 10.2 + fi * 2.4 + t * 2.7) * (0.048 + life * 0.145)
            - clamp(velRight, -1.6, 1.6) * life * 0.16;
        float riseY = life * (0.38 + seed * 0.42) * heightStretch;

        vec2 ep = vec2(launchX + swirlX, launchY + riseY);
        vec2 dp = vec2(gx, gy) - ep;
        if (abs(dp.x) > 0.045 || abs(dp.y) > 0.07) continue;

        // Motion-blur upward spark streak (1/60s cinema shutter!)
        vec2 stretchDp = vec2(dp.x * 1.65, dp.y * 0.52);
        float ed = length(stretchDp);
        float sparkSize = mix(135.0, 78.0, seed);
        float emberDot = exp(-ed * sparkSize);
        float emberHalo = exp(-ed * (sparkSize * 0.26)) * 0.24;

        float twinkle = 0.50 + 0.50 * sin(t * (24.0 + fi * 4.1) + fi * 5.0);
        float fade = smoothstep(0.0, 0.07, life) * smoothstep(1.0, 0.30, life);
        float emberTemp = clamp(0.92 - life * 0.66, 0.24, 0.92);
        vec3 emberCol = blackbodyFire(emberTemp, col, col2);

        embers += emberCol * (emberDot * 1.75 + emberHalo) * twinkle * fade;
        sparkBloom += emberDot * fade * 0.50;
    }

    res.fireRgb = fireEmit + embers * (0.80 + 0.35 * ign);
    // Emit ONLY blazing filament spine + hot sparks into Pass 3 Optical Cinema Bloom (keeps structure razor sharp!)
    res.bloomMask = clamp(
        smoothstep(0.68, 0.98, temperature) * flameDensity * 0.78 +
        exp(-heartDist * 20.0) * 0.48 * ign +
        sparkBloom,
        0.0,
        1.0
    );
    return res;
}

// 0B: Full-Body Silhouette Inferno (ignites shoulders, arms, hair & outline using AI uPersonMask while keeping face clear!)
FireballSample fxFullBodyInferno(
    vec2 screenUv,
    float aspect,
    vec2 anchor,
    float scale,
    float t,
    vec3 col,
    vec3 col2,
    float maskHere,
    float maskBelow1,
    float maskBelow2,
    float maskBelow3,
    float maskEdge,
    int hasMask
) {
    FireballSample res;
    res.fireRgb = vec3(0.0);
    res.smokeRgb = vec3(0.0);
    res.smokeAlpha = 0.0;
    res.flameAlpha = 0.0;
    res.bloomMask = 0.0;
    float flicker = 0.87 + 0.10 * sin(t * 14.3) + 0.07 * sin(t * 24.7 + 0.8);
    res.flicker = flicker;

    vec2 p = vec2(screenUv.x * aspect, screenUv.y);
    vec2 curl = curlNoise(p * (4.4 / max(scale, 0.5)) + vec2(0.0, t * 2.4));
    vec2 adv = p + curl * 0.048;

    float turbA = fbm(adv * vec2(7.5, 5.2) + vec2(0.0, t * 4.6));
    float turbB = fbm2(adv * vec2(15.0, 10.5) + curl * 0.55 + vec2(0.0, t * 7.8));
    float ridge = pow(clamp(1.0 - abs(turbB * 2.0 - 1.0), 0.0, 1.0), 1.55);

    float sourceField;
    float innerFaceSafe;
    if (hasMask == 1) {
        // Flames erupt UPWARD from any person silhouette below + blaze tightly along body outline!
        float risingBody = max(max(maskBelow1 * 0.95, maskBelow2 * 0.78), maskBelow3 * 0.56);
        float outerLicks = max(risingBody - maskHere * 0.72, 0.0);
        sourceField = clamp(maskEdge * 1.45 + outerLicks * 1.35 + maskHere * 0.22, 0.0, 1.25);
        innerFaceSafe = smoothstep(0.68, 0.95, maskHere) * (1.0 - smoothstep(0.10, 0.42, maskEdge));
    } else {
        // Clean studio fallback silhouette column centered on anchor
        vec2 dp = (screenUv - anchor) * vec2(aspect, 1.0) / max(scale, 0.5);
        float bodyCol = exp(-abs(dp.x) * 4.5) * smoothstep(0.45, -0.35, dp.y) * smoothstep(-0.62, -0.15, dp.y);
        float colEdge = exp(-abs(abs(dp.x) - 0.16) * 14.0) * smoothstep(0.45, -0.45, dp.y);
        sourceField = clamp(bodyCol * 0.65 + colEdge * 1.1, 0.0, 1.2);
        innerFaceSafe = smoothstep(0.14, 0.02, abs(dp.x)) * smoothstep(0.20, -0.20, dp.y) * 0.65;
    }

    float rawTemp = sourceField * (0.58 + 0.52 * turbA + 0.32 * ridge) * (1.0 - innerFaceSafe * 0.74);
    float temperature = clamp(rawTemp, 0.0, 1.0);
    float density = smoothstep(0.16, 0.62, temperature);

    vec3 fireCol = blackbodyFire(temperature, col, col2);
    vec3 emit = fireCol * density * (0.85 + 0.42 * temperature) * flicker;

    // 14 Rising Body Aura Embers
    vec3 sparks = vec3(0.0);
    for (int i = 0; i < 14; i++) {
        float fi = float(i);
        float seed = hash12(vec2(fi * 11.3, 6.1));
        float life = fract(t * (0.32 + seed * 0.45) + hash12(vec2(fi * 5.7, 17.3)));
        float ex = fract(hash12(vec2(fi * 3.9, 2.7)) * 0.72 + 0.14 + sin(life * 7.5 + fi) * 0.06);
        float ey = 0.92 - life * 0.88;
        vec2 dp = vec2((screenUv.x - ex) * aspect, screenUv.y - ey);
        if (abs(dp.x) > 0.04 || abs(dp.y) > 0.05) continue;
        float ed = length(vec2(dp.x * 1.5, dp.y * 0.65));
        float sDot = exp(-ed * mix(125.0, 75.0, seed));
        float fade = smoothstep(0.0, 0.10, life) * smoothstep(1.0, 0.25, life);
        sparks += blackbodyFire(0.88 - life * 0.5, col, col2) * sDot * 1.6 * fade;
    }

    // Subtle warm translucent shimmer above shoulders (never darkens user's face!)
    float smokeField = smoothstep(0.32, 0.80, sourceField) * smoothstep(0.42, 0.82, turbA) * (1.0 - density * 0.86);
    res.smokeRgb = mix(vec3(0.18, 0.14, 0.12), blackbodyFire(0.46, col, col2) * 0.75, 0.65 * flicker);
    res.smokeAlpha = clamp(smokeField * 0.14, 0.0, 0.15);
    res.flameAlpha = clamp(density * 0.85, 0.0, 0.88);
    res.fireRgb = emit + sparks;
    res.bloomMask = clamp(smoothstep(0.66, 0.96, temperature) * density * 0.78, 0.0, 1.0);
    return res;
}

// 0C: Full-Scene Background Inferno Wall (raging cinematic wall of fire strictly behind the subject!)
FireballSample fxBackgroundInferno(
    vec2 screenUv,
    float aspect,
    float scale,
    float t,
    vec3 col,
    vec3 col2
) {
    FireballSample res;
    res.fireRgb = vec3(0.0);
    res.smokeRgb = vec3(0.0);
    res.smokeAlpha = 0.0;
    res.flameAlpha = 0.0;
    res.bloomMask = 0.0;
    float flicker = 0.88 + 0.09 * sin(t * 11.9) + 0.07 * sin(t * 21.1 + 1.2);
    res.flicker = flicker;

    // Height from bottom of screen (0 = floor/bottom, 1 = top sky)
    float h = clamp(1.0 - screenUv.y, 0.0, 1.0);
    float flameReach = clamp(0.48 + 0.28 * scale, 0.32, 0.92);

    vec2 p = vec2(screenUv.x * aspect * 2.2, h * 2.4);
    vec2 curl1 = curlNoise(p * 1.8 + vec2(0.0, -t * 1.9));
    vec2 curl2 = curlNoise(p * 4.2 + curl1 * 0.42 + vec2(sin(t * 0.9) * 0.3, -t * 3.8));
    vec2 adv = p + curl1 * (0.14 + 0.28 * h) + curl2 * (0.05 + 0.12 * h);

    float turbA = fbm(adv * vec2(2.6, 2.0) + vec2(0.0, -t * 3.1));
    float turbB = fbm2(adv * vec2(6.2, 4.4) + curl1 * 0.5 + vec2(0.0, -t * 5.8));
    float ridge = pow(clamp(1.0 - abs(turbB * 2.0 - 1.0), 0.0, 1.0), 1.5);

    // Multi-wave roaring flames surging across full width
    float waveProfile = flameReach * (0.62 + 0.58 * turbA + 0.28 * ridge);
    float rawTemp = smoothstep(waveProfile, waveProfile * 0.12, h) * (0.52 + 0.55 * turbA + 0.35 * ridge);
    float temperature = clamp(rawTemp, 0.0, 1.0);
    float density = smoothstep(0.14, 0.56, temperature);

    // Warm glowing upper haze above the background inferno (keeps background readable, never blacked out!)
    float smokeBand = smoothstep(flameReach * 0.30, flameReach * 0.85, h) * smoothstep(1.05, flameReach * 0.48, h);
    float smokeTex = fbm2(adv * vec2(2.4, 1.9) + vec2(0.0, -t * 1.35));
    float smokeA = clamp(smoothstep(0.36, 0.82, smokeTex) * smokeBand * 0.22 * (1.0 - density * 0.78), 0.0, 0.22);
    float underGlow = exp(-max(h - flameReach * 0.45, 0.0) * 2.8) * flicker;
    res.smokeRgb = mix(vec3(0.16, 0.12, 0.10), blackbodyFire(0.48, col, col2) * 0.78, clamp(underGlow * 0.90, 0.30, 0.88));
    res.smokeAlpha = smokeA;

    // 16 Full-Scene Rising Wildfire Embers
    vec3 sparks = vec3(0.0);
    for (int i = 0; i < 16; i++) {
        float fi = float(i);
        float seed = hash12(vec2(fi * 17.3, 3.1));
        float life = fract(t * (0.28 + seed * 0.48) + hash12(vec2(fi * 9.1, 14.7)));
        float ex = fract(hash12(vec2(fi * 4.3, 7.9)) + sin(life * 8.0 + fi * 1.9) * 0.08);
        float ey = 1.02 - life * 1.05;
        vec2 dp = vec2((screenUv.x - ex) * aspect, screenUv.y - ey);
        if (abs(dp.x) > 0.04 || abs(dp.y) > 0.05) continue;
        float ed = length(vec2(dp.x * 1.55, dp.y * 0.55));
        float sDot = exp(-ed * mix(130.0, 72.0, seed));
        float fade = smoothstep(0.0, 0.08, life) * smoothstep(1.0, 0.20, life);
        sparks += blackbodyFire(0.92 - life * 0.52, col, col2) * sDot * 1.85 * fade;
    }

    vec3 fireCol = blackbodyFire(temperature, col, col2);
    // Warm atmospheric fire haze tinting the background air
    vec3 ambientHaze = blackbodyFire(0.38, col, col2) * smoothstep(0.95, 0.0, h) * 0.18 * flicker;
    res.flameAlpha = clamp(density * 0.88, 0.0, 0.92);
    res.fireRgb = fireCol * density * (0.84 + 0.46 * temperature) * flicker + ambientHaze + sparks;
    res.bloomMask = clamp(smoothstep(0.65, 0.96, temperature) * density * 0.78, 0.0, 1.0);
    return res;
}

// Legacy signature alias kept cleanly for compatibility with any caller
vec3 fxPalmFireball(vec2 p, float t, vec3 col) {
    return fxPalmFireballPhysical(p, t, col, vec3(1.0, 0.82, 0.28), vec2(0.0, 1.0), vec2(0.0), 1.0).fireRgb;
}
        """.trimIndent(),
        1 to """
// 1: Hollywood High-Voltage Lightning & Tesla Engine v2 — Stepped-Leader Fractal Lichtenberg Arcs,
//    Real Two-Hand Palm-to-Palm Tesla Bridge, Full-Body Electric Surge & Background Sky Thunderbolts!
struct LightningSample {
    vec3 rgb;
    float bloomMask;
    float strobe;
};

// Sharp piecewise-angular dielectric zigzag displacement (creates crisp real-world lightning kinks, never smooth sine noodles!)
float lightningKink(float u, float seed, float stepT) {
    float k1 = (noise2D(vec2(u * 4.8 + seed * 3.1, stepT * 2.7 + seed * 7.3)) - 0.5) * 2.0;
    float k2 = (abs(fract(u * 9.5 + hash12(vec2(seed, stepT)) * 5.0) * 2.0 - 1.0) - 0.5) * 0.95;
    float k3 = (noise2D(vec2(u * 28.0 + seed * 11.7, stepT * 6.3 + seed * 2.9)) - 0.5) * 0.45;
    return k1 * 0.58 + k2 * 0.28 + k3 * 0.14;
}

// Evaluates a physically layered dielectric arc from A -> B with a forked secondary Lichtenberg sub-branch!
// Returns vec3(core30000K, ionizedSheath, wideCorona)
vec3 evalForkedArc(
    vec2 p,
    vec2 a,
    vec2 b,
    float seed,
    float stepT,
    float jitterAmp,
    float thicknessMul,
    float allowFork
) {
    vec2 ab = b - a;
    float len = length(ab);
    if (len < 0.002) return vec3(0.0);
    vec2 dir = ab / len;
    vec2 perp = vec2(-dir.y, dir.x);

    vec2 ap = p - a;
    float along = dot(ap, dir) / len;
    if (along < -0.06 || along > 1.06) return vec3(0.0);

    float env = sin(clamp(along, 0.0, 1.0) * PI);
    float offset = lightningKink(along, seed, stepT) * jitterAmp * env * len;
    float dMain = abs(dot(ap, perp) - offset);
    // Clamp softly outside segment ends
    float endCap = smoothstep(-0.05, 0.02, along) * smoothstep(1.05, 0.98, along);
    float w = max(thicknessMul, 0.35);

    float core = exp(-dMain * (175.0 / w)) * endCap;
    float sheath = exp(-dMain * (36.0 / w)) * endCap;
    float corona = exp(-dMain * (11.0 / w)) * endCap;

    // Forked Lichtenberg secondary sub-branch splitting off at mid-span kink!
    if (allowFork > 0.5) {
        float forkU = 0.26 + hash12(vec2(seed * 5.3, stepT * 1.9)) * 0.42;
        float forkSide = (hash12(vec2(seed * 9.1, stepT * 3.7)) > 0.5) ? 1.0 : -1.0;
        float forkOff = lightningKink(forkU, seed, stepT) * jitterAmp * sin(forkU * PI) * len;
        vec2 forkStart = a + dir * (forkU * len) + perp * forkOff;
        float forkAngle = forkSide * (0.52 + hash12(vec2(seed * 2.7, stepT)) * 0.36);
        vec2 forkDir = rotate2D(dir, forkAngle);
        vec2 forkPerp = vec2(-forkDir.y, forkDir.x);
        float forkLen = len * (0.34 + hash12(vec2(seed * 13.1, stepT * 2.3)) * 0.26);

        vec2 fp = p - forkStart;
        float fAlong = dot(fp, forkDir) / max(forkLen, 0.01);
        if (fAlong > -0.04 && fAlong < 1.04) {
            float fTaper = smoothstep(1.04, 0.05, fAlong) * smoothstep(-0.04, 0.06, fAlong);
            float fJitter = lightningKink(fAlong * 1.2, seed + 17.3, stepT) * jitterAmp * 0.85 * sin(clamp(fAlong, 0.0, 1.0) * PI) * forkLen;
            float dFork = abs(dot(fp, forkPerp) - fJitter);
            core += exp(-dFork * (225.0 / w)) * fTaper * 0.78;
            sheath += exp(-dFork * (48.0 / w)) * fTaper * 0.68;
            corona += exp(-dFork * (16.0 / w)) * fTaper * 0.42;
        }
    }
    return vec3(core, sheath, corona);
}

// 1A: Seething Magnetic Plasma Orb + Asymmetric Forked Lichtenberg Arcs + 16 Corona Sparks (1-Hand or Free Object)
LightningSample fxLightningOrbPhysical(
    vec2 p,
    float t,
    vec3 col,
    vec3 col2,
    vec2 handVel,
    float ignition,
    int isObjectMode
) {
    LightningSample res;
    res.rgb = vec3(0.0);
    res.bloomMask = 0.0;

    // Realistic erratic high-voltage discharge strobe (NOT a smooth sine wave!)
    float stepFast = floor(t * 15.0);
    float subFrac = fract(t * 15.0);
    float strokeRand = hash12(vec2(stepFast * 1.7, 9.3));
    // Sharp return-stroke flash spike + rapid ionized decay
    float returnStroke = 0.76 + 0.38 * pow(strokeRand, 2.4) * exp(-subFrac * 3.8)
        + 0.14 * sin(t * 53.0);
    res.strobe = clamp(returnStroke, 0.65, 1.38);

    float d = length(p);
    if (d > 0.64) return res;

    float ign = clamp(ignition, 0.45, 1.35);
    vec2 velTilt = clamp(handVel, vec2(-1.5), vec2(1.5)) * 0.035;
    vec2 q = p + velTilt * smoothstep(0.06, 0.36, d);

    // === 1. SEETHING MAGNETIC PLASMA CORE (turbulent swirling filaments, ZERO flat white sticker!) ===
    float coreEnergy = 0.0;
    float sheathEnergy = 0.0;
    float coronaEnergy = 0.0;
    if (d < 0.24) {
        float ang = atan(q.y, q.x);
        float orbR = 0.095 * (0.88 + 0.18 * ign);
        // Counter-rotating magnetic plasma ribbons inside the sphere
        float swirlA = fbm(vec2(ang * 2.6 + t * 5.2, d * 18.0 - t * 6.5));
        float swirlB = fbm(vec2(ang * 4.2 - t * 6.8, d * 28.0 + t * 4.0));
        float filament = pow(clamp(1.0 - abs(swirlA * 2.0 - 1.0), 0.0, 1.0), 2.4);
        float filament2 = pow(clamp(1.0 - abs(swirlB * 2.0 - 1.0), 0.0, 1.0), 2.8);

        // Pinched plasma shell ring + chaotic internal ribs
        float shellRing = exp(-abs(d - orbR * (0.85 + 0.22 * swirlA)) * 52.0);
        float innerPinch = exp(-d * 24.0) * (0.35 + 0.95 * filament + 0.55 * filament2);
        coreEnergy += (innerPinch * 1.15 + shellRing * filament * 0.95) * res.strobe;
        sheathEnergy += (exp(-d * 14.5) * (0.45 + 0.65 * swirlA) + shellRing * 0.85) * res.strobe;
        coronaEnergy += exp(-d * 5.8) * 0.52 * res.strobe;
    }

    // === 2. 5 ASYMMETRIC RANDOM-ANGLE FORKED LICHTENBERG ARCS + PREVIOUS-STRIKE IONIZED AFTERGLOW ===
    float prevStep = stepFast - 1.0;
    for (int i = 0; i < 5; i++) {
        float fi = float(i);
        // Irregular organic dielectric angles (never a symmetrical bicycle wheel!)
        float randA = hash12(vec2(fi * 7.1 + stepFast * 1.3, 4.2)) * TAU;
        float reach = (0.24 + hash12(vec2(fi * 3.7, stepFast * 2.1)) * 0.24) * (0.82 + 0.28 * ign);
        vec2 dir = vec2(cos(randA), sin(randA));
        vec2 startP = dir * 0.025;
        vec2 endP = dir * reach - velTilt * 1.8;

        float arcPulse = 0.55 + 0.70 * hash12(vec2(fi * 11.3, stepFast * 3.9));
        vec3 arcNow = evalForkedArc(q, startP, endP, fi * 13.7 + 1.0, stepFast, 0.28, 0.92, 1.0);
        coreEnergy += arcNow.x * arcPulse * res.strobe;
        sheathEnergy += arcNow.y * arcPulse * res.strobe;
        coronaEnergy += arcNow.z * arcPulse * 0.72;

        // Faint fading ionized air afterglow from the strike 1 frame earlier!
        float prevA = hash12(vec2(fi * 7.1 + prevStep * 1.3, 4.2)) * TAU;
        float prevReach = (0.24 + hash12(vec2(fi * 3.7, prevStep * 2.1)) * 0.24) * (0.82 + 0.28 * ign);
        vec2 prevDir = vec2(cos(prevA), sin(prevA));
        vec3 arcPrev = evalForkedArc(q, prevDir * 0.025, prevDir * prevReach, fi * 13.7 + 1.0, prevStep, 0.28, 1.15, 0.0);
        float ghostFade = (1.0 - subFrac) * 0.34;
        sheathEnergy += arcPrev.y * ghostFade;
        coronaEnergy += arcPrev.z * ghostFade * 0.6;
    }

    // Object / Surface Mode: add 2 grounded discharge arcs snapping down into surface + ionized contact ring!
    if (isObjectMode == 1) {
        vec2 gLeft = vec2(-0.14, 0.16);
        vec2 gRight = vec2(0.14, 0.16);
        vec3 gArc1 = evalForkedArc(q, vec2(0.0, 0.02), gLeft, 41.0, stepFast, 0.24, 0.85, 0.0);
        vec3 gArc2 = evalForkedArc(q, vec2(0.0, 0.02), gRight, 53.0, stepFast, 0.24, 0.85, 0.0);
        coreEnergy += (gArc1.x + gArc2.x) * res.strobe;
        sheathEnergy += (gArc1.y + gArc2.y) * res.strobe;
        coronaEnergy += (gArc1.z + gArc2.z) * 0.7;

        vec2 ringP = vec2(q.x * 0.9, (q.y - 0.16) * 2.8);
        float ringD = abs(length(ringP) - 0.13);
        sheathEnergy += exp(-ringD * 34.0) * 0.72 * res.strobe;
    }

    // === 3. 16 SIZZLING HIGH-VOLTAGE CORONA MICRO-SPARKS ===
    float sparkCore = 0.0;
    float sparkHalo = 0.0;
    for (int i = 0; i < 16; i++) {
        float fi = float(i);
        float seed = hash12(vec2(fi * 19.3, 5.7));
        float life = fract(t * (0.95 + seed * 1.25) + hash12(vec2(fi * 4.1, 13.9)));
        float sAng = hash12(vec2(fi * 8.3, floor(t * (0.95 + seed * 1.25) + hash12(vec2(fi * 4.1, 13.9))))) * TAU;
        float distOut = 0.07 + life * (0.28 + seed * 0.22);
        vec2 sp = vec2(cos(sAng), sin(sAng)) * distOut + vec2(0.0, life * life * 0.08);
        vec2 dp = q - sp;
        if (abs(dp.x) > 0.035 || abs(dp.y) > 0.035) continue;
        float sd = length(dp);
        float fade = smoothstep(0.0, 0.08, life) * smoothstep(1.0, 0.25, life);
        float pop = exp(-sd * 165.0) * fade;
        sparkCore += pop * 1.5;
        sparkHalo += exp(-sd * 42.0) * fade * 0.45;
    }

    // Subtle crisp cinema anamorphic horizontal lens glint on peak electrical flashes
    float anamGlint = exp(-abs(q.y) * 165.0) * exp(-abs(q.x) * 7.5) * 0.34 * max(res.strobe - 0.75, 0.0) * ign;

    vec3 plasmaWhite = vec3(0.95, 0.98, 1.0);
    vec3 sheathCol = mix(col, vec3(0.92, 0.97, 1.0), 0.14);
    vec3 haloCol = mix(col, col2, 0.42);

    res.rgb = plasmaWhite * (coreEnergy * 1.18 + sparkCore)
        + sheathCol * (sheathEnergy * 0.92 + sparkHalo + anamGlint)
        + haloCol * (coronaEnergy * 0.46);
    res.bloomMask = clamp(coreEnergy * 0.62 + sheathEnergy * 0.26 + sparkCore * 0.45, 0.0, 1.0);
    return res;
}

// 1B: REAL TWO-HAND TESLA LIGHTNING BRIDGE (stretches 3 braided fractal arcs directly between Left Palm & Right Palm!)
LightningSample fxTwoHandLightningBridge(
    vec2 screenUv,
    float aspect,
    vec2 handA,
    vec2 handB,
    float scale,
    float t,
    vec3 col,
    vec3 col2,
    float ignition
) {
    LightningSample res;
    res.rgb = vec3(0.0);
    res.bloomMask = 0.0;

    float stepFast = floor(t * 16.0);
    float subFrac = fract(t * 16.0);
    float strokeRand = hash12(vec2(stepFast * 2.1, 6.7));
    res.strobe = clamp(0.80 + 0.42 * pow(strokeRand, 2.2) * exp(-subFrac * 3.5) + 0.14 * sin(t * 58.0), 0.70, 1.42);

    vec2 p = vec2(screenUv.x * aspect, screenUv.y);
    vec2 a = vec2(handA.x * aspect, handA.y);
    vec2 b = vec2(handB.x * aspect, handB.y);
    float span = length(b - a);
    vec2 mid = (a + b) * 0.5;
    if (length(p - mid) > max(span * 0.72 + 0.22, 0.35)) return res;

    float coreE = 0.0;
    float sheathE = 0.0;
    float coronaE = 0.0;

    // 3 Braided Chaotic Dielectric Arcs leaping continuously between Palm A and Palm B!
    float tension = clamp(0.85 + span * 1.15, 0.85, 1.55) * clamp(ignition, 0.6, 1.35);
    for (int i = 0; i < 3; i++) {
        float fi = float(i);
        float jit = (0.16 + fi * 0.075) * clamp(scale, 0.7, 1.5);
        float wMul = (i == 0) ? 1.12 : 0.74;
        vec3 arc = evalForkedArc(p, a, b, 23.1 + fi * 17.9, stepFast, jit, wMul, (i < 2) ? 1.0 : 0.0);
        float weightArc = (i == 0) ? 1.15 : 0.78;
        coreE += arc.x * weightArc * res.strobe;
        sheathE += arc.y * weightArc * res.strobe;
        coronaE += arc.z * weightArc * 0.65;
    }

    // Previous-strike ionized afterglow between palms
    vec3 ghostArc = evalForkedArc(p, a, b, 23.1, stepFast - 1.0, 0.18, 1.25, 0.0);
    float gFade = (1.0 - subFrac) * 0.35;
    sheathE += ghostArc.y * gFade;
    coronaE += ghostArc.z * gFade * 0.6;

    // Seething ionized discharge nodes hugging BOTH palms!
    float dA = length(p - a);
    float dB = length(p - b);
    float nodeA = exp(-dA * 24.0) * 1.05 + exp(-dA * 9.5) * 0.38;
    float nodeB = exp(-dB * 24.0) * 1.05 + exp(-dB * 9.5) * 0.38;
    coreE += (exp(-dA * 38.0) + exp(-dB * 38.0)) * 0.95 * res.strobe;
    sheathE += (nodeA + nodeB) * res.strobe;
    coronaE += (exp(-dA * 6.5) + exp(-dB * 6.5)) * 0.40;

    // 10 Sizzling sparks popping off the mid-bridge tension zone!
    float sparks = 0.0;
    for (int i = 0; i < 10; i++) {
        float fi = float(i);
        float seed = hash12(vec2(fi * 14.3, 3.1));
        float life = fract(t * (1.1 + seed * 1.2) + hash12(vec2(fi * 7.7, 11.3)));
        vec2 origin = mix(a, b, hash12(vec2(fi * 5.9, stepFast)));
        float sAng = hash12(vec2(fi * 9.3, 2.1)) * TAU;
        vec2 sp = origin + vec2(cos(sAng), sin(sAng)) * (life * 0.18);
        float sd = length(p - sp);
        if (sd < 0.03) {
            sparks += exp(-sd * 160.0) * smoothstep(1.0, 0.2, life) * 1.5;
        }
    }

    vec3 plasmaWhite = vec3(0.96, 0.99, 1.0);
    vec3 sheathCol = mix(col, vec3(0.92, 0.97, 1.0), 0.12);
    vec3 haloCol = mix(col, col2, 0.45);
    res.rgb = (plasmaWhite * (coreE * 1.15 + sparks) + sheathCol * sheathE * 0.95 + haloCol * coronaE * 0.50) * (0.85 + 0.25 * tension);
    res.bloomMask = clamp(coreE * 0.65 + sheathE * 0.28 + sparks * 0.4, 0.0, 1.0);
    return res;
}

// 1C: Full-Body Electric Surge Aura (crisp Thor/Super-Saiyan lightning snapping around shoulders, arms & outline!)
LightningSample fxFullBodyLightning(
    vec2 screenUv,
    float aspect,
    vec2 anchor,
    float scale,
    float t,
    vec3 col,
    vec3 col2,
    float maskHere,
    float maskEdge,
    int hasMask
) {
    LightningSample res;
    res.rgb = vec3(0.0);
    res.bloomMask = 0.0;

    float stepFast = floor(t * 14.0);
    float subFrac = fract(t * 14.0);
    float strokeRand = hash12(vec2(stepFast * 1.9, 12.1));
    res.strobe = clamp(0.76 + 0.42 * pow(strokeRand, 2.2) * exp(-subFrac * 3.8), 0.68, 1.38);

    vec2 p = vec2(screenUv.x * aspect, screenUv.y);
    float coreE = 0.0;
    float sheathE = 0.0;
    float coronaE = 0.0;

    // 1) Razor ionized plasma outline crackling directly on the person's AI silhouette (keeping face 100% clear!)
    if (hasMask == 1) {
        float crackleNoise = fbm(p * 14.0 + vec2(stepFast * 3.1, -t * 7.5));
        float ridge = pow(clamp(1.0 - abs(crackleNoise * 2.0 - 1.0), 0.0, 1.0), 3.0);
        float edgeCrack = smoothstep(0.10, 0.55, maskEdge) * (0.35 + 1.35 * ridge);
        coreE += edgeCrack * ridge * 0.95 * res.strobe;
        sheathE += edgeCrack * 0.85 * res.strobe;
        coronaE += smoothstep(0.06, 0.50, maskEdge) * 0.48;
    }

    // 2) 6 Jagged Forked Lichtenberg Arcs snapping vertically & diagonally around the body silhouette!
    vec2 centerP = vec2(anchor.x * aspect, anchor.y);
    float innerFaceSafe = (hasMask == 1)
        ? smoothstep(0.72, 0.96, maskHere) * (1.0 - smoothstep(0.08, 0.36, maskEdge))
        : 0.0;
    for (int i = 0; i < 6; i++) {
        float fi = float(i);
        float rx1 = (hash12(vec2(fi * 6.3, stepFast * 1.7)) - 0.5) * 0.48 * max(scale, 0.6);
        float ry1 = (hash12(vec2(fi * 9.7, stepFast * 2.3)) - 0.5) * 0.72;
        float ang = hash12(vec2(fi * 3.1, stepFast * 4.1)) * TAU;
        float arcLen = (0.16 + hash12(vec2(fi * 11.1, stepFast)) * 0.24) * max(scale, 0.6);
        vec2 a = centerP + vec2(rx1, ry1);
        vec2 b = a + vec2(cos(ang), sin(ang)) * arcLen;
        vec3 arc = evalForkedArc(p, a, b, 71.0 + fi * 9.7, stepFast, 0.26, 0.85, 1.0);
        // Keep interior face clean while silhouette & outer body arcs blaze sharply!
        float vis = 1.0 - innerFaceSafe * 0.78;
        coreE += arc.x * vis * res.strobe;
        sheathE += arc.y * vis * res.strobe;
        coronaE += arc.z * vis * 0.6;
    }

    vec3 plasmaWhite = vec3(0.95, 0.99, 1.0);
    vec3 sheathCol = mix(col, vec3(0.92, 0.97, 1.0), 0.14);
    vec3 haloCol = mix(col, col2, 0.45);
    res.rgb = plasmaWhite * coreE * 1.15 + sheathCol * sheathE * 0.90 + haloCol * coronaE * 0.48;
    res.bloomMask = clamp(coreE * 0.64 + sheathE * 0.26, 0.0, 1.0);
    return res;
}

// 1D: Background Storm Sky-to-Ground Thunderbolts (massive branching bolts strictly BEHIND you!)
LightningSample fxBackgroundStormLightning(
    vec2 screenUv,
    float aspect,
    float scale,
    float t,
    vec3 col,
    vec3 col2
) {
    LightningSample res;
    res.rgb = vec3(0.0);
    res.bloomMask = 0.0;

    vec2 p = vec2(screenUv.x * aspect, screenUv.y);
    float coreE = 0.0;
    float sheathE = 0.0;
    float coronaE = 0.0;
    float peakStrobe = 0.68;

    // 3 Staggered Hollywood Sky-to-Ground Multi-Forked Thunderbolts with Realistic Return-Stroke Double-Flash!
    for (int i = 0; i < 3; i++) {
        float fi = float(i);
        float cycleRate = 0.72 + fi * 0.23;
        float cycleId = floor(t * cycleRate + fi * 3.7);
        float phase = fract(t * cycleRate + fi * 3.7);

        // Authentic lightning return-stroke envelope: bright double-flash (0..0.38) + brief pause (0.38..1.0)
        float flash1 = exp(-abs(phase - 0.06) * 28.0);
        float flash2 = exp(-abs(phase - 0.19) * 20.0) * 0.85;
        float sustain = smoothstep(0.45, 0.04, phase) * 0.38;
        float strikeEnv = clamp(flash1 + flash2 + sustain, 0.0, 1.35);
        if (strikeEnv < 0.04) continue;

        peakStrobe = max(peakStrobe, 0.75 + strikeEnv * 0.55);

        float topX = (0.14 + hash12(vec2(cycleId * 3.7, fi * 9.1)) * 0.72) * aspect;
        float botX = topX + (hash12(vec2(cycleId * 7.3, fi * 5.1)) - 0.5) * 0.34 * aspect;
        float botY = clamp(0.62 + 0.36 * scale, 0.55, 1.02);
        vec2 a = vec2(topX, -0.02);
        vec2 b = vec2(botX, botY);

        vec3 bolt = evalForkedArc(p, a, b, 101.0 + fi * 19.3, cycleId, 0.22, 1.15, 1.0);
        coreE += bolt.x * strikeEnv * 1.25;
        sheathE += bolt.y * strikeEnv * 1.05;
        coronaE += bolt.z * strikeEnv * 0.68;

        // Upper storm-cloud sheet-lightning flash illuminating the sky behind the bolt!
        float cloudGlow = exp(-length(vec2((p.x - topX) * 0.85, (p.y - 0.08) * 1.6)) * 2.8) * strikeEnv * 0.42;
        coronaE += cloudGlow;
    }

    vec3 plasmaWhite = vec3(0.96, 0.99, 1.0);
    vec3 sheathCol = mix(col, vec3(0.92, 0.97, 1.0), 0.12);
    vec3 haloCol = mix(col, col2, 0.45);
    res.strobe = clamp(peakStrobe, 0.68, 1.40);
    res.rgb = plasmaWhite * coreE * 1.15 + sheathCol * sheathE * 0.92 + haloCol * coronaE * 0.52;
    res.bloomMask = clamp(coreE * 0.65 + sheathE * 0.28, 0.0, 1.0);
    return res;
}

// Legacy signature alias kept cleanly for compatibility with any caller
vec3 fxLightningBall(vec2 p, float t, vec3 col) {
    return fxLightningOrbPhysical(p, t, col, vec3(0.55, 0.36, 1.0), vec2(0.0), 1.0, 0).rgb;
}
        """.trimIndent(),
        2 to """
// 2: Hollywood Plasma Laser Sword Engine v2 — 3D Cylindrical Brushed-Titanium Hilt, Multi-Layer Gaussian Optical Plasma,
//    Real Wrist-Swing Motion-Blur Fan-Arc, True Darksaber Obsidian Mode, Dual-Wield Twin Sabers & Line-Light Face Bounce!
struct SaberSample {
    vec3 hiltRgb;
    float hiltAlpha;
    float darkCoreAlpha;
    vec3 bladeRgb;
    float bloomMask;
    vec2 lightDeltaP;
    float humPulse;
};

// Evaluates a single cinema-grade Plasma Saber (opaque 3D metallic hilt + tapered plasma blade + real swing fan-arc + sparks)
SaberSample evalHollywoodSaber(
    vec2 p,
    float t,
    vec3 col,
    vec3 col2,
    float swingRad,
    float extendFrac,
    int isPlungedObject
) {
    SaberSample res;
    res.hiltRgb = vec3(0.0);
    res.hiltAlpha = 0.0;
    res.darkCoreAlpha = 0.0;
    res.bladeRgb = vec3(0.0);
    res.bloomMask = 0.0;
    res.lightDeltaP = p;

    float hum = 0.94 + 0.04 * sin(t * 46.0 + p.y * 28.0) + 0.03 * cos(t * 79.0);
    res.humPulse = hum;

    // Early bounding box skip for 60fps Moto E32 fillrate!
    if (abs(p.x) > 0.56 || p.y < -0.68 || p.y > 0.42) {
        return res;
    }

    // Detect Darksaber Obsidian preset automatically via low color saturation (#90A4AE silver-slate)
    float maxC = max(col.r, max(col.g, col.b));
    float minC = min(col.r, min(col.g, col.b));
    float isDarksaber = smoothstep(0.20, 0.10, maxC - minC);

    vec2 emitter = vec2(0.0, 0.045);
    float bladeLen = 0.56 * clamp(extendFrac, 0.08, 1.0);
    vec2 tip = emitter + vec2(0.0, -bladeLen);

    // Closest point along the 3-foot plasma blade for TRUE LINE-LIGHT face/cheek/shirt reflection!
    vec2 eToP = p - emitter;
    vec2 bDir = vec2(0.0, -1.0);
    float alongPx = clamp(dot(eToP, bDir), 0.0, bladeLen);
    vec2 closestBlade = emitter + bDir * alongPx;
    res.lightDeltaP = p - closestBlade;
    float bladeDist = length(res.lightDeltaP);
    float alongNorm = alongPx / max(bladeLen, 0.01);

    // === 1. OPAQUE 3D CYLINDRICAL BRUSHED-TITANIUM HILT (NEVER GHOST-TRANSPARENT!) ===
    float hiltTop = 0.052;
    float hiltBot = 0.255;
    if (p.y >= hiltTop - 0.018 && p.y <= hiltBot + 0.018 && abs(p.x) < 0.042) {
        // Beveled wider emitter shroud near top, ribbed grip mid-lower, machined pommel cap at bottom
        float isShroud = smoothstep(0.095, 0.075, p.y);
        float isPommel = smoothstep(0.225, 0.240, p.y);
        float halfW = mix(0.020, 0.025, max(isShroud, isPommel * 0.75));
        float dx = abs(p.x);
        float edgeMaskX = smoothstep(halfW + 0.0025, halfW - 0.0015, dx);
        float edgeMaskY = smoothstep(hiltTop - 0.004, hiltTop + 0.002, p.y) * smoothstep(hiltBot + 0.004, hiltBot - 0.002, p.y);
        float hiltMask = edgeMaskX * edgeMaskY;

        if (hiltMask > 0.01) {
            // True 3D cylindrical surface normal
            float nx = clamp(p.x / max(halfW, 0.001), -1.0, 1.0);
            float nz = sqrt(max(1.0 - nx * nx, 0.0));
            vec3 cylN = normalize(vec3(nx, 0.0, nz));

            // Machined brushed-metal grain + dark rubberized grip grooves on lower half
            float gripZone = smoothstep(0.115, 0.135, p.y) * smoothstep(0.232, 0.215, p.y);
            float ribPattern = smoothstep(-0.15, 0.35, sin(p.y * 225.0));
            float brushed = 0.92 + 0.08 * noise2D(vec2(p.x * 180.0, p.y * 40.0));

            vec3 titaniumBase = vec3(0.42, 0.45, 0.50) * brushed;
            vec3 darkRubber = vec3(0.075, 0.080, 0.092);
            vec3 albedo = mix(titaniumBase, mix(darkRubber, titaniumBase * 0.55, ribPattern * 0.45), gripZone);

            // Key studio rim + crisp chrome specular streak along left-front cylinder face
            vec3 keyLightDir = normalize(vec3(-0.55, -0.25, 0.80));
            float diff = clamp(dot(cylN, keyLightDir) * 0.65 + 0.35, 0.0, 1.0);
            vec3 halfVec = normalize(keyLightDir + vec3(0.0, 0.0, 1.0));
            float spec = pow(max(dot(cylN, halfVec), 0.0), mix(18.0, 6.0, gripZone)) * mix(0.85, 0.18, gripZone);

            // Real interactive blade-to-emitter colored metallic reflection on the top collar!
            float emitterBounce = exp(-max(p.y - hiltTop, 0.0) * 26.0) * (0.45 + 0.55 * nz) * hum;
            vec3 bladeReflectCol = mix(col, vec3(1.0), 0.25);

            // Miniature glowing activation switch LED on mid-hilt
            float ledDist = length(vec2((p.x - 0.006) * 2.2, (p.y - 0.108) * 1.5));
            float ledGlow = exp(-ledDist * 190.0);
            vec3 ledCol = mix(col, vec3(1.0, 0.35, 0.25), 0.35);

            res.hiltRgb = clamp(
                albedo * diff + vec3(0.92, 0.96, 1.0) * spec + bladeReflectCol * emitterBounce * 0.72 + ledCol * ledGlow * 1.4,
                0.0, 1.0
            );
            res.hiltAlpha = hiltMask;
        }
    }

    // === 2. MULTI-LAYER GAUSSIAN OPTICAL PLASMA BLADE (TAPERED TIP + CONTAINMENT BOIL + DARKSABER!) ===
    float plasmaBoil = fbm(vec2(alongNorm * 14.0 - t * 18.0, p.x * 45.0 + t * 8.0));
    float tipTaper = mix(1.05, 0.64, smoothstep(0.65, 1.0, alongNorm));
    float bladeHalfW = (0.0150 * tipTaper) * (0.94 + 0.12 * plasmaBoil);

    // Subtle jagged plasma instability along the containment sheath
    float unstableOffset = (plasmaBoil - 0.5) * 0.0045 * smoothstep(0.0, 0.15, alongNorm);
    float dBlade = max(bladeDist + unstableOffset, 0.0);

    vec3 bladeLight = vec3(0.0);
    float coreBloom = 0.0;

    if (isDarksaber > 0.5) {
        // ICONIC DARKSABER: Pitch-black obsidian core absorbing light + crackling stark white-silver plasma rim!
        float darkCore = smoothstep(bladeHalfW * 1.12, bladeHalfW * 0.48, dBlade);
        res.darkCoreAlpha = darkCore * 0.94 * (1.0 - res.hiltAlpha);

        float crackle = pow(clamp(1.0 - abs(plasmaBoil * 2.0 - 1.0), 0.0, 1.0), 1.8);
        float rimLine = exp(-abs(dBlade - bladeHalfW * 1.08) * 135.0) * (0.85 + 0.65 * crackle) * hum;
        float outerWhite = exp(-dBlade * 24.0) * (0.55 + 0.35 * crackle) * (1.0 - darkCore * 0.85);
        float silverHaze = exp(-dBlade * 8.5) * 0.24 * (1.0 - darkCore * 0.85);

        bladeLight = vec3(0.96, 0.99, 1.0) * (rimLine * 1.35 + outerWhite * 0.92) + vec3(0.75, 0.86, 0.96) * silverHaze;
        coreBloom = clamp(rimLine * 0.72 + outerWhite * 0.35, 0.0, 1.0);
    } else {
        // CLASSIC HOLLYWOOD PLASMA SABER: 4-Layer Optical Camera Bloom Profile!
        float coreWhite = smoothstep(bladeHalfW * 1.22, bladeHalfW * 0.38, dBlade) * hum;
        float innerSheath = exp(-dBlade * 52.0) * 1.18 * hum;
        float midScatter = exp(-dBlade * 17.5) * 0.56 * hum;
        float wideAura = exp(-dBlade * 6.2) * 0.18;

        // Subtle longitudinal plasma flow shimmer inside the hot white rod
        float flowShimmer = 0.92 + 0.12 * sin(alongNorm * 38.0 - t * 44.0) * (0.5 + 0.5 * plasmaBoil);
        vec3 hotCoreCol = mix(vec3(1.0), col2, 0.08);
        vec3 midCol = mix(col, col2, 0.18);

        bladeLight = hotCoreCol * (coreWhite * 1.48 * flowShimmer)
            + col * (innerSheath * 0.98 + midScatter)
            + midCol * wideAura;
        coreBloom = clamp(coreWhite * 0.82 + innerSheath * 0.34, 0.0, 1.0);
    }

    // Emitter Plasma Flare + Thin Cinema Anamorphic Horizontal Glint right at the hilt collar!
    vec2 ep = p - emitter;
    float eDist = length(ep);
    float emitterFlare = exp(-eDist * 38.0) * 0.85 * hum;
    float anamGlint = exp(-abs(ep.y) * 175.0) * exp(-abs(ep.x) * 8.5) * 0.38 * hum;
    bladeLight += vec3(0.98, 0.99, 1.0) * (emitterFlare * 0.55) + col * (emitterFlare * 0.75 + anamGlint);

    // === 3. REAL SWING-DRIVEN ILM MOTION-BLUR FAN-ARC (ONLY APPEARS WHEN ACTUALLY SWINGING!) ===
    float absSwing = abs(swingRad);
    if (absSwing > 0.025) {
        // Polar coordinates anchored at emitter pivot (0 = straight up along blade)
        float rPivot = length(eToP);
        if (rPivot > 0.02 && rPivot < bladeLen * 1.04) {
            float pixAng = atan(eToP.x, -eToP.y); // 0 = blade axis, +right, -left
            // Trail sweeps behind current blade toward -swingRad
            float trailAng = -swingRad;
            float frac = (abs(trailAng) > 0.001) ? (pixAng / trailAng) : -1.0;
            if (frac > 0.0 && frac < 1.0) {
                float radialMask = smoothstep(0.02, 0.08, rPivot) * smoothstep(bladeLen * 1.04, bladeLen * 0.88, rPivot);
                float angularDecay = pow(1.0 - frac, 1.55) * smoothstep(0.0, 0.08, frac);
                float fanDensity = clamp(absSwing * 2.4, 0.0, 1.0) * radialMask * angularDecay;
                vec3 fanCol = (isDarksaber > 0.5) ? vec3(0.88, 0.94, 1.0) : mix(col, vec3(1.0), 0.28 * (1.0 - frac));
                bladeLight += fanCol * fanDensity * 0.88;
                coreBloom = max(coreBloom, fanDensity * 0.45);
            }
        }
    }

    // === 4. OBJECT / SURFACE PLUNGE MODE: MOLTEN SCORCH GLOW & SPUTTERING SPARKS AT BLADE BASE/TIP ===
    if (isPlungedObject == 1) {
        vec2 contactP = p - vec2(0.0, 0.045);
        float meltCore = exp(-length(vec2(contactP.x * 1.1, contactP.y * 2.6)) * 22.0) * hum;
        bladeLight += mix(vec3(1.0, 0.55, 0.14), col, 0.35) * meltCore * 1.15;
        for (int s = 0; s < 8; s++) {
            float fs = float(s);
            float seed = hash12(vec2(fs * 11.7, 3.3));
            float life = fract(t * (1.1 + seed * 1.1) + hash12(vec2(fs * 6.1, 14.3)));
            float dirX = (hash12(vec2(fs * 3.9, 8.1)) - 0.5) * 0.36;
            vec2 sp = vec2(dirX * life, 0.045 - life * (0.14 + seed * 0.14) + life * life * 0.16);
            float sd = length(p - sp);
            if (sd < 0.025) {
                float spDot = exp(-sd * 175.0) * smoothstep(1.0, 0.2, life);
                bladeLight += vec3(1.0, 0.82, 0.45) * spDot * 1.55;
            }
        }
    }

    // Keep blade light cleanly clipped off the opaque metal hilt lower body
    res.bladeRgb = bladeLight * (1.0 - res.hiltAlpha * 0.88);
    res.bloomMask = coreBloom * (1.0 - res.hiltAlpha * 0.85);
    return res;
}

// 2B: Dual-Wield Twin Sabers (2 Hands Raised!) with Live Sparking Plasma Clash When Blades Cross!
SaberSample fxDualWieldSabers(
    vec2 screenUv,
    float aspect,
    vec2 handA,
    vec2 handB,
    float scale,
    float t,
    vec3 col,
    vec3 col2,
    float swingRad
) {
    vec2 pA = (screenUv - handA);
    pA.x *= aspect;
    pA = rotate2D(pA, 0.28) / max(scale * 0.88, 0.35);

    vec2 pB = (screenUv - handB);
    pB.x *= aspect;
    pB = rotate2D(pB, -0.28) / max(scale * 0.88, 0.35);

    float ext = smoothstep(0.0, 0.40, t);
    SaberSample sA = evalHollywoodSaber(pA, t, col, col2, swingRad * 0.7, ext, 0);
    SaberSample sB = evalHollywoodSaber(pB, t + 0.17, col, col2, -swingRad * 0.7, ext, 0);

    SaberSample outS;
    outS.hiltAlpha = clamp(sA.hiltAlpha + sB.hiltAlpha, 0.0, 1.0);
    outS.hiltRgb = (sA.hiltAlpha >= sB.hiltAlpha) ? sA.hiltRgb : sB.hiltRgb;
    outS.darkCoreAlpha = clamp(sA.darkCoreAlpha + sB.darkCoreAlpha, 0.0, 0.94);
    outS.bladeRgb = sA.bladeRgb + sB.bladeRgb;
    outS.bloomMask = clamp(max(sA.bloomMask, sB.bloomMask), 0.0, 1.0);
    outS.lightDeltaP = (length(sA.lightDeltaP) < length(sB.lightDeltaP)) ? sA.lightDeltaP : sB.lightDeltaP;
    outS.humPulse = max(sA.humPulse, sB.humPulse);

    // If user brings both hands close together -> explosive cinema Saber Clash Flash & Sparks!
    float handSpan = length(vec2((handB.x - handA.x) * aspect, handB.y - handA.y));
    if (handSpan < 0.34) {
        float clashStr = smoothstep(0.34, 0.12, handSpan);
        vec2 clashCenter = (handA + handB) * 0.5 + vec2(0.0, -0.18 * scale);
        vec2 cp = screenUv - clashCenter;
        cp.x *= aspect;
        float cd = length(cp);
        float flash = exp(-cd * 18.0) * (0.85 + 0.35 * sin(t * 62.0)) * clashStr;
        float flareX = exp(-abs(cp.y) * 140.0) * exp(-abs(cp.x) * 6.5) * clashStr;
        outS.bladeRgb += vec3(1.0, 0.98, 0.92) * (flash * 1.4 + flareX * 0.85) + mix(col, vec3(1.0, 0.8, 0.3), 0.5) * exp(-cd * 8.0) * clashStr * 0.75;
        outS.bloomMask = max(outS.bloomMask, clamp(flash, 0.0, 1.0));
    }
    return outS;
}

// 2C: Crossed Duel Sabers (used for Background Only & Full Body Sentinel Framing!)
SaberSample fxCrossedDuelSabers(
    vec2 screenUv,
    float aspect,
    vec2 anchor,
    float scale,
    float t,
    vec3 col,
    vec3 col2
) {
    vec2 leftHilt = vec2(clamp(anchor.x - 0.24, 0.10, 0.42), clamp(anchor.y + 0.18, 0.48, 0.88));
    vec2 rightHilt = vec2(clamp(anchor.x + 0.24, 0.58, 0.90), clamp(anchor.y + 0.18, 0.48, 0.88));

    vec2 pL = (screenUv - leftHilt);
    pL.x *= aspect;
    pL = rotate2D(pL, -0.52) / max(scale * 1.05, 0.4);

    vec2 pR = (screenUv - rightHilt);
    pR.x *= aspect;
    pR = rotate2D(pR, 0.52) / max(scale * 1.05, 0.4);

    float ext = smoothstep(0.0, 0.45, t);
    SaberSample sL = evalHollywoodSaber(pL, t, col, col2, 0.0, ext, 0);
    SaberSample sR = evalHollywoodSaber(pR, t + 0.23, col, col2, 0.0, ext, 0);

    // Central plasma clash lock spark where the twin blades cross!
    vec2 crossPt = vec2(anchor.x, clamp(anchor.y - 0.04, 0.18, 0.72));
    vec2 cp = screenUv - crossPt;
    cp.x *= aspect;
    float cd = length(cp);
    float clashPulse = 0.75 + 0.30 * sin(t * 54.0);
    vec3 clashRgb = vec3(1.0, 0.98, 0.92) * exp(-cd * 24.0) * clashPulse * 1.15
        + mix(col, vec3(1.0, 0.82, 0.35), 0.45) * exp(-cd * 10.0) * 0.55;

    SaberSample outS;
    outS.hiltAlpha = clamp(sL.hiltAlpha + sR.hiltAlpha, 0.0, 1.0);
    outS.hiltRgb = (sL.hiltAlpha >= sR.hiltAlpha) ? sL.hiltRgb : sR.hiltRgb;
    outS.darkCoreAlpha = clamp(sL.darkCoreAlpha + sR.darkCoreAlpha, 0.0, 0.94);
    outS.bladeRgb = sL.bladeRgb + sR.bladeRgb + clashRgb;
    outS.bloomMask = clamp(max(max(sL.bloomMask, sR.bloomMask), exp(-cd * 18.0) * 0.85), 0.0, 1.0);
    outS.lightDeltaP = (length(sL.lightDeltaP) < length(sR.lightDeltaP)) ? sL.lightDeltaP : sR.lightDeltaP;
    outS.humPulse = max(sL.humPulse, sR.humPulse);
    return outS;
}

// Legacy signature alias kept cleanly for compatibility with any caller
vec3 fxLaserSword(vec2 p, float t, vec3 col) {
    SaberSample s = evalHollywoodSaber(p, t, col, vec3(1.0), 0.0, 1.0, 0);
    return s.bladeRgb + s.hiltRgb * s.hiltAlpha;
}
        """.trimIndent(),
        3 to """
// 3: Arcane Mandala Magic Circle
vec3 fxMagicCircle(vec2 p, float t, vec3 col) {
    float r = length(p);
    float a = atan(p.y, p.x);

    float ring1 = exp(-abs(r - 0.27) * 78.0);
    float ring2 = exp(-abs(r - 0.22) * 95.0) * (0.55 + 0.45 * smoothstep(0.1, 0.8, sin(a * 24.0 + t * 3.5)));
    float ring3 = exp(-abs(r - 0.13) * 85.0);

    // Dual counter-rotating sacred squares (8-point star)
    vec2 p1 = rotate2D(p, t * 0.9);
    vec2 p2 = rotate2D(p, -t * 0.9 + PI * 0.25);
    float sq1 = max(abs(p1.x), abs(p1.y));
    float sq2 = max(abs(p2.x), abs(p2.y));
    float star = exp(-abs(sq1 - 0.17) * 80.0) + exp(-abs(sq2 - 0.17) * 80.0);

    // Orbiting sparks
    float sparks = 0.0;
    for (int i = 0; i < 8; i++) {
        float fi = float(i);
        float sa = fi * (TAU / 8.0) + t * 2.1;
        vec2 sp = vec2(cos(sa), sin(sa)) * (0.27 + 0.02 * sin(t * 7.0 + fi));
        sparks += exp(-length(p - sp) * 65.0);
    }

    float mandala = ring1 * 1.2 + ring2 * 0.9 + ring3 * 0.8 + star * 0.85 + sparks * 1.1;
    float softGlow = exp(-abs(r - 0.24) * 10.0) * 0.42;
    return mix(col, vec3(1.0, 0.94, 0.72), clamp(mandala * 0.45, 0.0, 1.0)) * mandala + col * softGlow;
}
        """.trimIndent(),
        4 to """
// 4: Hold a 3D Spinning Planet
vec3 fxHoldPlanet(vec2 p, float t, vec3 col) {
    float radius = 0.19;
    float d = length(p);
    vec3 outCol = vec3(0.0);

    // Atmosphere & stardust around planet
    float halo = exp(-max(d - radius, 0.0) * 16.0) * 0.75;
    outCol += col * halo;

    if (d < radius) {
        float z = sqrt(max(radius * radius - d * d, 0.0));
        vec3 normal = normalize(vec3(p.x, -p.y, z));
        float lon = atan(normal.x, normal.z) + t * 0.65;
        float lat = asin(clamp(normal.y, -1.0, 1.0));
        vec2 sphUv = vec2(lon * 1.8, lat * 2.4);

        float continents = fbm(sphUv);
        float clouds = fbm(sphUv * 1.9 + vec2(t * 0.35, 3.1));

        vec3 oceanCol = col * 0.62 + vec3(0.02, 0.08, 0.25);
        vec3 landCol = mix(vec3(0.14, 0.68, 0.42), vec3(0.82, 0.72, 0.48), smoothstep(0.56, 0.78, continents));
        vec3 surface = mix(oceanCol, landCol, smoothstep(0.47, 0.54, continents));
        surface = mix(surface, vec3(0.95, 0.98, 1.0), smoothstep(0.60, 0.78, clouds) * 0.65);

        vec3 lightDir = normalize(vec3(-0.55, 0.48, 0.70));
        float diff = max(dot(normal, lightDir), 0.06);
        vec3 halfVec = normalize(lightDir + vec3(0.0, 0.0, 1.0));
        float spec = pow(max(dot(normal, halfVec), 0.0), 26.0) * (1.0 - smoothstep(0.47, 0.54, continents));
        float fresnel = pow(1.0 - max(normal.z, 0.0), 2.8);

        outCol = surface * (0.18 + 1.05 * diff) + vec3(0.85, 0.95, 1.0) * spec * 0.55 + col * fresnel * 1.15;
    }

    // Orbiting ring shimmer
    vec2 ringP = rotate2D(p, -0.35);
    float ringDist = abs(length(vec2(ringP.x * 0.62, ringP.y * 2.6)) - 0.195);
    float ringMask = (ringP.y > 0.0 || d > radius) ? 1.0 : 0.0;
    float ring = exp(-ringDist * 65.0) * 0.55 * ringMask;
    outCol += mix(col, vec3(1.0, 0.92, 0.75), 0.5) * ring;
    return outCol;
}
        """.trimIndent(),
        5 to """
// 5: Hyper Laser Eyes
vec3 fxLaserEyes(vec2 p, float t, vec3 col) {
    vec2 leftEye = vec2(-0.085, 0.0);
    vec2 rightEye = vec2(0.085, 0.0);
    vec2 leftTarget = vec2(-0.24, 0.58);
    vec2 rightTarget = vec2(0.24, 0.58);

    float dL = sdSegment(p, leftEye, leftTarget);
    float dR = sdSegment(p, rightEye, rightTarget);
    float pulse = 0.88 + 0.12 * sin(t * 50.0);

    float core = (exp(-dL * 85.0) + exp(-dR * 85.0)) * 1.5 * pulse;
    float beam = (exp(-dL * 22.0) + exp(-dR * 22.0)) * 0.95 * pulse;

    // Eye flare starbursts
    float flareL = exp(-length(p - leftEye) * 26.0) + exp(-abs(p.y - leftEye.y) * 90.0) * exp(-abs(p.x - leftEye.x) * 10.0) * 0.8;
    float flareR = exp(-length(p - rightEye) * 26.0) + exp(-abs(p.y - rightEye.y) * 90.0) * exp(-abs(p.x - rightEye.x) * 10.0) * 0.8;

    return vec3(1.0, 0.96, 0.96) * (core + (flareL + flareR) * 0.95) + col * (beam + (flareL + flareR) * 1.15);
}
        """.trimIndent(),
        6 to """
// 6: Supernova Energy Blast
vec3 fxEnergyBlast(vec2 p, float t, vec3 col) {
    float r = length(p);
    float a = atan(p.y, p.x);
    float waveCycle = fract(t * 0.85);
    float waveRadius = waveCycle * 0.55;
    float shockRing = exp(-abs(r - waveRadius) * 34.0) * (1.0 - waveCycle) * 1.3;

    float rays = pow(0.5 + 0.5 * sin(a * 16.0 + fbm(vec2(a * 3.0, t * 4.0)) * 4.0), 3.0);
    float radialBurst = rays * exp(-r * 3.8) * 1.15;
    float core = exp(-r * 11.0) * 1.8;

    return vec3(0.95, 0.99, 1.0) * (core + shockRing * 0.7) + col * (radialBurst + shockRing * 1.2 + exp(-r * 4.2) * 0.6);
}
        """.trimIndent(),
        7 to """
// 7: Spark Ring Arcane Portal
vec3 fxArcanePortal(vec2 p, float t, vec3 col) {
    vec2 ep = vec2(p.x * 1.18, p.y * 0.88);
    float r = length(ep);
    float a = atan(ep.y, ep.x);

    float ringNoise = fbm(vec2(a * 4.0 - t * 3.2, r * 12.0));
    float ringDist = abs(r - 0.28 - (ringNoise - 0.5) * 0.035);
    float mainRing = exp(-ringDist * 52.0) * 1.45;
    float halo = exp(-ringDist * 14.0) * 0.7;

    // Tangential spark streaks flying off portal edge
    float sparkStreaks = smoothstep(0.62, 0.95, noise2D(vec2(a * 14.0 - t * 6.5, r * 18.0 - t * 2.5)))
        * exp(-abs(r - 0.30) * 16.0);

    // Subtle cosmic interior shimmer
    float interior = smoothstep(0.27, 0.14, r) * (0.22 + 0.25 * fbm(ep * 9.0 + vec2(t * 0.8, -t * 0.5)));
    vec3 interiorCol = vec3(0.08, 0.12, 0.32) * interior;

    return interiorCol + mix(col, vec3(1.0, 0.95, 0.72), 0.55) * (mainRing + sparkStreaks * 1.25) + col * halo;
}
        """.trimIndent(),
        8 to """
// 8: Cyber Neon Edge Aura
vec3 fxNeonAura(vec2 screenUv, vec2 texUv, float t, vec3 col) {
    vec2 px = 1.6 / max(uResolution, vec2(1.0));
    float tl = dot(sampleSource(screenUv + vec2(-px.x, -px.y), texUv + vec2(-px.x, -px.y)), vec3(0.333));
    float tr = dot(sampleSource(screenUv + vec2( px.x, -px.y), texUv + vec2( px.x, -px.y)), vec3(0.333));
    float bl = dot(sampleSource(screenUv + vec2(-px.x,  px.y), texUv + vec2(-px.x,  px.y)), vec3(0.333));
    float br = dot(sampleSource(screenUv + vec2( px.x,  px.y), texUv + vec2( px.x,  px.y)), vec3(0.333));
    float gx = (tr + br) - (tl + bl);
    float gy = (bl + br) - (tl + tr);
    float edge = smoothstep(0.09, 0.42, sqrt(gx * gx + gy * gy));

    // Also add subtle pulsing energy halo if in studio mode
    float wave = 0.5 + 0.5 * sin(screenUv.y * 12.0 - t * 5.0);
    vec3 altCol = vec3(col.b, col.r, col.g);
    vec3 neon = mix(col, altCol, wave);
    float borderPulse = exp(-abs(length(screenUv - 0.5) - 0.34) * 18.0) * (1.0 - float(uHasVideo)) * 0.75;
    return neon * (edge * 1.45 + borderPulse);
}
        """.trimIndent(),
        10 to """
// 10: Cinematic Storm Rain
vec3 fxCinematicRain(vec2 uv, float t, vec3 col) {
    float rain = 0.0;
    for (int i = 0; i < 3; i++) {
        float fi = float(i) + 1.0;
        vec2 ruv = vec2(uv.x * (24.0 * fi) + uv.y * 4.2, uv.y * (4.0 * fi) - t * (3.8 + fi * 1.6));
        vec2 cell = floor(ruv);
        vec2 f = fract(ruv);
        float rnd = hash12(cell + fi * 19.3);
        float drop = smoothstep(0.92, 0.99, rnd)
            * smoothstep(0.18, 0.0, abs(f.x - 0.5))
            * smoothstep(0.0, 0.25, f.y)
            * smoothstep(1.0, 0.45, f.y);
        rain += drop * (0.55 / fi);
    }
    float flash = pow(max(0.0, sin(t * 2.7) * sin(t * 7.3)), 18.0) * 0.32;
    return mix(vec3(0.85, 0.93, 1.0), col, 0.45) * rain * 1.8 + col * flash;
}
        """.trimIndent(),
        11 to """
// 11: Aurora Magical Snowfall
vec3 fxMagicalSnow(vec2 uv, float t, vec3 col) {
    float snow = 0.0;
    for (int i = 0; i < 3; i++) {
        float fi = float(i) + 1.0;
        vec2 suv = vec2(uv.x * (7.0 * fi) + sin(t * 0.8 + uv.y * 4.0 + fi) * 0.35, uv.y * (10.0 * fi) - t * (0.55 + fi * 0.25));
        vec2 cell = floor(suv);
        vec2 f = fract(suv) - 0.5;
        float rnd = hash12(cell + fi * 11.7);
        vec2 offset = vec2(hash12(cell + 3.1) - 0.5, hash12(cell + 7.7) - 0.5) * 0.55;
        float dist = length(f - offset);
        float size = 0.08 + 0.08 * rnd;
        float flake = smoothstep(size, 0.0, dist) * step(0.45, rnd);
        snow += flake * (0.85 / fi);
    }
    return mix(vec3(1.0), col, 0.38) * snow * 1.15;
}
        """.trimIndent(),
        12 to """
// 12: Hollywood Meteor Impact (Blazing Asteroid Streak -> Crater Detonation & Shockwave)
vec3 fxMeteorStrike(vec2 p, float t, vec3 col) {
    float cycle = fract(t * 0.28);
    vec3 outCol = vec3(0.0);
    if (cycle < 0.42) {
        // Incoming diagonal blazing asteroid
        float fallT = cycle / 0.42;
        vec2 startPos = vec2(-0.42, -0.58);
        vec2 curPos = mix(startPos, vec2(0.0, 0.0), fallT * fallT);
        vec2 tailPos = mix(startPos, curPos, 0.45);
        float coreD = length(p - curPos);
        float trailD = sdSegment(p, curPos, tailPos);
        float fireNoise = fbm(p * 11.0 - vec2(-t * 6.0, t * 7.0));
        float head = exp(-coreD * 22.0) * 2.0;
        float trail = exp(-trailD * (16.0 - fireNoise * 6.0)) * (0.7 + 0.6 * fireNoise);
        outCol = vec3(1.0, 0.96, 0.84) * head + mix(col, vec3(1.0, 0.82, 0.25), 0.45) * trail;
    } else {
        // Massive explosion fireball + rising smoke plume + shockwave ring
        float expT = (cycle - 0.42) / 0.58;
        float r = length(p);
        float flash = exp(-r * 6.0) * exp(-expT * 5.5) * 2.4;
        float shockR = expT * 0.65;
        float ring = exp(-abs(r - shockR) * 32.0) * (1.0 - expT) * 1.3;
        float plumeN = fbm(vec2(p.x * 7.5, p.y * 6.5 + expT * 3.8));
        float blastRadius = 0.14 + expT * 0.26 + plumeN * 0.12;
        float fireCloud = smoothstep(blastRadius, blastRadius - 0.18, r) * (1.0 - expT * 0.85);
        vec3 craterHot = mix(col, vec3(1.0, 0.92, 0.52), clamp(plumeN * 1.2, 0.0, 1.0));
        outCol = vec3(1.0, 0.97, 0.90) * flash + craterHot * fireCloud * 1.35 + col * ring;
    }
    return outCol;
}
        """.trimIndent(),
        13 to """
// 13: Tornado Funnel Vortex with Swirling Debris
vec3 fxTornadoVortex(vec2 p, float t, vec3 col) {
    // Funnel stretches vertically from ground (y=+0.22) up into storm clouds (y=-0.52)
    float h = clamp((0.24 - p.y) / 0.78, 0.0, 1.0);
    float sway = sin(p.y * 8.0 - t * 3.6) * (0.03 + 0.04 * h);
    float funnelWidth = 0.035 + pow(h, 1.45) * 0.24;
    float dx = abs(p.x - sway);
    float inside = smoothstep(funnelWidth + 0.05, funnelWidth * 0.35, dx) * step(-0.55, p.y) * step(p.y, 0.26);

    float bands = fbm(vec2((p.x - sway) * 14.0 + t * 7.5, p.y * 9.0 - t * 2.2));
    float swirl = 0.55 + 0.45 * sin(p.y * 34.0 + bands * 6.0 - t * 11.0);
    float vortex = inside * (0.55 + 0.75 * bands) * swirl;

    // Ground dust collar + flying debris specks
    float dustBase = exp(-length(vec2(p.x * 0.8, (p.y - 0.22) * 2.2)) * 9.0) * (0.5 + 0.5 * fbm(p * 10.0 + t * 4.0));
    float debris = 0.0;
    for (int i = 0; i < 6; i++) {
        float fi = float(i);
        float dh = fract(fi * 0.17 + t * 0.22);
        float dw = 0.05 + pow(dh, 1.3) * 0.26;
        vec2 dp = vec2(sin(t * (5.0 + fi) + fi * 2.1) * dw, 0.22 - dh * 0.68);
        debris += exp(-length(p - dp) * 62.0);
    }

    vec3 funnelCol = mix(vec3(0.24, 0.29, 0.36), col, 0.58);
    return funnelCol * (vortex * 1.15 + dustBase * 0.9) + vec3(0.85, 0.92, 0.98) * debris * 0.75;
}
        """.trimIndent(),
        14 to """
// 14: Earthquake Molten Lava Fissure
vec3 fxEarthquakeFissure(vec2 p, float t, vec3 col) {
    float jag = (noise2D(vec2(p.x * 11.0, 2.3)) - 0.5) * 0.08
        + (noise2D(vec2(p.x * 26.0, 7.1)) - 0.5) * 0.03;
    float crackDist = abs(p.y - jag);
    float lengthMask = smoothstep(0.46, 0.14, abs(p.x));
    float pulse = 0.82 + 0.18 * sin(t * 9.0 + p.x * 14.0);

    float coreLava = smoothstep(0.035, 0.005, crackDist) * lengthMask * pulse;
    float magmaGlow = exp(-crackDist * 18.0) * lengthMask * (0.7 + 0.5 * fbm(p * 12.0 + vec2(0.0, t * 2.5)));

    // Secondary branch crack
    vec2 bp = rotate2D(p - vec2(0.08, 0.0), 0.52);
    float branch = exp(-abs(bp.y) * 55.0) * smoothstep(0.26, 0.02, abs(bp.x)) * 0.7;

    // Rising volcanic embers
    float embers = 0.0;
    for (int i = 0; i < 5; i++) {
        float fi = float(i);
        float c = fract(t * (0.45 + fi * 0.09) + fi * 0.21);
        vec2 ep = vec2((fi - 2.0) * 0.14 + sin(t * 3.0 + fi) * 0.04, -c * 0.34);
        embers += exp(-length(p - ep) * 58.0) * (1.0 - c);
    }

    return vec3(1.0, 0.95, 0.72) * coreLava * 1.6 + col * (magmaGlow * 1.25 + branch) + vec3(1.0, 0.78, 0.32) * embers;
}
        """.trimIndent(),
        15 to """
// 15: UFO Alien Tractor Beam
vec3 fxUfoAbduction(vec2 p, float t, vec3 col) {
    float hover = sin(t * 2.4) * 0.015;
    vec2 sp = p - vec2(0.0, hover);

    // Saucer hull & dome
    float hull = smoothstep(0.015, 0.0, length(vec2(sp.x * 0.55, sp.y * 3.2)) - 0.13);
    float dome = smoothstep(0.015, 0.0, length(vec2(sp.x * 1.1, (sp.y + 0.028) * 1.8)) - 0.075);
    float rimLights = 0.0;
    for (int i = 0; i < 5; i++) {
        float fi = float(i) - 2.0;
        vec2 lp = vec2(fi * 0.075, 0.004);
        float blink = 0.5 + 0.5 * sin(t * 9.0 - fi * 1.4);
        rimLights += exp(-length(sp - lp) * 75.0) * blink;
    }

    // Volumetric glowing cone tractor beam shining downward (sp.y > 0)
    float coneT = clamp(sp.y / 0.72, 0.0, 1.0);
    float coneHalfW = 0.06 + coneT * 0.24;
    float inCone = smoothstep(coneHalfW + 0.04, coneHalfW * 0.25, abs(sp.x)) * step(0.02, sp.y) * smoothstep(0.76, 0.15, sp.y);
    float scanRings = 0.6 + 0.4 * sin(sp.y * 42.0 - t * 9.5);
    float beam = inCone * (0.45 + 0.55 * scanRings) * (1.0 - coneT * 0.35);

    vec3 hullRgb = vec3(0.26, 0.32, 0.40) * max(hull, dome * 0.85);
    return hullRgb + vec3(0.95, 1.0, 0.98) * rimLights * 1.3 + col * (beam * 1.15 + rimLights * 0.7);
}
        """.trimIndent(),
        16 to """
// 16: Orbital Nuke & Tactical Missile Strike
vec3 fxOrbitalMissile(vec2 p, float t, vec3 col) {
    float cycle = fract(t * 0.26);
    float r = length(p);
    if (cycle < 0.45) {
        // Tactical orbital laser target lock-on
        float lockScale = mix(1.4, 0.85, cycle / 0.45);
        float ring = exp(-abs(r - 0.18 * lockScale) * 85.0);
        float crossH = exp(-abs(p.y) * 90.0) * step(0.06, abs(p.x)) * step(abs(p.x), 0.24 * lockScale);
        float crossV = exp(-abs(p.x) * 90.0) * step(0.06, abs(p.y)) * step(abs(p.y), 0.24 * lockScale);
        float blink = 0.55 + 0.45 * sin(t * 28.0);
        // Dropping missile streak near end of lock
        float dropMask = smoothstep(0.30, 0.45, cycle);
        float missileY = mix(-0.62, 0.0, (cycle - 0.30) / 0.15);
        float missile = exp(-sdSegment(p, vec2(0.0, missileY), vec2(0.0, missileY - 0.18)) * 48.0) * dropMask;
        return col * (ring + crossH + crossV) * blink + vec3(1.0, 0.95, 0.8) * missile * 1.8;
    } else {
        // Thermonuclear blast + mushroom cap + expanding shockwave
        float bt = (cycle - 0.45) / 0.55;
        float blindingFlash = exp(-r * 3.8) * exp(-bt * 4.5) * 2.6;
        float shockR = bt * 0.72;
        float shock = exp(-abs(r - shockR) * 28.0) * (1.0 - bt) * 1.45;
        vec2 capP = vec2(p.x * 0.75, (p.y + bt * 0.24) * 1.3);
        float capNoise = fbm(capP * 8.0 - vec2(0.0, t * 2.5));
        float cap = smoothstep(0.24 + capNoise * 0.08, 0.04, length(capP)) * (1.0 - bt * 0.7);
        float stem = exp(-abs(p.x) * 16.0) * step(-bt * 0.22, p.y) * step(p.y, 0.08) * (1.0 - bt * 0.75);
        vec3 fire = mix(col, vec3(1.0, 0.90, 0.45), capNoise);
        return vec3(1.0, 0.98, 0.92) * blindingFlash + fire * (cap * 1.35 + stem * 0.95) + col * shock;
    }
}
        """.trimIndent(),
        17 to """
// 17: Pressurized Flamethrower Jet
vec3 fxFlamethrowerJet(vec2 p, float t, vec3 col) {
    // Blasts horizontally to the right (p.x > 0) and expands into billowing fire
    float along = clamp(p.x / 0.65, 0.0, 1.0);
    float maskX = smoothstep(-0.02, 0.04, p.x) * smoothstep(0.72, 0.42, p.x);
    float jetSpread = 0.032 + along * 0.16;
    float turb = (fbm(vec2(p.x * 8.0 - t * 11.0, p.y * 10.0)) - 0.5) * (0.04 + along * 0.16);
    float distY = abs(p.y - turb);
    float core = exp(-distY * (42.0 - along * 22.0)) * maskX * (1.0 - along * 0.45);
    float body = smoothstep(jetSpread, 0.0, distY) * maskX * (0.65 + 0.65 * fbm(vec2(p.x * 12.0 - t * 14.0, p.y * 12.0)));
    return vec3(1.0, 0.96, 0.80) * core * 1.65 + mix(col, vec3(1.0, 0.82, 0.25), 0.35) * body * 1.25;
}
        """.trimIndent(),
        18 to """
// 18: Haunted Ghost Apparition (Horror & Pranks)
vec3 fxGhostApparition(vec2 p, float t, vec3 col) {
    float driftX = sin(t * 1.7) * 0.04;
    float driftY = cos(t * 2.1) * 0.025;
    vec2 gp = p - vec2(driftX, driftY);

    float wisp = fbm(vec2(gp.x * 7.0, gp.y * 5.0 - t * 1.6));
    float head = smoothstep(0.11, 0.02, length(gp - vec2(0.0, -0.14)));
    float torsoW = 0.13 + clamp((gp.y + 0.10) * 0.35, 0.0, 0.14);
    float cloak = smoothstep(torsoW + wisp * 0.08, 0.02, abs(gp.x)) * step(-0.14, gp.y) * smoothstep(0.36, 0.05, gp.y);
    float flicker = 0.55 + 0.45 * step(0.18, noise2D(vec2(t * 13.0, 1.0)));

    // Eerie hollow glowing spectral eyes
    float eyeL = exp(-length(gp - vec2(-0.036, -0.145)) * 95.0);
    float eyeR = exp(-length(gp - vec2( 0.036, -0.145)) * 95.0);
    float ghostBody = max(head, cloak * (0.5 + 0.7 * wisp)) * flicker;
    float mist = exp(-length(gp) * 4.2) * wisp * 0.45;

    return col * (ghostBody * 0.78 + mist) + vec3(1.0, 0.98, 1.0) * (eyeL + eyeR) * 1.45 * flicker;
}
        """.trimIndent(),
        19 to """
// 19: Poltergeist Paranormal Static & Horror Blackout
vec3 fxPoltergeistStatic(vec2 screenUv, float t, vec3 col) {
    float burst = step(0.70, noise2D(vec2(floor(t * 9.0), 4.7)));
    float grain = hash12(floor(screenUv * uResolution * 0.45) + fract(t * 37.0) * 100.0);
    float scanBar = exp(-abs(screenUv.y - fract(t * 0.55)) * 28.0);
    float edgeDark = smoothstep(0.35, 0.92, length(screenUv - 0.5));
    float spookFlash = burst * (0.45 * grain + 0.35 * scanBar);
    return col * (spookFlash + scanBar * 0.25) + vec3(0.05, 0.12, 0.08) * grain * 0.18 - vec3(edgeDark * 0.22);
}
        """.trimIndent(),
        20 to """
// 20: Majestic Sweeping Energy Wings (Phoenix / Angel / Cyber — Behind-Person Ready!)
vec3 fxEnergyWings(vec2 p, float t, vec3 col, vec3 col2) {
    vec2 mp = vec2(abs(p.x), p.y); // Symmetrical left + right wings
    float flap = sin(t * 3.1 - mp.x * 5.0) * 0.045 * mp.x;
    float featherSum = 0.0;
    for (int i = 0; i < 6; i++) {
        float fi = float(i);
        float len = 0.46 - fi * 0.045;
        float archY = -0.22 + fi * 0.072 + flap;
        vec2 root = vec2(0.03, -0.02 + fi * 0.025);
        vec2 tip = vec2(len, archY + (mp.x * mp.x) * 0.35);
        float d = sdSegment(mp, root, tip);
        float wNoise = fbm(vec2(mp.x * 9.0 - t * 3.2, mp.y * 10.0 + fi));
        float plume = exp(-d * (24.0 - fi * 1.4)) * (0.65 + 0.55 * wNoise);
        featherSum += plume * (1.0 - fi * 0.08);
    }
    float spineGlow = exp(-length(p * vec2(2.2, 1.0)) * 9.0) * 0.75;
    vec3 wingGrad = mix(col2, col, smoothstep(0.05, 0.44, mp.x));
    return wingGrad * featherSum * 1.15 + mix(vec3(1.0), col2, 0.4) * spineGlow;
}
        """.trimIndent(),
        21 to """
// 21: Sci-Fi 3D Hologram Scanner & Projection
vec3 fxHologramScan(vec2 p, float t, vec3 col, vec3 col2) {
    float r = length(p);
    float scanLine = 0.72 + 0.28 * sin(p.y * 190.0 - t * 14.0);
    float outerRing = exp(-abs(r - 0.28) * 70.0);
    float innerRing = exp(-abs(r - 0.16) * 80.0);
    float sweepAng = atan(p.y, p.x);
    float radarBeam = smoothstep(0.45, 1.0, cos(sweepAng - t * 3.0)) * smoothstep(0.30, 0.02, r) * 0.55;
    float grid = (exp(-abs(fract((p.x + t * 0.08) * 10.0) - 0.5) * 45.0)
        + exp(-abs(fract(p.y * 10.0) - 0.5) * 45.0)) * smoothstep(0.29, 0.08, r) * 0.45;
    vec3 holo = mix(col, col2, 0.5 + 0.5 * sin(r * 18.0 - t * 4.0));
    return holo * (outerRing * 1.3 + innerRing * 0.9 + radarBeam + grid) * scanLine;
}
        """.trimIndent(),
        22 to """
// 22: Premium Multi-Shell Aerial Festival Fireworks (Chrysanthemum + Willow Gravity Droop + Strobe Crackle)
vec3 fxFestivalFireworks(vec2 screenUv, vec2 anchor, float aspect, float scale, float t, vec3 col, vec3 col2) {
    vec3 sum = vec3(0.0);
    vec2 shift = (anchor - vec2(0.5, 0.42)) * 0.55;

    for (int s = 0; s < 3; s++) {
        float fs = float(s);
        float cycleTime = t * 0.52 + fs * 0.37;
        float cycleId = floor(cycleTime);
        float phase = fract(cycleTime);

        float rx = 0.24 + 0.52 * hash12(vec2(cycleId * 7.3 + fs * 19.1, 2.4));
        float ry = 0.20 + 0.28 * hash12(vec2(cycleId * 11.7 + fs * 13.3, 8.9));
        vec2 center = clamp(vec2(rx, ry) + shift, vec2(0.14), vec2(0.86));
        vec3 shellCol = (s == 1) ? col2 : ((s == 2) ? mix(col, col2, 0.5) : col);
        vec3 tipCol = (s == 1) ? col : col2;

        vec2 dp = (screenUv - center) * vec2(aspect, 1.0) / max(scale, 0.35);

        if (phase < 0.24) {
            // Rising golden comet rocket launch with glowing tail
            float rise = phase / 0.24;
            float easeRise = 1.0 - (1.0 - rise) * (1.0 - rise);
            vec2 head = vec2(sin(rise * 9.0 + fs) * 0.012, mix(0.52, 0.0, easeRise));
            vec2 tail = vec2(sin((rise - 0.14) * 9.0 + fs) * 0.012, mix(0.52, 0.0, max(0.0, easeRise - 0.22)));
            float dComet = sdSegment(dp, tail, head);
            float streak = exp(-dComet * 95.0) * (1.0 - rise * 0.3);
            float headGlow = exp(-length(dp - head) * 52.0);
            sum += vec3(1.0, 0.88, 0.58) * (streak * 0.9 + headGlow * 1.4);
        } else {
            // Aerial burst detonation + willow gravity sparks + strobe crackle
            float bt = (phase - 0.24) / 0.76;
            float fade = smoothstep(1.0, 0.16, bt);
            float expand = 1.0 - exp(-bt * 4.4);
            float coreFlash = exp(-length(dp) * (9.0 + bt * 14.0)) * exp(-bt * 7.5);
            float skyBloom = exp(-length(dp) * 3.8) * fade * 0.28;
            sum += mix(vec3(1.0, 0.97, 0.88), shellCol, 0.35) * coreFlash * 1.9 + shellCol * skyBloom;

            for (int j = 0; j < 18; j++) {
                float fj = float(j);
                float h1 = hash12(vec2(cycleId * 3.1 + fs * 17.0, fj * 5.7));
                float h2 = hash12(vec2(fj * 9.3 + fs, cycleId * 7.1));
                float ang = (fj / 18.0) * TAU + h1 * 0.32;
                float spd = (0.14 + 0.20 * h2) * (j % 2 == 0 ? 1.0 : 0.62);
                vec2 dir = vec2(cos(ang), sin(ang));

                float grav = 0.15 * bt * bt;
                vec2 sparkHead = dir * spd * expand + vec2(0.0, grav);
                float btPrev = max(0.0, bt - 0.075);
                float expandPrev = 1.0 - exp(-btPrev * 4.4);
                vec2 sparkTail = dir * spd * expandPrev + vec2(0.0, 0.15 * btPrev * btPrev);

                float segD = sdSegment(dp, sparkTail, sparkHead);
                float headD = length(dp - sparkHead);
                float twinkle = 0.68 + 0.32 * sin(t * 42.0 + fj * 6.3 + fs * 4.0);
                float strobe = smoothstep(0.45, 0.85, bt) * step(0.65, sin(t * 58.0 + fj * 11.1)) * 0.85;

                float trail = exp(-segD * 125.0) * 0.95;
                float tip = exp(-headD * 68.0) * (1.25 + strobe) * twinkle;
                vec3 pCol = mix(shellCol, tipCol, smoothstep(0.2, 0.8, bt) * (j % 3 == 0 ? 1.0 : 0.35));
                sum += (pCol * trail + mix(pCol, vec3(1.0, 0.98, 0.9), 0.65) * tip) * fade;
            }
        }
    }
    return sum * 1.12;
}
        """.trimIndent(),
        23 to """
// 23: Magical 3D-Parallax Floating Sky Lanterns (Yi Peng / Diwali / Lantern Festival / Obon)
vec3 fxFloatingLanterns(vec2 screenUv, float aspect, float t, vec3 col, vec3 col2) {
    vec3 sum = vec3(0.0);
    for (int i = 0; i < 14; i++) {
        float fi = float(i);
        float depth = 0.42 + 0.58 * (float(i % 4) / 3.0); // Far misty to near crisp
        float seedX = hash12(vec2(fi * 13.7, 4.1));
        float seedY = hash12(vec2(fi * 29.3, 9.7));
        float riseSpeed = (0.045 + 0.045 * depth);
        float ly = 1.14 - fract(seedY + t * riseSpeed) * 1.28;
        float sway = sin(t * (0.75 + 0.35 * depth) + fi * 2.4) * 0.038 * depth;
        float lx = fract(seedX + sway + 1.0);

        vec2 lp = (screenUv - vec2(lx, ly)) * vec2(aspect, 1.0) / (0.042 + 0.044 * depth);

        // Tapered silk paper lantern body (wider upper crown, gently narrower flame opening at bottom)
        float taper = 1.0 + clamp(-lp.y * 0.34, -0.22, 0.28);
        vec2 shapeP = vec2(lp.x / taper, lp.y * 0.78);
        float bodyDist = length(shapeP);
        float bodyMask = smoothstep(0.56, 0.36, bodyDist);

        // Warm flickering internal candle core near lower interior
        float flicker = 0.88 + 0.12 * sin(t * 11.0 + fi * 5.7) * sin(t * 7.3 + fi);
        float flameCore = exp(-length(lp - vec2(0.0, 0.22)) * 4.2) * flicker;
        float silkGrad = smoothstep(-0.55, 0.35, lp.y);
        float rimRib = 0.88 + 0.12 * cos(lp.x * 11.0);

        // Soft atmospheric halo around lantern
        float halo = exp(-bodyDist * 2.15) * (0.28 + 0.22 * depth) * flicker;
        float baseEdge = smoothstep(0.42, 0.62, lp.y) * smoothstep(0.68, 0.45, lp.y) * smoothstep(0.45, 0.12, abs(lp.x));

        vec3 paperCol = mix(col, col2, silkGrad * 0.65);
        vec3 lanternRgb = paperCol * bodyMask * rimRib * (0.65 + 0.65 * silkGrad)
            + vec3(1.0, 0.93, 0.72) * flameCore * (bodyMask * 1.15 + 0.35)
            + mix(col, col2, 0.4) * halo
            - vec3(0.18) * baseEdge * bodyMask;

        float edgeFade = smoothstep(-0.08, 0.14, ly) * smoothstep(1.12, 0.85, ly);
        sum += max(lanternRgb, vec3(0.0)) * (0.42 + 0.65 * depth) * edgeFade;
    }

    // Subtle rising warm golden ember motes
    for (int m = 0; m < 10; m++) {
        float fm = float(m);
        float mx = hash12(vec2(fm * 7.1, 31.3)) + sin(t * 1.4 + fm) * 0.025;
        float my = 1.05 - fract(hash12(vec2(fm * 19.7, 5.2)) + t * 0.12) * 1.10;
        vec2 mp = (screenUv - vec2(fract(mx), my)) * vec2(aspect, 1.0);
        float mote = exp(-length(mp) * 130.0) * (0.55 + 0.45 * sin(t * 9.0 + fm * 3.0));
        sum += mix(col2, vec3(1.0, 0.95, 0.8), 0.6) * mote * 0.9;
    }
    return sum;
}
        """.trimIndent(),
        24 to """
// 24: Explosive Holi & Carnaval Volumetric Color Powder Burst (Multi-Octave Pigment Clouds)
vec3 fxColorPowderBurst(vec2 p, float t, vec3 col, vec3 col2) {
    float cycle = fract(t * 0.38);
    float burstCurve = 1.0 - exp(-cycle * 5.2);
    float fade = smoothstep(1.0, 0.22, cycle);
    float r = length(p);
    float ang = atan(p.y, p.x);

    // Rich festive 3rd accent derived harmonically from col & col2
    vec3 col3 = normalize(vec3(col2.g + 0.25, col.b + 0.25, col.r + 0.25)) * 1.15;

    // Swirling curl-like powder advection
    vec2 adv = vec2(cos(ang + r * 2.4 - cycle * 1.4), sin(ang + r * 2.4 - cycle * 1.4)) * r;
    float cloudA = fbm(adv * 4.8 - vec2(cycle * 2.6, cycle * 1.8));
    float cloudB = fbm(rotate2D(adv, 1.7) * 6.4 + vec2(cycle * 2.1, -cycle * 2.3));
    float cloudC = fbm(p * 9.5 - normalize(p + vec2(0.0001)) * cycle * 4.5);

    float maxR = 0.14 + burstCurve * 0.44;
    float radialEnv = smoothstep(maxR + 0.16 * cloudA, maxR * 0.12, r);
    float billow = smoothstep(0.24, 0.78, cloudA * 0.62 + cloudB * 0.38) * radialEnv;
    float fineDust = smoothstep(0.46, 0.88, cloudC) * smoothstep(maxR + 0.24, 0.04, r) * 0.85;

    // Polychromatic lobe blending so Holi / Carnaval bursts feel explosive and layered
    float lobe1 = 0.5 + 0.5 * sin(ang * 2.0 + cloudA * 4.0 + 0.5);
    float lobe2 = 0.5 + 0.5 * cos(ang * 3.0 - cloudB * 3.5);
    vec3 pigment = mix(col, col2, lobe1);
    pigment = mix(pigment, col3, lobe2 * 0.38);

    // Core shock puff + sparkling pigment particles flying outward
    float corePuff = exp(-r * 6.5) * exp(-cycle * 3.2) * 1.15;
    vec3 particles = vec3(0.0);
    for (int i = 0; i < 16; i++) {
        float fi = float(i);
        float a = (fi / 16.0) * TAU + hash12(vec2(fi, 2.7)) * 0.4;
        float sp = 0.16 + 0.34 * hash12(vec2(fi * 5.3, 8.1));
        vec2 pos = vec2(cos(a), sin(a)) * sp * burstCurve + vec2(0.0, 0.08 * cycle * cycle);
        float dotG = exp(-length(p - pos) * (58.0 + 30.0 * hash12(vec2(fi, 11.0))));
        vec3 dCol = (i % 3 == 0) ? col : ((i % 3 == 1) ? col2 : col3);
        particles += mix(dCol, vec3(1.0), 0.35) * dotG;
    }

    return (pigment * (billow * 1.15 + fineDust * 0.7) + mix(col, vec3(1.0), 0.55) * corePuff + particles * 1.1) * fade;
}
        """.trimIndent(),
        25 to """
// 25: Hand-Tracked Blazing Sparkler Wand & Golden Light-Painting Ribbon (Diwali / Hanukkah / Birthday)
vec3 fxSparklerWand(vec2 p, float t, vec3 col, vec3 col2) {
    // Sweeping graceful calligraphy figure-8 path around the user's hand anchor
    vec2 tipNow = vec2(sin(t * 2.3) * 0.14, sin(t * 4.6) * 0.065);
    vec3 sum = vec3(0.0);

    // Persistent luminous light-painting ribbon trail
    vec2 prevPos = tipNow;
    for (int s = 1; s <= 10; s++) {
        float fs = float(s);
        float ts = t - fs * 0.055;
        vec2 currPos = vec2(sin(ts * 2.3) * 0.14, sin(ts * 4.6) * 0.065);
        float segD = sdSegment(p, prevPos, currPos);
        float fade = 1.0 - fs / 11.0;
        float ribbonCore = exp(-segD * (75.0 + fs * 5.0)) * fade;
        float ribbonGlow = exp(-segD * 20.0) * fade * 0.45;
        sum += mix(col2, col, fs / 10.0) * ribbonGlow + vec3(1.0, 0.96, 0.85) * ribbonCore * 0.85;
        prevPos = currPos;
    }

    // Incandescent tip core + optical 6-point star diffraction flare
    vec2 tp = p - tipNow;
    float tr = length(tp);
    float flicker = 0.82 + 0.18 * sin(t * 53.0);
    float whiteCore = exp(-tr * 36.0) * 1.8 * flicker;
    float halo = exp(-tr * 8.5) * 0.75;
    float flareH = exp(-abs(tp.y) * 95.0) * exp(-abs(tp.x) * 9.0);
    float flareD1 = exp(-abs(tp.x * 0.866 + tp.y * 0.5) * 105.0) * exp(-tr * 12.0);
    float flareD2 = exp(-abs(tp.x * 0.866 - tp.y * 0.5) * 105.0) * exp(-tr * 12.0);
    sum += vec3(1.0, 0.98, 0.92) * (whiteCore + (flareH + flareD1 + flareD2) * 0.85) + col * halo;

    // 18 blazing ballistic wire-sparks spitting radially outward
    for (int j = 0; j < 18; j++) {
        float fj = float(j);
        float life = fract(t * (1.8 + 0.8 * hash12(vec2(fj, 1.3))) + hash12(vec2(fj, 7.9)));
        float seed = floor(t * (1.8 + 0.8 * hash12(vec2(fj, 1.3))) + hash12(vec2(fj, 7.9)));
        float ang = hash12(vec2(fj * 5.1, seed * 3.7)) * TAU;
        float spd = 0.14 + 0.18 * hash12(vec2(seed, fj * 11.3));
        vec2 head = vec2(cos(ang), sin(ang)) * spd * life + vec2(0.0, 0.10 * life * life);
        vec2 tail = vec2(cos(ang), sin(ang)) * spd * max(0.0, life - 0.18) + vec2(0.0, 0.10 * max(0.0, life - 0.18) * max(0.0, life - 0.18));
        float sd = sdSegment(tp, tail, head);
        float sparkFade = smoothstep(1.0, 0.15, life) * (0.7 + 0.3 * sin(t * 70.0 + fj));
        float needle = exp(-sd * 155.0) * sparkFade;
        float tipDot = exp(-length(tp - head) * 85.0) * sparkFade;
        sum += mix(col, col2, life) * needle * 1.15 + vec3(1.0, 0.96, 0.82) * tipDot * 1.3;
    }
    return sum;
}
        """.trimIndent(),
        26 to """
// 26: 3D-Tumbling Confetti, Marigold, Sakura, Shamrock & Rose Petal Shower
vec3 fxConfettiPetals(vec2 screenUv, float aspect, float t, vec3 col, vec3 col2) {
    vec3 sum = vec3(0.0);
    vec3 col3 = vec3(1.0, 0.92, 0.65);

    for (int i = 0; i < 24; i++) {
        float fi = float(i);
        float depth = 0.45 + 0.55 * (float(i % 4) / 3.0);
        float sx = hash12(vec2(fi * 17.3, 3.1));
        float sy = hash12(vec2(fi * 23.9, 8.7));
        float fallSpd = 0.11 + 0.12 * depth;
        float py = fract(sy + t * fallSpd) * 1.16 - 0.08;
        float wind = sin(t * (1.4 + 0.6 * depth) + fi * 1.9) * 0.055 + t * 0.025 * (i % 2 == 0 ? 1.0 : -0.6);
        float px = fract(sx + wind + 10.0);

        vec2 pp = (screenUv - vec2(px, py)) * vec2(aspect, 1.0);
        float spin = t * (2.6 + 1.8 * hash12(vec2(fi, 4.4))) + fi * 2.1;
        pp = rotate2D(pp, spin);

        // Realistic 3D tumble flip foreshortening + specular flash when edge catches light
        float flip = 0.24 + 0.76 * abs(cos(t * 3.8 + fi * 3.3));
        float size = (0.011 + 0.011 * depth);
        vec2 shape = vec2(pp.x / size, pp.y / (size * 0.62 * flip));
        float d = length(shape);
        float petal = smoothstep(1.0, 0.48, d);

        float glint = pow(max(1.0 - abs(cos(t * 3.8 + fi * 3.3)), 0.0001), 4.0) * 1.1;
        vec3 pCol = (i % 3 == 0) ? col : ((i % 3 == 1) ? col2 : mix(col, col3, 0.6));
        float softGlow = exp(-d * 1.9) * 0.26 * depth;
        sum += (pCol * (0.85 + 0.35 * depth) + vec3(1.0, 0.98, 0.92) * glint) * petal + pCol * softGlow;
    }
    return sum * 1.05;
}
        """.trimIndent(),
        27 to """
// 27: Sculpted Celestial Crescent Moon, Geometric Starlight & Aurora (Ramadan / Eid / Matariki / Mid-Autumn)
vec3 fxCrescentStarlight(vec2 p, float t, vec3 col, vec3 col2) {
    vec3 sum = vec3(0.0);

    // Subtle flowing celestial aurora mist ribbon across upper background
    float auroraWave = sin(p.x * 4.5 + t * 0.9) * 0.08 + fbm(vec2(p.x * 3.5 + t * 0.25, p.y * 5.0)) * 0.14;
    float auroraBand = exp(-abs(p.y + 0.05 - auroraWave) * 7.5) * smoothstep(0.65, 0.05, abs(p.x));
    sum += mix(col, col2, 0.5 + 0.5 * sin(p.x * 5.0 - t)) * auroraBand * 0.36;

    // Sculpted glowing golden Crescent Moon (smooth analytic dual-circle subtraction)
    vec2 mp = p - vec2(0.0, -0.06);
    float outerR = 0.19;
    float dOuter = length(mp) - outerR;
    float dInner = length(mp - vec2(0.068, -0.032)) - (outerR * 0.86);
    float crescentMask = smoothstep(0.012, -0.010, dOuter) * smoothstep(-0.014, 0.014, dInner);
    float crescentEdge = exp(-abs(dOuter) * 42.0) * smoothstep(-0.03, 0.05, dInner) * 0.85;
    float moonHalo = exp(-max(dOuter, 0.0) * 8.5) * 0.52;
    float shimmer = 0.92 + 0.08 * sin(t * 3.4);

    vec3 moonCol = mix(col, vec3(1.0, 0.97, 0.86), 0.55);
    sum += moonCol * (crescentMask * 1.25 + crescentEdge) * shimmer + mix(col, col2, 0.35) * moonHalo;

    // Sacred 8-point geometric starburst right beside crescent horns
    vec2 sp = mp - vec2(0.115, -0.055);
    float sr = length(sp);
    float sAng = atan(sp.y, sp.x) + t * 0.45;
    float star8 = (0.45 + 0.55 * pow(max(abs(cos(sAng * 4.0)), 0.0001), 6.0));
    float mainStar = exp(-sr * (28.0 / max(star8, 0.25))) * (0.85 + 0.25 * sin(t * 5.2));
    sum += mix(col2, vec3(1.0, 0.99, 0.90), 0.72) * mainStar * 1.45;

    // 9 shimmering Pleiades / festive twinkling stars with delicate cross-diffraction flares
    for (int i = 0; i < 9; i++) {
        float fi = float(i);
        float a = (fi / 9.0) * TAU + 0.4;
        float dist = 0.24 + 0.16 * hash12(vec2(fi * 7.7, 2.3));
        vec2 stPos = vec2(cos(a) * dist * 1.15, sin(a) * dist * 0.78 - 0.04);
        vec2 dp = p - stPos;
        float tw = 0.55 + 0.45 * sin(t * (3.2 + fi * 0.7) + fi * 2.3);
        float core = exp(-length(dp) * 85.0);
        float crossF = (exp(-abs(dp.x) * 190.0) * exp(-abs(dp.y) * 28.0)
            + exp(-abs(dp.y) * 190.0) * exp(-abs(dp.x) * 28.0)) * 0.65;
        vec3 stCol = (i % 2 == 0) ? mix(col, vec3(1.0), 0.65) : mix(col2, vec3(1.0), 0.65);
        sum += stCol * (core * 1.2 + crossF) * tw;
    }
    return sum;
}
        """.trimIndent(),
        28 to """
// 28: High-Speed Crystalline Songkran Water Splash & Prismatic Rainbow Spray
vec3 fxWaterSplashSurge(vec2 p, float t, vec3 col, vec3 col2) {
    float cycle = fract(t * 0.54);
    float burst = 1.0 - exp(-cycle * 5.5);
    float fade = smoothstep(1.0, 0.25, cycle);
    float r = length(p);
    float ang = atan(p.y, p.x);

    // Domain-warped fluid liquid crown tendrils radiating outward
    float waveN = fbm(vec2(ang * 3.8 + sin(r * 6.0), r * 8.0 - cycle * 6.0));
    float crownR = (0.08 + burst * 0.36) * (0.72 + 0.55 * waveN);
    float liquidBody = smoothstep(crownR + 0.04, crownR - 0.04, r) * smoothstep(0.01, 0.08, r);
    // Crisp Fresnel specular liquid rim + caustic web
    float rimSpec = exp(-abs(r - crownR) * 48.0) * (0.7 + 0.6 * waveN);
    float caustics = pow(max(smoothstep(0.42, 0.85, fbm(p * 15.0 - normalize(p + vec2(0.0001)) * cycle * 7.0)), 0.0001), 2.2) * liquidBody;

    // Subtle sunlit prismatic rainbow dispersion along high-speed spray edges
    vec3 prism = vec3(
        exp(-abs(r - crownR - 0.009) * 55.0),
        exp(-abs(r - crownR) * 55.0),
        exp(-abs(r - crownR + 0.009) * 55.0)
    ) * 0.45;

    vec3 waterCol = mix(col, col2, 0.4 + 0.4 * waveN);
    vec3 sum = waterCol * (liquidBody * 0.48 + caustics * 0.95)
        + mix(waterCol, vec3(1.0, 0.99, 1.0), 0.78) * rimSpec * 1.15
        + prism * (0.65 + 0.35 * sin(ang * 5.0));

    // 18 airborne crystal splash droplets arcing outward with glossy specular highlights
    for (int i = 0; i < 18; i++) {
        float fi = float(i);
        float a = (fi / 18.0) * TAU + hash12(vec2(fi, 5.1)) * 0.35;
        float sp = 0.16 + 0.32 * hash12(vec2(fi * 8.3, 1.9));
        vec2 pos = vec2(cos(a), sin(a)) * sp * burst + vec2(0.0, 0.14 * cycle * cycle);
        vec2 dp = p - pos;
        float rad = 0.012 + 0.012 * hash12(vec2(fi, 9.4));
        float drop = smoothstep(rad, rad * 0.45, length(dp));
        float specDot = exp(-length(dp - vec2(-rad * 0.28, -rad * 0.28)) * (2.6 / rad));
        sum += (mix(col, col2, 0.5) * drop * 0.75 + vec3(1.0) * specDot * 1.15);
    }

    return sum * fade;
}
        """.trimIndent(),
        29 to """
// 29: Tech-Armor Arc Reactor & Repulsor Plasma Cannon (Armored Hero Archetype)
vec3 fxRepulsorBeam(vec2 p, float t, vec3 col, vec3 col2) {
    float r = length(p);
    float ang = atan(p.y, p.x);
    float cycle = fract(t * 0.52);
    float charge = smoothstep(0.0, 0.58, cycle);
    float fireD = (cycle - 0.64) * 9.0;
    float firePulse = exp(-(fireD * fireD));

    // Mechanical glowing arc-reactor turbine ring (10 illuminated precision coils)
    float ringOuter = exp(-abs(r - 0.22) * 52.0);
    float ringMid = exp(-abs(r - 0.13) * 60.0);
    float coilSegs = smoothstep(0.05, 0.75, sin(ang * 10.0 + t * 2.4));
    float reactor = ringOuter * (0.45 + 0.75 * coilSegs) + ringMid * 0.9;

    // Blinding fusion core + expanding repulsor blast ring on fire
    float core = exp(-r * (14.0 - 6.5 * firePulse)) * (1.2 + 1.5 * firePulse + 0.5 * charge);
    float blastR = max(0.01, (cycle - 0.58) * 1.4);
    float blastWave = step(0.58, cycle) * exp(-abs(r - blastR) * 26.0) * smoothstep(1.0, 0.62, cycle);

    // Optical anamorphic horizontal plasma flare
    float anamorphic = exp(-abs(p.y) * 52.0) * exp(-abs(p.x) * (4.5 - 2.2 * firePulse)) * (0.55 + 0.95 * firePulse);
    float spiral = fbm(vec2(ang * 3.0 + r * 12.0 - t * 6.0, r * 10.0)) * smoothstep(0.30, 0.04, r);

    vec3 plasma = mix(col, col2, 0.35 + 0.35 * sin(r * 22.0 - t * 8.0));
    return plasma * (reactor * 1.25 + blastWave * 1.4 + spiral * 0.65)
        + mix(plasma, vec3(1.0, 0.99, 1.0), 0.78) * (core + anamorphic);
}
        """.trimIndent(),
        30 to """
// 30: Bio-Silk Web Shooter & Radial Lens Splat (Web-Slinger Archetype)
vec3 fxWebSlinger(vec2 p, float t, vec3 col, vec3 col2) {
    float cycle = fract(t * 0.62);
    float shoot = smoothstep(0.0, 0.22, cycle);
    float fade = smoothstep(1.0, 0.72, cycle);

    // High-speed silk tether shooting from wrist/bottom-right into center anchor
    vec2 wristStart = vec2(0.42, 0.55);
    vec2 headPos = mix(wristStart, vec2(0.0, 0.0), shoot);
    float mainLineD = sdSegment(p, wristStart, headPos);
    float ripple = 0.005 * sin(length(p - wristStart) * 55.0 - t * 28.0);
    float silkRope = exp(-abs(mainLineD + ripple) * 135.0) * 1.35 + exp(-mainLineD * 34.0) * 0.35;

    // Expanding radial spider-web lattice snapping open upon impact
    float webOpen = smoothstep(0.18, 0.42, cycle);
    float r = length(p);
    float ang = atan(p.y, p.x);
    float spokeWave = abs(sin(ang * 4.0));
    float spokes = exp(-spokeWave * (16.0 + r * 45.0)) * smoothstep(0.34 * webOpen + 0.01, 0.02, r) * webOpen;

    // 4 curved catenary concentric web silk rings
    float rings = 0.0;
    for (int k = 1; k <= 4; k++) {
        float fk = float(k) * 0.075 * webOpen;
        float sag = 0.010 * (1.0 - abs(cos(ang * 4.0))) * float(k) * 0.5;
        rings += exp(-abs(r - (fk - sag)) * 115.0) * smoothstep(0.05, 0.25, webOpen);
    }

    float impactSplat = exp(-r * 22.0) * webOpen * 0.95;
    vec3 silkCol = mix(vec3(0.95, 0.98, 1.0), col, 0.32);
    vec3 accentCol = mix(col, col2, 0.5);
    return (silkCol * (silkRope + spokes * 1.15 + rings * 1.05) + accentCol * impactSplat) * fade;
}
        """.trimIndent(),
        31 to """
// 31: Writhing Alien Symbiote Liquid Tendrils (Returns vec4: rgb glow/veins, a = dark ink coverage)
vec4 fxSymbioteTendrils(vec2 screenUv, vec2 anchor, float aspect, float t, vec3 col, vec3 col2) {
    float inkMask = 0.0;
    float specSum = 0.0;
    float veinSum = 0.0;

    for (int i = 0; i < 8; i++) {
        float fi = float(i);
        float edgeAng = (fi / 8.0) * TAU + 0.35;
        vec2 origin = vec2(0.5) + vec2(cos(edgeAng) * 0.72, sin(edgeAng) * 0.72);
        vec2 dir = normalize(anchor - origin);
        vec2 perp = vec2(-dir.y, dir.x);

        vec2 rel = (screenUv - origin) * vec2(aspect, 1.0);
        vec2 dirA = normalize((anchor - origin) * vec2(aspect, 1.0));
        vec2 perpA = vec2(-dirA.y, dirA.x);

        float along = dot(rel, dirA);
        float maxReach = length((anchor - origin) * vec2(aspect, 1.0)) * (0.68 + 0.24 * sin(t * 2.1 + fi * 1.7));
        float progress = clamp(along / max(maxReach, 0.01), 0.0, 1.0);

        // Organic writhing sinusoidal + FBM slither
        float slither = sin(along * 14.0 - t * (3.8 + 0.4 * fi) + fi * 2.3) * 0.045 * progress
            + (fbm(vec2(along * 8.0 - t * 2.5, fi * 3.1)) - 0.5) * 0.055;
        float across = abs(dot(rel, perpA) - slither);

        float thickness = mix(0.052, 0.006, progress) * (0.85 + 0.25 * sin(along * 22.0 - t * 5.0));
        float validLen = smoothstep(-0.05, 0.05, along) * smoothstep(maxReach + 0.03, maxReach - 0.04, along);
        float tentacle = smoothstep(thickness, thickness * 0.28, across) * validLen;
        float wetEdge = exp(-abs(across - thickness * 0.42) * 150.0) * validLen * 0.85;
        float bioVein = exp(-across * 190.0) * validLen * (0.5 + 0.5 * sin(along * 28.0 - t * 9.0 + fi));

        inkMask = max(inkMask, tentacle);
        specSum += wetEdge;
        veinSum += bioVein;
    }

    vec3 veinRgb = mix(col, col2, 0.5 + 0.5 * sin(t * 3.0)) * veinSum * 1.15
        + vec3(0.88, 0.94, 1.0) * specSum * 0.72;
    return vec4(veinRgb, clamp(inkMask * 0.88, 0.0, 0.92));
}
        """.trimIndent(),
        32 to """
// 32: Spinning Vibranium Kinetic Energy Shield (Super-Soldier / Wakandan Kinetic Archetype)
vec3 fxVibraniumShield(vec2 p, float t, vec3 col, vec3 col2) {
    float r = length(p);
    float ang = atan(p.y, p.x);
    float spinAng = ang + t * 5.2;

    // Concentric forged alloy rings
    float outerBand = smoothstep(0.285, 0.270, r) * smoothstep(0.215, 0.228, r);
    float silverBand = smoothstep(0.215, 0.205, r) * smoothstep(0.150, 0.160, r);
    float innerBand = smoothstep(0.150, 0.140, r) * smoothstep(0.095, 0.105, r);
    float coreDisc = smoothstep(0.098, 0.088, r);

    // Crisp spinning 5-point hero star inside core disc
    float starSector = mod(spinAng + PI / 5.0, TAU / 5.0) - PI / 5.0;
    float starEdge = cos(PI / 5.0) / max(cos(abs(starSector) * 1.45), 0.25);
    float starMask = smoothstep(0.068 * starEdge, 0.056 * starEdge, r);

    // Brushed metallic anisotropic sheen + pulsing kinetic energy shockwave
    float metalSheen = 0.65 + 0.45 * pow(max(abs(sin(spinAng * 2.0)), 0.0001), 3.0);
    float rimGlow = exp(-abs(r - 0.285) * 48.0) * 1.35;
    float kineticR = fract(t * 0.85) * 0.55;
    float kineticWave = exp(-abs(r - kineticR) * 26.0) * (1.0 - fract(t * 0.85)) * 1.2;

    vec3 shieldRgb = col * (outerBand + innerBand) * metalSheen
        + vec3(0.90, 0.95, 1.0) * (silverBand * 0.85 + starMask * 1.35) * metalSheen
        + col2 * (coreDisc * (1.0 - starMask) * 0.95 + rimGlow + kineticWave);
    return shieldRgb * 1.1;
}
        """.trimIndent(),
        33 to """
// 33: Viral Cosmic Dust Disintegration Snap (Returns vec4: rgb ash/gem glow, a = dissolve erase mask)
vec4 fxInfinityDustSnap(vec2 screenUv, vec2 anchor, float aspect, float t, vec3 col, vec3 col2) {
    float cycle = fract(t * 0.24);
    float snapFlash = exp(-cycle * 14.0);

    // Sweeping diagonal disintegration wave across the frame
    float diag = (screenUv.x * 0.65 + (1.0 - screenUv.y) * 0.75);
    float n = fbm(screenUv * 8.5 + vec2(-t * 0.4, t * 0.25));
    float frontPos = mix(-0.15, 1.45, smoothstep(0.05, 0.92, cycle));
    float dissolveMask = smoothstep(frontPos + 0.08, frontPos - 0.14, diag + n * 0.22);
    float activeEdge = exp(-abs((diag + n * 0.22) - frontPos) * 18.0) * smoothstep(0.04, 0.14, cycle) * smoothstep(0.98, 0.75, cycle);

    // Wind-drifting glowing ember-ash flakes peeling off the disintegration front
    vec3 flakes = vec3(0.0);
    for (int i = 0; i < 20; i++) {
        float fi = float(i);
        float drift = fract(cycle * 1.6 + hash12(vec2(fi * 5.3, 2.1)));
        float baseX = hash12(vec2(fi * 17.1, 8.9));
        float baseY = hash12(vec2(fi * 23.7, 4.3));
        vec2 pos = vec2(fract(baseX + drift * 0.32), fract(baseY - drift * 0.26 + 1.0));
        vec2 dp = (screenUv - pos) * vec2(aspect, 1.0);
        float flake = exp(-length(dp) * (95.0 + 45.0 * hash12(vec2(fi, 9.1))));
        float vis = smoothstep(0.0, 0.18, drift) * smoothstep(1.0, 0.25, drift);
        vec3 fCol = (i % 3 == 0) ? col : ((i % 3 == 1) ? col2 : vec3(0.85, 0.72, 0.52));
        flakes += fCol * flake * vis * 1.45;
    }

    // Brief 6-gem golden cosmic snap flash centered at anchor
    vec2 ap = (screenUv - anchor) * vec2(aspect, 1.0);
    float flashCore = exp(-length(ap) * 4.5) * snapFlash * 2.2;
    vec3 dustGlow = mix(col, col2, n) * activeEdge * 1.55 + flakes + mix(vec3(1.0, 0.96, 0.80), col, 0.3) * flashCore;
    return vec4(dustGlow, clamp(dissolveMask * 0.58 * smoothstep(0.98, 0.80, cycle), 0.0, 0.62));
}
        """.trimIndent(),
        34 to """
// 34: Hyper-Velocity Speedforce Lightning & Mach Trail (Scarlet Speedster Archetype)
vec3 fxSpeedforceTrail(vec2 p, float t, vec3 col, vec3 col2) {
    vec3 sum = vec3(0.0);
    float r = length(p);

    // 8 blazing supersonic horizontal slipstream lightning streaks whipping past body
    for (int i = 0; i < 8; i++) {
        float fi = float(i);
        float laneY = -0.34 + fi * 0.095 + sin(t * 14.0 + fi * 2.7) * 0.025;
        float jag = (noise2D(vec2(p.x * 16.0 - t * 24.0, fi * 7.3)) - 0.5) * 0.065;
        float dLine = abs(p.y - (laneY + jag));
        float streakX = smoothstep(0.65, -0.45, p.x + sin(t * 8.0 + fi) * 0.15);
        float bolt = exp(-dLine * 120.0) * streakX;
        float halo = exp(-dLine * 24.0) * streakX * 0.45;
        vec3 bCol = (i % 2 == 0) ? col : col2;
        sum += bCol * halo + mix(bCol, vec3(1.0, 0.98, 0.85), 0.65) * bolt * 1.15;
    }

    // Supersonic Mach shock cone + crackling chest energy ring
    float machRing = exp(-abs(r - (0.16 + 0.05 * sin(t * 22.0))) * 32.0);
    float radialSpeed = smoothstep(0.52, 0.08, r) * fbm(vec2(p.x * 6.0 - t * 18.0, p.y * 14.0));
    sum += col * (machRing * 1.1 + radialSpeed * 0.55) + vec3(1.0, 0.97, 0.82) * exp(-r * 16.0) * 0.65;
    return sum;
}
        """.trimIndent(),
        35 to """
// 35: Triple Razor Adamantium / Plasma Hero Claws (Mutant Berserker Archetype)
vec3 fxEnergyClaws(vec2 p, float t, vec3 col, vec3 col2) {
    float cycle = fract(t * 0.48);
    float extend = smoothstep(0.0, 0.22, cycle) * smoothstep(1.0, 0.88, cycle);
    float glintPos = fract(t * 1.35) * 0.62 - 0.26;
    vec3 sum = vec3(0.0);

    for (int c = -1; c <= 1; c++) {
        float fc = float(c);
        vec2 root = vec2(fc * 0.062, 0.22);
        vec2 tip = vec2(fc * 0.115 + 0.04, mix(0.22, -0.34 + abs(fc) * 0.04, extend));
        // Subtle heroic curve bend along each blade
        vec2 cp = p;
        cp.x -= sin(clamp((0.22 - p.y) * 2.4, 0.0, 1.5)) * 0.028;

        float dBlade = sdSegment(cp, root, tip);
        float coreBlade = exp(-dBlade * 125.0);
        float metalEdge = exp(-dBlade * 52.0);
        float plasmaAura = exp(-dBlade * 18.0) * 0.55;
        float sweepGlint = exp(-abs(p.y - glintPos) * 24.0) * metalEdge * 1.4;

        sum += col * plasmaAura
            + mix(col2, vec3(0.92, 0.96, 1.0), 0.72) * metalEdge * 0.95
            + vec3(1.0) * (coreBlade * 1.35 + sweepGlint);
    }

    // Knuckle spark burst right as claws unsheathe
    float unsheatheD = (cycle - 0.16) * 14.0;
    float unsheatheSpark = exp(-(unsheatheD * unsheatheD)) * exp(-length(p - vec2(0.0, 0.20)) * 9.0);
    return sum + mix(col, vec3(1.0), 0.6) * unsheatheSpark * 1.6;
}
        """.trimIndent(),
        36 to """
// 36: 6-Gem Cosmic Infinity Power Surge (Cosmic Titan Archetype)
vec3 fxCosmicGauntlet(vec2 p, float t, vec3 col, vec3 col2) {
    vec3 gemCols[6];
    gemCols[0] = vec3(0.72, 0.22, 1.00); // Power Violet
    gemCols[1] = vec3(0.14, 0.58, 1.00); // Space Sapphire
    gemCols[2] = vec3(1.00, 0.16, 0.28); // Reality Crimson
    gemCols[3] = vec3(1.00, 0.56, 0.10); // Soul Orange
    gemCols[4] = vec3(0.10, 0.96, 0.48); // Time Emerald
    gemCols[5] = vec3(1.00, 0.88, 0.20); // Mind Gold

    float r = length(p);
    float pulse = 0.85 + 0.15 * sin(t * 5.0);
    vec3 sum = vec3(0.0);

    // Golden cosmic energy ring & surging power veins
    float ringR = 0.22 + 0.015 * sin(t * 4.0);
    float ring = exp(-abs(r - ringR) * 48.0);
    float veins = fbm(vec2(atan(p.y, p.x) * 4.0 + t * 1.5, r * 14.0 - t * 3.5)) * smoothstep(0.36, 0.04, r);
    sum += mix(col, vec3(1.0, 0.82, 0.30), 0.55) * (ring * 1.15 + veins * 0.72);

    // 6 orbiting jewel-toned cosmic gems with star-flares
    for (int g = 0; g < 6; g++) {
        float fg = float(g);
        float a = (fg / 6.0) * TAU + t * 1.15;
        vec2 gp = vec2(cos(a), sin(a)) * ringR;
        vec2 dp = p - gp;
        float gd = length(dp);
        float gemBody = exp(-gd * 36.0) * 1.5;
        float gemHalo = exp(-gd * 11.0) * 0.55;
        float flare = (exp(-abs(dp.x) * 120.0) * exp(-abs(dp.y) * 18.0)
            + exp(-abs(dp.y) * 120.0) * exp(-abs(dp.x) * 18.0)) * 0.75;
        sum += gemCols[g] * (gemHalo + gemBody * 0.8) + mix(gemCols[g], vec3(1.0), 0.75) * (gemBody * 0.7 + flare);
    }

    // Center white-gold cosmic prism surge
    sum += mix(col2, vec3(1.0, 0.96, 0.84), 0.6) * exp(-r * 13.0) * 1.35 * pulse;
    return sum;
}
        """.trimIndent()
    )
}
