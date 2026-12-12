#version 330
#extension GL_ARB_separate_shader_objects : require

// Experimental shader-pack thermal replay, adapted from sister 26.3 commit
// 31ebae52 (thermal_coverage.vsh). Only selected when the client opts in.
// The nudge, face shift and pipeline depth bias may admit heat behind independent
// occluders, particularly at long distances. They are not an occlusion-safe fix.
#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

layout(location = 0) in vec3 Position;
layout(location = 2) in vec2 UV0;
layout(location = 6) out vec2 texCoord0;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
#ifdef THERMAL_DEPTH_NUDGE
    gl_Position.z += 1.0e-6 * gl_Position.w;
#endif
#ifdef THERMAL_FACE_SHIFT
#ifdef THERMAL_Z_ZERO_TO_ONE
    gl_Position.z += 0.5 * 0.0003;
#else
    gl_Position.z += 0.0003;
#endif
#endif
    texCoord0 = UV0;
}
