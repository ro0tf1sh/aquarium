// The open water behind everything, and its surface seen from below.
in vec2 vAt; out vec4 oCol;
void main() {
    vec2 s = vAt * 2.0 - 1.0; vec3 d = normalize(uAhead.xyz + uRight.xyz * s.x * uRight.w + uUp.xyz * s.y * uUp.w), c = waterCol(d);
    if (d.y > 0.02) {
        float l = (uFade.w - uEye.y) / d.y; vec3 p = uEye.xyz + d * l; vec2 lod = p.xz / 9.0; float soft = exp(-l * 0.018);
        vec2 g = texture(uWave, lod).yz * 0.055 + texture(uWave, mat2(0.6, 0.8, -0.8, 0.6) * p.xz / 3.7 + 0.2).yz * 0.030; g *= soft;
        vec3 n = normalize(vec3(-g.x, -1.0, -g.y)); float k = -dot(d, n);
        // flatter than about forty degrees the surface is a mirror, steeper it is a window; drawn a little wider than in nature
        float window = smoothstep(0.34, 0.54, k + (g.x + g.y) * 0.9); vec3 below = waterCol(reflect(d, n)) * 1.05;
        vec3 sky = uHigh.rgb * 2.2 + uSunCol.rgb * (0.20 + 2.2 * pow(max(dot(normalize(d + vec3(g.x, 0, g.y) * 1.6), normalize(vec3(uSun.x * 0.5, 0.85, -0.75))), 0.0), 14.0));
        vec3 up = mix(below, sky, window); up += uSunCol.rgb * 0.10 * pow(max(g.x * 1.6 + g.y * 1.1, 0.0), 2.0) * 9.0 * soft;
        vec3 t = exp(-uFade.rgb * l * 0.85); c = mix(c, up, t);
    }
    oCol = vec4(c, 1);
}
