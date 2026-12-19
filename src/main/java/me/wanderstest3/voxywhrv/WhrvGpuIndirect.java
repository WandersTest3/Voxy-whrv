package me.wanderstest3.voxywhrv;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.Map;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL15C;
import org.lwjgl.opengl.GL20C;
import org.lwjgl.opengl.GL30C;
import org.lwjgl.opengl.GL31C;
import org.lwjgl.opengl.GL32C;
import org.lwjgl.opengl.GL40C;
import org.lwjgl.opengl.GL42C;
import org.lwjgl.opengl.GL43C;
import org.lwjgl.system.MemoryUtil;

public final class WhrvGpuIndirect {
    public static final int DRAW_SLOT_LOCATION = 30;
    public static final int BASE_BINDING = 12;
    private static final int COMMAND_BINDING = 10;
    private static final int COUNT_BINDING = 11;
    private static final int GL_SHADER_STORAGE_BUFFER = 37074;
    private static final int GL_COPY_READ_BUFFER = 36662;
    private static final int GL_COPY_WRITE_BUFFER = 36663;
    private static final int GL_MAX_VERTEX_SHADER_STORAGE_BLOCKS = 37078;
    private static final int GL_MAX_SHADER_STORAGE_BUFFER_BINDINGS = 37085;
    private static final int GL_SYNC_GPU_COMMANDS_COMPLETE = 37143;
    private static final int GL_SYNC_STATUS = 37140;
    private static final int GL_SIGNALED = 37145;
    private static final int RING = 3;
    private static final String SANITIZE = "#version 310 es\nlayout(local_size_x = 64) in;\nlayout(std430, binding = 10) readonly buffer WhrvCommands { uint cmd[]; };\nlayout(std430, binding = 11) readonly buffer WhrvCount { uint cnt[]; };\nlayout(std430, binding = 12) writeonly buffer WhrvBase { int bi[]; };\nlayout(std430, binding = 13) writeonly buffer WhrvOut { uint outCmd[]; };\nlayout(location = 0) uniform uint cmdBase;\nlayout(location = 1) uniform uint countIndex;\nlayout(location = 2) uniform uint limit;\nlayout(location = 3) uniform uint strideWords;\nvoid main() {\n    uint i = gl_GlobalInvocationID.x;\n    if (i >= limit) {\n        return;\n    }\n    uint b = cmdBase + i * strideWords;\n    uint o = i * 5u;\n    bool live = i < cnt[countIndex];\n    outCmd[o] = live ? cmd[b] : 0u;\n    outCmd[o + 1u] = live ? cmd[b + 1u] : 0u;\n    outCmd[o + 2u] = cmd[b + 2u];\n    outCmd[o + 3u] = cmd[b + 3u];\n    outCmd[o + 4u] = 0u;\n    bi[i] = live ? int(cmd[b + 4u]) : 0;\n}\n";
    private static final Map<Long, Site> SITES = new HashMap<Long, Site>();
    private static final Map<Integer, Boolean> PROGRAMS = new HashMap<Integer, Boolean>();
    private static Boolean supported;
    private static int program;
    private static boolean failed;
    private static boolean logged;
    private static ByteBuffer word;

    private WhrvGpuIndirect() {
    }

    public static boolean supported() {
        if (supported == null) {
            boolean ok = WhrvConfig.gpuIndirectEnabled();
            if (ok) {
                int vertexBlocks = GL11C.glGetInteger(GL_MAX_VERTEX_SHADER_STORAGE_BLOCKS);
                int bindings = GL11C.glGetInteger(GL_MAX_SHADER_STORAGE_BUFFER_BINDINGS);
                ok = vertexBlocks >= 6 && bindings > 13;
                WhrvEnv.LOGGER.info("GPU indirect draws: vertex storage blocks={} bindings={} -> {}", vertexBlocks, bindings, ok ? "enabled" : "disabled");
            }
            supported = ok;
        }
        return supported;
    }

