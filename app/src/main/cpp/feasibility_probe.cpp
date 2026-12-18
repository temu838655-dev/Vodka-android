// Feasibility probe for the VODKA-ANDROID research gate.
//
// Measures what a binary translator and a large guest address space need from the OS:
//   1. executable memory (map RW, write code, switch to RX, run it) as every JIT does,
//   2. how much virtual address space one process can reserve,
//   3. raw memory copy speed and scalar CPU speed (reference numbers only).
//
// It runs two ARM64 instructions that return 42. It loads no game and no foreign code.
// Output is a flat ASCII JSON document consumed by core/feasibility/FeasibilityModels.kt.

#include <jni.h>
#include <sys/mman.h>
#include <sys/resource.h>
#include <unistd.h>

#include <cerrno>
#include <chrono>
#include <cmath>
#include <cstddef>
#include <cstdint>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <initializer_list>
#include <string>
#include <utility>
#include <vector>

namespace {

constexpr int kProbeVersion = 1;
constexpr uint64_t kGiB = 1ULL << 30;

using Clock = std::chrono::steady_clock;

std::string Num(long long value) { return std::to_string(value); }

std::string Bool(bool value) { return value ? "true" : "false"; }

std::string Real(double value) {
  if (!std::isfinite(value)) return "0";
  char buffer[48];
  std::snprintf(buffer, sizeof(buffer), "%.3f", value);
  return buffer;
}

std::string Str(const char* text) {
  std::string out = "\"";
  const unsigned char* p = reinterpret_cast<const unsigned char*>(text != nullptr ? text : "");
  for (; *p != 0; ++p) {
    const unsigned char c = *p;
    if (c == '"' || c == '\\') {
      out.push_back('\\');
      out.push_back(static_cast<char>(c));
    } else if (c < 0x20 || c > 0x7E) {
      out.push_back('?');
    } else {
      out.push_back(static_cast<char>(c));
    }
  }
  out.push_back('"');
  return out;
}

std::string Obj(std::initializer_list<std::pair<const char*, std::string>> fields) {
  std::string out = "{";
  bool first = true;
  for (const auto& field : fields) {
    if (!first) out.push_back(',');
    first = false;
    out.push_back('"');
    out += field.first;
    out += "\":";
    out += field.second;
  }
  out.push_back('}');
  return out;
}

std::string Arr(const std::vector<std::string>& items) {
  std::string out = "[";
  for (size_t i = 0; i < items.size(); ++i) {
    if (i != 0) out.push_back(',');
    out += items[i];
  }
  out.push_back(']');
  return out;
}

// ---------------------------------------------------------------------------------------------
// 1. Executable memory

struct ExecResult {
  bool supported_arch = true;
  bool mmap_rw = false;
  int mmap_rw_errno = 0;
  bool mprotect_rx = false;
  int mprotect_rx_errno = 0;
  bool executed = false;
  int return_value = 0;
  bool rwx_mapped = false;
  int rwx_errno = 0;
};

#if defined(__aarch64__)
constexpr uint32_t kMovW0Imm42 = 0x52800540;  // mov w0, #42
constexpr uint32_t kRet = 0xD65F03C0;         // ret
#endif

ExecResult TestExecutableMemory(size_t page) {
  ExecResult result;
#if defined(__aarch64__)
  void* mem = mmap(nullptr, page, PROT_READ | PROT_WRITE, MAP_PRIVATE | MAP_ANONYMOUS, -1, 0);
  if (mem == MAP_FAILED) {
    result.mmap_rw_errno = errno;
  } else {
    result.mmap_rw = true;
    const uint32_t code[2] = {kMovW0Imm42, kRet};
    std::memcpy(mem, code, sizeof(code));
    if (mprotect(mem, page, PROT_READ | PROT_EXEC) != 0) {
      result.mprotect_rx_errno = errno;
    } else {
      result.mprotect_rx = true;
      char* begin = static_cast<char*>(mem);
      __builtin___clear_cache(begin, begin + sizeof(code));
      using Function = int (*)();
      Function function = reinterpret_cast<Function>(mem);
      result.return_value = function();
      result.executed = true;
    }
    munmap(mem, page);
  }

  void* rwx = mmap(nullptr, page, PROT_READ | PROT_WRITE | PROT_EXEC, MAP_PRIVATE | MAP_ANONYMOUS, -1, 0);
  if (rwx == MAP_FAILED) {
    result.rwx_errno = errno;
  } else {
    result.rwx_mapped = true;
    munmap(rwx, page);
  }
#else
  result.supported_arch = false;
  static_cast<void>(page);
#endif
  return result;
}

std::string ExecJson(const ExecResult& r) {
  return Obj({
      {"supportedArch", Bool(r.supported_arch)},
      {"mmapRw", Bool(r.mmap_rw)},
      {"mmapRwErrno", Num(r.mmap_rw_errno)},
      {"mprotectRx", Bool(r.mprotect_rx)},
      {"mprotectRxErrno", Num(r.mprotect_rx_errno)},
      {"executed", Bool(r.executed)},
      {"returnValue", Num(r.return_value)},
      {"rwxMapped", Bool(r.rwx_mapped)},
      {"rwxErrno", Num(r.rwx_errno)},
  });
}

// ---------------------------------------------------------------------------------------------
// 2. Address space

std::string AddressSpaceJson() {
  static const int kSizesGiB[] = {1, 2, 4, 8, 16, 32, 64, 128, 256};

  long long rlimit_bytes = -1;
  struct rlimit limit;
  if (getrlimit(RLIMIT_AS, &limit) == 0 && limit.rlim_cur != RLIM_INFINITY) {
    rlimit_bytes = static_cast<long long>(limit.rlim_cur);
  }

  std::vector<std::string> attempts;
  int largest_ok = 0;
  for (int gib : kSizesGiB) {
    bool ok = false;
    if (sizeof(size_t) >= 8) {
      const size_t bytes = static_cast<size_t>(gib) * static_cast<size_t>(kGiB);
      void* region = mmap(nullptr, bytes, PROT_NONE, MAP_PRIVATE | MAP_ANONYMOUS | MAP_NORESERVE, -1, 0);
      if (region != MAP_FAILED) {
        ok = true;
        munmap(region, bytes);
      }
    }
    if (ok && gib > largest_ok) largest_ok = gib;
    attempts.push_back(Obj({{"gib", Num(gib)}, {"ok", Bool(ok)}}));
  }

  return Obj({
      {"rlimitAsBytes", Num(rlimit_bytes)},
      {"attempts", Arr(attempts)},
      {"largestOkGiB", Num(largest_ok)},
  });
}

// ---------------------------------------------------------------------------------------------
// 3. Reference numbers

std::string MemcpyJson() {
  constexpr size_t kBytes = 16u * 1024u * 1024u;
  constexpr int kPasses = 16;

  uint8_t* src = static_cast<uint8_t*>(std::malloc(kBytes));
  uint8_t* dst = static_cast<uint8_t*>(std::malloc(kBytes));
  if (src == nullptr || dst == nullptr) {
    std::free(src);
    std::free(dst);
    return Obj({{"ok", Bool(false)}, {"bufferBytes", Num(0)}, {"passes", Num(0)}, {"mibPerSec", Real(0)}});
  }
  std::memset(src, 0x5A, kBytes);
  std::memset(dst, 0, kBytes);

  const Clock::time_point start = Clock::now();
  for (int pass = 0; pass < kPasses; ++pass) {
    src[pass] = static_cast<uint8_t>(src[pass] + 1);
    std::memcpy(dst, src, kBytes);
    __asm__ __volatile__("" ::: "memory");
  }
  const Clock::time_point end = Clock::now();

  volatile uint8_t sink = dst[kBytes / 2];
  static_cast<void>(sink);
  std::free(src);
  std::free(dst);

  const double seconds = std::chrono::duration<double>(end - start).count();
  const double mib = static_cast<double>(kBytes) / (1024.0 * 1024.0) * kPasses;
  const bool ok = seconds > 0.0;
  return Obj({
      {"ok", Bool(ok)},
      {"bufferBytes", Num(static_cast<long long>(kBytes))},
      {"passes", Num(kPasses)},
      {"mibPerSec", Real(ok ? mib / seconds : 0.0)},
  });
}

std::string ScalarJson() {
  constexpr uint64_t kIterations = 100000000ULL;
  uint64_t x = 88172645463325252ULL;
  uint64_t sum = 0;

  const Clock::time_point start = Clock::now();
  for (uint64_t i = 0; i < kIterations; ++i) {
    x ^= x << 13;
    x ^= x >> 7;
    x ^= x << 17;
    sum += x;
  }
  const Clock::time_point end = Clock::now();

  const double millis = std::chrono::duration<double, std::milli>(end - start).count();
  return Obj({
      {"iterations", Num(static_cast<long long>(kIterations))},
      {"millis", Real(millis)},
      {"checksum", Num(static_cast<long long>(sum & 0x7FFFFFFFULL))},
  });
}

std::string Run() {
  long page_value = sysconf(_SC_PAGESIZE);
  const size_t page = page_value > 0 ? static_cast<size_t>(page_value) : 4096u;

#if defined(__aarch64__)
  const char* arch = "arm64";
#else
  const char* arch = "other";
#endif

  return Obj({
      {"probeVersion", Num(kProbeVersion)},
      {"status", Str("ok")},
      {"arch", Str(arch)},
      {"pageSizeBytes", Num(static_cast<long long>(page))},
      {"execMemory", ExecJson(TestExecutableMemory(page))},
      {"addressSpace", AddressSpaceJson()},
      {"memcpy", MemcpyJson()},
      {"scalar", ScalarJson()},
  });
}

}  // namespace

extern "C" JNIEXPORT jstring JNICALL
Java_com_vodka_android_core_feasibility_NativeFeasibility_runChecks(JNIEnv* env, jclass /* clazz */) {
  std::string json;
  try {
    json = Run();
  } catch (...) {
    json = "{\"probeVersion\":1,\"status\":\"error\",\"error\":\"native exception\"}";
  }
  return env->NewStringUTF(json.c_str());
}
