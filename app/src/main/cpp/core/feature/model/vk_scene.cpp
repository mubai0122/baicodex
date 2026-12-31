/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-30
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
#define VK_USE_PLATFORM_ANDROID_KHR

#include "core/feature/model/vk_scene.h"

#include <android/native_window.h>
#include <vulkan/vulkan.h>

#include <atomic>
#include <chrono>
#include <cstring>
#include <mutex>
#include <thread>
#include <vector>

#include "core/feature/model/scene_data.h"
#include "core/feature/model/vk_shaders.h"

// Vulkan backend of the model viewer. Everything is created on the render thread except the
// instance, device and swap chain, which attach builds before the thread starts, so the UI thread
// only ever touches the mutex protected camera state. One frame is in flight at a time: the fence
// is waited before the command buffer is recorded again, which keeps the sync objects to one set.

namespace model_vk {

namespace {

// Push constant block shared by all three pipelines. The offsets below mirror the std430 layout
// the GLSL side declares: mat4 at 0, vec4 at 64, four floats at 80..96, vec3 at 96 and float at
// 108, 112 bytes in total, which is what the declared push constant range covers
struct PushBlock {
    float mvp[16];
    float color[4];
    float explode;
    float span;
    float clip;
    float clipX;
    float light[3];
    float pad;
};
static_assert(sizeof(PushBlock) == 112, "the push constant block must match the shader layout");

// Requested depth of the swap chain, a 24 bit depth buffer keeps the wire overlay stable
constexpr VkFormat kDepthCandidates[] = {VK_FORMAT_D32_SFLOAT, VK_FORMAT_D24_UNORM_S8_UINT,
                                         VK_FORMAT_D16_UNORM};
// Frame pacing target, the loop sleeps between frames instead of spinning
constexpr int kFrameMs = 16;
// Surface formats the swap chain may pick, in order of preference
constexpr VkFormat kColorCandidates[] = {VK_FORMAT_R8G8B8A8_UNORM, VK_FORMAT_B8G8R8A8_UNORM,
                                         VK_FORMAT_R8G8B8A8_SRGB, VK_FORMAT_B8G8R8A8_SRGB};

// True when the device reports the format with the given features set
bool hasFormat(VkPhysicalDevice phys, VkFormat fmt, VkFormatFeatureFlags want) {
    VkFormatProperties props{};
    vkGetPhysicalDeviceFormatProperties(phys, fmt, &props);
    return (props.optimalTilingFeatures & want) == want;
}

} // namespace

struct Scene {
    // Decoded model, its upload arrays and the camera framing, written once on open
    model_scene::Data data;
    std::string engine = "vulkan";
    std::string err;
    // Camera and drawer state, written by the UI thread and read by the render thread
    std::mutex mu;
    model_scene::View view;
    // Requested viewport size, written by the UI thread and read by the swap chain rebuild
    std::atomic<int> width{0};
    std::atomic<int> height{0};
    bool dirty = true;
    // Vulkan objects, the device side ones are touched on the render thread only
    ANativeWindow *win = nullptr;
    VkInstance instance = VK_NULL_HANDLE;
    VkSurfaceKHR surface = VK_NULL_HANDLE;
    VkPhysicalDevice phys = VK_NULL_HANDLE;
    VkDevice dev = VK_NULL_HANDLE;
    VkQueue queue = VK_NULL_HANDLE;
    uint32_t queueFamily = 0;
    VkSwapchainKHR swapchain = VK_NULL_HANDLE;
    VkFormat swapFormat = VK_FORMAT_UNDEFINED;
    VkExtent2D extent = {0, 0};
    std::vector<VkImage> images;
    std::vector<VkImageView> views;
    std::vector<VkFramebuffer> fbs;
    VkFormat depthFormat = VK_FORMAT_UNDEFINED;
    VkImage depthImage = VK_NULL_HANDLE;
    VkDeviceMemory depthMem = VK_NULL_HANDLE;
    VkImageView depthView = VK_NULL_HANDLE;
    VkRenderPass renderPass = VK_NULL_HANDLE;
    VkDescriptorSetLayout setLayout = VK_NULL_HANDLE;
    VkDescriptorPool descPool = VK_NULL_HANDLE;
    VkPipelineLayout layout = VK_NULL_HANDLE;
    // One descriptor set per decoded texture, plus the white fallback in slot 0
    std::vector<VkSampler> samplers;
    VkDescriptorSet whiteSet = VK_NULL_HANDLE;
    std::vector<VkDescriptorSet> texSets;
    VkImage whiteImage = VK_NULL_HANDLE;
    VkDeviceMemory whiteImageMem = VK_NULL_HANDLE;
    VkImageView whiteView = VK_NULL_HANDLE;
    // Base colour textures of the model, in mesh.textures order
    std::vector<VkImage> texImages;
    std::vector<VkDeviceMemory> texImageMems;
    std::vector<VkImageView> texViews;
    VkPipeline pipeMesh = VK_NULL_HANDLE;
    VkPipeline pipeWire = VK_NULL_HANDLE;
    VkPipeline pipeHelp = VK_NULL_HANDLE;
    VkPipeline pipePlane = VK_NULL_HANDLE;
    // Geometry, host visible and persistently mapped, filled once per attach
    VkBuffer vbo = VK_NULL_HANDLE;
    VkDeviceMemory vboMem = VK_NULL_HANDLE;
    // Persistent mapping of the vertex buffer, the animation pass overwrites it every frame
    void *vboMap = nullptr;
    VkBuffer iboTri = VK_NULL_HANDLE;
    VkDeviceMemory iboTriMem = VK_NULL_HANDLE;
    VkBuffer iboEdge = VK_NULL_HANDLE;
    VkDeviceMemory iboEdgeMem = VK_NULL_HANDLE;
    VkBuffer vboHelp = VK_NULL_HANDLE;
    VkDeviceMemory vboHelpMem = VK_NULL_HANDLE;
    // Animation frame clock of the render thread, only read there
    std::chrono::steady_clock::time_point lastFrame{};
    // Frame sync, one frame in flight
    VkCommandPool cmdPool = VK_NULL_HANDLE;
    VkCommandBuffer cmd = VK_NULL_HANDLE;
    VkSemaphore semAvail = VK_NULL_HANDLE;
    VkSemaphore semDone = VK_NULL_HANDLE;
    VkFence fence = VK_NULL_HANDLE;
    // Set by the UI thread on resize and by the render thread on an out of date surface
    std::atomic<bool> recreate{false};
    std::string driver;
    // Frames the render loop has presented, the host frame rate panel reads the delta
    std::atomic<uint32_t> frames{0};
    std::atomic<bool> running{false};
    std::thread worker;
    std::mutex errMu;
    std::string vkErr;
    // Serialises the lifecycle calls: attach runs on a worker thread while detach arrives from
    // the surface callback and close from the caller, and a device destroyed under a running
    // attach aborts inside the driver
    std::mutex lifeMu;
};

namespace {

// Finds a memory type of the given device that satisfies both the type bits and the properties
bool memType(Scene *s, uint32_t bits, VkMemoryPropertyFlags want, uint32_t &out) {
    VkPhysicalDeviceMemoryProperties props{};
    vkGetPhysicalDeviceMemoryProperties(s->phys, &props);
    for (uint32_t i = 0; i < props.memoryTypeCount; i++) {
        if ((bits & (1u << i)) == 0) continue;
        if ((props.memoryTypes[i].propertyFlags & want) == want) {
            out = i;
            return true;
        }
    }
    return false;
}

// Allocates and maps one host visible buffer, the mapping stays alive until destroyBuffer
bool createBuffer(Scene *s, VkDeviceSize size, VkBufferUsageFlags usage, const void *src,
                  VkBuffer &buf, VkDeviceMemory &mem) {
    if (size == 0) return true;
    VkBufferCreateInfo ci{};
    ci.sType = VK_STRUCTURE_TYPE_BUFFER_CREATE_INFO;
    ci.size = size;
    ci.usage = usage;
    ci.sharingMode = VK_SHARING_MODE_EXCLUSIVE;
    if (vkCreateBuffer(s->dev, &ci, nullptr, &buf) != VK_SUCCESS) return false;
    VkMemoryRequirements req{};
    vkGetBufferMemoryRequirements(s->dev, buf, &req);
    uint32_t type = 0;
    const VkMemoryPropertyFlags want =
        VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT;
    if (!memType(s, req.memoryTypeBits, want, type)) return false;
    VkMemoryAllocateInfo ai{};
    ai.sType = VK_STRUCTURE_TYPE_MEMORY_ALLOCATE_INFO;
    ai.allocationSize = req.size;
    ai.memoryTypeIndex = type;
    if (vkAllocateMemory(s->dev, &ai, nullptr, &mem) != VK_SUCCESS) return false;
    if (vkBindBufferMemory(s->dev, buf, mem, 0) != VK_SUCCESS) return false;
    if (src != nullptr) {
        void *dst = nullptr;
        if (vkMapMemory(s->dev, mem, 0, size, 0, &dst) != VK_SUCCESS) return false;
        std::memcpy(dst, src, static_cast<size_t>(size));
        // Coherent memory needs no explicit flush, the mapping is released on destroy
    }
    return true;
}

// Keeps one buffer mapped for the whole lifetime of the attach, the animation pass writes its
// vertex buffer through this mapping instead of reallocating one every frame
bool mapBuffer(Scene *s, VkDeviceMemory mem, VkDeviceSize size, void *&out) {
    if (mem == VK_NULL_HANDLE || size == 0) return true;
    return vkMapMemory(s->dev, mem, 0, size, 0, &out) == VK_SUCCESS;
}

// Releases one buffer and its backing memory
void destroyBuffer(Scene *s, VkBuffer &buf, VkDeviceMemory &mem) {
    if (s->dev == VK_NULL_HANDLE) return;
    if (buf != VK_NULL_HANDLE) {
        vkDestroyBuffer(s->dev, buf, nullptr);
        buf = VK_NULL_HANDLE;
    }
    if (mem != VK_NULL_HANDLE) {
        vkFreeMemory(s->dev, mem, nullptr);
        mem = VK_NULL_HANDLE;
    }
}

// Releases one texture image together with its memory and view
void destroyImage(Scene *s, VkImage &img, VkDeviceMemory &mem, VkImageView &view) {
    if (s->dev == VK_NULL_HANDLE) return;
    if (view != VK_NULL_HANDLE) {
        vkDestroyImageView(s->dev, view, nullptr);
        view = VK_NULL_HANDLE;
    }
    if (img != VK_NULL_HANDLE) {
        vkDestroyImage(s->dev, img, nullptr);
        img = VK_NULL_HANDLE;
    }
    if (mem != VK_NULL_HANDLE) {
        vkFreeMemory(s->dev, mem, nullptr);
        mem = VK_NULL_HANDLE;
    }
}

// Records and submits a one off copy of the staging buffer into the image and moves it into the
// sampling layout, so the render thread finds a ready texture. Runs on the attach thread.
bool uploadImageData(Scene *s, VkBuffer staging, int width, int height, VkImage img) {
    VkCommandPool pool = VK_NULL_HANDLE;
    VkCommandPoolCreateInfo pci{};
    pci.sType = VK_STRUCTURE_TYPE_COMMAND_POOL_CREATE_INFO;
    pci.flags = VK_COMMAND_POOL_CREATE_TRANSIENT_BIT;
    pci.queueFamilyIndex = s->queueFamily;
    if (vkCreateCommandPool(s->dev, &pci, nullptr, &pool) != VK_SUCCESS) return false;
    VkCommandBuffer cmd = VK_NULL_HANDLE;
    VkCommandBufferAllocateInfo ai{};
    ai.sType = VK_STRUCTURE_TYPE_COMMAND_BUFFER_ALLOCATE_INFO;
    ai.commandPool = pool;
    ai.level = VK_COMMAND_BUFFER_LEVEL_PRIMARY;
    ai.commandBufferCount = 1;
    if (vkAllocateCommandBuffers(s->dev, &ai, &cmd) != VK_SUCCESS) {
        vkDestroyCommandPool(s->dev, pool, nullptr);
        return false;
    }
    VkCommandBufferBeginInfo bi{};
    bi.sType = VK_STRUCTURE_TYPE_COMMAND_BUFFER_BEGIN_INFO;
    bi.flags = VK_COMMAND_BUFFER_USAGE_ONE_TIME_SUBMIT_BIT;
    bool ok = vkBeginCommandBuffer(cmd, &bi) == VK_SUCCESS;
    if (ok) {
        VkImageMemoryBarrier toDst{};
        toDst.sType = VK_STRUCTURE_TYPE_IMAGE_MEMORY_BARRIER;
        toDst.oldLayout = VK_IMAGE_LAYOUT_UNDEFINED;
        toDst.newLayout = VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL;
        toDst.srcQueueFamilyIndex = VK_QUEUE_FAMILY_IGNORED;
        toDst.dstQueueFamilyIndex = VK_QUEUE_FAMILY_IGNORED;
        toDst.image = img;
        toDst.subresourceRange.aspectMask = VK_IMAGE_ASPECT_COLOR_BIT;
        toDst.subresourceRange.levelCount = 1;
        toDst.subresourceRange.layerCount = 1;
        toDst.srcAccessMask = 0;
        toDst.dstAccessMask = VK_ACCESS_TRANSFER_WRITE_BIT;
        vkCmdPipelineBarrier(cmd, VK_PIPELINE_STAGE_TOP_OF_PIPE_BIT,
                             VK_PIPELINE_STAGE_TRANSFER_BIT, 0, 0, nullptr, 0, nullptr, 1, &toDst);
        VkBufferImageCopy region{};
        region.imageSubresource.aspectMask = VK_IMAGE_ASPECT_COLOR_BIT;
        region.imageSubresource.layerCount = 1;
        region.imageExtent.width = static_cast<uint32_t>(width);
        region.imageExtent.height = static_cast<uint32_t>(height);
        region.imageExtent.depth = 1;
        vkCmdCopyBufferToImage(cmd, staging, img, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, 1,
                               &region);
        // The sampler reads the image in the fragment stage, so the barrier waits for that stage
        VkImageMemoryBarrier toSample = toDst;
        toSample.oldLayout = VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL;
        toSample.newLayout = VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL;
        toSample.srcAccessMask = VK_ACCESS_TRANSFER_WRITE_BIT;
        toSample.dstAccessMask = VK_ACCESS_SHADER_READ_BIT;
        vkCmdPipelineBarrier(cmd, VK_PIPELINE_STAGE_TRANSFER_BIT,
                             VK_PIPELINE_STAGE_FRAGMENT_SHADER_BIT, 0, 0, nullptr, 0, nullptr, 1,
                             &toSample);
        ok = vkEndCommandBuffer(cmd) == VK_SUCCESS;
    }
    if (ok) {
        VkSubmitInfo si{};
        si.sType = VK_STRUCTURE_TYPE_SUBMIT_INFO;
        si.commandBufferCount = 1;
        si.pCommandBuffers = &cmd;
        ok = vkQueueSubmit(s->queue, 1, &si, VK_NULL_HANDLE) == VK_SUCCESS;
        // No fence is needed, attach finishes the upload before the render thread starts
        if (ok) ok = vkQueueWaitIdle(s->queue) == VK_SUCCESS;
    }
    vkDestroyCommandPool(s->dev, pool, nullptr);
    return ok;
}

// Creates one sampled RGBA8 image, fills it from host memory and creates its view
bool createTexture(Scene *s, const unsigned char *rgba, int width, int height, VkImage &img,
                   VkDeviceMemory &mem, VkImageView &view) {
    VkImageCreateInfo ici{};
    ici.sType = VK_STRUCTURE_TYPE_IMAGE_CREATE_INFO;
    ici.imageType = VK_IMAGE_TYPE_2D;
    ici.format = VK_FORMAT_R8G8B8A8_UNORM;
    ici.extent.width = static_cast<uint32_t>(width);
    ici.extent.height = static_cast<uint32_t>(height);
    ici.extent.depth = 1;
    ici.mipLevels = 1;
    ici.arrayLayers = 1;
    ici.samples = VK_SAMPLE_COUNT_1_BIT;
    ici.tiling = VK_IMAGE_TILING_OPTIMAL;
    ici.usage = VK_IMAGE_USAGE_TRANSFER_DST_BIT | VK_IMAGE_USAGE_SAMPLED_BIT;
    ici.initialLayout = VK_IMAGE_LAYOUT_UNDEFINED;
    if (vkCreateImage(s->dev, &ici, nullptr, &img) != VK_SUCCESS) return false;
    VkMemoryRequirements req{};
    vkGetImageMemoryRequirements(s->dev, img, &req);
    uint32_t type = 0;
    if (!memType(s, req.memoryTypeBits, VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT, type)) {
        destroyImage(s, img, mem, view);
        return false;
    }
    VkMemoryAllocateInfo ai{};
    ai.sType = VK_STRUCTURE_TYPE_MEMORY_ALLOCATE_INFO;
    ai.allocationSize = req.size;
    ai.memoryTypeIndex = type;
    if (vkAllocateMemory(s->dev, &ai, nullptr, &mem) != VK_SUCCESS) {
        destroyImage(s, img, mem, view);
        return false;
    }
    if (vkBindImageMemory(s->dev, img, mem, 0) != VK_SUCCESS) {
        destroyImage(s, img, mem, view);
        return false;
    }
    const VkDeviceSize bytes = static_cast<VkDeviceSize>(width) * static_cast<VkDeviceSize>(height) * 4;
    VkBuffer staging = VK_NULL_HANDLE;
    VkDeviceMemory stagingMem = VK_NULL_HANDLE;
    const bool staged = createBuffer(s, bytes, VK_BUFFER_USAGE_TRANSFER_SRC_BIT, rgba, staging,
                                    stagingMem) &&
                        uploadImageData(s, staging, width, height, img);
    destroyBuffer(s, staging, stagingMem);
    if (!staged) {
        destroyImage(s, img, mem, view);
        return false;
    }
    VkImageViewCreateInfo vi{};
    vi.sType = VK_STRUCTURE_TYPE_IMAGE_VIEW_CREATE_INFO;
    vi.image = img;
    vi.viewType = VK_IMAGE_VIEW_TYPE_2D;
    vi.format = VK_FORMAT_R8G8B8A8_UNORM;
    vi.subresourceRange.aspectMask = VK_IMAGE_ASPECT_COLOR_BIT;
    vi.subresourceRange.levelCount = 1;
    vi.subresourceRange.layerCount = 1;
    if (vkCreateImageView(s->dev, &vi, nullptr, &view) != VK_SUCCESS) {
        destroyImage(s, img, mem, view);
        return false;
    }
    return true;
}

// Allocates one descriptor set out of the shared pool, null when the pool is exhausted
VkDescriptorSet allocSet(Scene *s) {
    if (s->descPool == VK_NULL_HANDLE || s->setLayout == VK_NULL_HANDLE) return VK_NULL_HANDLE;
    VkDescriptorSetAllocateInfo ai{};
    ai.sType = VK_STRUCTURE_TYPE_DESCRIPTOR_SET_ALLOCATE_INFO;
    ai.descriptorPool = s->descPool;
    ai.descriptorSetCount = 1;
    ai.pSetLayouts = &s->setLayout;
    VkDescriptorSet set = VK_NULL_HANDLE;
    if (vkAllocateDescriptorSets(s->dev, &ai, &set) != VK_SUCCESS) return VK_NULL_HANDLE;
    return set;
}

// Points one descriptor set of the shared layout at the given view and sampler
bool writeSet(Scene *s, VkDescriptorSet set, VkImageView view, VkSampler sampler) {
    VkDescriptorImageInfo info{};
    info.sampler = sampler;
    info.imageView = view;
    info.imageLayout = VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL;
    VkWriteDescriptorSet write{};
    write.sType = VK_STRUCTURE_TYPE_WRITE_DESCRIPTOR_SET;
    write.dstSet = set;
    write.dstBinding = 0;
    write.descriptorCount = 1;
    write.descriptorType = VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER;
    write.pImageInfo = &info;
    vkUpdateDescriptorSets(s->dev, 1, &write, 0, nullptr);
    return true;
}

// Maps a gltf wrap mode, which is a GL enum, onto the Vulkan address mode
VkSamplerAddressMode addressMode(int wrap) {
    switch (wrap) {
    case 33071: // GL_CLAMP_TO_EDGE
        return VK_SAMPLER_ADDRESS_MODE_CLAMP_TO_EDGE;
    case 33648: // GL_MIRRORED_REPEAT
        return VK_SAMPLER_ADDRESS_MODE_MIRRORED_REPEAT;
    default:
        return VK_SAMPLER_ADDRESS_MODE_REPEAT;
    }
}

// Creates one sampler out of the gltf wrap modes of the texture
VkSampler createSampler(Scene *s, int wrapS, int wrapT) {
    VkSamplerCreateInfo ci{};
    ci.sType = VK_STRUCTURE_TYPE_SAMPLER_CREATE_INFO;
    ci.magFilter = VK_FILTER_LINEAR;
    ci.minFilter = VK_FILTER_LINEAR;
    ci.mipmapMode = VK_SAMPLER_MIPMAP_MODE_NEAREST;
    ci.addressModeU = addressMode(wrapS);
    ci.addressModeV = addressMode(wrapT);
    ci.addressModeW = VK_SAMPLER_ADDRESS_MODE_REPEAT;
    ci.maxLod = 0.f;
    VkSampler out = VK_NULL_HANDLE;
    if (vkCreateSampler(s->dev, &ci, nullptr, &out) != VK_SUCCESS) return VK_NULL_HANDLE;
    return out;
}

// Builds one shader module out of an embedded SPIR-V block
VkShaderModule module(Scene *s, const uint32_t *words, size_t bytes) {
    VkShaderModuleCreateInfo ci{};
    ci.sType = VK_STRUCTURE_TYPE_SHADER_MODULE_CREATE_INFO;
    ci.codeSize = bytes;
    ci.pCode = words;
    VkShaderModule mod = VK_NULL_HANDLE;
    if (vkCreateShaderModule(s->dev, &ci, nullptr, &mod) != VK_SUCCESS) return VK_NULL_HANDLE;
    return mod;
}

// Shared part of the three graphics pipelines
VkPipeline buildPipeline(Scene *s, const uint32_t *vsWords, size_t vsBytes, const uint32_t *fsWords,
                         size_t fsBytes, VkPrimitiveTopology topo, VkVertexInputBindingDescription binding,
                         const std::vector<VkVertexInputAttributeDescription> &attrs,
                         VkPipelineColorBlendStateCreateInfo &blendState) {
    VkShaderModule vs = module(s, vsWords, vsBytes);
    VkShaderModule fs = module(s, fsWords, fsBytes);
    if (vs == VK_NULL_HANDLE || fs == VK_NULL_HANDLE) {
        if (vs != VK_NULL_HANDLE) vkDestroyShaderModule(s->dev, vs, nullptr);
        if (fs != VK_NULL_HANDLE) vkDestroyShaderModule(s->dev, fs, nullptr);
        return VK_NULL_HANDLE;
    }
    VkPipelineShaderStageCreateInfo stages[2];
    stages[0] = {};
    stages[0].sType = VK_STRUCTURE_TYPE_PIPELINE_SHADER_STAGE_CREATE_INFO;
    stages[0].stage = VK_SHADER_STAGE_VERTEX_BIT;
    stages[0].module = vs;
    stages[0].pName = "main";
    stages[1] = {};
    stages[1].sType = VK_STRUCTURE_TYPE_PIPELINE_SHADER_STAGE_CREATE_INFO;
    stages[1].stage = VK_SHADER_STAGE_FRAGMENT_BIT;
    stages[1].module = fs;
    stages[1].pName = "main";

    VkPipelineVertexInputStateCreateInfo vi{};
    vi.sType = VK_STRUCTURE_TYPE_PIPELINE_VERTEX_INPUT_STATE_CREATE_INFO;
    vi.vertexBindingDescriptionCount = 1;
    vi.pVertexBindingDescriptions = &binding;
    vi.vertexAttributeDescriptionCount = static_cast<uint32_t>(attrs.size());
    vi.pVertexAttributeDescriptions = attrs.data();

    VkPipelineInputAssemblyStateCreateInfo ia{};
    ia.sType = VK_STRUCTURE_TYPE_PIPELINE_INPUT_ASSEMBLY_STATE_CREATE_INFO;
    ia.topology = topo;
    ia.primitiveRestartEnable = VK_FALSE;

    // The viewport and scissor are dynamic, a resize only rewrites the command buffer
    VkPipelineViewportStateCreateInfo vp{};
    vp.sType = VK_STRUCTURE_TYPE_PIPELINE_VIEWPORT_STATE_CREATE_INFO;
    vp.viewportCount = 1;
    vp.scissorCount = 1;

    VkDynamicState dyn[2] = {VK_DYNAMIC_STATE_VIEWPORT, VK_DYNAMIC_STATE_SCISSOR};
    VkPipelineDynamicStateCreateInfo ds{};
    ds.sType = VK_STRUCTURE_TYPE_PIPELINE_DYNAMIC_STATE_CREATE_INFO;
    ds.dynamicStateCount = 2;
    ds.pDynamicStates = dyn;

    VkPipelineRasterizationStateCreateInfo rs{};
    rs.sType = VK_STRUCTURE_TYPE_PIPELINE_RASTERIZATION_STATE_CREATE_INFO;
    rs.polygonMode = VK_POLYGON_MODE_FILL;
    rs.cullMode = VK_CULL_MODE_NONE;
    rs.frontFace = VK_FRONT_FACE_COUNTER_CLOCKWISE;
    rs.lineWidth = 1.f;

    VkPipelineMultisampleStateCreateInfo ms{};
    ms.sType = VK_STRUCTURE_TYPE_PIPELINE_MULTISAMPLE_STATE_CREATE_INFO;
    ms.rasterizationSamples = VK_SAMPLE_COUNT_1_BIT;
    ms.minSampleShading = 1.f;

    VkPipelineDepthStencilStateCreateInfo dss{};
    dss.sType = VK_STRUCTURE_TYPE_PIPELINE_DEPTH_STENCIL_STATE_CREATE_INFO;
    dss.depthTestEnable = VK_TRUE;
    dss.depthWriteEnable = VK_TRUE;
    dss.depthCompareOp = VK_COMPARE_OP_LESS_OR_EQUAL;

    VkGraphicsPipelineCreateInfo ci{};
    ci.sType = VK_STRUCTURE_TYPE_GRAPHICS_PIPELINE_CREATE_INFO;
    ci.stageCount = 2;
    ci.pStages = stages;
    ci.pVertexInputState = &vi;
    ci.pInputAssemblyState = &ia;
    ci.pViewportState = &vp;
    ci.pRasterizationState = &rs;
    ci.pMultisampleState = &ms;
    ci.pDepthStencilState = &dss;
    ci.pColorBlendState = &blendState;
    ci.pDynamicState = &ds;
    ci.layout = s->layout;
    ci.renderPass = s->renderPass;
    ci.subpass = 0;
    VkPipeline pipe = VK_NULL_HANDLE;
    const VkResult res = vkCreateGraphicsPipelines(s->dev, VK_NULL_HANDLE, 1, &ci, nullptr, &pipe);
    vkDestroyShaderModule(s->dev, vs, nullptr);
    vkDestroyShaderModule(s->dev, fs, nullptr);
    return res == VK_SUCCESS ? pipe : VK_NULL_HANDLE;
}

// Destroys the swap chain dependent objects, the render pass and pipelines stay alive
void destroySwap(Scene *s) {
    if (s->dev == VK_NULL_HANDLE) return;
    for (VkFramebuffer fb : s->fbs) {
        if (fb != VK_NULL_HANDLE) vkDestroyFramebuffer(s->dev, fb, nullptr);
    }
    s->fbs.clear();
    for (VkImageView v : s->views) {
        if (v != VK_NULL_HANDLE) vkDestroyImageView(s->dev, v, nullptr);
    }
    s->views.clear();
    s->images.clear();
    if (s->depthView != VK_NULL_HANDLE) {
        vkDestroyImageView(s->dev, s->depthView, nullptr);
        s->depthView = VK_NULL_HANDLE;
    }
    if (s->depthImage != VK_NULL_HANDLE) {
        vkDestroyImage(s->dev, s->depthImage, nullptr);
        s->depthImage = VK_NULL_HANDLE;
    }
    if (s->depthMem != VK_NULL_HANDLE) {
        vkFreeMemory(s->dev, s->depthMem, nullptr);
        s->depthMem = VK_NULL_HANDLE;
    }
    if (s->swapchain != VK_NULL_HANDLE) {
        vkDestroySwapchainKHR(s->dev, s->swapchain, nullptr);
        s->swapchain = VK_NULL_HANDLE;
    }
}

// Rebuilds the swap chain, its image views, the depth attachment and the framebuffers
bool createSwap(Scene *s, std::string &err) {
    VkSurfaceCapabilitiesKHR caps{};
    if (vkGetPhysicalDeviceSurfaceCapabilitiesKHR(s->phys, s->surface, &caps) != VK_SUCCESS) {
        err = "Vulkan 表面能力查询失败";
        return false;
    }
    uint32_t fmtCount = 0;
    vkGetPhysicalDeviceSurfaceFormatsKHR(s->phys, s->surface, &fmtCount, nullptr);
    if (fmtCount == 0) {
        err = "Vulkan 表面没有可用格式";
        return false;
    }
    std::vector<VkSurfaceFormatKHR> formats(fmtCount);
    vkGetPhysicalDeviceSurfaceFormatsKHR(s->phys, s->surface, &fmtCount, formats.data());
    VkSurfaceFormatKHR picked = formats[0];
    for (VkFormat want : kColorCandidates) {
        bool found = false;
        for (const VkSurfaceFormatKHR &f : formats) {
            if (f.format == want) {
                picked = f;
                found = true;
                break;
            }
        }
        if (found) break;
    }
    s->swapFormat = picked.format;
    // currentExtent of (0xFFFFFFFF, ...) means the surface lets the app choose
    if (caps.currentExtent.width != 0xFFFFFFFFu && caps.currentExtent.height != 0xFFFFFFFFu) {
        s->extent = caps.currentExtent;
    } else {
        s->extent.width = static_cast<uint32_t>(s->width);
        s->extent.height = static_cast<uint32_t>(s->height);
        if (s->extent.width < caps.minImageExtent.width) s->extent.width = caps.minImageExtent.width;
        if (s->extent.width > caps.maxImageExtent.width) s->extent.width = caps.maxImageExtent.width;
        if (s->extent.height < caps.minImageExtent.height) s->extent.height = caps.minImageExtent.height;
        if (s->extent.height > caps.maxImageExtent.height) s->extent.height = caps.maxImageExtent.height;
    }
    if (s->extent.width == 0 || s->extent.height == 0) {
        err = "Vulkan 交换链尺寸为零";
        return false;
    }
    uint32_t imageCount = caps.minImageCount + 1;
    if (caps.maxImageCount > 0 && imageCount > caps.maxImageCount) imageCount = caps.maxImageCount;

    VkSwapchainCreateInfoKHR ci{};
    ci.sType = VK_STRUCTURE_TYPE_SWAPCHAIN_CREATE_INFO_KHR;
    ci.surface = s->surface;
    ci.minImageCount = imageCount;
    ci.imageFormat = picked.format;
    ci.imageColorSpace = picked.colorSpace;
    ci.imageExtent = s->extent;
    ci.imageArrayLayers = 1;
    ci.imageUsage = VK_IMAGE_USAGE_COLOR_ATTACHMENT_BIT;
    ci.imageSharingMode = VK_SHARING_MODE_EXCLUSIVE;
    ci.preTransform = caps.currentTransform;
    ci.compositeAlpha = VK_COMPOSITE_ALPHA_OPAQUE_BIT_KHR;
    // FIFO is the one present mode every surface is required to support
    ci.presentMode = VK_PRESENT_MODE_FIFO_KHR;
    ci.clipped = VK_TRUE;
    ci.oldSwapchain = VK_NULL_HANDLE;
    if (vkCreateSwapchainKHR(s->dev, &ci, nullptr, &s->swapchain) != VK_SUCCESS) {
        err = "Vulkan 交换链创建失败";
        return false;
    }
    uint32_t count = 0;
    vkGetSwapchainImagesKHR(s->dev, s->swapchain, &count, nullptr);
    s->images.resize(count);
    vkGetSwapchainImagesKHR(s->dev, s->swapchain, &count, s->images.data());
    s->views.resize(count, VK_NULL_HANDLE);
    s->fbs.resize(count, VK_NULL_HANDLE);
    for (uint32_t i = 0; i < count; i++) {
        VkImageViewCreateInfo vi{};
        vi.sType = VK_STRUCTURE_TYPE_IMAGE_VIEW_CREATE_INFO;
        vi.image = s->images[i];
        vi.viewType = VK_IMAGE_VIEW_TYPE_2D;
        vi.format = picked.format;
        vi.subresourceRange.aspectMask = VK_IMAGE_ASPECT_COLOR_BIT;
        vi.subresourceRange.levelCount = 1;
        vi.subresourceRange.layerCount = 1;
        if (vkCreateImageView(s->dev, &vi, nullptr, &s->views[i]) != VK_SUCCESS) {
            err = "Vulkan 颜色视图创建失败";
            return false;
        }
    }
    // Depth format is picked once, every recreation reuses it
    if (s->depthFormat == VK_FORMAT_UNDEFINED) {
        for (VkFormat cand : kDepthCandidates) {
            if (hasFormat(s->phys, cand, VK_FORMAT_FEATURE_DEPTH_STENCIL_ATTACHMENT_BIT)) {
                s->depthFormat = cand;
                break;
            }
        }
        if (s->depthFormat == VK_FORMAT_UNDEFINED) {
            err = "Vulkan 没有可用的深度格式";
            return false;
        }
    }
    VkImageCreateInfo ici{};
    ici.sType = VK_STRUCTURE_TYPE_IMAGE_CREATE_INFO;
    ici.imageType = VK_IMAGE_TYPE_2D;
    ici.format = s->depthFormat;
    ici.extent.width = s->extent.width;
    ici.extent.height = s->extent.height;
    ici.extent.depth = 1;
    ici.mipLevels = 1;
    ici.arrayLayers = 1;
    ici.samples = VK_SAMPLE_COUNT_1_BIT;
    ici.tiling = VK_IMAGE_TILING_OPTIMAL;
    ici.usage = VK_IMAGE_USAGE_DEPTH_STENCIL_ATTACHMENT_BIT;
    ici.initialLayout = VK_IMAGE_LAYOUT_UNDEFINED;
    if (vkCreateImage(s->dev, &ici, nullptr, &s->depthImage) != VK_SUCCESS) {
        err = "Vulkan 深度图创建失败";
        return false;
    }
    VkMemoryRequirements req{};
    vkGetImageMemoryRequirements(s->dev, s->depthImage, &req);
    uint32_t type = 0;
    if (!memType(s, req.memoryTypeBits, VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT, type)) {
        err = "Vulkan 深度内存类型缺失";
        return false;
    }
    VkMemoryAllocateInfo ai{};
    ai.sType = VK_STRUCTURE_TYPE_MEMORY_ALLOCATE_INFO;
    ai.allocationSize = req.size;
    ai.memoryTypeIndex = type;
    if (vkAllocateMemory(s->dev, &ai, nullptr, &s->depthMem) != VK_SUCCESS) {
        err = "Vulkan 深度内存分配失败";
        return false;
    }
    if (vkBindImageMemory(s->dev, s->depthImage, s->depthMem, 0) != VK_SUCCESS) {
        err = "Vulkan 深度内存绑定失败";
        return false;
    }
    VkImageViewCreateInfo dvi{};
    dvi.sType = VK_STRUCTURE_TYPE_IMAGE_VIEW_CREATE_INFO;
    dvi.image = s->depthImage;
    dvi.viewType = VK_IMAGE_VIEW_TYPE_2D;
    dvi.format = s->depthFormat;
    dvi.subresourceRange.aspectMask = VK_IMAGE_ASPECT_DEPTH_BIT;
    dvi.subresourceRange.levelCount = 1;
    dvi.subresourceRange.layerCount = 1;
    if (vkCreateImageView(s->dev, &dvi, nullptr, &s->depthView) != VK_SUCCESS) {
        err = "Vulkan 深度视图创建失败";
        return false;
    }
    return true;
}

// Creates one framebuffer per swap chain image, a render pass is required so this runs after it
bool createFramebuffers(Scene *s, std::string &err) {
    for (size_t i = 0; i < s->views.size(); i++) {
        VkImageView attachments[2] = {s->views[i], s->depthView};
        VkFramebufferCreateInfo fbi{};
        fbi.sType = VK_STRUCTURE_TYPE_FRAMEBUFFER_CREATE_INFO;
        fbi.renderPass = s->renderPass;
        fbi.attachmentCount = 2;
        fbi.pAttachments = attachments;
        fbi.width = s->extent.width;
        fbi.height = s->extent.height;
        fbi.layers = 1;
        if (vkCreateFramebuffer(s->dev, &fbi, nullptr, &s->fbs[i]) != VK_SUCCESS) {
            err = "Vulkan 帧缓冲创建失败";
            return false;
        }
    }
    return !s->fbs.empty();
}

// Render pass: one colour attachment cleared every frame plus a depth attachment
bool createRenderPass(Scene *s, std::string &err) {
    VkAttachmentDescription att[2]{};
    att[0].format = s->swapFormat;
    att[0].samples = VK_SAMPLE_COUNT_1_BIT;
    att[0].loadOp = VK_ATTACHMENT_LOAD_OP_CLEAR;
    att[0].storeOp = VK_ATTACHMENT_STORE_OP_STORE;
    att[0].stencilLoadOp = VK_ATTACHMENT_LOAD_OP_DONT_CARE;
    att[0].stencilStoreOp = VK_ATTACHMENT_STORE_OP_DONT_CARE;
    att[0].initialLayout = VK_IMAGE_LAYOUT_UNDEFINED;
    att[0].finalLayout = VK_IMAGE_LAYOUT_PRESENT_SRC_KHR;
    att[1].format = s->depthFormat;
    att[1].samples = VK_SAMPLE_COUNT_1_BIT;
    att[1].loadOp = VK_ATTACHMENT_LOAD_OP_CLEAR;
    att[1].storeOp = VK_ATTACHMENT_STORE_OP_DONT_CARE;
    att[1].stencilLoadOp = VK_ATTACHMENT_LOAD_OP_DONT_CARE;
    att[1].stencilStoreOp = VK_ATTACHMENT_STORE_OP_DONT_CARE;
    att[1].initialLayout = VK_IMAGE_LAYOUT_UNDEFINED;
    att[1].finalLayout = VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL;

    VkAttachmentReference colorRef{0, VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL};
    VkAttachmentReference depthRef{1, VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL};
    VkSubpassDescription sub{};
    sub.pipelineBindPoint = VK_PIPELINE_BIND_POINT_GRAPHICS;
    sub.colorAttachmentCount = 1;
    sub.pColorAttachments = &colorRef;
    sub.pDepthStencilAttachment = &depthRef;

    // The two dependencies keep the clear and the store ordered against the presentation engine
    VkSubpassDependency dep[2]{};
    dep[0].srcSubpass = VK_SUBPASS_EXTERNAL;
    dep[0].dstSubpass = 0;
    dep[0].srcStageMask = VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT;
    dep[0].dstStageMask = VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT;
    dep[0].dstAccessMask = VK_ACCESS_COLOR_ATTACHMENT_WRITE_BIT;
    dep[1].srcSubpass = 0;
    dep[1].dstSubpass = VK_SUBPASS_EXTERNAL;
    dep[1].srcStageMask = VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT;
    dep[1].dstStageMask = VK_PIPELINE_STAGE_BOTTOM_OF_PIPE_BIT;
    dep[1].srcAccessMask = VK_ACCESS_COLOR_ATTACHMENT_WRITE_BIT;

    VkRenderPassCreateInfo ci{};
    ci.sType = VK_STRUCTURE_TYPE_RENDER_PASS_CREATE_INFO;
    ci.attachmentCount = 2;
    ci.pAttachments = att;
    ci.subpassCount = 1;
    ci.pSubpasses = &sub;
    ci.dependencyCount = 2;
    ci.pDependencies = dep;
    if (vkCreateRenderPass(s->dev, &ci, nullptr, &s->renderPass) != VK_SUCCESS) {
        err = "Vulkan 渲染通道创建失败";
        return false;
    }
    return true;
}

// Creates the layout, the three pipelines and the geometry buffers
bool createPipelines(Scene *s, std::string &err) {
    // One combined image sampler at set 0 binding 0, the mesh pipeline reads it and the wire and
    // helper pipelines simply ignore the set
    VkDescriptorSetLayoutBinding binding{};
    binding.binding = 0;
    binding.descriptorType = VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER;
    binding.descriptorCount = 1;
    binding.stageFlags = VK_SHADER_STAGE_FRAGMENT_BIT;
    VkDescriptorSetLayoutCreateInfo sli{};
    sli.sType = VK_STRUCTURE_TYPE_DESCRIPTOR_SET_LAYOUT_CREATE_INFO;
    sli.bindingCount = 1;
    sli.pBindings = &binding;
    if (vkCreateDescriptorSetLayout(s->dev, &sli, nullptr, &s->setLayout) != VK_SUCCESS) {
        err = "Vulkan 描述符布局创建失败";
        return false;
    }
    VkPushConstantRange range{};
    range.stageFlags = VK_SHADER_STAGE_VERTEX_BIT | VK_SHADER_STAGE_FRAGMENT_BIT;
    range.offset = 0;
    range.size = sizeof(PushBlock);
    VkPipelineLayoutCreateInfo lci{};
    lci.sType = VK_STRUCTURE_TYPE_PIPELINE_LAYOUT_CREATE_INFO;
    lci.pushConstantRangeCount = 1;
    lci.pPushConstantRanges = &range;
    lci.setLayoutCount = 1;
    lci.pSetLayouts = &s->setLayout;
    if (vkCreatePipelineLayout(s->dev, &lci, nullptr, &s->layout) != VK_SUCCESS) {
        err = "Vulkan 管线布局创建失败";
        return false;
    }
    // Opaque mesh, the wire overlay and the helpers share the layout, only blending differs
    VkPipelineColorBlendAttachmentState noBlend{};
    noBlend.colorWriteMask = VK_COLOR_COMPONENT_R_BIT | VK_COLOR_COMPONENT_G_BIT |
                             VK_COLOR_COMPONENT_B_BIT | VK_COLOR_COMPONENT_A_BIT;
    noBlend.blendEnable = VK_FALSE;
    VkPipelineColorBlendStateCreateInfo noBlendState{};
    noBlendState.sType = VK_STRUCTURE_TYPE_PIPELINE_COLOR_BLEND_STATE_CREATE_INFO;
    noBlendState.attachmentCount = 1;
    noBlendState.pAttachments = &noBlend;

    VkPipelineColorBlendAttachmentState alphaBlend = noBlend;
    alphaBlend.blendEnable = VK_TRUE;
    alphaBlend.srcColorBlendFactor = VK_BLEND_FACTOR_SRC_ALPHA;
    alphaBlend.dstColorBlendFactor = VK_BLEND_FACTOR_ONE_MINUS_SRC_ALPHA;
    alphaBlend.colorBlendOp = VK_BLEND_OP_ADD;
    alphaBlend.srcAlphaBlendFactor = VK_BLEND_FACTOR_ONE;
    alphaBlend.dstAlphaBlendFactor = VK_BLEND_FACTOR_ZERO;
    alphaBlend.alphaBlendOp = VK_BLEND_OP_ADD;
    VkPipelineColorBlendStateCreateInfo alphaBlendState = noBlendState;
    alphaBlendState.pAttachments = &alphaBlend;

    // Mesh and wire read the 14 float interleaved buffer, the helpers the 7 float one
    VkVertexInputBindingDescription meshBind{0, model_scene::kVertFloats * sizeof(float),
                                             VK_VERTEX_INPUT_RATE_VERTEX};
    VkVertexInputBindingDescription helpBind{0, model_scene::kHelpFloats * sizeof(float),
                                             VK_VERTEX_INPUT_RATE_VERTEX};
    std::vector<VkVertexInputAttributeDescription> meshAttrs = {
        {0, 0, VK_FORMAT_R32G32B32_SFLOAT, 0},
        {1, 0, VK_FORMAT_R32G32B32_SFLOAT, 12},
        {2, 0, VK_FORMAT_R32G32B32_SFLOAT, 24},
        {3, 0, VK_FORMAT_R32G32B32_SFLOAT, 36},
        {4, 0, VK_FORMAT_R32G32_SFLOAT, model_scene::kVertUvOffset * sizeof(float)},
    };
    std::vector<VkVertexInputAttributeDescription> wireAttrs = {
        {0, 0, VK_FORMAT_R32G32B32_SFLOAT, 0},
        {3, 0, VK_FORMAT_R32G32B32_SFLOAT, 36},
    };
    std::vector<VkVertexInputAttributeDescription> helpAttrs = {
        {0, 0, VK_FORMAT_R32G32B32_SFLOAT, 0},
        {1, 0, VK_FORMAT_R32G32B32A32_SFLOAT, 12},
    };
    s->pipeMesh = buildPipeline(s, model_vk_shaders::kMeshVert,
                                sizeof(model_vk_shaders::kMeshVert), model_vk_shaders::kMeshFrag,
                                sizeof(model_vk_shaders::kMeshFrag), VK_PRIMITIVE_TOPOLOGY_TRIANGLE_LIST,
                                meshBind, meshAttrs, noBlendState);
    s->pipeWire = buildPipeline(s, model_vk_shaders::kWireVert,
                                sizeof(model_vk_shaders::kWireVert), model_vk_shaders::kWireFrag,
                                sizeof(model_vk_shaders::kWireFrag), VK_PRIMITIVE_TOPOLOGY_LINE_LIST,
                                meshBind, wireAttrs, noBlendState);
    s->pipeHelp = buildPipeline(s, model_vk_shaders::kHelpVert,
                                sizeof(model_vk_shaders::kHelpVert), model_vk_shaders::kHelpFrag,
                                sizeof(model_vk_shaders::kHelpFrag), VK_PRIMITIVE_TOPOLOGY_LINE_LIST,
                                helpBind, helpAttrs, alphaBlendState);
    // The ground plane reads the same helper buffer but as filled triangles, not as line segments
    s->pipePlane = buildPipeline(s, model_vk_shaders::kHelpVert,
                                 sizeof(model_vk_shaders::kHelpVert), model_vk_shaders::kHelpFrag,
                                 sizeof(model_vk_shaders::kHelpFrag),
                                 VK_PRIMITIVE_TOPOLOGY_TRIANGLE_LIST, helpBind, helpAttrs,
                                 alphaBlendState);
    if (s->pipeMesh == VK_NULL_HANDLE || s->pipeWire == VK_NULL_HANDLE ||
        s->pipeHelp == VK_NULL_HANDLE || s->pipePlane == VK_NULL_HANDLE) {
        err = "Vulkan 着色器管线创建失败";
        return false;
    }
    return true;
}

// Uploads the base colour textures and builds one descriptor set per image, a model without
// textures still gets the white fallback so the mesh pipeline has a bound sampler
bool createTextures(Scene *s, std::string &err) {
    const size_t count = s->data.mesh.textures.size();
    // Pool of one set per texture plus the fallback
    VkDescriptorPoolSize poolSize{};
    poolSize.type = VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER;
    poolSize.descriptorCount = static_cast<uint32_t>(count + 1);
    VkDescriptorPoolCreateInfo pci{};
    pci.sType = VK_STRUCTURE_TYPE_DESCRIPTOR_POOL_CREATE_INFO;
    pci.maxSets = static_cast<uint32_t>(count + 1);
    pci.poolSizeCount = 1;
    pci.pPoolSizes = &poolSize;
    if (vkCreateDescriptorPool(s->dev, &pci, nullptr, &s->descPool) != VK_SUCCESS) {
        err = "Vulkan 描述符池创建失败";
        return false;
    }
    const unsigned char white[4] = {255, 255, 255, 255};
    if (!createTexture(s, white, 1, 1, s->whiteImage, s->whiteImageMem, s->whiteView)) {
        err = "Vulkan 贴图创建失败";
        return false;
    }
    s->whiteSet = allocSet(s);
    if (s->whiteSet == VK_NULL_HANDLE) {
        err = "Vulkan 描述符集分配失败";
        return false;
    }
    // Samplers are kept in the same order as the sets, slot 0 is the white fallback
    s->samplers.clear();
    s->samplers.reserve(count + 1);
    const VkSampler whiteSampler = createSampler(s, 10497, 10497);
    if (whiteSampler == VK_NULL_HANDLE) {
        err = "Vulkan 采样器创建失败";
        return false;
    }
    s->samplers.push_back(whiteSampler);
    writeSet(s, s->whiteSet, s->whiteView, whiteSampler);
    s->texImages.assign(count, VK_NULL_HANDLE);
    s->texImageMems.assign(count, VK_NULL_HANDLE);
    s->texViews.assign(count, VK_NULL_HANDLE);
    s->texSets.assign(count, VK_NULL_HANDLE);
    for (size_t i = 0; i < count; i++) {
        const model_mesh::Texture &tex = s->data.mesh.textures[i];
        if (tex.width <= 0 || tex.height <= 0 || tex.rgba.empty()) continue;
        if (!createTexture(s, tex.rgba.data(), tex.width, tex.height, s->texImages[i],
                           s->texImageMems[i], s->texViews[i])) {
            // A single undecodable image falls back to white instead of failing the whole attach
            continue;
        }
        VkDescriptorSet set = allocSet(s);
        if (set == VK_NULL_HANDLE) continue;
        const VkSampler sampler = createSampler(s, tex.wrapS, tex.wrapT);
        if (sampler == VK_NULL_HANDLE) continue;
        s->samplers.push_back(sampler);
        writeSet(s, set, s->texViews[i], sampler);
        s->texSets[i] = set;
    }
    return true;
}

// Uploads the vertex and index buffers, all host visible so a copy is the whole upload
bool createGeometry(Scene *s, std::string &err) {
    const VkBufferUsageFlags vb = VK_BUFFER_USAGE_VERTEX_BUFFER_BIT;
    const VkBufferUsageFlags ib = VK_BUFFER_USAGE_INDEX_BUFFER_BIT;
    // The vertex buffer is created unmapped so the persistent mapping below stays the only one, an
    // animation frame writes the sampled pose through it
    if (!createBuffer(s, s->data.verts.size() * sizeof(float), vb, nullptr, s->vbo, s->vboMem) ||
        !createBuffer(s, s->data.tris.size() * sizeof(uint32_t), ib, s->data.tris.data(), s->iboTri,
                      s->iboTriMem) ||
        !createBuffer(s, s->data.edges.size() * sizeof(uint32_t), ib, s->data.edges.data(),
                      s->iboEdge, s->iboEdgeMem) ||
        !createBuffer(s, s->data.helpers.size() * sizeof(float), vb, s->data.helpers.data(),
                      s->vboHelp, s->vboHelpMem)) {
        err = "Vulkan 几何缓冲创建失败";
        return false;
    }
    // The vertex buffer stays mapped for the lifetime of the attach, the animation pass writes the
    // sampled pose through this pointer instead of rebuilding the buffer every frame
    s->vboMap = nullptr;
    const size_t vboBytes = s->data.verts.size() * sizeof(float);
    if (!mapBuffer(s, s->vboMem, vboBytes, s->vboMap)) {
        err = "Vulkan 顶点映射失败";
        return false;
    }
    // The buffer was created empty, the rest pose lands in it through the same mapping the
    // animation pass writes to on the render thread
    if (s->vboMap != nullptr && vboBytes > 0) {
        std::memcpy(s->vboMap, s->data.verts.data(), vboBytes);
    }
    return createTextures(s, err);
}

// Creates the instance, surface, device and the queue the render thread submits on
bool createDevice(Scene *s, std::string &err) {
    VkApplicationInfo app{};
    app.sType = VK_STRUCTURE_TYPE_APPLICATION_INFO;
    app.pApplicationName = "Baicodex";
    app.applicationVersion = 1;
    app.pEngineName = "Baicodex";
    app.engineVersion = 1;
    app.apiVersion = VK_API_VERSION_1_0;
    const char *exts[] = {VK_KHR_SURFACE_EXTENSION_NAME, VK_KHR_ANDROID_SURFACE_EXTENSION_NAME};
    VkInstanceCreateInfo ici{};
    ici.sType = VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO;
    ici.pApplicationInfo = &app;
    ici.enabledExtensionCount = 2;
    ici.ppEnabledExtensionNames = exts;
    if (vkCreateInstance(&ici, nullptr, &s->instance) != VK_SUCCESS) {
        err = "Vulkan 实例创建失败";
        return false;
    }
    VkAndroidSurfaceCreateInfoKHR sci{};
    sci.sType = VK_STRUCTURE_TYPE_ANDROID_SURFACE_CREATE_INFO_KHR;
    sci.window = s->win;
    if (vkCreateAndroidSurfaceKHR(s->instance, &sci, nullptr, &s->surface) != VK_SUCCESS) {
        err = "Vulkan 表面创建失败";
        return false;
    }
    uint32_t devCount = 0;
    vkEnumeratePhysicalDevices(s->instance, &devCount, nullptr);
    if (devCount == 0) {
        err = "设备没有 Vulkan 实现";
        return false;
    }
    std::vector<VkPhysicalDevice> devs(devCount);
    vkEnumeratePhysicalDevices(s->instance, &devCount, devs.data());
    // The first device with a queue that can both draw and present wins
    for (VkPhysicalDevice pd : devs) {
        uint32_t famCount = 0;
        vkGetPhysicalDeviceQueueFamilyProperties(pd, &famCount, nullptr);
        std::vector<VkQueueFamilyProperties> fams(famCount);
        vkGetPhysicalDeviceQueueFamilyProperties(pd, &famCount, fams.data());
        for (uint32_t i = 0; i < famCount; i++) {
            if ((fams[i].queueFlags & VK_QUEUE_GRAPHICS_BIT) == 0) continue;
            VkBool32 present = VK_FALSE;
            vkGetPhysicalDeviceSurfaceSupportKHR(pd, i, s->surface, &present);
            if (present != VK_TRUE) continue;
            s->phys = pd;
            s->queueFamily = i;
            break;
        }
        if (s->phys != VK_NULL_HANDLE) break;
    }
    if (s->phys == VK_NULL_HANDLE) {
        err = "Vulkan 没有可用的图形队列";
        return false;
    }
    VkPhysicalDeviceProperties props{};
    vkGetPhysicalDeviceProperties(s->phys, &props);
    {
        // info reads the name from the UI thread while attach is still running
        std::lock_guard<std::mutex> lk(s->mu);
        s->driver = std::string("Vulkan ") + props.deviceName + " api " +
                    std::to_string(VK_VERSION_MAJOR(props.apiVersion)) + "." +
                    std::to_string(VK_VERSION_MINOR(props.apiVersion));
    }
    const float prio = 1.f;
    VkDeviceQueueCreateInfo qci{};
    qci.sType = VK_STRUCTURE_TYPE_DEVICE_QUEUE_CREATE_INFO;
    qci.queueFamilyIndex = s->queueFamily;
    qci.queueCount = 1;
    qci.pQueuePriorities = &prio;
    const char *devExts[] = {VK_KHR_SWAPCHAIN_EXTENSION_NAME};
    VkDeviceCreateInfo dci{};
    dci.sType = VK_STRUCTURE_TYPE_DEVICE_CREATE_INFO;
    dci.queueCreateInfoCount = 1;
    dci.pQueueCreateInfos = &qci;
    dci.enabledExtensionCount = 1;
    dci.ppEnabledExtensionNames = devExts;
    if (vkCreateDevice(s->phys, &dci, nullptr, &s->dev) != VK_SUCCESS) {
        err = "Vulkan 设备创建失败";
        return false;
    }
    vkGetDeviceQueue(s->dev, s->queueFamily, 0, &s->queue);
    return true;
}

// Creates the command pool, the command buffer and the frame sync objects
bool createSync(Scene *s, std::string &err) {
    VkCommandPoolCreateInfo pci{};
    pci.sType = VK_STRUCTURE_TYPE_COMMAND_POOL_CREATE_INFO;
    pci.flags = VK_COMMAND_POOL_CREATE_RESET_COMMAND_BUFFER_BIT;
    pci.queueFamilyIndex = s->queueFamily;
    if (vkCreateCommandPool(s->dev, &pci, nullptr, &s->cmdPool) != VK_SUCCESS) {
        err = "Vulkan 命令池创建失败";
        return false;
    }
    VkCommandBufferAllocateInfo ai{};
    ai.sType = VK_STRUCTURE_TYPE_COMMAND_BUFFER_ALLOCATE_INFO;
    ai.commandPool = s->cmdPool;
    ai.level = VK_COMMAND_BUFFER_LEVEL_PRIMARY;
    ai.commandBufferCount = 1;
    if (vkAllocateCommandBuffers(s->dev, &ai, &s->cmd) != VK_SUCCESS) {
        err = "Vulkan 命令缓冲分配失败";
        return false;
    }
    VkSemaphoreCreateInfo sci{};
    sci.sType = VK_STRUCTURE_TYPE_SEMAPHORE_CREATE_INFO;
    if (vkCreateSemaphore(s->dev, &sci, nullptr, &s->semAvail) != VK_SUCCESS ||
        vkCreateSemaphore(s->dev, &sci, nullptr, &s->semDone) != VK_SUCCESS) {
        err = "Vulkan 信号量创建失败";
        return false;
    }
    VkFenceCreateInfo fci{};
    fci.sType = VK_STRUCTURE_TYPE_FENCE_CREATE_INFO;
    fci.flags = VK_FENCE_CREATE_SIGNALED_BIT;
    if (vkCreateFence(s->dev, &fci, nullptr, &s->fence) != VK_SUCCESS) {
        err = "Vulkan 栅栏创建失败";
        return false;
    }
    return true;
}

// Records and submits one frame, false stops the render thread with the reason in vkErr
bool drawFrame(Scene *s) {
    if (s->recreate) {
        vkDeviceWaitIdle(s->dev);
        destroySwap(s);
        std::string err;
        // The framebuffers hang off the swap chain views, a rebuild drops and recreates both
        if (!createSwap(s, err) || !createFramebuffers(s, err)) {
            std::lock_guard<std::mutex> lk(s->errMu);
            s->vkErr = err;
            return false;
        }
        s->recreate = false;
    }
    if (vkWaitForFences(s->dev, 1, &s->fence, VK_TRUE, UINT64_MAX) != VK_SUCCESS) return false;
    uint32_t index = 0;
    VkResult acq = vkAcquireNextImageKHR(s->dev, s->swapchain, UINT64_MAX, s->semAvail,
                                         VK_NULL_HANDLE, &index);
    if (acq == VK_ERROR_OUT_OF_DATE_KHR) {
        s->recreate = true;
        return true;
    }
    if (acq != VK_SUCCESS && acq != VK_SUBOPTIMAL_KHR) {
        std::lock_guard<std::mutex> lk(s->errMu);
        s->vkErr = "Vulkan 取帧失败";
        return false;
    }
    // Snapshot the UI state so a drag during draw never lands mid matrix
    model_scene::View view;
    {
        std::lock_guard<std::mutex> lk(s->mu);
        view = s->view;
        // A pending seek is consumed by this frame only, a replay of the drag would jump back
        s->view.animSeek = -1.f;
        s->dirty = false;
    }
    // The playhead runs off the render thread clock so the clip keeps its speed when the UI thread
    // is busy, the first frame after attach only primes the clock
    const auto now = std::chrono::steady_clock::now();
    float dt = 0.f;
    if (s->lastFrame.time_since_epoch().count() != 0) {
        dt = std::chrono::duration<float>(now - s->lastFrame).count();
        // A long stall, an app switch for example, must not jump the clip to a random position
        if (dt > 0.25f) dt = 0.25f;
    }
    s->lastFrame = now;
    if (model_scene::stepAnim(s->data, dt, view.animPlay, view.animLoop, view.animSeek) &&
        s->vboMap != nullptr) {
        // The persistent mapping already points at the vertex buffer, the previous frame is done
        // because the fence was waited above, so a plain copy replaces the pose in place
        const size_t bytes = s->data.anim.verts.size() * sizeof(float);
        if (bytes > 0) std::memcpy(s->vboMap, s->data.anim.verts.data(), bytes);
    }
    // A new grid division rebuilds the helper buffer here, the fence above already guarantees the
    // previous frame finished reading it so the old allocation can be released safely
    if (view.gridDiv != s->data.gridDiv) {
        s->data.gridDiv = view.gridDiv;
        model_scene::buildHelpers(s->data);
        destroyBuffer(s, s->vboHelp, s->vboHelpMem);
        if (!createBuffer(s, s->data.helpers.size() * sizeof(float),
                          VK_BUFFER_USAGE_VERTEX_BUFFER_BIT, s->data.helpers.data(), s->vboHelp,
                          s->vboHelpMem)) {
            std::lock_guard<std::mutex> lk(s->errMu);
            s->vkErr = "Vulkan 网格缓冲重建失败";
            return false;
        }
    }
    VkCommandBufferBeginInfo bi{};
    bi.sType = VK_STRUCTURE_TYPE_COMMAND_BUFFER_BEGIN_INFO;
    bi.flags = VK_COMMAND_BUFFER_USAGE_ONE_TIME_SUBMIT_BIT;
    if (vkResetCommandBuffer(s->cmd, 0) != VK_SUCCESS) return false;
    if (vkBeginCommandBuffer(s->cmd, &bi) != VK_SUCCESS) return false;

    const int bg = view.bgArgb;
    VkClearValue clears[2]{};
    clears[0].color.float32[0] = ((bg >> 16) & 0xFF) / 255.f;
    clears[0].color.float32[1] = ((bg >> 8) & 0xFF) / 255.f;
    clears[0].color.float32[2] = (bg & 0xFF) / 255.f;
    clears[0].color.float32[3] = 1.f;
    clears[1].depthStencil.depth = 1.f;
    VkRenderPassBeginInfo rbi{};
    rbi.sType = VK_STRUCTURE_TYPE_RENDER_PASS_BEGIN_INFO;
    rbi.renderPass = s->renderPass;
    rbi.framebuffer = s->fbs[index];
    rbi.renderArea.extent = s->extent;
    rbi.clearValueCount = 2;
    rbi.pClearValues = clears;
    vkCmdBeginRenderPass(s->cmd, &rbi, VK_SUBPASS_CONTENTS_INLINE);

    VkViewport vp{};
    vp.width = static_cast<float>(s->extent.width);
    vp.height = static_cast<float>(s->extent.height);
    vp.maxDepth = 1.f;
    vkCmdSetViewport(s->cmd, 0, 1, &vp);
    VkRect2D scissor{{0, 0}, s->extent};
    vkCmdSetScissor(s->cmd, 0, 1, &scissor);

    // The projection flips y so no negative viewport height, which needs Vulkan 1.1
    const float aspect =
        static_cast<float>(s->extent.width) / static_cast<float>(s->extent.height);
    float view4[16];
    float proj[16];
    model_scene::viewMatrix(s->data, view, view4);
    model_scene::projVk(s->data, view, aspect, proj);
    PushBlock pc{};
    model_scene::matMul(pc.mvp, proj, view4);
    pc.explode = view.explode;
    pc.span = s->data.span;
    pc.clip = view.clip ? 1.f : 0.f;
    pc.clipX = model_scene::clipPlaneX(s->data, view);
    pc.light[0] = 0.42f;
    pc.light[1] = 0.62f;
    pc.light[2] = 0.66f;

    // Helpers first, the model then covers the ones that sit behind it
    if ((view.grid || view.axes || view.plane) && s->vboHelp != VK_NULL_HANDLE) {
        VkDeviceSize off = 0;
        vkCmdBindVertexBuffers(s->cmd, 0, 1, &s->vboHelp, &off);
        // The grid and the axes are line lists, the ground plane is a filled triangle pair
        if ((view.grid || view.axes) && (s->data.gridCount > 0 || s->data.axesCount > 0)) {
            vkCmdBindPipeline(s->cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, s->pipeHelp);
            vkCmdPushConstants(s->cmd, s->layout,
                               VK_SHADER_STAGE_VERTEX_BIT | VK_SHADER_STAGE_FRAGMENT_BIT, 0,
                               sizeof(PushBlock), &pc);
            if (view.grid && s->data.gridCount > 0) {
                vkCmdDraw(s->cmd, static_cast<uint32_t>(s->data.gridCount), 1,
                          static_cast<uint32_t>(s->data.gridFirst), 0);
            }
            if (view.axes && s->data.axesCount > 0) {
                vkCmdDraw(s->cmd, static_cast<uint32_t>(s->data.axesCount), 1,
                          static_cast<uint32_t>(s->data.axesFirst), 0);
            }
        }
        if (view.plane && s->data.planeCount > 0) {
            vkCmdBindPipeline(s->cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, s->pipePlane);
            vkCmdPushConstants(s->cmd, s->layout,
                               VK_SHADER_STAGE_VERTEX_BIT | VK_SHADER_STAGE_FRAGMENT_BIT, 0,
                               sizeof(PushBlock), &pc);
            vkCmdDraw(s->cmd, static_cast<uint32_t>(s->data.planeCount), 1,
                      static_cast<uint32_t>(s->data.planeFirst), 0);
        }
    }
    if (s->vbo != VK_NULL_HANDLE && !s->data.tris.empty()) {
        const bool wire = view.wire && !s->data.edges.empty();
        pc.color[0] = 0.86f;
        pc.color[1] = 0.90f;
        pc.color[2] = 0.96f;
        pc.color[3] = 1.f;
        vkCmdBindPipeline(s->cmd, VK_PIPELINE_BIND_POINT_GRAPHICS,
                          wire ? s->pipeWire : s->pipeMesh);
        vkCmdPushConstants(s->cmd, s->layout,
                           VK_SHADER_STAGE_VERTEX_BIT | VK_SHADER_STAGE_FRAGMENT_BIT, 0,
                           sizeof(PushBlock), &pc);
        VkDeviceSize off = 0;
        vkCmdBindVertexBuffers(s->cmd, 0, 1, &s->vbo, &off);
        vkCmdBindIndexBuffer(s->cmd, wire ? s->iboEdge : s->iboTri, 0, VK_INDEX_TYPE_UINT32);
        if (wire) {
            vkCmdDrawIndexed(s->cmd, static_cast<uint32_t>(s->data.edges.size()), 1, 0, 0, 0);
        } else {
            // One indexed draw per part so each chunk binds its own base colour texture, a part
            // without one falls back to the white set and keeps its flat colour
            for (const model_mesh::Part &part : s->data.mesh.parts) {
                VkDescriptorSet set = s->whiteSet;
                if (part.tex >= 0 && static_cast<size_t>(part.tex) < s->texSets.size() &&
                    s->texSets[static_cast<size_t>(part.tex)] != VK_NULL_HANDLE) {
                    set = s->texSets[static_cast<size_t>(part.tex)];
                }
                if (set != VK_NULL_HANDLE) {
                    vkCmdBindDescriptorSets(s->cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, s->layout, 0,
                                            1, &set, 0, nullptr);
                }
                vkCmdDrawIndexed(s->cmd, part.count, 1, part.first, 0, 0);
            }
        }
    }
    vkCmdEndRenderPass(s->cmd);
    if (vkEndCommandBuffer(s->cmd) != VK_SUCCESS) return false;

    VkPipelineStageFlags waitStage = VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT;
    VkSubmitInfo si{};
    si.sType = VK_STRUCTURE_TYPE_SUBMIT_INFO;
    si.waitSemaphoreCount = 1;
    si.pWaitSemaphores = &s->semAvail;
    si.pWaitDstStageMask = &waitStage;
    si.commandBufferCount = 1;
    si.pCommandBuffers = &s->cmd;
    si.signalSemaphoreCount = 1;
    si.pSignalSemaphores = &s->semDone;
    vkResetFences(s->dev, 1, &s->fence);
    if (vkQueueSubmit(s->queue, 1, &si, s->fence) != VK_SUCCESS) {
        std::lock_guard<std::mutex> lk(s->errMu);
        s->vkErr = "Vulkan 提交失败";
        return false;
    }
    VkPresentInfoKHR pi{};
    pi.sType = VK_STRUCTURE_TYPE_PRESENT_INFO_KHR;
    pi.waitSemaphoreCount = 1;
    pi.pWaitSemaphores = &s->semDone;
    pi.swapchainCount = 1;
    pi.pSwapchains = &s->swapchain;
    pi.pImageIndices = &index;
    const VkResult pres = vkQueuePresentKHR(s->queue, &pi);
    if (pres == VK_ERROR_OUT_OF_DATE_KHR || pres == VK_SUBOPTIMAL_KHR) {
        s->recreate = true;
    } else if (pres != VK_SUCCESS) {
        std::lock_guard<std::mutex> lk(s->errMu);
        s->vkErr = "Vulkan 呈现失败";
        return false;
    }
    // Counted after a successful present so the rate reflects frames the surface showed
    s->frames.fetch_add(1, std::memory_order_relaxed);
    return true;
}

// Render loop of one attached surface, owns the frame loop until detach
void renderLoop(Scene *s) {
    while (s->running) {
        if (!drawFrame(s)) break;
        std::this_thread::sleep_for(std::chrono::milliseconds(kFrameMs));
    }
    s->running = false;
}

// Stops the render thread and drops every device object, the caller holds lifeMu
void stopLocked(Scene *s) {
    s->running = false;
    if (s->worker.joinable()) s->worker.join();
    if (s->dev != VK_NULL_HANDLE) {
        vkDeviceWaitIdle(s->dev);
        destroySwap(s);
        if (s->pipeMesh != VK_NULL_HANDLE) vkDestroyPipeline(s->dev, s->pipeMesh, nullptr);
        if (s->pipeWire != VK_NULL_HANDLE) vkDestroyPipeline(s->dev, s->pipeWire, nullptr);
        if (s->pipeHelp != VK_NULL_HANDLE) vkDestroyPipeline(s->dev, s->pipeHelp, nullptr);
        if (s->pipePlane != VK_NULL_HANDLE) vkDestroyPipeline(s->dev, s->pipePlane, nullptr);
        s->pipeMesh = s->pipeWire = s->pipeHelp = s->pipePlane = VK_NULL_HANDLE;
        if (s->layout != VK_NULL_HANDLE) vkDestroyPipelineLayout(s->dev, s->layout, nullptr);
        s->layout = VK_NULL_HANDLE;
        // Samplers and the descriptor pool go before the sets they back are dropped with the pool
        for (VkSampler &sampler : s->samplers) {
            if (sampler != VK_NULL_HANDLE) vkDestroySampler(s->dev, sampler, nullptr);
        }
        s->samplers.clear();
        s->texSets.clear();
        s->whiteSet = VK_NULL_HANDLE;
        if (s->descPool != VK_NULL_HANDLE) {
            vkDestroyDescriptorPool(s->dev, s->descPool, nullptr);
            s->descPool = VK_NULL_HANDLE;
        }
        if (s->setLayout != VK_NULL_HANDLE) {
            vkDestroyDescriptorSetLayout(s->dev, s->setLayout, nullptr);
            s->setLayout = VK_NULL_HANDLE;
        }
        destroyImage(s, s->whiteImage, s->whiteImageMem, s->whiteView);
        for (size_t i = 0; i < s->texImages.size(); i++) {
            VkImage img = s->texImages[i];
            VkDeviceMemory mem = s->texImageMems[i];
            VkImageView view = s->texViews[i];
            destroyImage(s, img, mem, view);
        }
        s->texImages.clear();
        s->texImageMems.clear();
        s->texViews.clear();
        if (s->renderPass != VK_NULL_HANDLE) vkDestroyRenderPass(s->dev, s->renderPass, nullptr);
        s->renderPass = VK_NULL_HANDLE;
        // The persistent vertex mapping goes before the memory it points at is freed
        if (s->vboMap != nullptr && s->vboMem != VK_NULL_HANDLE) {
            vkUnmapMemory(s->dev, s->vboMem);
            s->vboMap = nullptr;
        }
        destroyBuffer(s, s->vbo, s->vboMem);
        destroyBuffer(s, s->iboTri, s->iboTriMem);
        destroyBuffer(s, s->iboEdge, s->iboEdgeMem);
        destroyBuffer(s, s->vboHelp, s->vboHelpMem);
        if (s->semAvail != VK_NULL_HANDLE) vkDestroySemaphore(s->dev, s->semAvail, nullptr);
        if (s->semDone != VK_NULL_HANDLE) vkDestroySemaphore(s->dev, s->semDone, nullptr);
        if (s->fence != VK_NULL_HANDLE) vkDestroyFence(s->dev, s->fence, nullptr);
        s->semAvail = s->semDone = VK_NULL_HANDLE;
        s->fence = VK_NULL_HANDLE;
        if (s->cmdPool != VK_NULL_HANDLE) vkDestroyCommandPool(s->dev, s->cmdPool, nullptr);
        s->cmdPool = VK_NULL_HANDLE;
        vkDestroyDevice(s->dev, nullptr);
        s->dev = VK_NULL_HANDLE;
    }
    if (s->surface != VK_NULL_HANDLE && s->instance != VK_NULL_HANDLE) {
        vkDestroySurfaceKHR(s->instance, s->surface, nullptr);
        s->surface = VK_NULL_HANDLE;
    }
    if (s->instance != VK_NULL_HANDLE) {
        vkDestroyInstance(s->instance, nullptr);
        s->instance = VK_NULL_HANDLE;
    }
    s->phys = VK_NULL_HANDLE;
    // A resize racing the teardown must not ask the next frame loop for a rebuild
    s->recreate = false;
    // The reference taken at attach is dropped once the surface is gone
    if (s->win != nullptr) {
        ANativeWindow_release(s->win);
        s->win = nullptr;
    }
}

} // namespace

Scene *open(const std::string &path, int fov, int distPct, int gridDiv) {
    Scene *s = new Scene();
    if (!model_mesh::load(path, s->data.mesh, s->err)) {
        s->err = s->err.empty() ? "模型解码失败" : s->err;
        return s;
    }
    // The grid density is baked into the helper buffer, so it has to be known before the build.
    // The view carries the same value so the first frame does not rebuild it again.
    s->data.gridDiv = model_scene::normGridDiv(gridDiv);
    s->view.gridDiv = s->data.gridDiv;
    model_scene::build(s->data, fov, distPct);
    return s;
}

void close(Scene *s) {
    if (s == nullptr) return;
    detach(s);
    delete s;
}

bool attach(Scene *s, ANativeWindow *win, int width, int height, std::string &err) {
    if (s == nullptr) {
        err = "场景为空";
        return false;
    }
    if (win == nullptr) {
        err = "没有可用的绘制表面";
        return false;
    }
    if (!s->err.empty()) {
        err = s->err;
        return false;
    }
    // The surface callback may detach the same scene while this attach still builds the device
    std::lock_guard<std::mutex> life(s->lifeMu);
    if (s->dev != VK_NULL_HANDLE) return true;
    s->win = win;
    s->width = width;
    s->height = height;
    ANativeWindow_acquire(s->win);
    if (!createDevice(s, err)) {
        stopLocked(s);
        return false;
    }
    if (!createSwap(s, err)) {
        stopLocked(s);
        return false;
    }
    if (!createRenderPass(s, err)) {
        stopLocked(s);
        return false;
    }
    // The framebuffers hold the render pass handle, so they are built right after it
    if (!createFramebuffers(s, err)) {
        stopLocked(s);
        return false;
    }
    if (!createPipelines(s, err)) {
        stopLocked(s);
        return false;
    }
    if (!createGeometry(s, err)) {
        stopLocked(s);
        return false;
    }
    if (!createSync(s, err)) {
        stopLocked(s);
        return false;
    }
    // A fresh attach primes the frame clock again instead of measuring the gap since the last one
    s->lastFrame = std::chrono::steady_clock::time_point{};
    // running is atomic, the thread starts polling it as soon as it is spawned
    s->running = true;
    s->worker = std::thread(renderLoop, s);
    return true;
}

void detach(Scene *s) {
    if (s == nullptr) return;
    // Waits for an attach that is still building the device, so the driver never sees a device
    // destroyed from under a live swap chain creation
    std::lock_guard<std::mutex> life(s->lifeMu);
    stopLocked(s);
}

void resize(Scene *s, int width, int height) {
    if (s == nullptr || width <= 0 || height <= 0) return;
    // The two fields are atomic so the render thread can rebuild the swap chain lock free
    s->width = width;
    s->height = height;
    {
        std::lock_guard<std::mutex> lk(s->mu);
        s->dirty = true;
    }
    {
        // A resize that lands during detach must not leave a rebuild flag behind for the next run
        std::lock_guard<std::mutex> life(s->lifeMu);
        if (s->dev != VK_NULL_HANDLE && s->running) s->recreate = true;
    }
}

void orbit(Scene *s, float dx, float dy) {
    if (s == nullptr) return;
    std::lock_guard<std::mutex> lk(s->mu);
    s->view.yaw += dx * 0.01f;
    s->view.pitch += dy * 0.01f;
    if (s->view.pitch > 1.45f) s->view.pitch = 1.45f;
    if (s->view.pitch < -1.45f) s->view.pitch = -1.45f;
    s->dirty = true;
}

void zoom(Scene *s, float scale) {
    if (s == nullptr) return;
    std::lock_guard<std::mutex> lk(s->mu);
    s->view.zoomFactor *= scale;
    if (s->view.zoomFactor < 0.15f) s->view.zoomFactor = 0.15f;
    if (s->view.zoomFactor > 6.f) s->view.zoomFactor = 6.f;
    s->dirty = true;
}

void tools(Scene *s, bool grid, bool axes, bool plane, bool wire, bool clip, float clipPos,
           float explode, bool flat, int bgArgb, int gridDiv) {
    if (s == nullptr) return;
    std::lock_guard<std::mutex> lk(s->mu);
    s->view.grid = grid;
    s->view.axes = axes;
    s->view.plane = plane;
    s->view.wire = wire;
    s->view.clip = clip;
    s->view.clipPos = clipPos < 0.f ? 0.f : (clipPos > 1.f ? 1.f : clipPos);
    s->view.explode = explode < 0.f ? 0.f : (explode > 1.f ? 1.f : explode);
    s->view.flat = flat;
    s->view.bgArgb = bgArgb;
    // The render thread compares this against the divisions the helper buffer holds
    s->view.gridDiv = model_scene::normGridDiv(gridDiv);
    s->dirty = true;
}

void reset(Scene *s) {
    if (s == nullptr) return;
    std::lock_guard<std::mutex> lk(s->mu);
    s->view.yaw = 0.62f;
    s->view.pitch = 0.42f;
    s->view.zoomFactor = 1.f;
    s->dirty = true;
}

void anim(Scene *s, bool play, bool loopFlag, float seek) {
    if (s == nullptr) return;
    std::lock_guard<std::mutex> lk(s->mu);
    s->view.animPlay = play;
    s->view.animLoop = loopFlag;
    // A negative seek means none is pending, the frame pass consumes it once
    if (seek >= 0.f) s->view.animSeek = seek > 1.f ? 1.f : seek;
    s->dirty = true;
}

std::string animInfo(Scene *s) {
    if (s == nullptr) {
        return "{\"clips\":0,\"name\":\"\",\"duration\":0,\"time\":0,\"playing\":false}";
    }
    return model_scene::animJson(s->data);
}

std::string stats(Scene *s) {
    if (s == nullptr) return "{\"yaw\":0,\"pitch\":0,\"dist\":0,\"frames\":0}";
    model_scene::View v;
    {
        std::lock_guard<std::mutex> lk(s->mu);
        v = s->view;
    }
    return model_scene::viewJson(s->data, v, s->frames.load(std::memory_order_relaxed));
}
std::string info(Scene *s) {
    if (s == nullptr) return "{\"ok\":false,\"err\":\"场景为空\"}";
    std::string gl;
    std::string driverErr;
    {
        std::lock_guard<std::mutex> lk(s->mu);
        gl = s->running ? s->driver : "";
    }
    {
        std::lock_guard<std::mutex> lk(s->errMu);
        driverErr = s->vkErr;
    }
    const std::string err = s->err.empty() ? driverErr : s->err;
    std::string out = "{";
    out += "\"ok\":";
    out += err.empty() && !gl.empty() ? "true" : "false";
    out += ",\"engine\":\"" + s->engine + "\"";
    out += ",\"gl\":\"" + gl + "\"";
    out += ",\"tris\":" + std::to_string(s->data.mesh.triangles());
    out += ",\"parts\":" + std::to_string(s->data.mesh.parts.size());
    out += ",\"skipped\":" + std::to_string(s->data.mesh.skipped);
    // Decoded base colour textures, the same field the GLES tiers report
    out += ",\"texs\":" + std::to_string(s->data.mesh.textures.size());
    out += ",\"err\":\"" + err + "\"";
    out += "}";
    return out;
}

} // namespace model_vk