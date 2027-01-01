// Light bent by the waves: a fine grid of rays, each moved to where it meets the ground.
uniform sampler2D uWave; uniform int uSide; out vec2 vFrom; out vec2 vTo;
void main() {
    int q = gl_VertexID / 6, c = gl_VertexID % 6; ivec2 o = ivec2(c == 1 || c == 2 || c == 4 ? 1 : 0, c == 2 || c == 4 || c == 5 ? 1 : 0);
    vec2 u = (vec2(q % uSide, q / uSide) + vec2(o)) / float(uSide) * 1.3 - 0.15;
    vec2 g = textureLod(uWave, u, 0.0).yz; vFrom = u; vTo = u - g * 0.0165; gl_Position = vec4(vTo * 2.0 - 1.0, 0, 1);
}
