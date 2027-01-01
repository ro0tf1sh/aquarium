// Shared by all shaders of the tank: the state of this moment, the water, and the light in it.
layout(std140) uniform Frame {
    mat4 uView;       // world to picture
    vec4 uEye;        // place of the eye, time
    vec4 uSun;        // where the light comes from, daylight 0..1
    vec4 uSunCol;     // its colour, strength of the light net
    vec4 uAmbUp;      // light from above
    vec4 uAmbDown;    // light from below
    vec4 uHigh;       // colour of the water above, straight ahead, below
    vec4 uMid;
    vec4 uLow;
    vec4 uFade;       // what a metre of water swallows, height of the surface
    vec4 uMood;       // night, music, beat, low sun
    vec4 uRight;      // the eye's own directions, w: half width and half height of the picture at one metre
    vec4 uUp;
    vec4 uAhead;      // w: width of a picture point at one metre
    vec4 uLamp[16];   // eight lamps: place and reach, colour
};
uniform sampler2D uNoise, uNet, uWave, uSlope;

const float TILE = 3.6;

/** The water itself, seen in this direction. */
vec3 waterCol(vec3 d) {
    vec3 c = mix(uMid.rgb, uHigh.rgb, smoothstep(-0.05, 0.62, d.y));
    c = mix(c, uLow.rgb, smoothstep(0.02, -0.42, d.y));
    float s = max(dot(normalize(vec3(d.x, d.y * 1.15, d.z)), normalize(vec3(uSun.x * 0.9, 0.62, -1.0))), 0.0);
    return c + uHigh.rgb * (pow(s, 7.0) * 0.55 + pow(s, 40.0) * 0.5);
}

/** The net of light that the waves throw down; 1 on average. */
float net(vec3 p) {
    vec2 q = p.xz + uSun.xz / uSun.y * (uFade.w - p.y);
    float a = texture(uNet, q / TILE).r, b = texture(uNet, mat2(0.8, 0.6, -0.6, 0.8) * q / (TILE * 1.73) + 0.37).r;
    return mix(1.0, a * 0.62 + b * 0.38, uSunCol.w);
}

vec3 sunAt(vec3 p) { return uSunCol.rgb * exp(-(uFade.w - p.y) * uFade.rgb * 0.9); }

/** Light from the lamps in the water: jellyfish, the television. */
vec3 lamps(vec3 p, vec3 n) {
    vec3 sum = vec3(0);
    for (int i = 0; i < 8; i++) {
        vec3 d = uLamp[2 * i].xyz - p; float q = dot(d, d), r = uLamp[2 * i].w; if (q > r * r) continue;
        float f = 1.0 - q / (r * r); sum += uLamp[2 * i + 1].rgb * f * f / (0.35 + q) * max(dot(n, d) / sqrt(q) * 0.7 + 0.3, 0.0);
    }
    return sum;
}

/** Everything that falls on a surface here. */
vec3 lightOn(vec3 p, vec3 n, float open, float sun) {
    float s = max(dot(n, uSun.xyz) * 0.88 + 0.12, 0.0) * sun;
    vec3 c = sunAt(p) * s * net(p);
    c += mix(uAmbDown.rgb, uAmbUp.rgb, n.y * 0.5 + 0.5) * open;
    return c + lamps(p, n);
}

/** What the water between the eye and p leaves of the colour c. */
vec3 throughWater(vec3 c, vec3 p) {
    vec3 d = p - uEye.xyz; float l = length(d); vec3 t = exp(-uFade.rgb * l);
    return c * t + waterCol(d / l) * (1.0 - exp(-uFade.rgb * l * 1.25));
}

/** Tilts a surface seen from the three sides of a box, w says how much from which. s: points of the pattern for each metre; k: height of the lumps (x) and of the cells (y) in metres. */
vec3 rough(vec3 p, vec3 n, vec3 w, float s, vec2 k) {
    vec4 x = texture(uSlope, p.zy * s), y = texture(uSlope, p.xz * s), z = texture(uSlope, p.xy * s); k *= 30.0 * s;
    vec2 a = (x.xy * k.x + x.zw * k.y) * w.x, b = (y.xy * k.x + y.zw * k.y) * w.y, c = (z.xy * k.x + z.zw * k.y) * w.z;
    vec3 g = vec3(b.x + c.x, a.y + c.y, a.x + b.y); return normalize(n - (g - n * dot(g, n)));
}


/** The water moving to and fro: the same for everything that stands close together. */
vec3 drift(vec3 p, float chance) {
    float t = uEye.w, k = 0.10 + 0.13 * uMood.y;
    float a = sin(t * 0.75 + p.x * 0.55 + p.z * 0.35) + 0.45 * sin(t * 1.7 + p.x * 1.3 + chance * 3.0) + 0.3 * uMood.z * sin(t * 5.0 + chance * 6.28) * uMood.y;
    float b = sin(t * 0.62 + p.z * 0.7 + 1.3 + chance) + 0.4 * sin(t * 1.35 - p.x * 0.9);
    return vec3(a, -0.25 * abs(a), b * 0.6) * k;
}

vec3 turn(vec4 q, vec3 v) { return v + 2.0 * cross(q.xyz, cross(q.xyz, v) + q.w * v); }
