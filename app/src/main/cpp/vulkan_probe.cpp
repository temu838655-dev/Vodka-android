// Vulkan capability probe for VODKA-ANDROID.
//
// Loads libvulkan.so at runtime (dlopen), so the app still starts on devices
// without Vulkan. Reads capabilities only: no surface, no device creation,
// no rendering. Returns one JSON document (ASCII only) to the Kotlin layer.

#define VK_NO_PROTOTYPES
#include <vulkan/vulkan.h>

#include <dlfcn.h>
#include <jni.h>

#include <algorithm>
#include <cmath>
#include <cstdint>
#include <cstdio>
#include <cstring>
#include <string>
#include <vector>

namespace {

constexpr int kProbeVersion = 1;

// Minimal streaming JSON writer. Strings are forced to printable ASCII so the
// result is always valid input for NewStringUTF.
class JsonWriter {
 public:
  void BeginObject() {
    BeforeValue();
    out_.push_back('{');
    first_.push_back(1);
  }
  void EndObject() {
    out_.push_back('}');
    first_.pop_back();
  }
  void BeginArray() {
    BeforeValue();
    out_.push_back('[');
    first_.push_back(1);
  }
  void EndArray() {
    out_.push_back(']');
    first_.pop_back();
  }
  void Key(const char* key) {
    if (!first_.back()) out_.push_back(',');
    first_.back() = 0;
    AppendString(key);
    out_.push_back(':');
    after_key_ = true;
  }
  void Str(const char* value) {
    BeforeValue();
    AppendString(value);
  }
  void U64(uint64_t value) {
    BeforeValue();
    out_ += std::to_string(value);
  }
  void Flag(bool value) {
    BeforeValue();
    out_ += value ? "true" : "false";
  }
  void Nul() {
    BeforeValue();
    out_ += "null";
  }
  void Real(double value) {
    BeforeValue();
    if (!std::isfinite(value)) {
      out_ += "null";
      return;
    }
    char buffer[48];
    std::snprintf(buffer, sizeof(buffer), "%.9g", value);
    out_ += buffer;
  }

  void KeyStr(const char* key, const char* value) {
    Key(key);
    Str(value);
  }
  void KeyU64(const char* key, uint64_t value) {
    Key(key);
    U64(value);
  }
  void KeyFlag(const char* key, bool value) {
    Key(key);
    Flag(value);
  }
  void KeyReal(const char* key, double value) {
    Key(key);
    Real(value);
  }
  void KeyRealIfFinite(const char* key, double value) {
    if (!std::isfinite(value)) return;
    KeyReal(key, value);
  }

  const std::string& str() const { return out_; }

 private:
  void BeforeValue() {
    if (after_key_) {
      after_key_ = false;
      return;
    }
    if (!first_.empty()) {
      if (!first_.back()) out_.push_back(',');
      first_.back() = 0;
    }
  }

  void AppendString(const char* text) {
    out_.push_back('"');
    const unsigned char* p = reinterpret_cast<const unsigned char*>(text != nullptr ? text : "");
    for (; *p != 0; ++p) {
      switch (*p) {
        case '"':
          out_ += "\\\"";
          break;
        case '\\':
          out_ += "\\\\";
          break;
        default:
          if (*p < 0x20) {
            out_.push_back(' ');
          } else if (*p >= 0x7f) {
            out_.push_back('?');
          } else {
            out_.push_back(static_cast<char>(*p));
          }
      }
    }
    out_.push_back('"');
  }

