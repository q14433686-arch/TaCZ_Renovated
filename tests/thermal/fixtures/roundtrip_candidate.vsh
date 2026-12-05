#version 330
#extension GL_ARB_separate_shader_objects : require

// Historical test fixture for the withdrawn candidate. The mod does not load
// this shader; it is retained only to reproduce synthetic counterexamples.
#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

layout(location = 0) in vec3 Position;
layout(location = 2) in vec2 UV0;
layout(location = 6) out vec2 texCoord0;

void main() {
    // Reproduce Iris's forward-Z projection and reverse-Z conversion, including
    // their floating-point rounding. The withdrawn candidate assumed the pack's
    // entity-specific offsets were disabled during capture; this is only a model.
    mat4 forwardProjection = ProjMat;
#ifdef TACZ_ZERO_TO_ONE
    forwardProjection[0][2] = forwardProjection[0][3] - 2.0 * forwardProjection[0][2];
    forwardProjection[1][2] = forwardProjection[1][3] - 2.0 * forwardProjection[1][2];
    forwardProjection[2][2] = forwardProjection[2][3] - 2.0 * forwardProjection[2][2];
    forwardProjection[3][2] = forwardProjection[3][3] - 2.0 * forwardProjection[3][2];
#else
    forwardProjection[0][2] = -forwardProjection[0][2];
    forwardProjection[1][2] = -forwardProjection[1][2];
    forwardProjection[2][2] = -forwardProjection[2][2];
    forwardProjection[3][2] = -forwardProjection[3][2];
#endif
    gl_Position = (forwardProjection * ModelViewMat) * vec4(Position, 1.0);
#ifdef TACZ_ZERO_TO_ONE
    gl_Position.z = 0.5 * (gl_Position.w - gl_Position.z);
#else
    gl_Position.z = -gl_Position.z;
#endif
    texCoord0 = UV0;
}
