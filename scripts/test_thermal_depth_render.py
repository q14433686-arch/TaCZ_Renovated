#!/usr/bin/env python3
"""Optional offscreen Vulkan depth/coverage regression, NOT a Minecraft/Iris test.

Requires Python vulkan==1.3.275.1, a Vulkan loader/device, and glslangValidator.
The scene shader below is a synthetic model of a guarded entity, not a shader pack.
The withdrawn roundtrip vertex shader is a test-only fixture, not a mod asset;
ordinary and coverage shaders are from this checkout with test bindings and (for
the OpenGL-style clip range) a Vulkan clip-range adapter inserted.
Additional experiments model an analytically known flat terrain depth and
projection-roundtrip precision; they do NOT copy or sample a real terrain
texture. Their closer-occluder cases are expected failures, not accepted fixes.
A same-ID batch illustrates why a per-draw uniform cannot identify instances.
A final test-only direct-projection thought experiment is not implemented in the
mod and does not address Iris batching, state, or actual shader transformation.
"""
from __future__ import annotations

import argparse
import shutil
import struct
import subprocess
import sys
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
W = H = 64

DYNAMIC = """layout(set=0,binding=0,std140) uniform DynamicTransforms {
    mat4 ModelViewMat; mat4 TextureMat; vec4 ColorModulator; vec3 ModelOffset;
};"""
PROJECTION = "layout(set=0,binding=1,std140) uniform Projection { mat4 ProjMat; };"

# This is intentionally synthetic. Its two ID/alpha branches model the observed
# depth operation and our capture guard; it does not contain shader-pack source.
SCENE_VERTEX = """#version 450
layout(location=0) in vec3 Position;
layout(location=1) in vec4 Color;
layout(location=2) in vec2 UV0;
""" + DYNAMIC + "\n" + PROJECTION + """
layout(push_constant) uniform TestControl { int enabled; int entityId; int potato; float terrainDepth; } ctrl;
void main() {
#ifdef TEST_WALL
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
#else
    mat4 fwd = ProjMat;
    for (int i = 0; i < 4; ++i) {
#ifdef TEST_ZERO_TO_ONE
        fwd[i][2] = fwd[i][3] - 2.0 * fwd[i][2];
#else
        fwd[i][2] = -fwd[i][2];
#endif
    }
    gl_Position = (fwd * ModelViewMat) * vec4(Position, 1.0);
#ifdef TEST_PER_VERTEX
    // A fictional flag carried by the test vertex, not an Iris attribute design.
    bool guarded = ctrl.enabled != 0 && Color.r > 0.5;
#else
    bool guarded = ctrl.enabled != 0;
#endif
    if (ctrl.entityId == 50084 && !guarded) gl_Position.z -= 0.00015;
    if (ctrl.potato != 0 && Color.a < 0.5 && (ctrl.entityId != 50084 || !guarded)) gl_Position.z += 0.0005;
#ifdef TEST_ZERO_TO_ONE
    gl_Position.z = 0.5 * (gl_Position.w - gl_Position.z);
#else
    gl_Position.z = -gl_Position.z;
#endif
#endif
#if defined(TEST_DIRECT_GUARD) && !defined(TEST_WALL)
    // Research-only idealisation: a marked entity uses the same direct reverse-Z
    // projection as its replay, not Iris's forward/reverse roundtrip. No runtime
    // marking, shader patch, or guaranteed cross-program invariance is modelled.
    if (ctrl.entityId == 50084 && ctrl.enabled != 0)
        gl_Position = (ProjMat * ModelViewMat) * vec4(Position, 1.0);
#endif
#ifndef TEST_ZERO_TO_ONE
    // Convert the OpenGL [-1,1] clip convention to Vulkan [0,1] for this probe.
    gl_Position.z = 0.5 * (gl_Position.z + gl_Position.w);
#endif
}
"""
BLACK_FRAGMENT = """#version 450
layout(location=0) out vec4 color;
void main() { color = vec4(0.0, 0.0, 0.0, 1.0); }
"""
WHITE_FRAGMENT = """#version 450
layout(location=0) out vec4 color;
void main() { color = vec4(1.0); }
"""


