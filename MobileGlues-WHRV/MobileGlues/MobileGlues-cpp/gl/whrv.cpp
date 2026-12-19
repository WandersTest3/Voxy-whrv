// MobileGlues - gl/whrv.cpp
// Copyright (c) 2025-2026 MobileGL-Dev
// Copyright (c) 2026 Wanders_Test3
// Licensed under the GNU Lesser General Public License v2.1:
//   https://www.gnu.org/licenses/old-licenses/lgpl-2.1.txt
// SPDX-License-Identifier: LGPL-2.1-only
// End of Source File Header

#include "whrv.h"
#include "../config/config.h"
#include "../gles/loader.h"
#include "buffer.h"
#include "texture.h"
#include "mg.h"
#include <atomic>
#include <cstdio>
#include <cstring>
#include <dlfcn.h>
#include <fcntl.h>
#include <mutex>
#include <signal.h>
#include <ucontext.h>
#include <unistd.h>
#include <unordered_map>
#include <vector>

#define DEBUG 0

size_t get_buffer_data_size(GLuint buffer);

namespace {

constexpr GLsizeiptr STAGING_CHUNK = 1 << 20;

GLuint g_upload_buffer = 0;
GLsizeiptr g_upload_size = 0;
GLuint g_read_buffer = 0;
GLsizeiptr g_read_size = 0;
std::vector<uint8_t> g_pattern;

struct copy_binding_guard_t {
    GLuint read;
    GLuint write;
    copy_binding_guard_t() {
        read = mg_driver_bound_buffer(GL_COPY_READ_BUFFER);
        write = mg_driver_bound_buffer(GL_COPY_WRITE_BUFFER);
    }
    ~copy_binding_guard_t() {
        GLES.glBindBuffer(GL_COPY_READ_BUFFER, read);
        GLES.glBindBuffer(GL_COPY_WRITE_BUFFER, write);
    }
};

GLuint ensure_staging(GLuint& buffer, GLsizeiptr& current, GLsizeiptr size, GLenum usage) {
    if (buffer == 0) GLES.glGenBuffers(1, &buffer);
    if (current < size) {
        GLES.glBindBuffer(GL_COPY_WRITE_BUFFER, buffer);
        GLES.glBufferData(GL_COPY_WRITE_BUFFER, size, nullptr, usage);
        current = size;
    }
    return buffer;
}

GLuint real_bound_buffer(GLenum target) {
    return mg_driver_bound_buffer(target);
}

int element_size(GLenum format, GLenum type) {
    int components;
    switch (format) {
    case GL_RG:
    case GL_RG_INTEGER:
        components = 2;
        break;
    case GL_RGB:
    case GL_RGB_INTEGER:
        components = 3;
        break;
    case GL_RGBA:
    case GL_RGBA_INTEGER:
    case GL_BGRA:
        components = 4;
        break;
    default:
        components = 1;
        break;
    }
    int bytes;
    switch (type) {
    case GL_BYTE:
    case GL_UNSIGNED_BYTE:
        bytes = 1;
        break;
    case GL_SHORT:
    case GL_UNSIGNED_SHORT:
    case GL_HALF_FLOAT:
        bytes = 2;
        break;
    default:
        bytes = 4;
        break;
    }
    return components * bytes;
}

void fill_pattern(GLsizeiptr size, int element, const void* data) {
    g_pattern.resize(static_cast<size_t>(size));
    if (data == nullptr) {
        memset(g_pattern.data(), 0, g_pattern.size());
        return;
    }
    for (GLsizeiptr i = 0; i < size; i += element) {
        GLsizeiptr n = (size - i) < element ? (size - i) : element;
        memcpy(g_pattern.data() + i, data, static_cast<size_t>(n));
    }
}

void clear_real_buffer(GLuint real, GLintptr offset, GLsizeiptr size, GLenum format, GLenum type, const void* data) {
    if (real == 0 || size <= 0) return;
    const int element = element_size(format, type);
    GLsizeiptr chunk = STAGING_CHUNK / element * element;
    if (chunk <= 0) chunk = element;
    const GLsizeiptr first = size < chunk ? size : chunk;
    copy_binding_guard_t guard;
    ensure_staging(g_upload_buffer, g_upload_size, chunk, GL_DYNAMIC_DRAW);
    fill_pattern(first, element, data);
    GLES.glBindBuffer(GL_COPY_READ_BUFFER, g_upload_buffer);
    GLES.glBufferSubData(GL_COPY_READ_BUFFER, 0, first, g_pattern.data());
    GLES.glBindBuffer(GL_COPY_WRITE_BUFFER, real);
    GLsizeiptr done = 0;
    while (done < size) {
        GLsizeiptr n = (size - done) < first ? (size - done) : first;
        GLES.glCopyBufferSubData(GL_COPY_READ_BUFFER, GL_COPY_WRITE_BUFFER, 0, offset + done, n);
        done += n;
    }
}

void read_real_buffer(GLuint real, GLintptr offset, GLsizeiptr size, void* out) {
    if (real == 0 || size <= 0 || out == nullptr) return;
    copy_binding_guard_t guard;
    ensure_staging(g_read_buffer, g_read_size, size < 4096 ? 4096 : size, GL_STREAM_READ);
    GLES.glBindBuffer(GL_COPY_READ_BUFFER, real);
    GLES.glBindBuffer(GL_COPY_WRITE_BUFFER, g_read_buffer);
    GLES.glCopyBufferSubData(GL_COPY_READ_BUFFER, GL_COPY_WRITE_BUFFER, offset, 0, size);
    void* ptr = GLES.glMapBufferRange(GL_COPY_WRITE_BUFFER, 0, size, GL_MAP_READ_BIT);
    if (ptr == nullptr) {
        memset(out, 0, static_cast<size_t>(size));
        LOG_W_FORCE("WHRV: glGetBufferSubData could not map the staging buffer")
        return;
    }
    memcpy(out, ptr, static_cast<size_t>(size));
    GLES.glUnmapBuffer(GL_COPY_WRITE_BUFFER);
}

struct depth_param_t {
    GLint min_filter = GL_NEAREST_MIPMAP_LINEAR;
    GLint mag_filter = GL_LINEAR;
    GLint compare_mode = GL_NONE;
};

std::unordered_map<GLuint, depth_param_t> g_tex_params;
std::mutex g_tex_mutex;

bool is_depth_format(GLenum internal_format) {
    switch (internal_format) {
    case GL_DEPTH_COMPONENT:
    case GL_DEPTH_COMPONENT16:
    case GL_DEPTH_COMPONENT24:
    case GL_DEPTH_COMPONENT32F:
    case GL_DEPTH_STENCIL:
    case GL_DEPTH24_STENCIL8:
    case GL_DEPTH32F_STENCIL8:
        return true;
    default:
        return false;
    }
}

GLint effective_filter(GLint filter, GLint compare_mode) {
    if (compare_mode != GL_NONE) return filter;
    switch (filter) {
    case GL_LINEAR:
        return GL_NEAREST;
    case GL_LINEAR_MIPMAP_LINEAR:
    case GL_LINEAR_MIPMAP_NEAREST:
    case GL_NEAREST_MIPMAP_LINEAR:
        return GL_NEAREST_MIPMAP_NEAREST;
    default:
        return filter;
    }
}

std::atomic<int> g_crash_logged{0};
struct sigaction g_old_actions[32];
bool g_handler_installed = false;

void write_str(int fd, const char* s) {
    if (fd >= 0 && s) write(fd, s, strlen(s));
}

void write_frame(int fd, int index, uintptr_t pc) {
    char line[512];
    Dl_info info{};
    if (dladdr(reinterpret_cast<void*>(pc), &info) && info.dli_fname) {
        uintptr_t base = reinterpret_cast<uintptr_t>(info.dli_fbase);
        if (info.dli_sname) {
            uintptr_t sym = reinterpret_cast<uintptr_t>(info.dli_saddr);
            snprintf(line, sizeof(line), "  #%02d pc 0x%zx  %s (%s+0x%zx)\n", index, static_cast<size_t>(pc - base),
                     info.dli_fname, info.dli_sname, static_cast<size_t>(pc - sym));
        } else {
            snprintf(line, sizeof(line), "  #%02d pc 0x%zx  %s\n", index, static_cast<size_t>(pc - base),
                     info.dli_fname);
        }
    } else {
        snprintf(line, sizeof(line), "  #%02d pc 0x%zx  <unknown>\n", index, static_cast<size_t>(pc));
    }
    write_str(fd, line);
}

bool owned_by_jvm(uintptr_t pc) {
    Dl_info info{};
    if (!dladdr(reinterpret_cast<void*>(pc), &info) || info.dli_fname == nullptr) return true;
    return strstr(info.dli_fname, "libjvm") != nullptr || strstr(info.dli_fname, "libjsig") != nullptr;
}

void chain(int sig, siginfo_t* info, void* context) {
    struct sigaction& old = g_old_actions[sig];
    if (old.sa_flags & SA_SIGINFO) {
        if (old.sa_sigaction) {
            old.sa_sigaction(sig, info, context);
            return;
        }
    } else if (old.sa_handler == SIG_IGN) {
        return;
    } else if (old.sa_handler != SIG_DFL && old.sa_handler != nullptr) {
        old.sa_handler(sig);
        return;
    }
    signal(sig, SIG_DFL);
    raise(sig);
}

void crash_handler(int sig, siginfo_t* info, void* context) {
    uintptr_t pc = 0;
    uintptr_t fp = 0;
    uintptr_t lr = 0;
    auto* uc = static_cast<ucontext_t*>(context);
#if defined(__aarch64__)
    pc = uc->uc_mcontext.pc;
    fp = uc->uc_mcontext.regs[29];
    lr = uc->uc_mcontext.regs[30];
#elif defined(__arm__)
    pc = uc->uc_mcontext.arm_pc;
    fp = uc->uc_mcontext.arm_fp;
    lr = uc->uc_mcontext.arm_lr;
#elif defined(__x86_64__)
    pc = uc->uc_mcontext.gregs[REG_RIP];
    fp = uc->uc_mcontext.gregs[REG_RBP];
#elif defined(__i386__)
    pc = uc->uc_mcontext.gregs[REG_EIP];
    fp = uc->uc_mcontext.gregs[REG_EBP];
#endif
    if (!owned_by_jvm(pc) && g_crash_logged.fetch_add(1) < 4) {
        char path[512];
        snprintf(path, sizeof(path), "%s/whrv_crash.log", mg_directory_path ? mg_directory_path : "/sdcard/MG");
        int fd = open(path, O_WRONLY | O_CREAT | O_APPEND, 0644);
        char head[256];
        snprintf(head, sizeof(head), "\n=== MobileGlues WHRV native crash: signal %d code %d fault addr %p ===\n", sig,
                 info ? info->si_code : 0, info ? info->si_addr : nullptr);
        write_str(fd, head);
        write_frame(fd, 0, pc);
        if (lr) write_frame(fd, 1, lr);
        int index = 2;
        uintptr_t frame = fp;
        while (frame != 0 && index < 40) {
            if (frame & (sizeof(uintptr_t) - 1)) break;
            auto* words = reinterpret_cast<uintptr_t*>(frame);
            uintptr_t next = words[0];
            uintptr_t ret = words[1];
            if (ret == 0) break;
            write_frame(fd, index++, ret);
            if (next <= frame) break;
            frame = next;
        }
        if (fd >= 0) close(fd);
    }
    chain(sig, info, context);
}

} // namespace