  std::string out_;
  std::vector<char> first_;
  bool after_key_ = false;
};

struct VulkanApi {
  void* library = nullptr;
  PFN_vkGetInstanceProcAddr get_instance_proc_addr = nullptr;
  PFN_vkEnumerateInstanceVersion enumerate_instance_version = nullptr;
  PFN_vkEnumerateInstanceExtensionProperties enumerate_instance_extensions = nullptr;
  PFN_vkCreateInstance create_instance = nullptr;
  PFN_vkDestroyInstance destroy_instance = nullptr;
  PFN_vkEnumeratePhysicalDevices enumerate_physical_devices = nullptr;
  PFN_vkGetPhysicalDeviceProperties get_properties = nullptr;
  PFN_vkGetPhysicalDeviceProperties2 get_properties2 = nullptr;
  PFN_vkGetPhysicalDeviceFeatures get_features = nullptr;
  PFN_vkGetPhysicalDeviceFeatures2 get_features2 = nullptr;
  PFN_vkGetPhysicalDeviceMemoryProperties get_memory_properties = nullptr;
  PFN_vkGetPhysicalDeviceQueueFamilyProperties get_queue_families = nullptr;
  PFN_vkEnumerateDeviceExtensionProperties enumerate_device_extensions = nullptr;
};

template <typename T>
T LoadProc(PFN_vkGetInstanceProcAddr loader, VkInstance instance, const char* name) {
  return reinterpret_cast<T>(loader(instance, name));
}

struct InstanceGuard {
  const VulkanApi& api;
  VkInstance instance;
  ~InstanceGuard() {
    if (instance != VK_NULL_HANDLE && api.destroy_instance != nullptr) {
      api.destroy_instance(instance, nullptr);
    }
  }
};

std::string StatusJson(const char* status, const char* error) {
  JsonWriter w;
  w.BeginObject();
  w.KeyU64("probeVersion", kProbeVersion);
  w.KeyStr("status", status);
  w.KeyStr("error", error);
  w.EndObject();
  return w.str();
}

uint32_t PickInstanceApiVersion(uint32_t supported) {
  if (supported >= VK_API_VERSION_1_3) return VK_API_VERSION_1_3;
  if (supported >= VK_API_VERSION_1_2) return VK_API_VERSION_1_2;
  if (supported >= VK_API_VERSION_1_1) return VK_API_VERSION_1_1;
  return VK_API_VERSION_1_0;
}

void WriteExtensionNames(JsonWriter& w, std::vector<VkExtensionProperties>& props) {
  std::vector<std::string> names;
  names.reserve(props.size());
  for (const VkExtensionProperties& p : props) {
    names.emplace_back(p.extensionName);
  }
  std::sort(names.begin(), names.end());
  w.BeginArray();
  for (const std::string& name : names) {
    w.Str(name.c_str());
  }
  w.EndArray();
}

void WriteInstanceExtensions(JsonWriter& w, const VulkanApi& api) {
  std::vector<VkExtensionProperties> props;
  uint32_t count = 0;
  if (api.enumerate_instance_extensions != nullptr &&
      api.enumerate_instance_extensions(nullptr, &count, nullptr) == VK_SUCCESS && count > 0) {
    props.resize(count);
    VkResult result = api.enumerate_instance_extensions(nullptr, &count, props.data());
    if (result == VK_SUCCESS || result == VK_INCOMPLETE) {
      props.resize(count);
    } else {
      props.clear();
    }
  }
  WriteExtensionNames(w, props);
}

void WriteDeviceExtensions(JsonWriter& w, const VulkanApi& api, VkPhysicalDevice device) {
  std::vector<VkExtensionProperties> props;
  uint32_t count = 0;
  if (api.enumerate_device_extensions != nullptr &&
      api.enumerate_device_extensions(device, nullptr, &count, nullptr) == VK_SUCCESS && count > 0) {
    props.resize(count);
    VkResult result = api.enumerate_device_extensions(device, nullptr, &count, props.data());
    if (result == VK_SUCCESS || result == VK_INCOMPLETE) {
      props.resize(count);
    } else {
      props.clear();
    }
  }
  WriteExtensionNames(w, props);
}

#define LIMIT(name) w.KeyRealIfFinite(#name, static_cast<double>(limits.name))

void WriteLimits(JsonWriter& w, const VkPhysicalDeviceLimits& limits) {
  w.BeginObject();
  LIMIT(maxImageDimension2D);
  LIMIT(maxImageDimension3D);
  LIMIT(maxImageArrayLayers);
  LIMIT(maxUniformBufferRange);
  LIMIT(maxStorageBufferRange);
  LIMIT(maxPushConstantsSize);
  LIMIT(maxMemoryAllocationCount);
  LIMIT(maxBoundDescriptorSets);
  LIMIT(maxPerStageDescriptorSamplers);
  LIMIT(maxPerStageDescriptorUniformBuffers);
  LIMIT(maxPerStageDescriptorStorageBuffers);
  LIMIT(maxPerStageDescriptorSampledImages);
  LIMIT(maxPerStageDescriptorStorageImages);
  LIMIT(maxPerStageResources);
  LIMIT(maxVertexInputAttributes);
  LIMIT(maxColorAttachments);
  LIMIT(maxComputeSharedMemorySize);
  LIMIT(maxComputeWorkGroupInvocations);
  LIMIT(maxFramebufferWidth);
  LIMIT(maxFramebufferHeight);
  LIMIT(maxSamplerAnisotropy);
  LIMIT(maxViewports);
  LIMIT(maxTexelBufferElements);
  LIMIT(timestampPeriod);
  LIMIT(minUniformBufferOffsetAlignment);
  LIMIT(minStorageBufferOffsetAlignment);
  LIMIT(nonCoherentAtomSize);
  w.EndObject();
}

#undef LIMIT

#define CORE_FEATURE(name) w.KeyFlag("core." #name, core.name == VK_TRUE)
#define V11_FEATURE(name) w.KeyFlag("v11." #name, f11.name == VK_TRUE)
#define V12_FEATURE(name) w.KeyFlag("v12." #name, f12.name == VK_TRUE)
#define V13_FEATURE(name) w.KeyFlag("v13." #name, f13.name == VK_TRUE)

void WriteCoreFeatures(JsonWriter& w, const VkPhysicalDeviceFeatures& core) {
  CORE_FEATURE(independentBlend);
  CORE_FEATURE(geometryShader);
  CORE_FEATURE(tessellationShader);
  CORE_FEATURE(sampleRateShading);
  CORE_FEATURE(dualSrcBlend);
  CORE_FEATURE(logicOp);
  CORE_FEATURE(multiDrawIndirect);
  CORE_FEATURE(drawIndirectFirstInstance);
  CORE_FEATURE(depthClamp);
  CORE_FEATURE(depthBiasClamp);
  CORE_FEATURE(fillModeNonSolid);
  CORE_FEATURE(depthBounds);
  CORE_FEATURE(wideLines);
  CORE_FEATURE(largePoints);
  CORE_FEATURE(multiViewport);
  CORE_FEATURE(samplerAnisotropy);
  CORE_FEATURE(textureCompressionETC2);
  CORE_FEATURE(textureCompressionASTC_LDR);
  CORE_FEATURE(textureCompressionBC);
  CORE_FEATURE(occlusionQueryPrecise);
  CORE_FEATURE(pipelineStatisticsQuery);
  CORE_FEATURE(vertexPipelineStoresAndAtomics);
  CORE_FEATURE(fragmentStoresAndAtomics);
  CORE_FEATURE(shaderStorageImageExtendedFormats);
  CORE_FEATURE(shaderStorageImageReadWithoutFormat);
  CORE_FEATURE(shaderStorageImageWriteWithoutFormat);
  CORE_FEATURE(shaderClipDistance);
  CORE_FEATURE(shaderCullDistance);
  CORE_FEATURE(shaderFloat64);
  CORE_FEATURE(shaderInt64);
  CORE_FEATURE(shaderInt16);
  CORE_FEATURE(fullDrawIndexUint32);
  CORE_FEATURE(imageCubeArray);
  CORE_FEATURE(sparseBinding);
  CORE_FEATURE(sparseResidencyBuffer);
  CORE_FEATURE(sparseResidencyImage2D);
}

void WriteV11Features(JsonWriter& w, const VkPhysicalDeviceVulkan11Features& f11) {
  V11_FEATURE(multiview);
  V11_FEATURE(shaderDrawParameters);
  V11_FEATURE(storageBuffer16BitAccess);
  V11_FEATURE(uniformAndStorageBuffer16BitAccess);
  V11_FEATURE(samplerYcbcrConversion);
  V11_FEATURE(protectedMemory);
  V11_FEATURE(variablePointers);
}

void WriteV12Features(JsonWriter& w, const VkPhysicalDeviceVulkan12Features& f12) {
  V12_FEATURE(samplerMirrorClampToEdge);
  V12_FEATURE(drawIndirectCount);
  V12_FEATURE(storageBuffer8BitAccess);
  V12_FEATURE(shaderBufferInt64Atomics);
  V12_FEATURE(shaderSharedInt64Atomics);
  V12_FEATURE(shaderFloat16);
  V12_FEATURE(shaderInt8);
  V12_FEATURE(descriptorIndexing);
  V12_FEATURE(shaderSampledImageArrayNonUniformIndexing);
  V12_FEATURE(shaderStorageBufferArrayNonUniformIndexing);
  V12_FEATURE(descriptorBindingPartiallyBound);
  V12_FEATURE(descriptorBindingVariableDescriptorCount);
  V12_FEATURE(runtimeDescriptorArray);
  V12_FEATURE(samplerFilterMinmax);
  V12_FEATURE(scalarBlockLayout);
  V12_FEATURE(uniformBufferStandardLayout);
  V12_FEATURE(shaderSubgroupExtendedTypes);
  V12_FEATURE(separateDepthStencilLayouts);
  V12_FEATURE(hostQueryReset);
  V12_FEATURE(timelineSemaphore);
  V12_FEATURE(bufferDeviceAddress);
  V12_FEATURE(vulkanMemoryModel);
  V12_FEATURE(vulkanMemoryModelDeviceScope);
  V12_FEATURE(shaderOutputViewportIndex);
  V12_FEATURE(shaderOutputLayer);
  V12_FEATURE(subgroupBroadcastDynamicId);
}

void WriteV13Features(JsonWriter& w, const VkPhysicalDeviceVulkan13Features& f13) {
  V13_FEATURE(robustImageAccess);
  V13_FEATURE(pipelineCreationCacheControl);
  V13_FEATURE(privateData);
  V13_FEATURE(shaderDemoteToHelperInvocation);
  V13_FEATURE(shaderTerminateInvocation);
  V13_FEATURE(subgroupSizeControl);
  V13_FEATURE(computeFullSubgroups);
  V13_FEATURE(synchronization2);
  V13_FEATURE(textureCompressionASTC_HDR);
  V13_FEATURE(shaderZeroInitializeWorkgroupMemory);
  V13_FEATURE(dynamicRendering);
  V13_FEATURE(shaderIntegerDotProduct);
  V13_FEATURE(maintenance4);
}

#undef CORE_FEATURE
#undef V11_FEATURE
#undef V12_FEATURE
#undef V13_FEATURE

void WriteFeatures(JsonWriter& w, const VulkanApi& api, VkPhysicalDevice device, uint32_t effective_version) {
  w.BeginObject();
  const bool use_features2 = effective_version >= VK_API_VERSION_1_2 && api.get_features2 != nullptr;
  if (use_features2) {
    VkPhysicalDeviceVulkan11Features f11{};
    f11.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VULKAN_1_1_FEATURES;
    VkPhysicalDeviceVulkan12Features f12{};
    f12.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VULKAN_1_2_FEATURES;
    VkPhysicalDeviceVulkan13Features f13{};
    f13.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VULKAN_1_3_FEATURES;

    VkPhysicalDeviceFeatures2 features2{};
    features2.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_FEATURES_2;
    features2.pNext = &f11;
    f11.pNext = &f12;
    const bool has_13 = effective_version >= VK_API_VERSION_1_3;
    if (has_13) f12.pNext = &f13;

    api.get_features2(device, &features2);
    WriteCoreFeatures(w, features2.features);
    WriteV11Features(w, f11);
    WriteV12Features(w, f12);
    if (has_13) WriteV13Features(w, f13);
  } else if (api.get_features != nullptr) {
    VkPhysicalDeviceFeatures core{};
    api.get_features(device, &core);
    WriteCoreFeatures(w, core);
  }
  w.EndObject();
}

void WriteMemory(JsonWriter& w, const VulkanApi& api, VkPhysicalDevice device) {
  VkPhysicalDeviceMemoryProperties memory{};
  if (api.get_memory_properties != nullptr) {
    api.get_memory_properties(device, &memory);
  }
  w.Key("memoryHeaps");
  w.BeginArray();
  for (uint32_t i = 0; i < memory.memoryHeapCount && i < VK_MAX_MEMORY_HEAPS; ++i) {
    w.BeginObject();
    w.KeyU64("sizeBytes", static_cast<uint64_t>(memory.memoryHeaps[i].size));
    w.KeyFlag("deviceLocal", (memory.memoryHeaps[i].flags & VK_MEMORY_HEAP_DEVICE_LOCAL_BIT) != 0);
    w.EndObject();
  }
  w.EndArray();
  w.KeyU64("memoryTypeCount", memory.memoryTypeCount);
}

void WriteQueues(JsonWriter& w, const VulkanApi& api, VkPhysicalDevice device) {
  std::vector<VkQueueFamilyProperties> families;
  uint32_t count = 0;
  if (api.get_queue_families != nullptr) {
    api.get_queue_families(device, &count, nullptr);
    if (count > 0) {
      families.resize(count);
      api.get_queue_families(device, &count, families.data());
      families.resize(count);
    }
  }
  w.Key("queueFamilies");
  w.BeginArray();
  for (const VkQueueFamilyProperties& family : families) {
    w.BeginObject();
    w.KeyU64("queueCount", family.queueCount);
    w.KeyFlag("graphics", (family.queueFlags & VK_QUEUE_GRAPHICS_BIT) != 0);
    w.KeyFlag("compute", (family.queueFlags & VK_QUEUE_COMPUTE_BIT) != 0);
    w.KeyFlag("transfer", (family.queueFlags & VK_QUEUE_TRANSFER_BIT) != 0);
    w.KeyFlag("sparseBinding", (family.queueFlags & VK_QUEUE_SPARSE_BINDING_BIT) != 0);
    w.EndObject();
  }
  w.EndArray();
}

void WriteDevice(JsonWriter& w, const VulkanApi& api, VkPhysicalDevice device, uint32_t requested_version) {
  VkPhysicalDeviceProperties props{};
  api.get_properties(device, &props);
  const uint32_t effective_version = std::min(props.apiVersion, requested_version);

  bool has_driver = false;
  VkPhysicalDeviceDriverProperties driver{};
  if (effective_version >= VK_API_VERSION_1_2 && api.get_properties2 != nullptr) {
    driver.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_DRIVER_PROPERTIES;
    VkPhysicalDeviceProperties2 props2{};
    props2.sType = VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_PROPERTIES_2;
    props2.pNext = &driver;
    api.get_properties2(device, &props2);
    has_driver = true;
  }

  w.BeginObject();
  w.KeyStr("name", props.deviceName);
  w.KeyU64("deviceType", static_cast<uint64_t>(props.deviceType));
  w.KeyU64("vendorId", props.vendorID);
  w.KeyU64("deviceId", props.deviceID);
  w.KeyU64("apiVersion", props.apiVersion);
  w.KeyU64("driverVersion", props.driverVersion);
  if (has_driver) {
    w.KeyStr("driverName", driver.driverName);
    w.KeyStr("driverInfo", driver.driverInfo);
    char conformance[40];
    std::snprintf(conformance, sizeof(conformance), "%u.%u.%u.%u",
                  static_cast<unsigned>(driver.conformanceVersion.major),
                  static_cast<unsigned>(driver.conformanceVersion.minor),
                  static_cast<unsigned>(driver.conformanceVersion.subminor),
                  static_cast<unsigned>(driver.conformanceVersion.patch));
    w.KeyStr("conformanceVersion", conformance);
  }
  w.Key("limits");
  WriteLimits(w, props.limits);
  w.Key("features");
  WriteFeatures(w, api, device, effective_version);
  w.Key("extensions");
  WriteDeviceExtensions(w, api, device);
  WriteMemory(w, api, device);
  WriteQueues(w, api, device);
  w.EndObject();
}

std::string RunProbe() {
  VulkanApi api;
  api.library = dlopen("libvulkan.so", RTLD_NOW | RTLD_LOCAL);
  if (api.library == nullptr) {
    return StatusJson("unavailable", "libvulkan.so could not be loaded");
  }
  api.get_instance_proc_addr =
      reinterpret_cast<PFN_vkGetInstanceProcAddr>(dlsym(api.library, "vkGetInstanceProcAddr"));
  if (api.get_instance_proc_addr == nullptr) {
    return StatusJson("error", "vkGetInstanceProcAddr not found in libvulkan.so");
  }
  const PFN_vkGetInstanceProcAddr loader = api.get_instance_proc_addr;

  api.enumerate_instance_version =
      LoadProc<PFN_vkEnumerateInstanceVersion>(loader, VK_NULL_HANDLE, "vkEnumerateInstanceVersion");
  api.enumerate_instance_extensions = LoadProc<PFN_vkEnumerateInstanceExtensionProperties>(
      loader, VK_NULL_HANDLE, "vkEnumerateInstanceExtensionProperties");
  api.create_instance = LoadProc<PFN_vkCreateInstance>(loader, VK_NULL_HANDLE, "vkCreateInstance");
  if (api.create_instance == nullptr) {
    return StatusJson("error", "vkCreateInstance not found");
  }

  uint32_t supported_version = VK_API_VERSION_1_0;
  if (api.enumerate_instance_version != nullptr) {
    uint32_t value = 0;
    if (api.enumerate_instance_version(&value) == VK_SUCCESS) supported_version = value;
  }
  const uint32_t requested_version = PickInstanceApiVersion(supported_version);

  VkApplicationInfo app_info{};
  app_info.sType = VK_STRUCTURE_TYPE_APPLICATION_INFO;
  app_info.pApplicationName = "vodka-android-probe";
  app_info.applicationVersion = 1;
  app_info.pEngineName = "none";
  app_info.engineVersion = 1;
  app_info.apiVersion = requested_version;

  VkInstanceCreateInfo create_info{};
  create_info.sType = VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO;
  create_info.pApplicationInfo = &app_info;

  VkInstance instance = VK_NULL_HANDLE;
  const VkResult create_result = api.create_instance(&create_info, nullptr, &instance);
  if (create_result != VK_SUCCESS || instance == VK_NULL_HANDLE) {
    char message[64];
    std::snprintf(message, sizeof(message), "vkCreateInstance failed: %d", static_cast<int>(create_result));
    return StatusJson("unavailable", message);
  }

  api.destroy_instance = LoadProc<PFN_vkDestroyInstance>(loader, instance, "vkDestroyInstance");
  InstanceGuard guard{api, instance};

  api.enumerate_physical_devices =
      LoadProc<PFN_vkEnumeratePhysicalDevices>(loader, instance, "vkEnumeratePhysicalDevices");
  api.get_properties =
      LoadProc<PFN_vkGetPhysicalDeviceProperties>(loader, instance, "vkGetPhysicalDeviceProperties");
  api.get_properties2 =
      LoadProc<PFN_vkGetPhysicalDeviceProperties2>(loader, instance, "vkGetPhysicalDeviceProperties2");
  api.get_features = LoadProc<PFN_vkGetPhysicalDeviceFeatures>(loader, instance, "vkGetPhysicalDeviceFeatures");
  api.get_features2 =
      LoadProc<PFN_vkGetPhysicalDeviceFeatures2>(loader, instance, "vkGetPhysicalDeviceFeatures2");
  api.get_memory_properties = LoadProc<PFN_vkGetPhysicalDeviceMemoryProperties>(
      loader, instance, "vkGetPhysicalDeviceMemoryProperties");
  api.get_queue_families = LoadProc<PFN_vkGetPhysicalDeviceQueueFamilyProperties>(
      loader, instance, "vkGetPhysicalDeviceQueueFamilyProperties");
  api.enumerate_device_extensions = LoadProc<PFN_vkEnumerateDeviceExtensionProperties>(
      loader, instance, "vkEnumerateDeviceExtensionProperties");

  if (api.enumerate_physical_devices == nullptr || api.get_properties == nullptr) {
    return StatusJson("error", "required physical device functions not found");
  }

  uint32_t device_count = 0;
  if (api.enumerate_physical_devices(instance, &device_count, nullptr) != VK_SUCCESS || device_count == 0) {
    return StatusJson("unavailable", "no Vulkan physical devices reported");
  }
  std::vector<VkPhysicalDevice> devices(device_count);
  const VkResult enum_result = api.enumerate_physical_devices(instance, &device_count, devices.data());
  if (enum_result != VK_SUCCESS && enum_result != VK_INCOMPLETE) {
    return StatusJson("error", "vkEnumeratePhysicalDevices failed");
  }
  devices.resize(device_count);

  JsonWriter w;
  w.BeginObject();
  w.KeyU64("probeVersion", kProbeVersion);
  w.KeyStr("status", "ok");
  w.Key("error");
  w.Nul();
  w.KeyU64("instanceVersion", supported_version);
  w.Key("instanceExtensions");
  WriteInstanceExtensions(w, api);
  w.Key("devices");
  w.BeginArray();
  for (VkPhysicalDevice device : devices) {
    WriteDevice(w, api, device, requested_version);
  }
  w.EndArray();
  w.EndObject();
  return w.str();
}

}  // namespace

extern "C" JNIEXPORT jstring JNICALL
Java_com_vodka_android_core_hwprobe_NativeVulkan_probe(JNIEnv* env, jclass /* clazz */) {
  std::string json;
  try {
    json = RunProbe();
  } catch (...) {
    json = StatusJson("error", "native exception while probing Vulkan");
  }
  return env->NewStringUTF(json.c_str());
}
