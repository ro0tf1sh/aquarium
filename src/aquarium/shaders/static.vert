layout(location = 0) in vec3 aPos; layout(location = 1) in vec3 aNor; layout(location = 2) in vec4 aCol; layout(location = 3) in vec2 aFree;
layout(location = 4) in vec4 iPos; layout(location = 5) in vec4 iTurn; layout(location = 6) in vec4 iCol; layout(location = 7) in vec4 iLit;
out vec3 vPos, vNor, vOwn, vOwnNor, vCol; out vec4 vLit; flat out int vKind; flat out vec4 vTurn; out float vChance;
void main() {
    vec3 p = iPos.xyz + turn(iTurn, aPos * iPos.w); p += drift(iPos.xyz, iCol.a) * aFree.x * iLit.z * iPos.w;
    vPos = p; vTurn = iTurn; vNor = turn(iTurn, aNor); vOwn = aPos * iPos.w; vOwnNor = aNor; vCol = iCol.rgb * aCol.rgb; vChance = iCol.a;
    vLit = vec4(iLit.x * aCol.a, iLit.y * (0.35 + 0.65 * aCol.a), aFree.y, aCol.a); vKind = int(iLit.w + 0.5); gl_Position = uView * vec4(p, 1);
}