void whrv_check_error(const char* where) {
    static std::atomic<int> reported{0};
    GLenum error = GLES.glGetError();
    if (error == GL_NO_ERROR) return;
    if (reported.fetch_add(1) < 32) LOG_W_FORCE("WHRV: %s raised GL error 0x%X", where, error)
    mg_set_gl_error(error);
}

void whrv_install_crash_handler() {
    if (g_handler_installed) return;
    g_handler_installed = true;
    LOG_V("MobileGlues WHRV fork: native buffer clears/readback, depth filtering fix, crash log at whrv_crash.log")
    const int signals[] = {SIGSEGV, SIGBUS, SIGILL, SIGFPE, SIGABRT};
    for (int sig : signals) {
        struct sigaction action{};
        action.sa_sigaction = crash_handler;
        action.sa_flags = SA_SIGINFO | SA_ONSTACK;
        sigemptyset(&action.sa_mask);
        sigaction(sig, &action, &g_old_actions[sig]);
    }
}

GLint whrv_tex_param(GLenum target, GLenum pname, GLint param) {
    if (pname != GL_TEXTURE_MIN_FILTER && pname != GL_TEXTURE_MAG_FILTER && pname != GL_TEXTURE_COMPARE_MODE)
        return param;
    TextureObject* tex = mgGetTexObjectByTarget(target);
    if (tex == nullptr) return param;
    std::lock_guard<std::mutex> lock(g_tex_mutex);
    depth_param_t& state = g_tex_params[tex->texture];
    if (pname == GL_TEXTURE_MIN_FILTER) state.min_filter = param;
    if (pname == GL_TEXTURE_MAG_FILTER) state.mag_filter = param;
    if (pname == GL_TEXTURE_COMPARE_MODE) state.compare_mode = param;
    if (!is_depth_format(tex->internal_format)) return param;
    if (pname == GL_TEXTURE_COMPARE_MODE) {
        GLES.glTexParameteri(target, GL_TEXTURE_COMPARE_MODE, param);
        GLES.glTexParameteri(target, GL_TEXTURE_MIN_FILTER, effective_filter(state.min_filter, param));
        GLES.glTexParameteri(target, GL_TEXTURE_MAG_FILTER, effective_filter(state.mag_filter, param));
        return param;
    }
    return effective_filter(param, state.compare_mode);
}

