package com.momentum.fx.engine.gl

/**
 * Unified OpenGL ES 3.00 shader library shared between:
 * 1) Real-time CameraX / Studio Preview (GL_TEXTURE_EXTERNAL_OES)
 * 2) Jetpack Media3 Transformer GPU Export (GL_TEXTURE_2D)
 *
 * Implements all 12 superpower VFX procedurally + Interactive Light Spill,
 * Impact Camera Shake, Depth-Aware Blending, 5 Filmic Color LUTs, and Before/After Split.
 */
object VfxShaderSource {

    const val MAX_LAYERS = 5

    val VERTEX_SHADER_PREVIEW: String = """
        #version 300 es
        precision highp float;
        precision highp int;
        layout(location = 0) in vec2 aPosition;
        layout(location = 1) in vec2 aTexCoord;
        uniform mat4 uTexMatrix;
        uniform int uMirrorX;
        uniform vec2 uCamCropScale;
        out vec2 vUv;
        out vec2 vTexUv;
        void main() {
            gl_Position = vec4(aPosition, 0.0, 1.0);
            vec2 screenUv = aTexCoord;
            vUv = screenUv;
            vec2 crop = max(uCamCropScale, vec2(0.25));
            vec2 croppedUv = (screenUv - 0.5) * crop + 0.5;
            float stX = (uMirrorX == 1) ? (1.0 - croppedUv.x) : croppedUv.x;
            // Android SurfaceTexture.getTransformMatrix expects OpenGL bottom-up Y (0=bottom, 1=top)
            float stY = 1.0 - croppedUv.y;
            vec4 transformed = uTexMatrix * vec4(stX, stY, 0.0, 1.0);
            vTexUv = transformed.xy;
        }
    """.trimIndent()

    /**
     * Fullscreen post-processing vertex shader shared across Pass 1 (Temporal Trails),
     * Pass 3 (Dual-Pass Separable Optical Bloom), and Pass 4 (ACES Cinema Composite).
     *  - vFboUv: standard OpenGL FBO texture coordinates (0,0 = bottom-left, 1,1 = top-right)
     *  - vScreenUv: screen UV coordinates matching preview shader (0,0 = top-left, 1,1 = bottom-right)
     */
    val VERTEX_SHADER_POST: String = """
        #version 300 es
        precision highp float;
        layout(location = 0) in vec2 aPosition;
        layout(location = 1) in vec2 aTexCoord;
        out vec2 vFboUv;
        out vec2 vScreenUv;
        void main() {
            gl_Position = vec4(aPosition, 0.0, 1.0);
            vFboUv = aPosition * 0.5 + 0.5;
            vScreenUv = aTexCoord;
        }
    """.trimIndent()

    /**
     * Pass 1 — Quarter-Res Ping-Pong Temporal Physics Trail Advection Shader.
     * Advects previous frame's glowing embers (RGB) and dark rising smoke ribbons (A)
     * upward against real Earth gravity (-uGravity) + swirling curl-wind turbulence,
     * and injects fresh hot sparks/soot whenever fire/plasma hands move across the frame!
     */
    val FRAGMENT_SHADER_TRAIL: String = """
        #version 300 es
        precision highp float;
        precision highp int;

        in vec2 vFboUv;
        in vec2 vScreenUv;
        out vec4 fragColor;

        uniform sampler2D uPrevTrailTex;
        uniform vec2 uResolution;
        uniform float uTime;
        uniform float uDeltaTime;
        uniform vec2 uGravity;
        uniform vec2 uHandVel;
        uniform float uIgnition;
        uniform int uLayerCount;
        uniform int uEffectType[$MAX_LAYERS];
        uniform vec2 uAnchor[$MAX_LAYERS];
        uniform vec4 uTransform[$MAX_LAYERS];
        uniform vec3 uColor[$MAX_LAYERS];

        float tHash(vec2 p) {
            vec3 p3 = fract(vec3(p.xyx) * 0.1031);
            p3 += dot(p3, p3.yzx + 33.33);
            return fract((p3.x + p3.y) * p3.z);
        }

        float tNoise(vec2 p) {
            vec2 i = floor(p);
            vec2 f = fract(p);
            f = f * f * (3.0 - 2.0 * f);
            return mix(
                mix(tHash(i), tHash(i + vec2(1.0, 0.0)), f.x),
                mix(tHash(i + vec2(0.0, 1.0)), tHash(i + vec2(1.0, 1.0)), f.x),
                f.y
            );
        }

        void main() {
            float aspect = uResolution.x / max(uResolution.y, 1.0);
            float dt = clamp(uDeltaTime, 0.008, 0.045);

            // Real Earth gravity vector in screen UV space (default 0, +1 = down).
            // Smoke & hot embers rise UPWARD (-uGravity), so advect backward by sampling +uGravity.
            vec2 gDir = (length(uGravity) > 0.001) ? normalize(uGravity) : vec2(0.0, 1.0);

            // Swirling turbulent wind curl so lingering smoke ribbons billow naturally in mid-air
            float swirlA = tNoise(vScreenUv * 8.5 + vec2(0.0, uTime * 1.4)) - 0.5;
            float swirlB = tNoise(vScreenUv * 15.0 + vec2(uTime * 0.9, -uTime * 1.8)) - 0.5;
            vec2 sideDir = vec2(-gDir.y, gDir.x);

            vec2 advectScreen = gDir * (dt * 0.24) + sideDir * (swirlA * dt * 0.13 + swirlB * dt * 0.06);
            vec2 prevScreenUv = vScreenUv + advectScreen;
            vec2 prevFboUv = vec2(prevScreenUv.x, 1.0 - prevScreenUv.y);

            vec4 prev = vec4(0.0);
            if (prevFboUv.x > 0.004 && prevFboUv.x < 0.996 && prevFboUv.y > 0.004 && prevFboUv.y < 0.996) {
                // Soft 5-tap diffusion keeps smoke plumes silky instead of pixelated
                vec2 px = vec2(1.25) / max(uResolution, vec2(1.0));
                vec4 c0 = texture(uPrevTrailTex, prevFboUv);
                vec4 c1 = texture(uPrevTrailTex, prevFboUv + vec2(px.x, 0.0));
                vec4 c2 = texture(uPrevTrailTex, prevFboUv - vec2(px.x, 0.0));
                vec4 c3 = texture(uPrevTrailTex, prevFboUv + vec2(0.0, px.y));
                vec4 c4 = texture(uPrevTrailTex, prevFboUv - vec2(0.0, px.y));
                prev = c0 * 0.52 + (c1 + c2 + c3 + c4) * 0.12;
            }

            // Embers cool & fade faster than billowing dark smoke trails
            float emberDecay = pow(0.84, dt * 60.0);
            float smokeDecay = pow(0.915, dt * 60.0);
            vec3 outEmber = prev.rgb * emberDecay;
            float outSmoke = prev.a * smokeDecay;

            float speed = length(uHandVel);
            float ign = clamp(uIgnition, 0.35, 1.35);

            for (int i = 0; i < $MAX_LAYERS; i++) {
                if (i >= uLayerCount) break;
                int fxId = uEffectType[i];
                // Inject physical smoke/ember trails for Fireball, Flamethrower, Meteor, Lightning, Saber
                if (fxId != 0 && fxId != 1 && fxId != 2 && fxId != 12 && fxId != 17) continue;

                float scale = max(uTransform[i].x, 0.25);
                float weight = uTransform[i].z * uTransform[i].w;
                if (weight < 0.02) continue;

                vec2 rel = (vScreenUv - uAnchor[i]);
                rel.x *= aspect;
                rel /= scale;

                // Seed slightly above flame heart where rising smoke & detached embers peel off
                vec2 smokeCenter = rel + gDir * 0.09;
                float dSmoke = length(smokeCenter);
                float dEmber = length(rel);

                float nGrain = tNoise(rel * 16.0 + vec2(uTime * 3.2, -uTime * 4.5));
                float wakeBoost = 0.55 + clamp(speed * 1.15, 0.0, 1.65);

                if (fxId == 0 || fxId == 17 || fxId == 12) {
                    // Hot spark ribbons trailing moving palm + curling soot wisps
                    float sparkSeed = exp(-dEmber * 16.5) * smoothstep(0.32, 0.85, nGrain) * wakeBoost * ign;
                    float emberGlow = exp(-dEmber * 10.5) * clamp(speed * 0.85, 0.06, 0.95) * ign;
                    vec3 sparkCol = mix(vec3(1.0, 0.55, 0.12), uColor[i], 0.45);
                    outEmber += sparkCol * (sparkSeed * 0.55 + emberGlow * 0.42) * weight;

                    float smokeSeed = exp(-dSmoke * 8.2) * (0.45 + 0.55 * nGrain) * (0.42 + (1.2 - ign) * 0.35 + speed * 0.45);
                    outSmoke = max(outSmoke, clamp(outSmoke + smokeSeed * 0.26 * weight, 0.0, 0.95));
                } else {
                    // Subtle plasma/saber ionized motion wake
                    float plasmaWake = exp(-dEmber * 15.0) * clamp(speed * 0.9, 0.04, 0.85);
                    outEmber += uColor[i] * plasmaWake * 0.45 * weight;
                }
            }

            fragColor = vec4(clamp(outEmber, 0.0, 1.0), clamp(outSmoke, 0.0, 0.95));
        }
    """.trimIndent()

