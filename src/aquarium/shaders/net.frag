in vec2 vFrom; in vec2 vTo; out vec4 oCol;
void main() {
    vec2 ax = dFdx(vFrom), ay = dFdy(vFrom), bx = dFdx(vTo), by = dFdy(vTo);
    float a = abs(ax.x * ay.y - ax.y * ay.x), b = abs(bx.x * by.y - bx.y * by.x); oCol = vec4(min(a / max(b, 1e-9), 7.0));
}