def compile_shaders(validator: str, directory: Path) -> dict[str, Path]:
    candidate_vertex = (ROOT / "tests/thermal/fixtures/roundtrip_candidate.vsh").read_text()
    ordinary_vertex = (ROOT / "src/main/resources/assets/tacz/shaders/core/scope_body.vsh").read_text()
    project_fragment = (ROOT / "src/main/resources/assets/tacz/shaders/core/thermal_coverage.fsh").read_text()
    if candidate_vertex.count("#include <minecraft:dynamictransforms.glsl>") != 1 or candidate_vertex.count("#include <minecraft:projection.glsl>") != 1:
        raise ValueError("The research fixture includes changed; review the probe bindings.")
    candidate_vertex = (candidate_vertex.replace("#version 330", "#version 450", 1)
                        .replace("#include <minecraft:dynamictransforms.glsl>", DYNAMIC)
                        .replace("#include <minecraft:projection.glsl>", PROJECTION))
    ordinary_vertex = ordinary_vertex.replace("#version 330", "#version 450\n#define EMISSIVE\n#define NO_OVERLAY\n#define NO_CARDINAL_LIGHTING", 1)
    for include, replacement in {
        "#include <minecraft:light.glsl>": "",
        "#include <minecraft:fog.glsl>": "float fog_spherical_distance(vec3 p) { return length(p); }\nfloat fog_cylindrical_distance(vec3 p) { return length(p); }",
        "#include <minecraft:dynamictransforms.glsl>": DYNAMIC,
        "#include <minecraft:projection.glsl>": PROJECTION,
        "#include <minecraft:sample_lightmap.glsl>": "",
    }.items():
        if ordinary_vertex.count(include) != 1:
            raise ValueError(f"The ordinary vertex include {include} changed; review the probe bindings.")
        ordinary_vertex = ordinary_vertex.replace(include, replacement)
    needle = "uniform sampler2D Sampler0;"
    if project_fragment.count(needle) != 1:
        raise ValueError("The production sampler declaration changed; review the probe bindings.")
    project_fragment = project_fragment.replace("#version 330", "#version 450", 1).replace(
        needle, "layout(set=0,binding=2) uniform sampler2D Sampler0;")
    # Research-only approximation: the terrain depth is supplied analytically for
    # a flat half-screen wall, NOT copied from the Vulkan depth attachment. The
    # production fragment shader is not modified. This tests a possible idea and
    # its known inability to protect non-terrain occluders.
    for marker in ("layout(location = 0) out vec4 fragColor;", "    fragColor = vec4(1.0);"):
        if project_fragment.count(marker) != 1:
            raise ValueError(f"The production fragment marker {marker!r} changed; review the analytical experiment.")
    analytical_fragment = project_fragment.replace(
        "layout(location = 0) out vec4 fragColor;",
        "layout(location = 0) out vec4 fragColor;\n"
        "layout(location = 7) noperspective in float unshiftedDepth;\n"
        "layout(push_constant) uniform TestControl { int enabled; int entityId; int potato; float terrainDepth; } ctrl;")
    analytical_fragment = analytical_fragment.replace(
        "    fragColor = vec4(1.0);",
        "    float terrain = gl_FragCoord.x < 32.0 ? ctrl.terrainDepth : 0.0;\n"
        "    if (terrain > unshiftedDepth) discard;\n"
        "    fragColor = vec4(1.0);")
    sources: dict[str, str] = {"coverage.frag": project_fragment, "black.frag": BLACK_FRAGMENT,
                               "white.frag": WHITE_FRAGMENT, "analytical-terrain.frag": analytical_fragment}
    for clip in ("zero", "negative"):
        prefix = "#define TEST_ZERO_TO_ONE\n" if clip == "zero" else ""
        scene = SCENE_VERTEX.replace("#version 450\n", "#version 450\n" + prefix, 1)
        sources[f"scene-{clip}.vert"] = scene
        sources[f"scene-marked-{clip}.vert"] = scene.replace("#version 450\n", "#version 450\n#define TEST_PER_VERTEX\n", 1)
        sources[f"scene-direct-{clip}.vert"] = scene.replace("#version 450\n", "#version 450\n#define TEST_DIRECT_GUARD\n", 1)
        sources[f"wall-{clip}.vert"] = scene.replace("#version 450\n", "#version 450\n#define TEST_WALL\n", 1)
        replay = candidate_vertex
        if clip == "zero":
            replay = replay.replace("#version 450\n", "#version 450\n#define TACZ_ZERO_TO_ONE\n", 1)
        else:
            needle = "    texCoord0 = UV0;"
            if replay.count(needle) != 1:
                raise ValueError("The research fixture vertex output changed; review the clip-range adapter.")
            replay = replay.replace(needle, "    gl_Position.z = 0.5 * (gl_Position.z + gl_Position.w);\n" + needle)
        sources[f"replay-{clip}.vert"] = replay
        ordinary = ordinary_vertex
        if clip == "negative":
            marker_ordinary = "    texCoord0 = UV0;"
            if ordinary.count(marker_ordinary) != 1:
                raise ValueError("The ordinary vertex output changed; review the clip-range adapter.")
            ordinary = ordinary.replace(marker_ordinary, "    gl_Position.z = 0.5 * (gl_Position.z + gl_Position.w);\n" + marker_ordinary)
        sources[f"ordinary-{clip}.vert"] = ordinary
        marker = "    gl_Position = (forwardProjection * ModelViewMat) * vec4(Position, 1.0);"
        if replay.count(marker) != 1:
            raise ValueError("The research fixture projection changed; review the unsafe-offset control.")
        sources[f"unsafe-{clip}.vert"] = replay.replace(marker, marker + "\n    gl_Position.z -= 0.00015;", 1)
        if replay.count("layout(location = 6) out vec2 texCoord0;") != 1 or replay.count("    texCoord0 = UV0;") != 1:
            raise ValueError("The research fixture vertex output changed; review the analytical experiment.")
        analytical = sources[f"unsafe-{clip}.vert"].replace(
            "layout(location = 6) out vec2 texCoord0;",
            "layout(location = 6) out vec2 texCoord0;\nlayout(location = 7) noperspective out float unshiftedDepth;")
        # Computing the unbiased depth independently is important: subtracting
        # the clip offset from gl_FragCoord.z loses significant precision at
        # long range, particularly with an OpenGL-style clip convention.
        unshifted = ("    vec4 raw = ProjMat * ModelViewMat * vec4(Position, 1.0);\n"
                     "#ifndef TACZ_ZERO_TO_ONE\n"
                     "    raw.z = 0.5 * (raw.z + raw.w);\n"
                     "#endif\n"
                     "    unshiftedDepth = raw.z / raw.w;\n")
        sources[f"analytical-terrain-{clip}.vert"] = analytical.replace("    texCoord0 = UV0;", unshifted + "    texCoord0 = UV0;", 1)
    result: dict[str, Path] = {}
    for name, text in sources.items():
        source = directory / name
        output = directory / (name + ".spv")
        source.write_text(text)
        subprocess.run([validator, "-V", "--target-env", "vulkan1.1", "-o", str(output), str(source)],
                       check=True, capture_output=True, text=True)
        result[name] = output
    return result


