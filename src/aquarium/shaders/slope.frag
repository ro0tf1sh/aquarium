// The slopes of the first two kinds of irregularity, so that light can lie on them.
in vec2 vAt; out vec4 oCol; uniform sampler2D uFrom; uniform float uPoint;
void main() {
    vec4 l = texture(uFrom, vAt - vec2(uPoint, 0)), r = texture(uFrom, vAt + vec2(uPoint, 0)), d = texture(uFrom, vAt - vec2(0, uPoint)), u = texture(uFrom, vAt + vec2(0, uPoint));
    oCol = vec4(r.r - l.r, u.r - d.r, r.g - l.g, u.g - d.g) / (2.0 * uPoint) / 30.0;
}
