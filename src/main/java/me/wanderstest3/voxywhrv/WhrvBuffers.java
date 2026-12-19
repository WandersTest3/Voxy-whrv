package me.wanderstest3.voxywhrv;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.lwjgl.opengl.GL42C;
import org.lwjgl.opengl.GL45C;
import org.lwjgl.system.MemoryUtil;

public final class WhrvBuffers {
    public static final int GL_BUFFER_SIZE = 34660;
    public static final int GL_DYNAMIC_DRAW = 35048;
    public static final int GL_STREAM_READ = 35041;
    public static final int GL_MAP_READ_BIT = 1;
    private static final long CHUNK = 0x100000L;
    private static final Map<Integer, Integer> STORAGE_FLAGS = new ConcurrentHashMap<Integer, Integer>();
    private static int uploadBuffer;
    private static long uploadSize;
    private static int fillBuffer;
    private static long fillPatternSize;
    private static long fillPattern;
    private static int readBuffer;
    private static long readSize;
    private static long host;
    private static long hostSize;
    private static boolean clearLogged;
    private static final Map<Integer, long[]> SHADOWS;
    public static volatile boolean storageSupported;
    public static volatile boolean persistentSupported;

    private WhrvBuffers() {
    }

    public static boolean probeDsa() {
        try {
            boolean ok;
            int buffer = GL45C.glCreateBuffers();
            int texture = GL45C.glCreateTextures(3553);
            int framebuffer = GL45C.glCreateFramebuffers();
            int vao = GL45C.glCreateVertexArrays();
            boolean bl = ok = buffer != 0 && texture != 0 && framebuffer != 0 && vao != 0;
            if (buffer != 0) {
                GL45C.glDeleteBuffers((int)buffer);
            }
            if (texture != 0) {
                GL45C.glDeleteTextures((int)texture);
            }
            if (framebuffer != 0) {
                GL45C.glDeleteFramebuffers((int)framebuffer);
            }
            if (vao != 0) {
                GL45C.glDeleteVertexArrays((int)vao);
            }
            WhrvEnv.LOGGER.info("Direct State Access test: buffer={} texture={} framebuffer={} vao={}", buffer, texture, framebuffer, vao);
            return ok;
        }
        catch (Throwable t) {
            WhrvEnv.LOGGER.warn("Direct State Access test failed", t);
            return false;
        }
    }

    public static void probe() {
        try {
            int buffer = GL45C.glCreateBuffers();
            GL45C.glNamedBufferStorage((int)buffer, 256L, 66);
            int size = GL45C.glGetNamedBufferParameteri((int)buffer, 34660);
            storageSupported = size >= 256;
            long ptr = 0L;
            if (storageSupported && (ptr = GL45C.nglMapNamedBufferRange((int)buffer, 0L, 256L, 82)) != 0L) {
                GL45C.glUnmapNamedBuffer((int)buffer);
            }
            persistentSupported = ptr != 0L;
            GL45C.glDeleteBuffers((int)buffer);
        }
        catch (Throwable t) {
            storageSupported = false;
            persistentSupported = false;
            WhrvEnv.LOGGER.warn("Buffer storage probe failed", t);
        }
        WhrvStatus.bufferStorage = storageSupported;
        WhrvStatus.persistentMapping = persistentSupported;
        WhrvEnv.LOGGER.info("Buffer storage: {} | persistent mapping: {}", (storageSupported ? "native" : "emulated with glBufferData"), (persistentSupported ? "native" : "emulated with CPU shadow buffers"));
    }

    public static boolean emulate() {
        return WhrvStatus.glesMode && !WhrvStatus.mgFork;
    }

    public static void storage(int buffer, long size, long data, int flags, Runnable original) {
        STORAGE_FLAGS.put(buffer, flags);
        if (storageSupported) {
            original.run();
            if (GL45C.glGetNamedBufferParameteri((int)buffer, 34660) > 0 || size <= 0L) {
                return;
            }
            WhrvEnv.LOGGER.warn("glNamedBufferStorage did not allocate buffer {} ({} bytes), using glBufferData", buffer, size);
        }
        GL45C.nglNamedBufferData((int)buffer, (long)size, (long)data, 35048);
    }

    public static boolean forceShadow(int buffer, int access) {
        if (!WhrvStatus.glesMode || (access & 2) != 0) {
            return false;
        }
        Integer flags = STORAGE_FLAGS.get(buffer);
        return flags != null && (flags & 0x80) == 0;
    }

    public static long map(int buffer, long offset, long length, long mapped) {
        if (mapped != 0L) {
            return mapped;
        }
        long host = MemoryUtil.nmemCallocChecked(1L, (long)length);
        SHADOWS.put(buffer, new long[]{host, length, offset});
        WhrvEnv.LOGGER.info("Persistent mapping unavailable for buffer {} ({} bytes), using a CPU shadow buffer", buffer, length);
        return host;
    }

    public static boolean isShadow(int buffer) {
        return SHADOWS.containsKey(buffer);
    }

    public static boolean unmap(int buffer) {
        STORAGE_FLAGS.remove(buffer);
        long[] shadow = SHADOWS.remove(buffer);
        if (shadow == null) {
            return false;
        }
        MemoryUtil.nmemFree((long)shadow[0]);
        return true;
    }

    public static boolean flush(int buffer, long offset, long length) {
        long[] shadow = SHADOWS.get(buffer);
        if (shadow == null) {
            return false;
        }
        if (length > 0L) {
            WhrvBuffers.write(buffer, shadow[2] + offset, length, shadow[0] + offset);
        }
        return true;
    }