    public static void reset() {
        PROGRAMS.clear();
    }

    private static boolean programReady(int drawProgram) {
        Boolean ready = PROGRAMS.get(drawProgram);
        if (ready == null) {
            ready = GL20C.glGetUniformLocation(drawProgram, "whrv_DrawSlot") == DRAW_SLOT_LOCATION;
            PROGRAMS.put(drawProgram, ready);
            if (!ready) {
                WhrvEnv.LOGGER.info("Program {} has no draw slot uniform, its indirect draws read commands on the CPU", drawProgram);
            }
        }
        return ready;
    }

    private static int program() {
        if (program != 0 || failed) {
            return program;
        }
        int shader = GL20C.glCreateShader(37305);
        GL20C.glShaderSource(shader, SANITIZE);
        GL20C.glCompileShader(shader);
        if (GL20C.glGetShaderi(shader, GL20C.GL_COMPILE_STATUS) == 0) {
            WhrvEnv.LOGGER.warn("Indirect command shader failed: {}", GL20C.glGetShaderInfoLog(shader));
            GL20C.glDeleteShader(shader);
            failed = true;
            return 0;
        }
        int linked = GL20C.glCreateProgram();
        GL20C.glAttachShader(linked, shader);
        GL20C.glLinkProgram(linked);
        GL20C.glDeleteShader(shader);
        if (GL20C.glGetProgrami(linked, GL20C.GL_LINK_STATUS) == 0) {
            WhrvEnv.LOGGER.warn("Indirect command link failed: {}", GL20C.glGetProgramInfoLog(linked));
            GL20C.glDeleteProgram(linked);
            failed = true;
            return 0;
        }
        program = linked;
        return program;
    }

    public static boolean draw(int mode, int type, long indirect, long drawCountOffset, int maxDrawCount, int stride, int drawBuffer, int parameterBuffer) {
        if (!WhrvGpuIndirect.supported() || (stride != 0 && stride % 4 != 0) || indirect % 4L != 0L || drawCountOffset % 4L != 0L) {
            return false;
        }
        int drawProgram = GL11C.glGetInteger(35725);
        if (drawProgram == 0 || !WhrvGpuIndirect.programReady(drawProgram)) {
            return false;
        }
        int compute = WhrvGpuIndirect.program();
        if (compute == 0) {
            return false;
        }
        Site site = SITES.computeIfAbsent(drawCountOffset, k -> new Site());
        site.poll();
        int limit = Math.min(maxDrawCount, site.limit());
        if (limit <= 0) {
            return true;
        }
        site.ensure(limit);
        site.capture(parameterBuffer, drawCountOffset);
        int step = stride == 0 ? 20 : stride;
        GL42C.glMemoryBarrier(8192 | 64 | 512);
        GL20C.glUseProgram(compute);
        GL30C.glUniform1ui(0, (int)(indirect / 4L));
        GL30C.glUniform1ui(1, (int)(drawCountOffset / 4L));
        GL30C.glUniform1ui(2, limit);
        GL30C.glUniform1ui(3, step / 4);
        GL30C.glBindBufferBase(GL_SHADER_STORAGE_BUFFER, COMMAND_BINDING, drawBuffer);
        GL30C.glBindBufferBase(GL_SHADER_STORAGE_BUFFER, COUNT_BINDING, parameterBuffer);
        GL30C.glBindBufferBase(GL_SHADER_STORAGE_BUFFER, BASE_BINDING, site.bases);
        GL30C.glBindBufferBase(GL_SHADER_STORAGE_BUFFER, 13, site.commands);
        GL43C.glDispatchCompute((limit + 63) / 64, 1, 1);
        GL42C.glMemoryBarrier(8192 | 64);
        GL20C.glUseProgram(drawProgram);
        GL15C.glBindBuffer(WhrvIndirect.GL_DRAW_INDIRECT_BUFFER, site.commands);
        int indexSize = type == 5125 ? 4 : (type == 5123 ? 2 : 1);
        for (int i = 0; i < limit; ++i) {
            GL20C.glUniform1i(DRAW_SLOT_LOCATION, i + 1);
            GL40C.glDrawElementsIndirect(mode, type, (long)i * 20L);
        }
        GL20C.glUniform1i(DRAW_SLOT_LOCATION, 0);
        GL15C.glBindBuffer(WhrvIndirect.GL_DRAW_INDIRECT_BUFFER, drawBuffer);
        ++WhrvStatus.indirectCalls;
        WhrvStatus.lastDrawCount = site.lastCount;
        WhrvStatus.indirectDraws += (long)limit;
        if (!logged) {
            logged = true;
            WhrvEnv.LOGGER.info("Indirect draws issued on the GPU (no per-frame readback of draw commands)");
        }
        return true;
    }

