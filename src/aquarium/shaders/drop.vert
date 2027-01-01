layout(location = 0) in vec3 aPos; layout(location = 4) in vec4 iPos; layout(location = 5) in vec4 iTint;
out vec2 vAt; out vec3 vPos; flat out vec4 vTint;
void main() { vec3 p = iPos.xyz + (uRight.xyz * aPos.x + uUp.xyz * aPos.y) * max(iPos.w, uAhead.w * 0.8 * length(iPos.xyz - uEye.xyz)); vAt = aPos.xy; vPos = p; vTint = iTint; gl_Position = uView * vec4(p, 1); }