class RenderProbe:
    def __init__(self, vk, shaders: dict[str, Path]):
        self.v = vk
        self.shaders = shaders
        self.modules = {}
        self.pipelines = {}
        self.buffers = []
        self.images = []
        app = vk.VkApplicationInfo(pApplicationName="TaCZ thermal depth regression", apiVersion=vk.VK_MAKE_VERSION(1, 1, 0))
        self.instance = vk.vkCreateInstance(vk.VkInstanceCreateInfo(pApplicationInfo=app), None)
        self.phys = vk.vkEnumeratePhysicalDevices(self.instance)[0]
        properties = vk.vkGetPhysicalDeviceProperties(self.phys)
        print(f"Vulkan device: {properties.deviceName}")
        self.family = next(i for i, q in enumerate(vk.vkGetPhysicalDeviceQueueFamilyProperties(self.phys))
                           if q.queueFlags & vk.VK_QUEUE_GRAPHICS_BIT)
        queue_info = vk.VkDeviceQueueCreateInfo(queueFamilyIndex=self.family, pQueuePriorities=[1.0])
        self.device = vk.vkCreateDevice(self.phys, vk.VkDeviceCreateInfo(pQueueCreateInfos=[queue_info]), None)
        self.queue = vk.vkGetDeviceQueue(self.device, self.family, 0)
        self.memory = vk.vkGetPhysicalDeviceMemoryProperties(self.phys)

        self.color, color_view = self.image(vk.VK_FORMAT_R8G8B8A8_UNORM,
                vk.VK_IMAGE_USAGE_COLOR_ATTACHMENT_BIT | vk.VK_IMAGE_USAGE_TRANSFER_SRC_BIT, vk.VK_IMAGE_ASPECT_COLOR_BIT, W, H)
        _, depth_view = self.image(vk.VK_FORMAT_D32_SFLOAT, vk.VK_IMAGE_USAGE_DEPTH_STENCIL_ATTACHMENT_BIT,
                                   vk.VK_IMAGE_ASPECT_DEPTH_BIT, W, H)
        color_attachment = vk.VkAttachmentDescription(format=vk.VK_FORMAT_R8G8B8A8_UNORM, samples=vk.VK_SAMPLE_COUNT_1_BIT,
                loadOp=vk.VK_ATTACHMENT_LOAD_OP_CLEAR, storeOp=vk.VK_ATTACHMENT_STORE_OP_STORE,
                stencilLoadOp=vk.VK_ATTACHMENT_LOAD_OP_DONT_CARE, stencilStoreOp=vk.VK_ATTACHMENT_STORE_OP_DONT_CARE,
                initialLayout=vk.VK_IMAGE_LAYOUT_UNDEFINED, finalLayout=vk.VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL)
        depth_attachment = vk.VkAttachmentDescription(format=vk.VK_FORMAT_D32_SFLOAT, samples=vk.VK_SAMPLE_COUNT_1_BIT,
                loadOp=vk.VK_ATTACHMENT_LOAD_OP_CLEAR, storeOp=vk.VK_ATTACHMENT_STORE_OP_STORE,
                stencilLoadOp=vk.VK_ATTACHMENT_LOAD_OP_DONT_CARE, stencilStoreOp=vk.VK_ATTACHMENT_STORE_OP_DONT_CARE,
                initialLayout=vk.VK_IMAGE_LAYOUT_UNDEFINED, finalLayout=vk.VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL)
        subpass = vk.VkSubpassDescription(pipelineBindPoint=vk.VK_PIPELINE_BIND_POINT_GRAPHICS,
                pColorAttachments=[vk.VkAttachmentReference(attachment=0, layout=vk.VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL)],
                pDepthStencilAttachment=vk.VkAttachmentReference(attachment=1, layout=vk.VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL))
        self.render_pass = vk.vkCreateRenderPass(self.device,
                vk.VkRenderPassCreateInfo(pAttachments=[color_attachment, depth_attachment], pSubpasses=[subpass]), None)
        self.framebuffer = vk.vkCreateFramebuffer(self.device, vk.VkFramebufferCreateInfo(renderPass=self.render_pass,
                pAttachments=[color_view, depth_view], width=W, height=H, layers=1), None)

        bindings = [vk.VkDescriptorSetLayoutBinding(binding=i, descriptorType=vk.VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER,
                    descriptorCount=1, stageFlags=vk.VK_SHADER_STAGE_VERTEX_BIT) for i in range(2)]
        bindings.append(vk.VkDescriptorSetLayoutBinding(binding=2, descriptorType=vk.VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER,
                    descriptorCount=1, stageFlags=vk.VK_SHADER_STAGE_FRAGMENT_BIT))
        self.set_layout = vk.vkCreateDescriptorSetLayout(self.device, vk.VkDescriptorSetLayoutCreateInfo(pBindings=bindings), None)
        push = vk.VkPushConstantRange(stageFlags=vk.VK_SHADER_STAGE_VERTEX_BIT | vk.VK_SHADER_STAGE_FRAGMENT_BIT,
                                      offset=0, size=16)
        self.pipeline_layout = vk.vkCreatePipelineLayout(self.device,
                vk.VkPipelineLayoutCreateInfo(pSetLayouts=[self.set_layout], pPushConstantRanges=[push]), None)
        self.descriptor_pool = vk.vkCreateDescriptorPool(self.device, vk.VkDescriptorPoolCreateInfo(maxSets=1, pPoolSizes=[
                vk.VkDescriptorPoolSize(type=vk.VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER, descriptorCount=2),
                vk.VkDescriptorPoolSize(type=vk.VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER, descriptorCount=1)]), None)
        self.descriptor_set = vk.vkAllocateDescriptorSets(self.device,
                vk.VkDescriptorSetAllocateInfo(descriptorPool=self.descriptor_pool, pSetLayouts=[self.set_layout]))[0]
        transform, transform_mem = self.buffer(160, vk.VK_BUFFER_USAGE_UNIFORM_BUFFER_BIT)
        projection, self.projection_mem = self.buffer(64, vk.VK_BUFFER_USAGE_UNIFORM_BUFFER_BIT)
        identity = struct.pack("16f", 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1)
        self.put(transform_mem, identity + identity + struct.pack("8f", 1, 1, 1, 1, 0, 0, 0, 0))
        writes = [vk.VkWriteDescriptorSet(dstSet=self.descriptor_set, dstBinding=i, descriptorCount=1,
                descriptorType=vk.VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER,
                pBufferInfo=[vk.VkDescriptorBufferInfo(buffer=b, offset=0, range=n)])
                for i, b, n in [(0, transform, 160), (1, projection, 64)]]
        vk.vkUpdateDescriptorSets(self.device, len(writes), writes, 0, None)
        self.vertex, self.vertex_mem = self.buffer(36 * 18, vk.VK_BUFFER_USAGE_VERTEX_BUFFER_BIT)
        self.readback, self.readback_mem = self.buffer(W * H * 4, vk.VK_BUFFER_USAGE_TRANSFER_DST_BIT)
        self.command_pool = vk.vkCreateCommandPool(self.device, vk.VkCommandPoolCreateInfo(
                flags=vk.VK_COMMAND_POOL_CREATE_RESET_COMMAND_BUFFER_BIT, queueFamilyIndex=self.family), None)
        self.command = vk.vkAllocateCommandBuffers(self.device, vk.VkCommandBufferAllocateInfo(
                commandPool=self.command_pool, level=vk.VK_COMMAND_BUFFER_LEVEL_PRIMARY, commandBufferCount=1))[0]
        self.prepare_texture()
        for clip in ("zero", "negative"):
            self.pipelines[(clip, "wall")] = self.pipeline(f"wall-{clip}.vert", "black.frag", True, None)
            self.pipelines[(clip, "wall-white")] = self.pipeline(f"wall-{clip}.vert", "white.frag", True, None)
            self.pipelines[(clip, "scene")] = self.pipeline(f"scene-{clip}.vert", "black.frag", True, None)
            self.pipelines[(clip, "scene-marked")] = self.pipeline(f"scene-marked-{clip}.vert", "black.frag", True, None)
            self.pipelines[(clip, "scene-direct")] = self.pipeline(f"scene-direct-{clip}.vert", "black.frag", True, None)
            self.pipelines[(clip, "scene-white")] = self.pipeline(f"scene-{clip}.vert", "white.frag", True, None)
            self.pipelines[(clip, "replay")] = self.pipeline(f"replay-{clip}.vert", "coverage.frag", True, 0.0)
            self.pipelines[(clip, "replay-no-bias")] = self.pipeline(f"replay-{clip}.vert", "coverage.frag", True, None)
            self.pipelines[(clip, "slope-bias")] = self.pipeline(f"replay-{clip}.vert", "coverage.frag", True, 2.0)
            self.pipelines[(clip, "unsafe-offset")] = self.pipeline(f"unsafe-{clip}.vert", "coverage.frag", True, 0.0)
            self.pipelines[(clip, "analytical-terrain")] = self.pipeline(
                f"analytical-terrain-{clip}.vert", "analytical-terrain.frag", True, None)
            self.pipelines[(clip, "ordinary")] = self.pipeline(f"ordinary-{clip}.vert", "coverage.frag", True, 0.0)
            self.pipelines[(clip, "ordinary-no-bias")] = self.pipeline(f"ordinary-{clip}.vert", "coverage.frag", True, None)
            self.pipelines[(clip, "ordinary-slope")] = self.pipeline(f"ordinary-{clip}.vert", "coverage.frag", True, 2.0)

    def alloc(self, requirements, flags):
        v = self.v
        for i in range(self.memory.memoryTypeCount):
            if requirements.memoryTypeBits & (1 << i) and self.memory.memoryTypes[i].propertyFlags & flags == flags:
                return v.vkAllocateMemory(self.device, v.VkMemoryAllocateInfo(allocationSize=requirements.size, memoryTypeIndex=i), None)
        raise RuntimeError(f"No suitable Vulkan memory type: {flags}")

    def buffer(self, size, usage):
        v = self.v
        buffer = v.vkCreateBuffer(self.device, v.VkBufferCreateInfo(size=size, usage=usage, sharingMode=v.VK_SHARING_MODE_EXCLUSIVE), None)
        memory = self.alloc(v.vkGetBufferMemoryRequirements(self.device, buffer),
                            v.VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | v.VK_MEMORY_PROPERTY_HOST_COHERENT_BIT)
        v.vkBindBufferMemory(self.device, buffer, memory, 0)
        self.buffers.append((buffer, memory))
        return buffer, memory

    def put(self, memory, data):
        v = self.v
        mapped = v.vkMapMemory(self.device, memory, 0, len(data), 0)
        mapped[:] = data
        v.vkUnmapMemory(self.device, memory)

    def image(self, fmt, usage, aspect, width, height):
        v = self.v
        image = v.vkCreateImage(self.device, v.VkImageCreateInfo(imageType=v.VK_IMAGE_TYPE_2D, format=fmt,
                extent=v.VkExtent3D(width=width, height=height, depth=1), mipLevels=1, arrayLayers=1,
                samples=v.VK_SAMPLE_COUNT_1_BIT, tiling=v.VK_IMAGE_TILING_OPTIMAL, usage=usage,
                sharingMode=v.VK_SHARING_MODE_EXCLUSIVE, initialLayout=v.VK_IMAGE_LAYOUT_UNDEFINED), None)
        memory = self.alloc(v.vkGetImageMemoryRequirements(self.device, image), v.VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT)
        v.vkBindImageMemory(self.device, image, memory, 0)
        view = v.vkCreateImageView(self.device, v.VkImageViewCreateInfo(image=image, viewType=v.VK_IMAGE_VIEW_TYPE_2D,
                format=fmt, subresourceRange=v.VkImageSubresourceRange(aspectMask=aspect, baseMipLevel=0, levelCount=1,
                                                                      baseArrayLayer=0, layerCount=1)), None)
        self.images.append((image, memory, view))
        return image, view

    def submit(self):
        v = self.v
        v.vkEndCommandBuffer(self.command)
        v.vkQueueSubmit(self.queue, 1, [v.VkSubmitInfo(pCommandBuffers=[self.command])], v.VK_NULL_HANDLE)
        v.vkQueueWaitIdle(self.queue)

    def prepare_texture(self):
        v = self.v
        image, view = self.image(v.VK_FORMAT_R8G8B8A8_UNORM, v.VK_IMAGE_USAGE_SAMPLED_BIT | v.VK_IMAGE_USAGE_TRANSFER_DST_BIT,
                                 v.VK_IMAGE_ASPECT_COLOR_BIT, 4, 1)
        self.sampler = v.vkCreateSampler(self.device, v.VkSamplerCreateInfo(magFilter=v.VK_FILTER_NEAREST, minFilter=v.VK_FILTER_NEAREST,
                mipmapMode=v.VK_SAMPLER_MIPMAP_MODE_NEAREST, addressModeU=v.VK_SAMPLER_ADDRESS_MODE_CLAMP_TO_EDGE,
                addressModeV=v.VK_SAMPLER_ADDRESS_MODE_CLAMP_TO_EDGE, addressModeW=v.VK_SAMPLER_ADDRESS_MODE_CLAMP_TO_EDGE), None)
        write = v.VkWriteDescriptorSet(dstSet=self.descriptor_set, dstBinding=2, descriptorCount=1,
                descriptorType=v.VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER,
                pImageInfo=[v.VkDescriptorImageInfo(sampler=self.sampler, imageView=view, imageLayout=v.VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL)])
        v.vkUpdateDescriptorSets(self.device, 1, [write], 0, None)
        staging, staging_mem = self.buffer(16, v.VK_BUFFER_USAGE_TRANSFER_SRC_BIT)
        # The visible half includes an alpha hole (10/255) and a translucent surface (128/255).
        self.put(staging_mem, bytes(x for a in (255, 255, 10, 128) for x in (255, 255, 255, a)))
        v.vkBeginCommandBuffer(self.command, v.VkCommandBufferBeginInfo())
        sub = v.VkImageSubresourceRange(aspectMask=v.VK_IMAGE_ASPECT_COLOR_BIT, baseMipLevel=0, levelCount=1, baseArrayLayer=0, layerCount=1)
        def barrier(old, new, src, dst, source_stage, dest_stage):
            item = v.VkImageMemoryBarrier(srcAccessMask=src, dstAccessMask=dst, oldLayout=old, newLayout=new,
                    srcQueueFamilyIndex=v.VK_QUEUE_FAMILY_IGNORED, dstQueueFamilyIndex=v.VK_QUEUE_FAMILY_IGNORED,
                    image=image, subresourceRange=sub)
            v.vkCmdPipelineBarrier(self.command, source_stage, dest_stage, 0, 0, None, 0, None, 1, [item])
        barrier(v.VK_IMAGE_LAYOUT_UNDEFINED, v.VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, 0, v.VK_ACCESS_TRANSFER_WRITE_BIT,
                v.VK_PIPELINE_STAGE_TOP_OF_PIPE_BIT, v.VK_PIPELINE_STAGE_TRANSFER_BIT)
        region = v.VkBufferImageCopy(imageSubresource=v.VkImageSubresourceLayers(aspectMask=v.VK_IMAGE_ASPECT_COLOR_BIT,
                mipLevel=0, baseArrayLayer=0, layerCount=1), imageOffset=v.VkOffset3D(x=0, y=0, z=0),
                imageExtent=v.VkExtent3D(width=4, height=1, depth=1))
        v.vkCmdCopyBufferToImage(self.command, staging, image, v.VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, 1, [region])
        barrier(v.VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, v.VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL,
                v.VK_ACCESS_TRANSFER_WRITE_BIT, v.VK_ACCESS_SHADER_READ_BIT,
                v.VK_PIPELINE_STAGE_TRANSFER_BIT, v.VK_PIPELINE_STAGE_FRAGMENT_SHADER_BIT)
        self.submit()

    def module(self, name):
        if name not in self.modules:
            data = self.shaders[name].read_bytes()
            self.modules[name] = self.v.vkCreateShaderModule(self.device,
                    self.v.VkShaderModuleCreateInfo(codeSize=len(data), pCode=data), None)
        return self.modules[name]

    def pipeline(self, vertex, fragment, depth_write, slope):
        v = self.v
        stages = [v.VkPipelineShaderStageCreateInfo(stage=stage, module=self.module(name), pName="main")
                  for stage, name in [(v.VK_SHADER_STAGE_VERTEX_BIT, vertex), (v.VK_SHADER_STAGE_FRAGMENT_BIT, fragment)]]
        vertex_input = v.VkPipelineVertexInputStateCreateInfo(pVertexBindingDescriptions=[v.VkVertexInputBindingDescription(
                binding=0, stride=36, inputRate=v.VK_VERTEX_INPUT_RATE_VERTEX)], pVertexAttributeDescriptions=[
                v.VkVertexInputAttributeDescription(location=0, binding=0, format=v.VK_FORMAT_R32G32B32_SFLOAT, offset=0),
                v.VkVertexInputAttributeDescription(location=1, binding=0, format=v.VK_FORMAT_R32G32B32A32_SFLOAT, offset=12),
                v.VkVertexInputAttributeDescription(location=2, binding=0, format=v.VK_FORMAT_R32G32_SFLOAT, offset=28)])
        viewport = v.VkPipelineViewportStateCreateInfo(pViewports=[v.VkViewport(x=0, y=0, width=W, height=H, minDepth=0, maxDepth=1)],
                pScissors=[v.VkRect2D(offset=v.VkOffset2D(x=0, y=0), extent=v.VkExtent2D(width=W, height=H))])
        raster = v.VkPipelineRasterizationStateCreateInfo(polygonMode=v.VK_POLYGON_MODE_FILL, cullMode=v.VK_CULL_MODE_NONE,
                frontFace=v.VK_FRONT_FACE_COUNTER_CLOCKWISE, lineWidth=1, depthBiasEnable=slope is not None,
                depthBiasConstantFactor=2, depthBiasSlopeFactor=slope or 0)
        ds = v.VkPipelineDepthStencilStateCreateInfo(depthTestEnable=True, depthWriteEnable=depth_write,
                                                     depthCompareOp=v.VK_COMPARE_OP_GREATER_OR_EQUAL)
        blend = v.VkPipelineColorBlendStateCreateInfo(pAttachments=[v.VkPipelineColorBlendAttachmentState(colorWriteMask=15)])
        info = v.VkGraphicsPipelineCreateInfo(pStages=stages, pVertexInputState=vertex_input,
                pInputAssemblyState=v.VkPipelineInputAssemblyStateCreateInfo(topology=v.VK_PRIMITIVE_TOPOLOGY_TRIANGLE_LIST),
                pViewportState=viewport, pRasterizationState=raster,
                pMultisampleState=v.VkPipelineMultisampleStateCreateInfo(rasterizationSamples=v.VK_SAMPLE_COUNT_1_BIT),
                pDepthStencilState=ds, pColorBlendState=blend, layout=self.pipeline_layout, renderPass=self.render_pass, subpass=0)
        return v.vkCreateGraphicsPipelines(self.device, v.VK_NULL_HANDLE, 1, [info], None)[0]

    @staticmethod
    def mesh(distance, left, right, alpha, slope=0):
        out = []
        for x, y in [(left, -1), (right, -1), (right, 1), (left, -1), (right, 1), (left, 1)]:
            z = distance + slope * x
            out.extend([x * z, y * z, -z, 1, 1, 1, alpha, (x + 1) / 2, (y + 1) / 2])
        return out

    def render(self, clip, distance, gap, *, active=1, entity_id=50084, potato=0, alpha=1, slope=0,
               scene="scene", replay="replay", blocker_gap=None):
        # The wall lies in front of even the closest point of the angled face.
        verts = self.mesh(distance, -1, 1, alpha, slope) + self.mesh(distance - abs(slope) - gap, -1, 0, 1)
        if blocker_gap is not None:
            # A separate opaque object is drawn after the imagined terrain snapshot.
            # It occupies the right quarter, where the source texture is not a hole.
            verts += self.mesh(distance - blocker_gap, 0.5, 1, 1)
        # Analytically estimate the flat wall's depth for the synthetic terrain
        # experiment. It models float32 operations for this probe's projection,
        # not a hardware depth readback, copy, or real shader-pack terrain.
        f32 = lambda value: struct.unpack("f", struct.pack("f", value))[0]
        wall_distance = f32(distance - abs(slope) - gap)
        terrain_depth = 0.05 / wall_distance
        if clip == "negative":
            terrain_depth = f32(f32(f32(-wall_distance + f32(0.1)) + wall_distance) * 0.5) / wall_distance
        draws = [("wall", 6, 6)]
        if blocker_gap is not None:
            draws.append(("wall", 12, 6))
        draws.extend([(scene, 0, 6), (replay, 0, 6)])
        return self.render_draws(clip, verts, draws, active, entity_id, potato, terrain_depth)

    def render_same_id_batch(self, clip, *, active, per_vertex):
        # Two independent entities with the same ID are deliberately submitted
        # in ONE draw. The first has a fictional marker in red; the second does
        # not. A white calibration plane between their shifted and unshifted
        # depths lets us observe which depth the scene shader actually wrote.
        marked = self.mesh(160, -1, 0, 1)
        unmarked = self.mesh(160, 0, 1, 1)
        for index in range(3, len(unmarked), 9):
            unmarked[index] = 0
        calibration = self.mesh(159.9, -1, 1, 1)
        draws = [("scene-marked" if per_vertex else "scene", 0, 12), ("wall-white", 12, 6)]
        return self.render_draws(clip, marked + unmarked + calibration, draws, active, 50084, 0, 0)

    def render_draws(self, clip, verts, draws, active, entity_id, potato, terrain_depth):
        v = self.v
        self.put(self.vertex_mem, struct.pack(f"{len(verts)}f", *verts))
        near = 0.05
        projection = [1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0 if clip == "zero" else 1, -1,
                      0, 0, near if clip == "zero" else near * 2, 0]
        self.put(self.projection_mem, struct.pack("16f", *projection))
        v.vkResetCommandBuffer(self.command, 0)
        v.vkBeginCommandBuffer(self.command, v.VkCommandBufferBeginInfo())
        begin = v.VkRenderPassBeginInfo(renderPass=self.render_pass, framebuffer=self.framebuffer,
                renderArea=v.VkRect2D(offset=v.VkOffset2D(x=0, y=0), extent=v.VkExtent2D(width=W, height=H)),
                pClearValues=[v.VkClearValue(color=v.VkClearColorValue(float32=[0, 0, 0, 1])),
                              v.VkClearValue(depthStencil=v.VkClearDepthStencilValue(depth=0, stencil=0))])
        v.vkCmdBeginRenderPass(self.command, begin, v.VK_SUBPASS_CONTENTS_INLINE)
        v.vkCmdBindDescriptorSets(self.command, v.VK_PIPELINE_BIND_POINT_GRAPHICS, self.pipeline_layout, 0, 1, [self.descriptor_set], 0, None)
        v.vkCmdBindVertexBuffers(self.command, 0, 1, [self.vertex], [0])
        values = struct.pack("3if", active, entity_id, potato, terrain_depth)
        stages = v.VK_SHADER_STAGE_VERTEX_BIT | v.VK_SHADER_STAGE_FRAGMENT_BIT
        v.vkCmdPushConstants(self.command, self.pipeline_layout, stages, 0, len(values), v.ffi.from_buffer(values))
        for name, first, vertex_count in draws:
            v.vkCmdBindPipeline(self.command, v.VK_PIPELINE_BIND_POINT_GRAPHICS, self.pipelines[(clip, name)])
            v.vkCmdDraw(self.command, vertex_count, 1, first, 0)
        v.vkCmdEndRenderPass(self.command)
        barrier = v.VkImageMemoryBarrier(srcAccessMask=v.VK_ACCESS_COLOR_ATTACHMENT_WRITE_BIT, dstAccessMask=v.VK_ACCESS_TRANSFER_READ_BIT,
                oldLayout=v.VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL, newLayout=v.VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL,
                srcQueueFamilyIndex=v.VK_QUEUE_FAMILY_IGNORED, dstQueueFamilyIndex=v.VK_QUEUE_FAMILY_IGNORED, image=self.color,
                subresourceRange=v.VkImageSubresourceRange(aspectMask=v.VK_IMAGE_ASPECT_COLOR_BIT, baseMipLevel=0, levelCount=1,
                                                          baseArrayLayer=0, layerCount=1))
        v.vkCmdPipelineBarrier(self.command, v.VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT, v.VK_PIPELINE_STAGE_TRANSFER_BIT,
                               0, 0, None, 0, None, 1, [barrier])
        region = v.VkBufferImageCopy(imageSubresource=v.VkImageSubresourceLayers(aspectMask=v.VK_IMAGE_ASPECT_COLOR_BIT,
                mipLevel=0, baseArrayLayer=0, layerCount=1), imageOffset=v.VkOffset3D(x=0, y=0, z=0),
                imageExtent=v.VkExtent3D(width=W, height=H, depth=1))
        v.vkCmdCopyImageToBuffer(self.command, self.color, v.VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL, self.readback, 1, [region])
        self.submit()
        data = bytes(v.vkMapMemory(self.device, self.readback_mem, 0, W * H * 4, 0))
        v.vkUnmapMemory(self.device, self.readback_mem)
        return [data[(y * W + x) * 4] for y in range(H) for x in range(W)]

    def close(self):
        v = self.v
        v.vkDeviceWaitIdle(self.device)
        for pipeline in self.pipelines.values(): v.vkDestroyPipeline(self.device, pipeline, None)
        for module in self.modules.values(): v.vkDestroyShaderModule(self.device, module, None)
        v.vkDestroyCommandPool(self.device, self.command_pool, None)
        v.vkDestroySampler(self.device, self.sampler, None)
        v.vkDestroyDescriptorPool(self.device, self.descriptor_pool, None)
        v.vkDestroyPipelineLayout(self.device, self.pipeline_layout, None)
        v.vkDestroyDescriptorSetLayout(self.device, self.set_layout, None)
        v.vkDestroyFramebuffer(self.device, self.framebuffer, None)
        v.vkDestroyRenderPass(self.device, self.render_pass, None)
        for image, memory, view in self.images:
            v.vkDestroyImageView(self.device, view, None)
            v.vkDestroyImage(self.device, image, None)
            v.vkFreeMemory(self.device, memory, None)
        for buffer, memory in self.buffers:
            v.vkDestroyBuffer(self.device, buffer, None)
            v.vkFreeMemory(self.device, memory, None)
        v.vkDestroyDevice(self.device, None)
        v.vkDestroyInstance(self.instance, None)


