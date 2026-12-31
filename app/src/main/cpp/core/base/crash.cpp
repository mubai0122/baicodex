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
#include "core/base/crash.h"

#include <dlfcn.h>
#include <dirent.h>
#include <fcntl.h>
#include <signal.h>
#include <sys/stat.h>
#include <sys/time.h>
#include <unistd.h>
#include <ucontext.h>
#include <unwind.h>

#include <atomic>
#include <cerrno>
#include <cstring>
#include <string>

// Native crash writer shared by the C++ and the Rust halves of libbaicodex.so. The handler runs on
// the crashing thread with an arbitrary stack, so it never allocates, never takes a lock and only
// calls raw syscalls: the report body and every path live in static buffers reserved at install.
// The snapshot layout matches the Kotlin writer, one timestamped directory holding crash.txt with
// three kept, so the crash dialog picks a native fault up on the next launch.

namespace bai::crash {

namespace {

// Longest snapshot body, a truncation still leaves the signal line and a few frames
constexpr size_t kMaxBody = 24 * 1024;
// Longest detail line, a Rust panic message is cut here instead of on the whole body
constexpr size_t kMaxDetail = 512;
// Deepest frame list the unwinder collects, enough to reach the Java frames
constexpr int kMaxFrames = 48;
// Snapshot directories kept on disk, mirrors CrashReport.KEEP
constexpr int kKeep = 3;
// Alternate signal stack, so a stack overflow still has room to run the handler
constexpr size_t kAltStack = 128 * 1024;
// Path scratch size, the root plus a timestamped name
constexpr size_t kMaxPath = 1024;
// Signal numbers worth a snapshot, a normal exit must not be captured
const int kFatal[] = {SIGSEGV, SIGABRT, SIGFPE, SIGILL, SIGBUS, SIGTRAP};
// Number of signals above, the previous action table has one slot per entry
constexpr int kFatalCount = static_cast<int>(sizeof(kFatal) / sizeof(kFatal[0]));

// Action installed before ours. Android's debuggerd owns SIGSEGV and friends from process start
// and its handler is what produces the tombstone, so after writing the snapshot the handler puts
// this action back and re-raises instead of going straight to SIG_DFL which would lose it.
struct sigaction g_prev[kFatalCount];

// One captured frame, the instruction pointer and the symbol resolved for it when known
struct Frame {
    unsigned long long pc;
    char symbol[80];
};

// Result of one unwind, a plain struct so the callback can fill it without any allocation
struct Trace {
    Frame frame[kMaxFrames];
    int count;
};

// Everything the handler reads, written once by install and never mutated afterwards
struct State {
    char root[kMaxPath];
    size_t rootLen;
    char header[4096];
    size_t headerLen;
    long tzOffsetSec;
    int ready;
};

State g_state;
// One body buffer for the whole process, the handler owns it while it runs and the process dies
// right after, so a second writer never overlaps a live one
char g_body[kMaxBody];
// Set while a snapshot is being written so a crash inside the writer does not recurse
std::atomic<int> g_busy{0};
// Wall clock of the last panic snapshot, the abort that follows a panic must not write a second
std::atomic<long long> g_panicAt{0};
// Window in milliseconds inside which an abort is treated as the panic tail
constexpr long long kPanicTailMs = 3000;

// Wall clock in milliseconds, only used to fold an abort into the panic that caused it
long long nowMs() {
    struct timeval tv{};
    ::gettimeofday(&tv, nullptr);
    return static_cast<long long>(tv.tv_sec) * 1000LL + tv.tv_usec / 1000LL;
}

// Appends one NUL terminated string into the report buffer
void put(char *buf, size_t cap, size_t &len, const char *s) {
    if (s == nullptr || cap == 0) return;
    while (*s != '\0' && len + 1 < cap) buf[len++] = *s++;
    buf[len] = '\0';
}

// Appends a signed decimal number
void putInt(char *buf, size_t cap, size_t &len, long long v) {
    char tmp[24];
    int i = 0;
    const bool neg = v < 0;
    unsigned long long u =
        neg ? static_cast<unsigned long long>(-v) : static_cast<unsigned long long>(v);
    if (u == 0) tmp[i++] = '0';
    while (u != 0 && i < 20) {
        tmp[i++] = static_cast<char>('0' + static_cast<int>(u % 10));
        u /= 10;
    }
    if (neg) tmp[i++] = '-';
    while (i > 0 && len + 1 < cap) buf[len++] = tmp[--i];
    buf[len] = '\0';
}

// Appends one hexadecimal number with a 0x prefix, used for frame addresses
void putHex(char *buf, size_t cap, size_t &len, unsigned long long v) {
    static const char *kDigits = "0123456789abcdef";
    char tmp[18];
    int i = 0;
    if (v == 0) tmp[i++] = '0';
    while (v != 0 && i < 16) {
        tmp[i++] = kDigits[v & 0xf];
        v >>= 4;
    }
    put(buf, cap, len, "0x");
    while (i > 0 && len + 1 < cap) buf[len++] = tmp[--i];
    buf[len] = '\0';
}

// Two digit zero padded field, the timestamp has to sort lexicographically
void put2(char *buf, size_t cap, size_t &len, int v) {
    const char tmp[3] = {static_cast<char>('0' + (v / 10) % 10),
                         static_cast<char>('0' + v % 10), '\0'};
    put(buf, cap, len, tmp);
}

// Four digit year field
void put4(char *buf, size_t cap, size_t &len, int v) {
    const char tmp[5] = {static_cast<char>('0' + (v / 1000) % 10),
                         static_cast<char>('0' + (v / 100) % 10),
                         static_cast<char>('0' + (v / 10) % 10),
                         static_cast<char>('0' + v % 10), '\0'};
    put(buf, cap, len, tmp);
}

// Formats the folder name shape the Kotlin store uses, yyyyMMdd-HHmmss-SSS in local time
void stampName(const struct timeval &tv, long tzOffsetSec, char *out, size_t cap) {
    size_t len = 0;
    out[0] = '\0';
    const time_t sec = tv.tv_sec + static_cast<time_t>(tzOffsetSec);
    struct tm tmv{};
    if (gmtime_r(&sec, &tmv) == nullptr) {
        put(out, cap, len, "native-unknown");
        return;
    }
    put4(out, cap, len, tmv.tm_year + 1900);
    put2(out, cap, len, tmv.tm_mon + 1);
    put2(out, cap, len, tmv.tm_mday);
    put(out, cap, len, "-");
    put2(out, cap, len, tmv.tm_hour);
    put2(out, cap, len, tmv.tm_min);
    put2(out, cap, len, tmv.tm_sec);
    put(out, cap, len, "-");
    // Milliseconds keep two crashes inside the same second in separate folders
    int ms = static_cast<int>(tv.tv_usec / 1000);
    if (ms < 0 || ms > 999) ms = 0;
    char m[4] = {static_cast<char>('0' + (ms / 100) % 10),
                 static_cast<char>('0' + (ms / 10) % 10),
                 static_cast<char>('0' + ms % 10), '\0'};
    put(out, cap, len, m);
}

// Creates one directory, an existing one is fine
void makeDir(const char *path) {
    if (::mkdir(path, 0700) != 0 && errno != EEXIST) return;
}

// Writes the whole buffer, retrying a short write and giving up on a real error
void writeAll(int fd, const char *p, size_t n) {
    size_t off = 0;
    while (off < n) {
        const ssize_t w = ::write(fd, p + off, n - off);
        if (w <= 0) return;
        off += static_cast<size_t>(w);
    }
}

// Copies one string into a fixed buffer with a hard cap
void copyInto(char *dst, size_t cap, const char *src) {
    size_t i = 0;
    if (src != nullptr) {
        while (src[i] != '\0' && i + 1 < cap) {
            dst[i] = src[i];
            i++;
        }
    }
    if (cap > 0) dst[i] = '\0';
}

// Collects one frame of the crashing stack, resolving the nearest exported symbol when possible
_Unwind_Reason_Code traceFrame(struct _Unwind_Context *ctx, void *arg) {
    auto *trace = static_cast<Trace *>(arg);
    if (trace->count >= kMaxFrames) return _URC_END_OF_STACK;
    Frame &f = trace->frame[trace->count];
    f.pc = static_cast<unsigned long long>(_Unwind_GetIP(ctx));
    f.symbol[0] = '\0';
    // dladdr walks the loaded objects, which is how every NDK reporter names a frame; a crash
    // inside the linker itself is the one case where this returns nothing instead of a name
    Dl_info info{};
    if (::dladdr(reinterpret_cast<void *>(f.pc), &info) != 0 && info.dli_sname != nullptr) {
        copyInto(f.symbol, sizeof(f.symbol), info.dli_sname);
    }
    trace->count++;
    return _URC_NO_REASON;
}

// Walks the current stack and appends one frame per line, addresses always, symbols when known
void putBacktrace(char *buf, size_t cap, size_t &len) {
    Trace trace;
    trace.count = 0;
    _Unwind_Backtrace(traceFrame, &trace);
    if (trace.count <= 0) {
        put(buf, cap, len, "    (no frames)\n");
        return;
    }
    for (int i = 0; i < trace.count; i++) {
        put(buf, cap, len, "    #");
        putInt(buf, cap, len, i);
        put(buf, cap, len, " ");
        putHex(buf, cap, len, trace.frame[i].pc);
        if (trace.frame[i].symbol[0] != '\0') {
            put(buf, cap, len, " ");
            put(buf, cap, len, trace.frame[i].symbol);
        }
        put(buf, cap, len, "\n");
    }
}

// Program counter of one signal context, zero when the ABI carries none
unsigned long long faultPc(void *ucv) {
    if (ucv == nullptr) return 0;
    const auto *uc = static_cast<const ucontext_t *>(ucv);
#if defined(__aarch64__)
    return static_cast<unsigned long long>(uc->uc_mcontext.pc);
#elif defined(__arm__)
    return static_cast<unsigned long long>(uc->uc_mcontext.arm_pc);
#elif defined(__x86_64__)
    return static_cast<unsigned long long>(uc->uc_mcontext.gregs[REG_RIP]);
#else
    return 0;
#endif
}

// Builds the part of the body that exists before any unwinding: every header line and the stack
// section title. It goes to disk before the unwind starts, because the unwinder takes the dynamic
// linker lock and a fault that arrives while ART holds it would otherwise leave no file at all.
size_t buildHead(char *buf, size_t cap, int sig, const char *thread, const char *detail,
                 unsigned long long pc, unsigned long long fault) {
    size_t len = 0;
    buf[0] = '\0';
    put(buf, cap, len, "Baicodex crash snapshot\n");
    put(buf, cap, len, "kind      : native\n");
    put(buf, cap, len, "signal    : ");
    put(buf, cap, len, signalName(sig));
    put(buf, cap, len, " (");
    putInt(buf, cap, len, sig);
    put(buf, cap, len, ")\n");
    if (pc != 0) {
        put(buf, cap, len, "pc        : ");
        putHex(buf, cap, len, pc);
        put(buf, cap, len, "\n");
    }
    if (fault != 0) {
        put(buf, cap, len, "fault     : ");
        putHex(buf, cap, len, fault);
        put(buf, cap, len, "\n");
    }
    put(buf, cap, len, "thread    : ");
    put(buf, cap, len, thread == nullptr ? "unknown" : thread);
    put(buf, cap, len, "\n");
    put(buf, cap, len, "process   : ");
    putInt(buf, cap, len, static_cast<long long>(::getpid()));
    put(buf, cap, len, "\n");
    if (detail != nullptr && detail[0] != '\0') {
        put(buf, cap, len, "detail    : ");
        put(buf, cap, len, detail);
        put(buf, cap, len, "\n");
    }
    put(buf, cap, len, "\n== stack ==\n");
    return len;
}

// Builds the trailing block: the device header handed over at install plus the closing marker
size_t buildTail(char *buf, size_t cap) {
    size_t len = 0;
    buf[0] = '\0';
    put(buf, cap, len, "\n== device ==\n");
    if (g_state.headerLen > 0) {
        put(buf, cap, len, g_state.header);
        if (g_state.header[g_state.headerLen - 1] != '\n') put(buf, cap, len, "\n");
    }
    put(buf, cap, len, "snapshot   : native\n");
    return len;
}

// Drops every snapshot beyond the newest kKeep, the handler only reads names and removes folders
void pruneSnapshots(const char *root) {
    DIR *d = ::opendir(root);
    if (d == nullptr) return;
    char names[kKeep + 8][64];
    int count = 0;
    struct dirent *e = nullptr;
    while ((e = ::readdir(d)) != nullptr) {
        if (e->d_name[0] == '.') continue;
        if (e->d_type != DT_DIR) continue;
        if (count >= kKeep + 8) break;
        copyInto(names[count], sizeof(names[0]), e->d_name);
        count++;
    }
    ::closedir(d);
    // Insertion sort, the list is tiny and the handler must not allocate
    for (int i = 1; i < count; i++) {
        char key[64];
        copyInto(key, sizeof(key), names[i]);
        int j = i - 1;
        while (j >= 0 && std::strcmp(names[j], key) > 0) {
            copyInto(names[j + 1], sizeof(names[0]), names[j]);
            j--;
        }
        copyInto(names[j + 1], sizeof(names[0]), key);
    }
    for (int i = 0; i < count - kKeep; i++) {
        char path[kMaxPath];
        size_t len = 0;
        path[0] = '\0';
        put(path, sizeof(path), len, root);
        put(path, sizeof(path), len, "/");
        put(path, sizeof(path), len, names[i]);
        // rmdir alone never succeeds on a snapshot folder, it still holds crash.txt, so the body
        // is unlinked first and the folder removed after; without this the rotation never ran
        char body[kMaxPath];
        size_t bl = 0;
        body[0] = '\0';
        put(body, sizeof(body), bl, path);
        put(body, sizeof(body), bl, "/");
        put(body, sizeof(body), bl, kBody);
        ::unlink(body);
        ::rmdir(path);
    }
}

// Writes one snapshot into root/name/crash.txt and prunes the old ones
void writeSnapshot(const char *name, int sig, const char *thread, const char *detail,
                   unsigned long long pc, unsigned long long fault, bool withTrace,
                   std::string *outDir) {
    if (g_state.ready == 0) return;
    char dir[kMaxPath];
    size_t dl = 0;
    dir[0] = '\0';
    put(dir, sizeof(dir), dl, g_state.root);
    put(dir, sizeof(dir), dl, "/");
    put(dir, sizeof(dir), dl, name);
    makeDir(dir);

    char cut[kMaxDetail + 1];
    cut[0] = '\0';
    if (detail != nullptr) copyInto(cut, sizeof(cut), detail);

    char path[kMaxPath];
    size_t pl = 0;
    path[0] = '\0';
    put(path, sizeof(path), pl, dir);
    put(path, sizeof(path), pl, "/");
    put(path, sizeof(path), pl, kBody);
    const int fd = ::open(path, O_WRONLY | O_CREAT | O_TRUNC, 0600);
    if (fd >= 0) {
        // The header reaches disk before any unwinding: it already names the signal and the fault
        // address, so a stall inside the unwinder still leaves a readable snapshot behind instead
        // of the empty folder that made a JNI fault look like it was never captured
        const size_t headLen = buildHead(g_body, sizeof(g_body), sig, thread, cut, pc, fault);
        writeAll(fd, g_body, headLen);
        size_t len = headLen;
        if (withTrace) {
            putBacktrace(g_body, sizeof(g_body), len);
        } else {
            put(g_body, sizeof(g_body), len, "    (raised outside a signal, no unwind)\n");
        }
        writeAll(fd, g_body + headLen, len - headLen);
        const size_t tailLen = buildTail(g_body, sizeof(g_body));
        writeAll(fd, g_body, tailLen);
        ::close(fd);
    }
    pruneSnapshots(g_state.root);
    if (outDir != nullptr) *outDir = std::string(dir);
}

// Fatal signal handler: writes the body with raw syscalls and lets the kernel kill the process
void onSignal(int sig, siginfo_t *info, void *ucv) {
    // The abort build turns a panic into SIGABRT right after the hook ran, so the panic snapshot
    // is already on disk and a second one would only push a real crash out of the rotation
    const bool panicTail =
        sig == SIGABRT && g_panicAt.load() > 0 && nowMs() - g_panicAt.load() < kPanicTailMs;
    // A crash inside the writer itself must not re-enter it
    if (!panicTail && g_busy.exchange(1) == 0) {
        const unsigned long long pc = faultPc(ucv);
        // A signal raised on purpose (raise, kill) carries a pid in si_addr, not a fault address,
        // so it is only printed for a genuine hardware fault where si_code is positive
        const bool userRaised = info == nullptr || info->si_code <= 0;
        const unsigned long long fault =
            userRaised ? 0
                       : static_cast<unsigned long long>(reinterpret_cast<uintptr_t>(info->si_addr));
        struct timeval tv{};
        ::gettimeofday(&tv, nullptr);
        char name[40];
        stampName(tv, g_state.tzOffsetSec, name, sizeof(name));
        // The crashing thread name cannot be read here, only raw syscalls are available
        writeSnapshot(name, sig, "native", "", pc, fault, true, nullptr);
    }
    // Hand the signal back to whoever owned it before us: on Android that is debuggerd, and its
    // action is what turns the fault into a tombstone. Default only when someone cleared it.
    int idx = -1;
    for (int i = 0; i < kFatalCount; i++) {
        if (kFatal[i] == sig) {
            idx = i;
            break;
        }
    }
    struct sigaction sa{};
    if (idx >= 0 && (g_prev[idx].sa_flags & SA_SIGINFO) != 0 && g_prev[idx].sa_sigaction != nullptr) {
        sa = g_prev[idx];
    } else if (idx >= 0 && g_prev[idx].sa_handler != nullptr &&
               g_prev[idx].sa_handler != SIG_DFL && g_prev[idx].sa_handler != SIG_IGN) {
        sa = g_prev[idx];
    } else {
        sa.sa_handler = SIG_DFL;
        ::sigemptyset(&sa.sa_mask);
    }
    ::sigaction(sig, &sa, nullptr);
    ::raise(sig);
}

} // namespace

#ifdef BAI_RUST
// Rust sink: the panic hook hands the thread name and the panic text to the same writer, so a
// Rust panic and a fatal signal leave the same kind of snapshot. Must live outside the anonymous
// namespace, the Rust side looks this symbol up by name.
extern "C" void baiRustPanicSink(const char *thread, const char *detail) {
    // Stamped before the write so the SIGABRT a panic abort raises finds it and stays quiet
    g_panicAt.store(nowMs());
    // record() takes the busy flag itself, a panic during a running writer is simply dropped
    record(kKindRustPanic, thread, detail);
}
#endif

const char *signalName(int sig) {
    switch (sig) {
        case SIGSEGV: return "SIGSEGV";
        case SIGABRT: return "SIGABRT";
        case SIGFPE: return "SIGFPE";
        case SIGILL: return "SIGILL";
        case SIGBUS: return "SIGBUS";
        case SIGTRAP: return "SIGTRAP";
        case kKindRustPanic: return "RUST_PANIC";
        default: return "SIG?";
    }
}

bool install(const std::string &root, const std::string &header, long tzOffsetSec) {
    if (root.empty()) return false;
    std::memset(&g_state, 0, sizeof(g_state));
    copyInto(g_state.root, sizeof(g_state.root), root.c_str());
    g_state.rootLen = std::strlen(g_state.root);
    copyInto(g_state.header, sizeof(g_state.header), header.c_str());
    g_state.headerLen = std::strlen(g_state.header);
    g_state.tzOffsetSec = tzOffsetSec;
    makeDir(g_state.root);
    g_state.ready = 1;

    // One alternate stack for every handler, a stack overflow has no room on the crashed one
    static char alt[kAltStack];
    stack_t ss{};
    ss.ss_sp = alt;
    ss.ss_size = sizeof(alt);
    ss.ss_flags = 0;
    ::sigaltstack(&ss, nullptr);

    struct sigaction sa{};
    sa.sa_sigaction = onSignal;
    sa.sa_flags = SA_SIGINFO | SA_ONSTACK;
    ::sigemptyset(&sa.sa_mask);
    // Keep what was installed so the handler can hand the signal back after writing its snapshot
    for (int i = 0; i < kFatalCount; i++) ::sigaction(kFatal[i], &sa, &g_prev[i]);
    return true;
}

int armedCount() {
    // A slot stops being ours the moment another library installs its own action there, which is
    // the one failure mode that silently drops every native fault, so the count is reported
    int n = 0;
    for (int i = 0; i < kFatalCount; i++) {
        struct sigaction cur{};
        if (::sigaction(kFatal[i], nullptr, &cur) != 0) continue;
        if ((cur.sa_flags & SA_SIGINFO) != 0 && cur.sa_sigaction == onSignal) n++;
    }
    return n;
}

void boom() {
    // A real bad access, not a raise: the hardware delivers it with si_code above zero and a
    // genuine si_addr, so the snapshot carries a fault address exactly like a production crash.
    // Reaching the return means the handler never armed on this ABI.
    volatile int *p = nullptr;
    *p = 1;
}

std::string record(int sig, const char *thread, const char *detail) {
    if (g_state.ready == 0) return std::string();
    if (g_busy.exchange(1) != 0) return std::string();
    struct timeval tv{};
    ::gettimeofday(&tv, nullptr);
    // The folder name stays a bare timestamp: the Kotlin store sorts snapshots by name and prunes
    // the oldest ones, so any prefix here would break both the ordering and the rotation
    char name[32];
    stampName(tv, g_state.tzOffsetSec, name, sizeof(name));
    std::string dir;
    writeSnapshot(name, sig, thread, detail, 0, 0, false, &dir);
    g_busy.store(0);
    return dir;
}

} // namespace bai::crash