    private static int readWord(int buffer) {
        if (word == null) {
            word = MemoryUtil.memAlloc(4).order(ByteOrder.nativeOrder());
        }
        word.clear();
        WhrvBuffers.read(buffer, 0L, 4L, MemoryUtil.memAddress(word));
        return word.getInt(0);
    }

    private static final class Site {
        private final int[] ring = new int[RING];
        private final long[] fences = new long[RING];
        private int next;
        private int lastCount = 512;
        private int peak = 512;
        private int commands;
        private int bases;
        private int capacity;

        private void poll() {
            for (int i = 0; i < RING; ++i) {
                if (this.fences[i] == 0L || GL32C.glGetSynci(this.fences[i], GL_SYNC_STATUS, null) != GL_SIGNALED) continue;
                GL32C.glDeleteSync(this.fences[i]);
                this.fences[i] = 0L;
                this.lastCount = Math.max(0, WhrvGpuIndirect.readWord(this.ring[i]));
                this.peak = Math.max(this.lastCount, this.peak - Math.max(1, this.peak / 32));
            }
        }

        private int limit() {
            int base = Math.max(this.lastCount, this.peak);
            return base + base / 4 + 64;
        }

        private void ensure(int limit) {
            if (this.commands == 0) {
                this.commands = GL15C.glGenBuffers();
                this.bases = GL15C.glGenBuffers();
                for (int i = 0; i < RING; ++i) {
                    this.ring[i] = GL15C.glGenBuffers();
                    GL15C.glBindBuffer(GL_COPY_WRITE_BUFFER, this.ring[i]);
                    GL15C.glBufferData(GL_COPY_WRITE_BUFFER, 4L, 35041);
                }
            }
            if (this.capacity < limit) {
                this.capacity = Math.max(limit, this.capacity * 2);
                GL15C.glBindBuffer(GL_COPY_WRITE_BUFFER, this.commands);
                GL15C.glBufferData(GL_COPY_WRITE_BUFFER, (long)this.capacity * 20L, 35040);
                GL15C.glBindBuffer(GL_COPY_WRITE_BUFFER, this.bases);
                GL15C.glBufferData(GL_COPY_WRITE_BUFFER, (long)this.capacity * 4L, 35040);
            }
        }

        private void capture(int parameterBuffer, long offset) {
            int slot = this.next;
            if (this.fences[slot] != 0L) {
                return;
            }
            this.next = (this.next + 1) % RING;
            GL15C.glBindBuffer(GL_COPY_READ_BUFFER, parameterBuffer);
            GL15C.glBindBuffer(GL_COPY_WRITE_BUFFER, this.ring[slot]);
            GL31C.glCopyBufferSubData(GL_COPY_READ_BUFFER, GL_COPY_WRITE_BUFFER, offset, 0L, 4L);
            this.fences[slot] = GL32C.glFenceSync(GL_SYNC_GPU_COMMANDS_COMPLETE, 0);
        }
    }
}
