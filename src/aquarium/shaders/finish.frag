// The last step: softness with distance, shafts of light, glare, and the range of brightness a screen can show.
in vec2 vAt; out vec4 oCol; uniform sampler2D uScene, uDepth, uRays, uGlare, uSoft; uniform vec2 uRange; uniform float uExposure;
vec3 film(vec3 x) { return clamp(x * (2.51 * x + 0.03) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0); }
void main() {
    vec2 c = vAt - 0.5; float z = texture(uDepth, vAt).r * 2.0 - 1.0, l = 2.0 * uRange.x * uRange.y / (uRange.y + uRange.x - z * (uRange.y - uRange.x));
    vec3 col = texture(uScene, vAt).rgb;
    float blur = max(smoothstep(2.2, 1.2, l) * 0.8, smoothstep(16.0, 34.0, l) * 0.55); col = mix(col, texture(uSoft, vAt).rgb, blur);
    col += texture(uRays, vAt).rgb; col = mix(col, texture(uGlare, vAt).rgb, 0.06 + 0.08 * uMood.x);
    col *= uExposure * (1.0 - 0.55 * smoothstep(0.25, 0.85, dot(c, c) * 1.9));
    col = film(col); col = mix(col, col * col * (3.0 - 2.0 * col), 0.35); col = mix(vec3(dot(col, vec3(0.25, 0.6, 0.15))), col, 1.28);
    col = pow(max(col, 0.0), vec3(1.0 / 2.2));
    // a trace of grain, so that slow gradients show no steps
    float g = fract(52.9829189 * fract(dot(gl_FragCoord.xy + fract(uEye.w) * 61.0, vec2(0.06711056, 0.00583715)))) - 0.5; oCol = vec4(col + g / 200.0, 1);
}