    /**
     * Pass 3 — Dual-Pass Separable 9-Tap Optical Cinema Bloom Shader.
     *  - uPassMode == 0: Extract blazing VFX energy (strictly weighted by scene.a VFX mask
     *    so real walls/faces NEVER turn milky!) + horizontal 9-tap Gaussian blur.
     *  - uPassMode == 1: Vertical 9-tap Gaussian blur producing lush atmospheric lens glow.
     */
    val FRAGMENT_SHADER_BLOOM: String = """
        #version 300 es
        precision highp float;
        precision highp int;

        in vec2 vFboUv;
        in vec2 vScreenUv;
        out vec4 fragColor;

        uniform sampler2D uInputTex;
        uniform vec2 uTexelSize;
        uniform int uPassMode;

        vec3 extractBloom(vec2 uv) {
            vec4 s = texture(uInputTex, clamp(uv, 0.002, 0.998));
            float lum = dot(s.rgb, vec3(0.299, 0.587, 0.114));
            // Tight cinema highlight threshold so blazing cores bloom softly without washing out bright flames
            float vfxEnergy = s.a * smoothstep(0.42, 0.96, lum + s.a * 0.30);
            float naturalSpec = smoothstep(0.95, 1.0, lum) * 0.06;
            return s.rgb * clamp(vfxEnergy * 0.95 + naturalSpec, 0.0, 1.25);
        }

        void main() {
            float weights[5] = float[5](0.227027, 0.1945946, 0.1216216, 0.054054, 0.016216);
            vec2 dir = (uPassMode == 0) ? vec2(uTexelSize.x * 2.1, 0.0) : vec2(0.0, uTexelSize.y * 2.1);

            vec3 acc;
            if (uPassMode == 0) {
                acc = extractBloom(vFboUv) * weights[0];
                for (int i = 1; i < 5; i++) {
                    vec2 off = dir * float(i);
                    acc += extractBloom(vFboUv + off) * weights[i];
                    acc += extractBloom(vFboUv - off) * weights[i];
                }
            } else {
                acc = texture(uInputTex, vFboUv).rgb * weights[0];
                for (int i = 1; i < 5; i++) {
                    vec2 off = dir * float(i);
                    acc += texture(uInputTex, clamp(vFboUv + off, 0.002, 0.998)).rgb * weights[i];
                    acc += texture(uInputTex, clamp(vFboUv - off, 0.002, 0.998)).rgb * weights[i];
                }
            }
            fragColor = vec4(acc, 1.0);
        }
    """.trimIndent()

    /**
     * Pass 4 — Final Hollywood Optical Composite Shader.
     * Combines Scene FBO + Separable Optical Cinema Bloom + Subtle Horizontal Anamorphic Flare
     * + ACES Filmic Highlight Roll-Off + Matched CMOS Camera Micro-Grain!
     */
    val FRAGMENT_SHADER_COMPOSITE: String = """
        #version 300 es
        precision highp float;
        precision highp int;

        in vec2 vFboUv;
        in vec2 vScreenUv;
        out vec4 fragColor;

        uniform sampler2D uSceneTex;
        uniform sampler2D uBloomTex;
        uniform vec2 uResolution;
        uniform float uTime;
        uniform float uSplitPos;

        vec3 acesFilmic(vec3 x) {
            const float a = 2.51;
            const float b = 0.03;
            const float c = 2.43;
            const float d = 0.59;
            const float e = 0.14;
            return clamp((x * (a * x + b)) / (x * (c * x + d) + e), 0.0, 1.0);
        }

        float grainHash(vec2 p) {
            vec3 p3 = fract(vec3(p.xyx) * 0.1031);
            p3 += dot(p3, p3.yzx + 33.33);
            return fract((p3.x + p3.y) * p3.z);
        }

        void main() {
            vec4 scene = texture(uSceneTex, vFboUv);
            vec3 color = scene.rgb;
            float vfxMask = scene.a;

            // Respect interactive Before/After split cleanly (right side stays 100% raw)
            if (uSplitPos < 0.995 && vScreenUv.x > uSplitPos) {
                fragColor = vec4(color, 1.0);
                return;
            }

            // Balanced optical cinema bloom + subtle horizontal anamorphic warmth (keeps flames crisp & rich!)
            vec3 bloom = texture(uBloomTex, vFboUv).rgb;
            vec3 anamorphic = (
                texture(uBloomTex, clamp(vFboUv + vec2(0.028, 0.0), 0.002, 0.998)).rgb +
                texture(uBloomTex, clamp(vFboUv - vec2(0.028, 0.0), 0.002, 0.998)).rgb +
                texture(uBloomTex, clamp(vFboUv + vec2(0.060, 0.0), 0.002, 0.998)).rgb * 0.45 +
                texture(uBloomTex, clamp(vFboUv - vec2(0.060, 0.0), 0.002, 0.998)).rgb * 0.45
            ) * 0.052;

            vec3 hdr = color + bloom * 0.28 + anamorphic;

            // Blend ACES filmic roll-off smoothly where bright VFX emission is active
            // so real skin tones stay authentic while blazing fire cores become creamy white-hot!
            float bloomEnergy = clamp(vfxMask + dot(bloom, vec3(0.35, 0.45, 0.20)) * 1.4, 0.0, 1.0);
            vec3 aces = acesFilmic(hdr * 1.08);
            vec3 finalRgb = mix(clamp(hdr, 0.0, 1.0), aces, bloomEnergy * 0.72);

            // Subtle CMOS sensor grain matched onto VFX pixels so procedural CGI blends invisibly into real video
            float g = (grainHash(floor(vFboUv * uResolution) + fract(uTime * 29.97) * 97.0) - 0.5) * 0.022;
            finalRgb = clamp(finalRgb + g * (0.18 + vfxMask * 0.82), 0.0, 1.0);

            fragColor = vec4(finalRgb, 1.0);
        }
    """.trimIndent()

    val VERTEX_SHADER_EXPORT: String = """
        #version 300 es
        layout(location = 0) in vec4 aFramePosition;
        out vec2 vUv;
        out vec2 vTexUv;
        void main() {
            gl_Position = aFramePosition;
            vec2 uv = aFramePosition.xy * 0.5 + 0.5;
            vUv = vec2(uv.x, 1.0 - uv.y);
            vTexUv = uv;
        }
    """.trimIndent()