void whrv_tex_storage(GLenum target, GLenum internal_format) {
    if (!is_depth_format(internal_format)) return;
    TextureObject* tex = mgGetTexObjectByTarget(target);
    if (tex == nullptr) return;
    depth_param_t state;
    {
        std::lock_guard<std::mutex> lock(g_tex_mutex);
        state = g_tex_params[tex->texture];
    }
    GLES.glTexParameteri(target, GL_TEXTURE_MIN_FILTER, effective_filter(state.min_filter, state.compare_mode));
    GLES.glTexParameteri(target, GL_TEXTURE_MAG_FILTER, effective_filter(state.mag_filter, state.compare_mode));
}

void whrv_tex_deleted(GLuint texture) {
    std::lock_guard<std::mutex> lock(g_tex_mutex);
    g_tex_params.erase(texture);
}

extern "C"
{
    GLAPI GLAPIENTRY void glClearBufferSubData(GLenum target, GLenum internalformat, GLintptr offset, GLsizeiptr size,
                                               GLenum format, GLenum type, const void* data) {
        LOG()
        clear_real_buffer(real_bound_buffer(target), offset, size, format, type, data);
        CHECK_GL_ERROR
    }

    GLAPI GLAPIENTRY void glClearBufferData(GLenum target, GLenum internalformat, GLenum format, GLenum type,
                                            const void* data) {
        LOG()
        const GLuint name = find_bound_buffer_by_target(target);
        const GLsizeiptr size = static_cast<GLsizeiptr>(get_buffer_data_size(name));
        clear_real_buffer(real_bound_buffer(target), 0, size, format, type, data);
        CHECK_GL_ERROR
    }

    GLAPI GLAPIENTRY void glGetBufferSubData(GLenum target, GLintptr offset, GLsizeiptr size, void* data) {
        LOG()
        read_real_buffer(real_bound_buffer(target), offset, size, data);
        CHECK_GL_ERROR
    }

    GLAPI GLAPIENTRY void glCopyImageSubData(GLuint srcName, GLenum srcTarget, GLint srcLevel, GLint srcX, GLint srcY,
                                             GLint srcZ, GLuint dstName, GLenum dstTarget, GLint dstLevel, GLint dstX,
                                             GLint dstY, GLint dstZ, GLsizei srcWidth, GLsizei srcHeight,
                                             GLsizei srcDepth) {
        LOG()
        GLES.glCopyImageSubData(srcName, srcTarget, srcLevel, srcX, srcY, srcZ, dstName, dstTarget, dstLevel, dstX,
                                dstY, dstZ, srcWidth, srcHeight, srcDepth);
        whrv_check_error("glCopyImageSubData");
    }

    GLAPI GLAPIENTRY void glGetBufferSubDataARB(GLenum target, GLintptr offset, GLsizeiptr size, void* data)
        __attribute__((alias("glGetBufferSubData")));
}