def count(pixels, lo, hi):
    return sum(1 for y in range(H) for x in range(lo, hi) if pixels[y * W + x] != 0)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--validator", default=shutil.which("glslangValidator"), help="path to glslangValidator")
    parser.add_argument("--fail-on-known-issues", action="store_true",
                        help="return 2 when the known counterexamples are reproduced")
    args = parser.parse_args()
    if not args.validator:
        parser.error("provide --validator or put glslangValidator on PATH")
    try:
        import vulkan
    except ImportError as exc:
        parser.error(f"install vulkan==1.3.275.1 first: {exc}")
    with tempfile.TemporaryDirectory(prefix="tacz-thermal-vulkan-") as tmp:
        shaders = compile_shaders(args.validator, Path(tmp))
        probe = RenderProbe(vulkan, shaders)
        try:
            tests = 0
            for clip in ("zero", "negative"):
                for distance in (2, 5, 20, 80, 160):
                    for gap in (1, 0.25, 0.1, 0.01):
                        pixels = probe.render(clip, distance, gap, potato=1, alpha=0.3)
                        actual = (count(pixels, 0, 32), count(pixels, 32, 48), count(pixels, 48, 64))
                        expected = (0, 0, 1024)
                        if actual != expected:
                            raise AssertionError(f"{clip} d={distance} gap={gap}: wall/hole/visible={actual}, expected {expected}")
                        tests += 1
                # Guard off: the synthetic shader's forward-Z shift makes an unshifted replay fail.
                pixels = probe.render(clip, 20, 1, active=0)
                if count(pixels, 32, 64) != 0:
                    raise AssertionError(f"{clip}: guard-off control did not reproduce the depth mismatch")
                # Explicitly demonstrate why replaying the pack offset is unsafe: at
                # long range it can win the depth test over a physically closer wall.
                unsafe = probe.render(clip, 160, 0.1, active=0, replay="unsafe-offset")
                if count(unsafe, 0, 32) < 1900:
                    raise AssertionError(f"{clip}: the unsafe-offset negative control did not reproduce wall leakage")
                # Other entity IDs must not change when the guard is toggled.
                off = probe.render(clip, 20, 1, active=0, entity_id=12345)
                on = probe.render(clip, 20, 1, active=1, entity_id=12345)
                if off != on: raise AssertionError(f"{clip}: guard changed an unrelated entity ID")
                tests += 3
                for distance in (5, 20, 80, 160):
                    for slope in (0.1, 1):
                        # Perspective-correct UVs move the alpha boundary, so assert the
                        # wall itself and that a substantial visible patch remains hot.
                        pixels = probe.render(clip, distance, 0.01, slope=slope, potato=1, alpha=0.3)
                        wall, visible = count(pixels, 0, 32), count(pixels, 32, 64)
                        if wall != 0 or visible < 900:
                            raise AssertionError(f"{clip} d={distance} slope={slope}: wall={wall}, visible={visible}")
                        tests += 1
                slope_control = probe.render(clip, 20, 0.01, slope=1, potato=1, alpha=0.3, replay="slope-bias")
                print(f"{clip}: wall pixels with the old slope-scaled bias (diagnostic): {count(slope_control, 0, 32)}/2048")
                for distance in (2, 5, 20, 80, 160):
                    for slope in (0, 0.1, 1):
                        old = probe.render(clip, distance, 0.01, entity_id=12345, slope=slope, replay="ordinary-slope")
                        new = probe.render(clip, distance, 0.01, entity_id=12345, slope=slope, replay="ordinary")
                        if count(new, 32, 64) < count(old, 32, 64):
                            print(f"{clip}: ordinary d={distance} slope={slope} visible old/new {count(old, 32, 64)}/{count(new, 32, 64)}")
            # A prospective terrain-only guard uses shifted replay + an independent,
            # unshifted check against an analytically known wall. These are not
            # production shaders or a real copied terrain texture. Test some flat
            # and angled faces but keep the non-terrain counterexample separate.
            analytical_tests = 0
            for clip in ("zero", "negative"):
                for distance in (2, 5, 20, 80, 160):
                    for slope in (0, 0.1, 1):
                        for gap in (0.25, 0.01, 0.001):
                            pixels = probe.render(clip, distance, gap, active=0, slope=slope,
                                                  replay="analytical-terrain")
                            wall, visible = count(pixels, 0, 32), count(pixels, 32, 64)
                            if wall != 0 or visible < 900:
                                raise AssertionError(f"analytical terrain {clip} d={distance} slope={slope} "
                                                     f"gap={gap}: wall={wall}, visible={visible}")
                            analytical_tests += 1
                # A sufficiently separated opaque blocker occludes the replay. If
                # the blocker is nearer than the shader's depth shift, the shifted
                # world draw overwrites it before the sensor sees scene depth. A
                # terrain-only snapshot cannot distinguish that from self-depth.
                far = probe.render(clip, 160, 1, active=0, replay="analytical-terrain", blocker_gap=1)
                near = probe.render(clip, 160, 1, active=0, replay="analytical-terrain", blocker_gap=0.1)
                if count(far, 48, 64) != 0 or count(near, 48, 64) != 1024:
                    raise AssertionError(f"{clip}: non-terrain blocker counterexample changed; review the probe")
                print(f"{clip}: XFAIL analytical terrain-only approach: closer non-terrain blocker "
                      f"leaks {count(near, 48, 64)}/1024 pixels (d=160, gap=0.1).")
            # The guarded world shader itself still performs the forward/reverse
            # roundtrip. At zero-to-one clip range, float32 cancellation can make
            # it win over a closer, directly projected blocker. Draw the synthetic
            # scene white and then an unshifted black control: remaining white in
            # the blocked quarter demonstrates that the *scene* draw won. Repeat
            # using the withdrawn replay fixture with depth bias fully disabled.
            # This is a small-gap synthetic precision counterexample, not evidence
            # of a particular user's OpenGL depth format or driver behavior.
            far_world = probe.render("zero", 160, 1, active=1, scene="scene-white", replay="wall", blocker_gap=0.1)
            near_world = probe.render("zero", 160, 1, active=1, scene="scene-white", replay="wall", blocker_gap=0.005)
            near_mask = probe.render("zero", 160, 1, active=1, replay="replay-no-bias", blocker_gap=0.005)
            if (count(far_world, 48, 64), count(near_world, 48, 64), count(near_mask, 48, 64)) != (0, 1024, 1024):
                raise AssertionError("zero: guarded roundtrip precision counterexample changed; review the probe")
            print("zero: XFAIL guarded roundtrip (no bias): closer blocker loses in the synthetic "
                  "world draw and thermal replay, 1024/1024 pixels (d=160, gap=0.005).")

            # A single draw contains one captured and one uncaptured entity with
            # the same ID. A draw-wide guard changes both; a fictional per-vertex
            # flag changes just the marked half. This flag is ONLY a test control:
            # it does not claim any real Iris attribute is safe to repurpose.
            for clip in ("zero", "negative"):
                off = probe.render_same_id_batch(clip, active=0, per_vertex=False)
                global_on = probe.render_same_id_batch(clip, active=1, per_vertex=False)
                marked_on = probe.render_same_id_batch(clip, active=1, per_vertex=True)
                observed = tuple((count(p, 0, 32), count(p, 32, 64)) for p in (off, global_on, marked_on))
                if observed != ((0, 0), (2048, 2048), (2048, 0)):
                    raise AssertionError(f"{clip}: same-ID batching counterexample changed: {observed}; review the probe")
                print(f"{clip}: XFAIL draw-wide guard changes an uncaptured same-ID instance, "
                      "2048/2048 pixels in the synthetic shared draw.")

            # Compare a test-only hypothetical where the targeted scene vertex is
            # directly projected and the ordinary coverage replay has no bias.
            # No mod integration exists for this. Matrices are identity except for
            # this probe's perspective projection, and all occluders use the same
            # direct formula; real pack terrain/geometry and drivers may differ.
            direct_tests = 0
            for clip in ("zero", "negative"):
                for distance in (2, 20, 80, 160, 320):
                    for slope in (0, 0.1, 1):
                        for gap in (0.1, 0.01, 0.005, 0.001):
                            pixels = probe.render(clip, distance, gap, active=1, slope=slope,
                                                  scene="scene-direct", replay="ordinary-no-bias")
                            wall, visible = count(pixels, 0, 32), count(pixels, 32, 64)
                            if wall != 0 or visible < 900:
                                raise AssertionError(f"idealised direct {clip} d={distance} slope={slope} "
                                                     f"gap={gap}: wall={wall}, visible={visible}")
                            direct_tests += 1
                for distance in (20, 160, 320):
                    for gap in (0.1, 0.01, 0.005, 0.001, 0.0001):
                        pixels = probe.render(clip, distance, 1, active=1, blocker_gap=gap,
                                              scene="scene-direct", replay="ordinary-no-bias")
                        if count(pixels, 48, 64) != 0:
                            raise AssertionError(f"idealised direct {clip} d={distance} blocker gap={gap}: "
                                                 f"leaked {count(pixels, 48, 64)}/1024 pixels")
                        direct_tests += 1
            print(f"PASS: {tests} synthetic Vulkan depth/coverage cases use a withdrawn vertex fixture and project coverage shader.")
            print(f"PASS: {analytical_tests} analytical flat-terrain cases use test-only shaders.")
            print("KNOWN OPEN: 3 blocker and 2 same-ID-batch XFAILs; these are NOT accepted solutions.")
            print(f"PASS: {direct_tests} idealised direct-projection cases, NOT implemented in the mod.")
            print("This does not run Minecraft, Iris, Complementary, OpenGL, a terrain copy, or the user's GPU.")
        finally:
            probe.close()
    return 2 if args.fail_on_known_issues else 0


if __name__ == "__main__":
    try:
        sys.exit(main())
    except subprocess.CalledProcessError as exc:
        print(exc.stdout or "", exc.stderr or "", file=sys.stderr)
        raise