    fun buildFragmentShader(useExternalOes: Boolean): String {
        val header = if (useExternalOes) {
            """
            #version 300 es
            #extension GL_OES_EGL_image_external_essl3 : require
            precision highp float;
            precision highp int;
            uniform samplerExternalOES uTexSampler;
            uniform sampler2D uPersonMask;
            uniform sampler2D uTrailTex;
            uniform int uHasTrail;
            uniform mat4 uTexMatrix;
            uniform int uMirrorX;
            uniform vec2 uCamCropScale;
            """.trimIndent()
        } else {
            """
            #version 300 es
            precision highp float;
            precision highp int;
            uniform sampler2D uTexSampler;
            """.trimIndent()
        }

        val screenDeltaHelper = if (useExternalOes) {
            """
            vec2 screenDeltaToTexDelta(vec2 dScreen) {
                vec2 dCrop = dScreen * max(uCamCropScale, vec2(0.25));
                vec2 dSt = vec2(uMirrorX == 1 ? -dCrop.x : dCrop.x, -dCrop.y);
                return (uTexMatrix * vec4(dSt, 0.0, 0.0)).xy;
            }
            """.trimIndent()
        } else {
            """
            vec2 screenDeltaToTexDelta(vec2 dScreen) {
                return vec2(dScreen.x, -dScreen.y);
            }
            """.trimIndent()
        }

        val maskEvalLine = if (useExternalOes) {
            "float maskSample = (uHasMask == 1) ? texture(uPersonMask, clamp(finalScreenUv, 0.0, 1.0)).r : smoothstep(0.28, 0.72, baseLuma);"
        } else {
            "float maskSample = smoothstep(0.28, 0.72, baseLuma);"
        }

        val trailCompositeSnippet = if (useExternalOes) {
            """
            // Temporal Ping-Pong Smoke & Glowing Ember Trail Wake from moving palm
            if (uHasTrail == 1) {
                vec2 trailUv = vec2(clamp(finalScreenUv.x, 0.002, 0.998), 1.0 - clamp(finalScreenUv.y, 0.002, 0.998));
                vec4 trailSample = texture(uTrailTex, trailUv);
                float trailSmoke = clamp(trailSample.a * 0.56, 0.0, 0.62);
                vec3 trailSoot = mix(vec3(0.045, 0.04, 0.042), trailSample.rgb * 0.65, clamp(dot(trailSample.rgb, vec3(0.4)), 0.0, 0.65));
                composed = mix(composed, trailSoot, trailSmoke);
                composed += trailSample.rgb * 0.88;
                vfxBloomMask = max(vfxBloomMask, clamp(dot(trailSample.rgb, vec3(0.35, 0.50, 0.15)) * 1.15, 0.0, 0.85));
            }
            """.trimIndent()
        } else {
            ""
        }

        val finalOutputLine = if (useExternalOes) {
            """
            // Pass 2 outputs composed RGB + dedicated VFX bloom emission mask in alpha (Pass 3 & 4 apply Optical Bloom + ACES)
            float outBloomAlpha = (uSplitPos < 0.995 && screenUv.x > uSplitPos) ? 0.0 : clamp(vfxBloomMask, 0.0, 1.0);
            fragColor = vec4(outputRgb, outBloomAlpha);
            """.trimIndent()
        } else {
            """
            // Single-pass Media3 MP4 export applies ACES filmic roll-off inline for identical Hollywood dynamic range
            vec3 exportAces = clamp((outputRgb * (2.51 * outputRgb + 0.03)) / (outputRgb * (2.43 * outputRgb + 0.59) + 0.14), 0.0, 1.0);
            float exportBlend = (uSplitPos < 0.995 && screenUv.x > uSplitPos) ? 0.0 : clamp(vfxBloomMask * 0.72, 0.0, 0.72);
            fragColor = vec4(mix(outputRgb, exportAces, exportBlend), 1.0);
            """.trimIndent()
        }

        return """
$header

in vec2 vUv;
in vec2 vTexUv;
out vec4 fragColor;

uniform vec2 uResolution;
uniform float uTime;
uniform int uHasVideo;
uniform int uLutId;
uniform int uHudMode;
uniform int uGroundScorch;
uniform int uCloneDuel;
uniform int uHasMask;
uniform float uSplitPos;
uniform int uLayerCount;

// Offline Hollywood Realism Engine Live Physics Uniforms
uniform vec2 uGravity;
uniform vec2 uWorldShift;
uniform vec2 uHandVel;
uniform float uIgnition;

uniform int uEffectType[$MAX_LAYERS];
uniform vec2 uAnchor[$MAX_LAYERS];
// x=scale, y=rotRad, z=intensity, w=envelopeAlpha
uniform vec4 uTransform[$MAX_LAYERS];
uniform vec3 uColor[$MAX_LAYERS];
uniform vec3 uColor2[$MAX_LAYERS];
// x=glowSpill, y=cameraShake, z=depthMode(0=behind,1=wrap,2=front), w=localTime
uniform vec4 uRealism[$MAX_LAYERS];

const float PI = 3.14159265359;
const float TAU = 6.28318530718;

float hash12(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

float noise2D(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = hash12(i);
    float b = hash12(i + vec2(1.0, 0.0));
    float c = hash12(i + vec2(0.0, 1.0));
    float d = hash12(i + vec2(1.0, 1.0));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

float fbm(vec2 p) {
    float value = 0.0;
    float amp = 0.52;
    mat2 rot = mat2(0.80, 0.60, -0.60, 0.80);
    for (int i = 0; i < 4; i++) {
        value += amp * noise2D(p);
        p = rot * p * 2.05 + vec2(13.7, 7.3);
        amp *= 0.5;
    }
    return value;
}

vec2 rotate2D(vec2 p, float a) {
    float c = cos(a);
    float s = sin(a);
    return vec2(p.x * c - p.y * s, p.x * s + p.y * c);
}

float sdSegment(vec2 p, vec2 a, vec2 b) {
    vec2 pa = p - a;
    vec2 ba = b - a;
    float h = clamp(dot(pa, ba) / max(dot(ba, ba), 0.0001), 0.0, 1.0);
    return length(pa - ba * h);
}

vec3 sampleStudioBackdrop(vec2 uv) {
    vec2 centered = uv - vec2(0.5, 0.48);
    float rad = length(centered);
    vec3 topCol = vec3(0.035, 0.045, 0.085);
    vec3 botCol = vec3(0.015, 0.020, 0.038);
    vec3 base = mix(topCol, botCol, clamp(uv.y, 0.0, 1.0));
    float gridX = smoothstep(0.975, 1.0, abs(sin(uv.x * 26.0 * PI)));
    float gridY = smoothstep(0.975, 1.0, abs(sin(uv.y * 42.0 * PI)));
    float grid = (gridX + gridY) * 0.028 * smoothstep(0.9, 0.15, rad);
    float vignette = smoothstep(1.05, 0.15, rad);
    return base * (0.65 + 0.55 * vignette) + vec3(0.18, 0.28, 0.55) * grid;
}

vec3 sampleSource(vec2 screenUv, vec2 texUv) {
    if (uHasVideo == 1) {
        return texture(uTexSampler, clamp(texUv, 0.001, 0.999)).rgb;
    }
    return sampleStudioBackdrop(screenUv);
}

$screenDeltaHelper

// Divergence-free 2D curl-noise velocity field for authentic rolling fluid flames & billowing smoke
vec2 curlNoise(vec2 p) {
    const float eps = 0.035;
    float nY1 = fbm(p + vec2(0.0, eps));
    float nY2 = fbm(p - vec2(0.0, eps));
    float nX1 = fbm(p + vec2(eps, 0.0));
    float nX2 = fbm(p - vec2(eps, 0.0));
    return vec2((nY1 - nY2) / (2.0 * eps), -(nX1 - nX2) / (2.0 * eps));
}

// Physically inspired 900K -> 6500K Blackbody Radiation Spectrum (adapts smoothly to custom flame tints)
vec3 blackbodyFire(float temp, vec3 col, vec3 col2) {
    float t = clamp(temp, 0.0, 1.0);
    // Natural physical orange-gold blackbody curve
    vec3 cDark = vec3(0.24, 0.025, 0.005);
    vec3 cRed  = vec3(0.86, 0.14, 0.015);
    vec3 cOrg  = vec3(1.00, 0.46, 0.045);
    vec3 cGold = vec3(1.00, 0.84, 0.34);
    vec3 cHot  = vec3(1.00, 0.98, 0.91);

    vec3 naturalFire = (t < 0.25)
        ? mix(cDark, cRed, t / 0.25)
        : (t < 0.55)
            ? mix(cRed, cOrg, (t - 0.25) / 0.30)
            : (t < 0.82)
                ? mix(cOrg, cGold, (t - 0.55) / 0.27)
                : mix(cGold, cHot, (t - 0.82) / 0.18);

    // Detect if user picked a non-default variant (e.g. Blue Dragon Flame, Emerald Wildfire, Violet Fire)
    vec3 defaultOrange = vec3(1.0, 0.42, 0.10);
    float customTint = smoothstep(0.18, 0.65, length(col - defaultOrange));
    if (customTint < 0.01) {
        return naturalFire;
    }

    vec3 customFire = (t < 0.30)
        ? mix(col * 0.22, col * 0.85, t / 0.30)
        : (t < 0.72)
            ? mix(col * 0.85, mix(col, col2, 0.55) * 1.15, (t - 0.30) / 0.42)
            : mix(mix(col, col2, 0.55) * 1.15, vec3(0.96, 0.98, 1.0), (t - 0.72) / 0.28);

    return mix(naturalFire, customFire, customTint);
}

struct FireballSample {
    vec3 fireRgb;
    vec3 smokeRgb;
    float smokeAlpha;
    float bloomMask;
    float flicker;
};

vec3 applyColorLut(vec3 c, int lutId) {
    if (lutId == 0) return c;
    float luma = dot(c, vec3(0.299, 0.587, 0.114));
    if (lutId == 1) {
        // Blockbuster Teal & Orange
        vec3 shadows = vec3(0.04, 0.14, 0.19);
        vec3 highlights = vec3(1.08, 0.92, 0.78);
        vec3 graded = mix(c + shadows * (1.0 - luma) * 0.55, c * highlights, smoothstep(0.25, 0.85, luma));
        return clamp((graded - 0.5) * 1.14 + 0.5, 0.0, 1.0);
    } else if (lutId == 2) {
        // Cyberpunk Neon
        vec3 tint = mix(vec3(0.08, 0.03, 0.20), vec3(0.05, 0.92, 1.05), smoothstep(0.2, 0.9, luma));
        vec3 graded = mix(c, c * tint + vec3(0.12, 0.0, 0.16) * (1.0 - luma), 0.42);
        return clamp(graded * 1.08, 0.0, 1.0);
    } else if (lutId == 3) {
        // Dark Arcane
        vec3 desat = mix(vec3(luma), c, 0.72);
        vec3 graded = pow(clamp(desat, 0.0, 1.0), vec3(1.18)) * vec3(1.06, 0.96, 0.88);
        return clamp(graded, 0.0, 1.0);
    } else if (lutId == 4) {
        // Anime Hyper
        vec3 sat = mix(vec3(luma), c, 1.38);
        return clamp((sat - 0.48) * 1.16 + 0.50, 0.0, 1.0);
    } else {
        // Sci-Fi Cold
        vec3 graded = mix(vec3(luma), c, 0.88) * vec3(0.86, 0.98, 1.14);
        return clamp(graded, 0.0, 1.0);
    }
}

// 0: Inferno Palm Fireball — Physical Volumetric Curl-Noise Flame, Blackbody Core, Opaque Soot Smoke & Ballistic Embers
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
    res.bloomMask = 0.0;

    // Coherent multi-frequency firelight flicker (13Hz + 23Hz + 6.5Hz) shared by core & 3D directional relighting
    float flicker = 0.86 + 0.12 * sin(t * 13.7) + 0.08 * sin(t * 23.3 + 1.4) + 0.05 * cos(t * 6.5);
    res.flicker = flicker;

    float ign = clamp(ignition, 0.36, 1.35);

    // Align flame coordinate frame to oppose real Earth gravity (-uGravity = UP toward real sky!)
    vec2 downDir = (length(gravityDir) > 0.001) ? normalize(gravityDir) : vec2(0.0, 1.0);
    vec2 upDir = -downDir;
    vec2 rightDir = vec2(-upDir.y, upDir.x);

    // Project pixel into gravity frame: gx = horizontal across palm, gy = vertical height ABOVE palm
    float gx = dot(p, rightDir);
    float gy = dot(p, upDir);

    // Aerodynamic wind/inertia bend opposite real 2D hand velocity (whips flame tips when waving hand!)
    float velRight = dot(handVel, rightDir);
    float velUp = dot(handVel, upDir);
    float heightAboveBase = max(gy + 0.08, 0.0);
    float bend = clamp(velRight, -1.8, 1.8) * 0.24 * (heightAboveBase * heightAboveBase * 3.8 + heightAboveBase * 0.7);
    gx += bend;
    // Moving hand down stretches flame taller; thrusting up compresses it dynamically
    float heightStretch = clamp(1.0 - velUp * 0.14, 0.78, 1.28) * mix(0.62, 1.14, clamp((ign - 0.35) / 0.85, 0.0, 1.0));

    vec2 fp = vec2(gx, gy / max(heightStretch, 0.55));

    // === 1. DIVERGENCE-FREE CURL-NOISE FLUID ADVECTION ===
    // Two scrolling curl fields: broad rolling thermal plume + fast razor-sharp licking flame tongues
    vec2 scrollSlow = vec2(0.0, -t * 2.85);
    vec2 scrollFast = vec2(sin(t * 1.7) * 0.35, -t * 5.65);

    vec2 curl1 = curlNoise(fp * 5.2 + scrollSlow);
    vec2 curl2 = curlNoise(fp * 11.5 + curl1 * 0.42 + scrollFast);

    // Turbulence grows dynamically with altitude above the calm palm ignition heart
    float riseFactor = smoothstep(-0.07, 0.32, fp.y);
    vec2 advected = fp + curl1 * (0.042 + 0.095 * riseFactor) + curl2 * (0.016 + 0.042 * riseFactor);

    // Organic roaring torch/teardrop flame silhouette cradling the palm
    // Base hugs palm at gy ~ -0.04; narrows smoothly into whipping tongues up to gy ~ +0.36
    float verticalMask = smoothstep(-0.125, -0.02, advected.y) * smoothstep(0.42, 0.02, advected.y);
    float taperWidth = mix(0.115, 0.014, smoothstep(-0.05, 0.36, advected.y)) * (0.85 + 0.22 * ign);
    float radialDist = abs(advected.x) / max(taperWidth, 0.008);

    // Ridged cellular flame folds (creates bright glowing ribbons folding over darker hollow pockets!)
    float turbA = fbm(advected * vec2(7.5, 5.2) + vec2(0.0, -t * 4.4));
    float turbB = fbm(advected * vec2(15.5, 11.0) + curl1 * 0.55 + vec2(0.0, -t * 7.6));
    float ridge = 1.0 - abs(turbB * 2.0 - 1.0);
    float ridgeSharp = ridge * ridge;

    // Combine silhouette envelope with sharp turbulent tongues & hollow convective folds
    float flameEnvelope = (1.0 - radialDist * radialDist) * verticalMask;
    float rawTemp = flameEnvelope * (0.72 + 0.62 * turbA)
        + (ridgeSharp - 0.34) * 0.44 * smoothstep(1.35, 0.15, radialDist) * verticalMask;

    // Detached snapping flame wisps licking cleanly off the upper tips
    float wispMask = smoothstep(0.10, 0.26, fp.y) * smoothstep(0.46, 0.22, fp.y) * smoothstep(0.16, 0.02, abs(advected.x));
    float detachedLick = smoothstep(0.56, 0.86, turbA * 0.55 + ridgeSharp * 0.55) * wispMask * 0.68;

    // Compact white-hot 6500K plasma/gas ignition heart resting tightly above palm center
    vec2 heartP = vec2(fp.x * 1.25, (fp.y - 0.015) * 1.45);
    float heartDist = length(heartP + curl1 * 0.016);
    float heartBoost = exp(-heartDist * 20.0) * (0.72 + 0.28 * ign) * flicker;

    float temperature = clamp(rawTemp * (0.80 + 0.28 * ign) + detachedLick + heartBoost * 0.52, 0.0, 1.0);
    float flameDensity = smoothstep(0.14, 0.42, temperature);

    // Physical blackbody emission with crisp luminous edge contrast (rich orange-gold body, tight white heart)
    vec3 flameColor = blackbodyFire(temperature, col, col2);
    float intensityScale = (0.88 + 0.68 * temperature * temperature) * flicker * mix(0.60, 1.12, clamp(ign, 0.35, 1.25));
    vec3 fireEmit = flameColor * flameDensity * intensityScale;

    // Tight incandescent hot-core radiation right in the ignition cradle (prevents bottom white washout!)
    fireEmit += blackbodyFire(0.96, col, col2) * exp(-heartDist * 26.0) * 0.42 * ign * flicker;

    // === 2. REAL BEER-LAMBERT OPAQUE DARK SOOT SMOKE PLUME ===
    // Rises above & curls slightly behind the upper flame tips — darkens bright walls behind fire!
    vec2 smokeP = vec2(gx * 0.88 + bend * 0.45, gy - 0.05);
    vec2 smokeCurl = curlNoise(smokeP * 4.2 + vec2(0.0, -t * 1.65));
    vec2 smokeAdv = smokeP + smokeCurl * (0.055 + 0.095 * smoothstep(0.0, 0.55, smokeP.y));

    float smokeRise = smoothstep(0.02, 0.20, smokeAdv.y) * smoothstep(0.68, 0.16, smokeAdv.y);
    float smokeWidth = mix(0.13, 0.26, smoothstep(0.04, 0.58, smokeAdv.y));
    float smokeRad = smoothstep(smokeWidth, smokeWidth * 0.18, abs(smokeAdv.x));
    float smokeFbm = fbm(smokeAdv * vec2(6.5, 5.2) + vec2(0.0, -t * 2.15));
    float smokeBillow = smoothstep(0.32, 0.78, smokeFbm) * smokeRise * smokeRad;

    // Closed fist (low ignition) produces denser moody smoldering smoke!
    float smolderBoost = mix(1.28, 0.82, clamp((ign - 0.38) / 0.70, 0.0, 1.0));
    float smokeAlpha = clamp(smokeBillow * 0.68 * smolderBoost * (1.0 - flameDensity * 0.72), 0.0, 0.72);

    // Warm orange under-lighting on smoke bellies closest to the fireball below!
    float distFromCore = length(vec2(gx, gy - 0.06));
    float underLight = exp(-distFromCore * 4.4) * (0.55 + 0.45 * smokeFbm) * flicker * ign;
    vec3 darkSoot = vec3(0.042, 0.038, 0.044);
    vec3 underLitTint = blackbodyFire(0.45, col, col2) * 0.68;
    res.smokeRgb = mix(darkSoot, underLitTint, clamp(underLight * 0.85, 0.0, 0.78));
    res.smokeAlpha = smokeAlpha;

    // === 3. 18 BALLISTIC CURLING EMBERS & GLOWING ASH FLAKES ===
    vec3 embers = vec3(0.0);
    float sparkBloom = 0.0;
    for (int i = 0; i < 18; i++) {
        float fi = float(i);
        float seed = hash12(vec2(fi * 13.7, 4.9));
        float speedRate = 0.42 + seed * 0.58;
        float life = fract(t * speedRate + hash12(vec2(fi * 7.3, 19.1)));

        // Launch inside palm cradle, accelerate upward with swirling turbulent drift & hand inertia
        float launchX = (hash12(vec2(fi * 3.1, 8.7)) - 0.5) * 0.15;
        float launchY = -0.03 + hash12(vec2(fi * 9.7, 1.3)) * 0.08;
        float swirlX = sin(life * 9.5 + fi * 2.4 + t * 2.5) * (0.045 + life * 0.12)
            - clamp(velRight, -1.6, 1.6) * life * 0.14;
        float riseY = life * (0.36 + seed * 0.34) * heightStretch;

        vec2 ep = vec2(launchX + swirlX, launchY + riseY);
        vec2 dp = vec2(gx, gy) - ep;

        // Slight vertical motion streak along travel direction
        vec2 stretchDp = vec2(dp.x * 1.45, dp.y * 0.62);
        float ed = length(stretchDp);
        float sparkSize = mix(115.0, 72.0, seed);
        float emberDot = exp(-ed * sparkSize);
        float emberHalo = exp(-ed * (sparkSize * 0.28)) * 0.22;

        // Sparks twinkle and cool from yellow-white to deep orange-red before extinguishing
        float twinkle = 0.55 + 0.45 * sin(t * (22.0 + fi * 3.7) + fi * 5.0);
        float fade = smoothstep(0.0, 0.08, life) * smoothstep(1.0, 0.35, life);
        float emberTemp = clamp(0.95 - life * 0.68, 0.22, 0.95);
        vec3 emberCol = blackbodyFire(emberTemp, col, col2);

        embers += emberCol * (emberDot * 1.55 + emberHalo) * twinkle * fade;
        sparkBloom += emberDot * fade * 0.45;
    }

    res.fireRgb = fireEmit + embers * (0.75 + 0.35 * ign);
    // Emit ONLY tight hot core + flame peaks + sparks into Pass 3 Optical Cinema Bloom
    res.bloomMask = clamp(
        smoothstep(0.62, 0.98, temperature) * flameDensity * 0.76 +
        exp(-heartDist * 19.0) * 0.62 * ign +
        sparkBloom,
        0.0,
        1.0
    );
    return res;
}

// Legacy signature alias kept cleanly for compatibility with any caller
vec3 fxPalmFireball(vec2 p, float t, vec3 col) {
    return fxPalmFireballPhysical(p, t, col, vec3(1.0, 0.82, 0.28), vec2(0.0, 1.0), vec2(0.0), 1.0).fireRgb;
}

// 1: Thunder Surge Lightning Ball
vec3 fxLightningBall(vec2 p, float t, vec3 col) {
    float d = length(p);
    float pulse = 0.85 + 0.2 * sin(t * 28.0);
    float orb = exp(-d * 13.0) * 1.45 * pulse;
    float outerPlasma = exp(-d * 5.2) * 0.65;

    float bolts = 0.0;
    float stepT = floor(t * 16.0);
    for (int i = 0; i < 6; i++) {
        float fi = float(i);
        float angle = fi * (TAU / 6.0) + sin(stepT * 1.7 + fi * 3.1) * 0.65;
        vec2 rp = rotate2D(p, angle);
        if (rp.x > -0.02 && rp.x < 0.36) {
            float jag = (noise2D(vec2(rp.x * 26.0, stepT * 3.7 + fi * 9.0)) - 0.5) * 0.10;
            float jag2 = (noise2D(vec2(rp.x * 58.0, stepT * 7.1 + fi * 4.0)) - 0.5) * 0.035;
            float distLine = abs(rp.y - (jag + jag2) * smoothstep(0.0, 0.12, rp.x));
            float taper = smoothstep(0.36, 0.05, rp.x);
            bolts += exp(-distLine * 82.0) * taper * 1.1;
            bolts += exp(-distLine * 22.0) * taper * 0.25;
        }
    }

    vec3 coreWhite = vec3(0.94, 0.98, 1.0);
    return coreWhite * (orb + bolts * 0.85) + col * (outerPlasma + bolts * 1.1);
}

// 2: Plasma Laser Sword
vec3 fxLaserSword(vec2 p, float t, vec3 col) {
    vec2 hilt = vec2(0.0, 0.12);
    vec2 tip = vec2(0.0, -0.44);
    float bladeDist = sdSegment(p, hilt, tip);
    float hum = 0.93 + 0.07 * sin(t * 44.0 + p.y * 30.0);

    // Motion swing trail behind blade
    float swingPhase = sin(t * 3.6) * 0.10;
    vec2 trailTip = vec2(swingPhase, -0.42);
    float trailDist = sdSegment(p, hilt, trailTip);
    float trail = exp(-trailDist * 14.0) * 0.38;

    float innerCore = smoothstep(0.018, 0.004, bladeDist) * hum;
    float midGlow = exp(-bladeDist * 30.0) * 1.25 * hum;
    float wideAura = exp(-bladeDist * 9.5) * 0.65;

    // Hilt metallic handle
    float hiltDist = sdSegment(p, vec2(0.0, 0.12), vec2(0.0, 0.24));
    float hiltMask = smoothstep(0.022, 0.015, hiltDist);
    vec3 hiltCol = vec3(0.24, 0.27, 0.33) * (0.7 + 0.3 * sin(p.y * 140.0));

    vec3 blade = vec3(1.0) * innerCore * 1.5 + col * (midGlow + wideAura + trail);
    return blade + hiltCol * hiltMask;
}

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

// 19: Poltergeist Paranormal Static & Horror Blackout
vec3 fxPoltergeistStatic(vec2 screenUv, float t, vec3 col) {
    float burst = step(0.70, noise2D(vec2(floor(t * 9.0), 4.7)));
    float grain = hash12(floor(screenUv * uResolution * 0.45) + fract(t * 37.0) * 100.0);
    float scanBar = exp(-abs(screenUv.y - fract(t * 0.55)) * 28.0);
    float edgeDark = smoothstep(0.35, 0.92, length(screenUv - 0.5));
    float spookFlash = burst * (0.45 * grain + 0.35 * scanBar);
    return col * (spookFlash + scanBar * 0.25) + vec3(0.05, 0.12, 0.08) * grain * 0.18 - vec3(edgeDark * 0.22);
}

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

void main() {
    float aspect = uResolution.x / max(uResolution.y, 1.0);
    vec2 screenUv = vUv;
    vec2 texUv = vTexUv;

    // 1. Compute global camera shake, shockwave & convective heat-haze UV refraction from active layers
    vec2 shakeOffset = vec2(0.0);
    vec2 warpOffset = vec2(0.0);
    float glitchAmt = 0.0;
    vec3 glitchTint = vec3(0.0);
    vec2 gDirGlobal = (length(uGravity) > 0.001) ? normalize(uGravity) : vec2(0.0, 1.0);
    vec2 upDirGlobal = -gDirGlobal;
    vec2 rightDirGlobal = vec2(-upDirGlobal.y, upDirGlobal.x);

    for (int i = 0; i < $MAX_LAYERS; i++) {
        if (i >= uLayerCount) break;
        float env = uTransform[i].w * uTransform[i].z;
        float shake = uRealism[i].y * env;
        float lt = uRealism[i].w;
        if (shake > 0.001) {
            shakeOffset += vec2(
                sin(lt * 61.0 + float(i) * 3.1),
                cos(lt * 53.0 + float(i) * 5.7)
            ) * shake * 0.011;
        }
        if (uEffectType[i] == 0) {
            // Physical Convective Heat-Haze Refraction rising above the Inferno Palm Fireball!
            // Physically bends real walls, doorframes & faces directly behind the rising hot air plume
            float sc = max(uTransform[i].x, 0.25);
            vec2 dp = (screenUv - uAnchor[i]);
            dp.x *= aspect;
            dp /= sc;
            float hx = dot(dp, rightDirGlobal);
            float hy = dot(dp, upDirGlobal);
            float heatZone = smoothstep(-0.08, 0.10, hy) * smoothstep(0.82, 0.14, hy)
                * exp(-(hx * hx) / (0.018 + max(hy, 0.0) * 0.055));
            if (heatZone > 0.005) {
                float w1 = fbm(vec2(hx * 14.0, hy * 9.0 - lt * 6.8)) - 0.5;
                float w2 = noise2D(vec2(hx * 28.0 + lt * 3.1, hy * 22.0 - lt * 11.5)) - 0.5;
                vec2 heatShift = (rightDirGlobal * w1 * 1.15 + upDirGlobal * w2 * 0.55)
                    * heatZone * 0.0145 * env * clamp(uIgnition, 0.4, 1.3);
                warpOffset += vec2(heatShift.x / max(aspect, 0.1), heatShift.y);
            }
        }
        if (uEffectType[i] == 6) {
            // Shockwave UV refraction
            vec2 delta = screenUv - uAnchor[i];
            delta.x *= aspect;
            float dist = length(delta);
            float ringR = fract(lt * 0.85) * 0.55;
            float wave = exp(-abs(dist - ringR) * 28.0) * (1.0 - fract(lt * 0.85));
            warpOffset += normalize(delta + vec2(0.0001)) * wave * 0.018 * env;
        }
        if (uEffectType[i] == 9) {
            glitchAmt = max(glitchAmt, env);
            glitchTint = uColor[i];
        }
    }

    vec2 totalScreenOffset = shakeOffset + warpOffset;
    vec2 finalScreenUv = screenUv + totalScreenOffset;
    vec2 finalTexUv = texUv + screenDeltaToTexDelta(totalScreenOffset);

    // Raw footage (used for Before/After comparison)
    vec3 rawColor = sampleSource(screenUv, texUv);

    // 2. Sample footage (with optional Quantum Glitch RGB channel split)
    vec3 baseColor;
    if (glitchAmt > 0.01) {
        float band = step(0.76, noise2D(vec2(floor(finalScreenUv.y * 28.0), floor(uTime * 15.0))));
        float shift = (0.006 + band * 0.022) * glitchAmt;
        vec2 dTexShift = screenDeltaToTexDelta(vec2(shift, 0.0));
        float r = sampleSource(finalScreenUv + vec2(shift, 0.0), finalTexUv + dTexShift).r;
        float g = sampleSource(finalScreenUv, finalTexUv).g;
        float b = sampleSource(finalScreenUv - vec2(shift, 0.0), finalTexUv - dTexShift).b;
        float scan = 0.94 + 0.06 * sin(finalScreenUv.y * uResolution.y * 1.4);
        baseColor = vec3(r, g, b) * scan + glitchTint * band * 0.14 * glitchAmt;
    } else {
        baseColor = sampleSource(finalScreenUv, finalTexUv);
    }

    // 3. Apply Filmic Color Grading LUT
    vec3 graded = applyColorLut(baseColor, uLutId);

    // 4. Composite all active superpower VFX layers + 3D Directional Relighting + Opaque Smoke + Ground Scorch
    vec3 composed = graded;
    float baseLuma = dot(graded, vec3(0.299, 0.587, 0.114));
    float vfxBloomMask = 0.0;
    $maskEvalLine
    $trailCompositeSnippet

    for (int i = 0; i < $MAX_LAYERS; i++) {
        if (i >= uLayerCount) break;
        int fxId = uEffectType[i];
        vec2 anchor = uAnchor[i];
        float scale = max(uTransform[i].x, 0.2);
        float rotRad = uTransform[i].y;
        float intensity = uTransform[i].z;
        float env = uTransform[i].w;
        vec3 col = uColor[i];
        vec3 col2 = uColor2[i];
        float glowSpill = uRealism[i].x;
        float depthMode = uRealism[i].z;
        float lt = uRealism[i].w;

        // Subtle 3D Gyroscope parallax lock for world-pinned disaster/portal effects
        vec2 effectiveAnchor = anchor;
        if (fxId == 7 || fxId == 12 || fxId == 13 || fxId == 14 || fxId == 15 || fxId == 16) {
            effectiveAnchor = clamp(anchor + uWorldShift * 0.55, vec2(0.05), vec2(0.95));
        }

        vec2 localP = finalScreenUv - effectiveAnchor;
        localP.x *= aspect;
        localP = rotate2D(localP, -rotRad) / scale;

        // Ground Contact Shadow & Scorch Crater under Disaster / Weapon Impacts
        if (uGroundScorch == 1 && (fxId == 12 || fxId == 13 || fxId == 14 || fxId == 16)) {
            vec2 scorchP = vec2(localP.x * 0.75, (localP.y - 0.08) * 2.1);
            float scorch = exp(-length(scorchP) * 4.5) * env * 0.52;
            composed *= (1.0 - scorch);
        }

        float weight = intensity * env;

        if (fxId == 0) {
            // === #1 INFERNO PALM FIREBALL — FULL HOLLYWOOD VOLUMETRIC COMPOSITE ===
            FireballSample fb = fxPalmFireballPhysical(
                localP, lt, col, col2, gDirGlobal, uHandVel, uIgnition
            );

            // A) Subtle Palm Contact Occlusion Shadow right underneath the ignition base
            float gxPalm = dot(localP, rightDirGlobal);
            float gyPalm = dot(localP, upDirGlobal);
            float contactDist = length(vec2(gxPalm * 0.85, (gyPalm + 0.085) * 2.4));
            float palmShadow = exp(-contactDist * 7.5) * 0.24 * weight * clamp(maskSample + 0.35, 0.35, 1.0);
            composed *= (1.0 - palmShadow);

            // B) 3D Surface-Normal Directional Relighting + Subsurface Finger Rim Wrap!
            // Computes real 2D surface normal from neighboring camera pixels (Sobel luminance gradient)
            float spillDist = length(localP);
            if (glowSpill > 0.01 && spillDist < 0.85) {
                vec2 stepPx = vec2(2.2) / max(uResolution, vec2(1.0));
                vec2 dTexX = screenDeltaToTexDelta(vec2(stepPx.x, 0.0));
                vec2 dTexY = screenDeltaToTexDelta(vec2(0.0, stepPx.y));
                float lumR = dot(sampleSource(finalScreenUv + vec2(stepPx.x, 0.0), finalTexUv + dTexX), vec3(0.299, 0.587, 0.114));
                float lumL = dot(sampleSource(finalScreenUv - vec2(stepPx.x, 0.0), finalTexUv - dTexX), vec3(0.299, 0.587, 0.114));
                float lumD = dot(sampleSource(finalScreenUv + vec2(0.0, stepPx.y), finalTexUv + dTexY), vec3(0.299, 0.587, 0.114));
                float lumU = dot(sampleSource(finalScreenUv - vec2(0.0, stepPx.y), finalTexUv - dTexY), vec3(0.299, 0.587, 0.114));

                vec2 surfGrad = vec2(lumR - lumL, lumD - lumU);
                float edgeStrength = clamp(length(surfGrad) * 6.5, 0.0, 1.0);
                vec2 dirToFire = (spillDist > 0.002) ? normalize(-localP) : vec2(0.0, -1.0);
                vec2 gradDir = (length(surfGrad) > 0.0005) ? normalize(surfGrad) : dirToFire;
                float facing = clamp(dot(gradDir, dirToFire) * 0.5 + 0.5, 0.0, 1.0);

                // Warm physically-flickering inverse-square firelight falloff
                float falloff = exp(-spillDist * 3.4) * glowSpill * weight * fb.flicker * clamp(uIgnition, 0.45, 1.3);
                vec3 fireLightCol = blackbodyFire(0.52, col, col2);

                // Directional rim light on fingers/face creases facing the fireball + soft ambient bounce
                float directionalKey = (0.38 + 0.95 * edgeStrength * facing);
                // Neural person/hand mask boosts warm skin subsurface scatter around palm & fingers!
                float skinSubsurface = (0.55 + 0.65 * maskSample) * (0.28 + 0.72 * baseLuma);
                composed += fireLightCol * falloff * directionalKey * skinSubsurface * 0.46;
            }

            // C) Depth-aware factor (clean neural silhouette occlusion when Behind-Person mode is enabled)
            float depthWeight = (depthMode < 0.5 && uHasVideo == 1)
                ? mix(1.0, 0.14, smoothstep(0.24, 0.76, maskSample))
                : 1.0;

            // D) Real Beer-Lambert Opaque Dark Soot Smoke Occlusion (applied BEFORE bright flame tongues!)
            float finalSmokeA = clamp(fb.smokeAlpha * weight * depthWeight, 0.0, 0.76);
            composed = mix(composed, fb.smokeRgb, finalSmokeA);

            // E) Luminous Incandescent Volumetric Flame & Ballistic Embers composited cleanly on top!
            vec3 emissive = fb.fireRgb * weight * depthWeight;
            composed = composed + emissive * (1.0 - composed * 0.24);
            vfxBloomMask = max(vfxBloomMask, fb.bloomMask * weight * depthWeight);
            continue;
        }

        vec3 fxRgb = vec3(0.0);
        if (fxId == 1) {
            fxRgb = fxLightningBall(localP, lt, col);
        } else if (fxId == 2) {
            fxRgb = fxLaserSword(localP, lt, col);
        } else if (fxId == 3) {
            fxRgb = fxMagicCircle(localP, lt, col);
        } else if (fxId == 4) {
            fxRgb = fxHoldPlanet(localP, lt, col);
        } else if (fxId == 5) {
            fxRgb = fxLaserEyes(localP, lt, col);
        } else if (fxId == 6) {
            fxRgb = fxEnergyBlast(localP, lt, col);
        } else if (fxId == 7) {
            fxRgb = fxArcanePortal(localP, lt, col);
        } else if (fxId == 8) {
            fxRgb = fxNeonAura(finalScreenUv, finalTexUv, lt, col);
        } else if (fxId == 10) {
            fxRgb = fxCinematicRain(finalScreenUv, lt, col);
        } else if (fxId == 11) {
            fxRgb = fxMagicalSnow(finalScreenUv, lt, col);
        } else if (fxId == 12) {
            fxRgb = fxMeteorStrike(localP, lt, col);
        } else if (fxId == 13) {
            fxRgb = fxTornadoVortex(localP, lt, col);
        } else if (fxId == 14) {
            fxRgb = fxEarthquakeFissure(localP, lt, col);
        } else if (fxId == 15) {
            fxRgb = fxUfoAbduction(localP, lt, col);
        } else if (fxId == 16) {
            fxRgb = fxOrbitalMissile(localP, lt, col);
        } else if (fxId == 17) {
            fxRgb = fxFlamethrowerJet(localP, lt, col);
        } else if (fxId == 18) {
            fxRgb = fxGhostApparition(localP, lt, col);
        } else if (fxId == 19) {
            fxRgb = fxPoltergeistStatic(finalScreenUv, lt, col);
        } else if (fxId == 20) {
            fxRgb = fxEnergyWings(localP, lt, col, col2);
        } else if (fxId == 21) {
            fxRgb = fxHologramScan(localP, lt, col, col2);
        } else if (fxId == 22) {
            fxRgb = fxFestivalFireworks(finalScreenUv, anchor, aspect, scale, lt, col, col2);
        } else if (fxId == 23) {
            fxRgb = fxFloatingLanterns(finalScreenUv, aspect, lt, col, col2);
        } else if (fxId == 24) {
            fxRgb = fxColorPowderBurst(localP, lt, col, col2);
        } else if (fxId == 25) {
            fxRgb = fxSparklerWand(localP, lt, col, col2);
        } else if (fxId == 26) {
            fxRgb = fxConfettiPetals(finalScreenUv, aspect, lt, col, col2);
        } else if (fxId == 27) {
            fxRgb = fxCrescentStarlight(localP, lt, col, col2);
        } else if (fxId == 28) {
            fxRgb = fxWaterSplashSurge(localP, lt, col, col2);
        } else if (fxId == 29) {
            fxRgb = fxRepulsorBeam(localP, lt, col, col2);
        } else if (fxId == 30) {
            fxRgb = fxWebSlinger(localP, lt, col, col2);
        } else if (fxId == 31) {
            vec4 sym = fxSymbioteTendrils(finalScreenUv, anchor, aspect, lt, col, col2);
            composed *= (1.0 - sym.a * intensity * env);
            fxRgb = sym.rgb;
        } else if (fxId == 32) {
            fxRgb = fxVibraniumShield(localP, lt, col, col2);
        } else if (fxId == 33) {
            vec4 snap = fxInfinityDustSnap(finalScreenUv, anchor, aspect, lt, col, col2);
            float snapDark = snap.a * intensity * env;
            float snapLum = dot(composed, vec3(0.299, 0.587, 0.114));
            composed = mix(composed, vec3(snapLum * 0.35), snapDark);
            fxRgb = snap.rgb;
        } else if (fxId == 34) {
            fxRgb = fxSpeedforceTrail(localP, lt, col, col2);
        } else if (fxId == 35) {
            fxRgb = fxEnergyClaws(localP, lt, col, col2);
        } else if (fxId == 36) {
            fxRgb = fxCosmicGauntlet(localP, lt, col, col2);
        }

        // Subtle dual-color harmonic blend so secondary accent enriches all variants
        fxRgb = mix(fxRgb, fxRgb * (0.72 + 0.56 * col2), 0.22);

        // Interactive Glow Light Spill illuminating nearby skin/environment pixels
        if (glowSpill > 0.01 && fxId != 9 && fxId != 10 && fxId != 11 && fxId != 19 && fxId != 23 && fxId != 26 && fxId != 31 && fxId != 33) {
            float spillDist = length(localP);
            float spillFactor = exp(-spillDist * 3.1) * glowSpill * weight * 0.42;
            composed += col * spillFactor * (0.45 + 0.55 * baseLuma);
        }

        // Depth-aware compositing using real-time uPersonMask when Behind-Person is selected
        if (depthMode < 0.5 && uHasVideo == 1) {
            float behindAlpha = mix(1.0, 0.16, smoothstep(0.22, 0.75, maskSample));
            composed = 1.0 - (1.0 - composed) * (1.0 - clamp(fxRgb * weight * behindAlpha, 0.0, 1.0));
            vfxBloomMask = max(vfxBloomMask, clamp(dot(fxRgb, vec3(0.3, 0.5, 0.2)) * weight * behindAlpha * 0.72, 0.0, 1.0));
        } else if (fxId == 4) {
            // 3D Planet uses solid alpha occlusion inside sphere radius + additive atmosphere
            float sphereMask = smoothstep(0.195, 0.185, length(localP)) * weight;
            composed = mix(composed, fxRgb, sphereMask) + fxRgb * (1.0 - sphereMask) * weight * 0.75;
            vfxBloomMask = max(vfxBloomMask, clamp((1.0 - sphereMask) * dot(fxRgb, vec3(0.3, 0.5, 0.2)) * weight * 0.65, 0.0, 1.0));
        } else {
            // Emissive HDR-style additive/screen hybrid preventing harsh clipping
            vec3 emissive = fxRgb * weight;
            composed = composed + emissive * (1.0 - composed * 0.35);
            vfxBloomMask = max(vfxBloomMask, clamp(dot(emissive, vec3(0.30, 0.50, 0.20)) * 0.78, 0.0, 1.0));
        }
    }

    // Optional "Duel Yourself" Clone Split Plasma Clash Seam
    if (uCloneDuel == 1) {
        float seamDist = abs(finalScreenUv.x - 0.5);
        float clashY = abs(finalScreenUv.y - 0.5);
        float clashCore = exp(-length(vec2(seamDist * aspect, clashY)) * 18.0) * (0.8 + 0.25 * sin(uTime * 36.0));
        float seamLine = exp(-seamDist * 110.0) * 0.35;
        composed += vec3(0.45, 0.92, 1.0) * seamLine + vec3(1.0, 0.96, 0.85) * clashCore * 1.4;
    }

    // Filmic soft tone roll-off so glowing cores look cinematic
    composed = composed / (1.0 + max(composed - 0.85, vec3(0.0)) * 0.45);
    composed = clamp(composed, 0.0, 1.0);

    // 5. Viral Prank & Cinematic HUD GPU Passes (CCTV Night Vision, FLIR Thermal, Anime Impact)
    if (uHudMode == 2) {
        // Security CCTV Night-Vision Camera
        float lum = dot(composed, vec3(0.299, 0.587, 0.114));
        float scan = 0.88 + 0.12 * sin(screenUv.y * uResolution.y * 1.35);
        float grain = (hash12(floor(screenUv * uResolution * 0.5) + fract(uTime * 24.0) * 80.0) - 0.5) * 0.14;
        float vig = smoothstep(1.05, 0.25, length(screenUv - 0.5));
        composed = clamp((vec3(0.16, 1.0, 0.46) * (lum * 1.15 + 0.05) + grain) * scan * (0.55 + 0.55 * vig), 0.0, 1.0);
    } else if (uHudMode == 3) {
        // Military Drone FLIR Thermal Heat-Map
        float lum = clamp(dot(composed, vec3(0.299, 0.587, 0.114)) * 1.15, 0.0, 1.0);
        vec3 cold = vec3(0.06, 0.02, 0.24);
        vec3 mid1 = vec3(0.68, 0.08, 0.44);
        vec3 mid2 = vec3(1.0, 0.48, 0.04);
        vec3 hot = vec3(1.0, 0.98, 0.88);
        vec3 thermal = lum < 0.33
            ? mix(cold, mid1, lum / 0.33)
            : (lum < 0.68 ? mix(mid1, mid2, (lum - 0.33) / 0.35) : mix(mid2, hot, (lum - 0.68) / 0.32));
        // Subtle tactical rangefinder crosshair
        vec2 cp = (screenUv - 0.5) * vec2(aspect, 1.0);
        float ret = (exp(-abs(cp.x) * 260.0) * step(0.03, abs(cp.y)) * step(abs(cp.y), 0.12))
            + (exp(-abs(cp.y) * 260.0) * step(0.03, abs(cp.x)) * step(abs(cp.x), 0.12));
        composed = clamp(thermal + vec3(0.9, 1.0, 0.95) * ret * 0.65, 0.0, 1.0);
    } else if (uHudMode == 4) {
        // Anime Impact Frame: radial manga speed lines around borders + dramatic highlight punch
        vec2 dp = (screenUv - 0.5) * vec2(aspect, 1.0);
        float r = length(dp);
        float ang = atan(dp.y, dp.x);
        float speedLines = smoothstep(0.76, 0.96, sin(ang * 44.0 + floor(uTime * 18.0) * 5.0))
            * smoothstep(0.22, 0.52, r);
        float impactPulse = pow(max(0.0, sin(uTime * 3.2)), 12.0);
        vec3 contrasted = clamp((composed - 0.5) * (1.25 + impactPulse * 0.6) + 0.5, 0.0, 1.0);
        composed = clamp(contrasted + vec3(0.95, 0.97, 1.0) * speedLines * (0.55 + impactPulse * 0.45), 0.0, 1.0);
    }

    // 6. Interactive Before / After Split Slider (or Animated Viral Breakdown Wipe!)
    vec3 outputRgb = composed;
    if (uSplitPos < 0.995) {
        if (screenUv.x > uSplitPos) {
            outputRgb = rawColor;
        }
        float divider = smoothstep(0.0055, 0.001, abs(screenUv.x - uSplitPos));
        outputRgb = mix(outputRgb, vec3(1.0, 0.96, 0.85), divider);
    }

    $finalOutputLine
}
        """.trimIndent()
    }
}
