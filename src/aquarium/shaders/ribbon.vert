// The tape: a line of places, widened into a band that twists.
uniform vec4 uWay[46]; uniform float uWidth, uTwist; out vec3 vPos, vNor; out float vAlong;
void main() {
    int i = gl_VertexID / 2; float s = float(gl_VertexID % 2) * 2.0 - 1.0; vec3 p = uWay[i].xyz, d = normalize(uWay[min(i + 1, 45)].xyz - uWay[max(i - 1, 0)].xyz), a = normalize(cross(d, vec3(0.1, 0.05, 1))), b = cross(d, a); float w = float(i) * 0.33 + uTwist * 0.5;
    vec3 r = a * cos(w) + b * sin(w); vPos = p + r * s * uWidth; vNor = cross(d, r); vAlong = float(i); gl_Position = uView * vec4(vPos, 1);
}