    public static void pullAddress(long address, long length) {
        if (SHADOWS.isEmpty()) {
            return;
        }
        for (Map.Entry<Integer, long[]> entry : SHADOWS.entrySet()) {
            long[] shadow = entry.getValue();
            if (address < shadow[0] || address + length > shadow[0] + shadow[1]) continue;
            long offset = address - shadow[0];
            WhrvBuffers.read(entry.getKey(), shadow[2] + offset, length, address);
            return;
        }
    }

    private static long hostScratch(long size) {
        if (hostSize < size) {
            if (host != 0L) {
                MemoryUtil.nmemFree((long)host);
            }
            hostSize = Math.max(size, 4096L);
            host = MemoryUtil.nmemAllocChecked((long)hostSize);
        }
        return host;
    }

    private static int ensure(int buffer, long current, long size, int usage, boolean read) {
        if (buffer == 0) {
            buffer = GL45C.glCreateBuffers();
        }
        if (current < size) {
            GL45C.nglNamedBufferData((int)buffer, (long)size, 0L, (int)usage);
            if (read) {
                readSize = size;
            } else {
                uploadSize = size;
            }
        }
        return buffer;
    }

    public static void read(int buffer, long offset, long size, long dst) {
        if (size <= 0L) {
            return;
        }
        if (!WhrvBuffers.emulate()) {
            GL42C.glMemoryBarrier(512);
            GL45C.nglGetNamedBufferSubData((int)buffer, (long)offset, (long)size, (long)dst);
            return;
        }
        GL42C.glMemoryBarrier(512);
        readBuffer = WhrvBuffers.ensure(readBuffer, readSize, Math.max(size, 4096L), 35041, true);
        GL45C.glCopyNamedBufferSubData((int)buffer, (int)readBuffer, (long)offset, 0L, (long)size);
        long ptr = GL45C.nglMapNamedBufferRange((int)readBuffer, 0L, (long)size, 1);
        if (ptr == 0L) {
            MemoryUtil.memSet((long)dst, 0, (long)size);
            return;
        }
        MemoryUtil.memCopy((long)ptr, (long)dst, (long)size);
        GL45C.glUnmapNamedBuffer((int)readBuffer);
    }

    public static void write(int buffer, long offset, long size, long src) {
        if (size <= 0L) {
            return;
        }
        uploadBuffer = WhrvBuffers.ensure(uploadBuffer, uploadSize, Math.max(size, 4096L), 35048, false);
        GL45C.nglNamedBufferSubData((int)uploadBuffer, 0L, (long)size, (long)src);
        GL45C.glCopyNamedBufferSubData((int)uploadBuffer, (int)buffer, 0L, (long)offset, (long)size);
    }

    private static int elementSize(int format, int type) {
        int components = switch (format) {
            case 33319, 33320 -> 2;
            case 6407, 36248 -> 3;
            case 6408, 36249 -> 4;
            default -> 1;
        };
        int bytes = switch (type) {
            case 5120, 5121 -> 1;
            case 5122, 5123, 5131 -> 2;
            default -> 4;
        };
        return components * bytes;
    }

    private static long readPattern(long data, int element) {
        long value = 0L;
        if (data != 0L) {
            for (int i = 0; i < element && i < 8; ++i) {
                value |= ((long)MemoryUtil.memGetByte((long)(data + (long)i)) & 0xFFL) << i * 8;
            }
        }
        return value;
    }

    public static void clear(int buffer, long offset, long size, int format, int type, long data) {
        long n;
        if (size <= 0L) {
            return;
        }
        if (!clearLogged) {
            clearLogged = true;
            WhrvEnv.LOGGER.info("Buffer clears emulated with copies (glClearBufferSubData is not implemented by the renderer)");
        }
        int element = WhrvBuffers.elementSize(format, type);
        long pattern = WhrvBuffers.readPattern(data, element);
        long chunk = 0x100000L / (long)element * (long)element;
        if (size <= 4096L) {
            long scratch = WhrvBuffers.hostScratch(size);
            WhrvBuffers.fill(scratch, size, element, data);
            WhrvBuffers.write(buffer, offset, size, scratch);
            return;
        }
        if (fillBuffer == 0) {
            fillBuffer = GL45C.glCreateBuffers();
            GL45C.nglNamedBufferData((int)fillBuffer, (long)0x100000L, 0L, 35048);
            fillPatternSize = -1L;
        }
        if (fillPatternSize != (long)element || fillPattern != pattern) {
            long scratch = WhrvBuffers.hostScratch(chunk);
            WhrvBuffers.fill(scratch, chunk, element, data);
            GL45C.nglNamedBufferSubData((int)fillBuffer, 0L, (long)chunk, (long)scratch);
            fillPatternSize = element;
            fillPattern = pattern;
        }
        for (long done = 0L; done < size; done += n) {
            n = Math.min(chunk, size - done);
            GL45C.glCopyNamedBufferSubData((int)fillBuffer, (int)buffer, 0L, (long)(offset + done), (long)n);
        }
    }

    private static void fill(long dst, long size, int element, long data) {
        if (data == 0L) {
            MemoryUtil.memSet(dst, 0, size);
            return;
        }
        long filled = Math.min((long)element, size);
        MemoryUtil.memCopy(data, dst, filled);
        while (filled < size) {
            long n = Math.min(filled, size - filled);
            MemoryUtil.memCopy(dst, dst + filled, n);
            filled += n;
        }
    }

    static {
        SHADOWS = new ConcurrentHashMap<Integer, long[]>();
        storageSupported = true;
        persistentSupported = true;
    }
}

