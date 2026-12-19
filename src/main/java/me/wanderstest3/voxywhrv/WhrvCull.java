package me.wanderstest3.voxywhrv;

import org.lwjgl.opengl.GL15C;
import org.lwjgl.opengl.GL20C;
import org.lwjgl.opengl.GL42C;
import org.lwjgl.opengl.GL43C;
import org.lwjgl.system.MemoryUtil;

public final class WhrvCull {
    private static final String SOURCE = "#version 320 es\nlayout(local_size_x = 128) in;\nlayout(binding = 0, std140) uniform SceneUniform {\n    mat4 MVP;\n    ivec3 baseSectionPos;\n    uint frameId;\n    vec3 cameraSubPos;\n};\nlayout(binding = 2, std430) restrict buffer VisibilityBuffer {\n    uint visibilityData[];\n};\nlayout(binding = 3, std430) readonly restrict buffer IndirectSectionLookupBuffer {\n    uint sectionCount;\n    uint indirectLookup[];\n};\nvoid main() {\n    uint i = gl_GlobalInvocationID.x;\n    if (i >= sectionCount) {\n        return;\n    }\n    uint sid = indirectLookup[i];\n    uint previous = visibilityData[sid] & 0x7fffffffu;\n    bool visibleLastFrame = previous == (frameId - 1u);\n    visibilityData[sid] = (frameId & 0x7fffffffu) | (uint(visibleLastFrame) << 31);\n}\n";
    private static final int GL_COMPUTE_SHADER = 37305;
    private static final int GL_DRAW_INDIRECT_BUFFER_BINDING = 36675;
    private static final int GL_DISPATCH_INDIRECT_BUFFER = 37102;
    private static int program;
    private static boolean failed;
    private static boolean logged;
    private static volatile int countBuffer;
    private static volatile boolean snapshotRequested;
    public static volatile String snapshot;

    private WhrvCull() {
    }

    public static boolean enabled() {
        if (failed) {
            return false;
        }
        return switch (WhrvConfig.cullFallback()) {
            case ON -> true;
            case OFF -> false;
            case AUTO -> WhrvStatus.glesMode;
        };
    }

    private static int compile() {
        int shader = GL20C.glCreateShader(37305);
        GL20C.glShaderSource((int)shader, SOURCE);
        GL20C.glCompileShader((int)shader);
        if (GL20C.glGetShaderi((int)shader, 35713) == 0) {
            WhrvEnv.LOGGER.error("Visibility fallback shader failed to compile: {}", GL20C.glGetShaderInfoLog((int)shader));
            GL20C.glDeleteShader((int)shader);
            return 0;
        }
        int prog = GL20C.glCreateProgram();
        GL20C.glAttachShader((int)prog, (int)shader);
        GL20C.glLinkProgram((int)prog);
        GL20C.glDeleteShader((int)shader);
        if (GL20C.glGetProgrami((int)prog, 35714) == 0) {
            WhrvEnv.LOGGER.error("Visibility fallback shader failed to link: {}", GL20C.glGetProgramInfoLog((int)prog));
            GL20C.glDeleteProgram((int)prog);
            return 0;
        }
        return prog;
    }

    public static boolean run() {
        if (program == 0 && (program = WhrvCull.compile()) == 0) {
            failed = true;
            return false;
        }
        int drawCountBuffer = GL15C.glGetInteger(36675);
        if (drawCountBuffer == 0) {
            return false;
        }
        countBuffer = drawCountBuffer;
        int previous = GL15C.glGetInteger(35725);
        GL20C.glUseProgram((int)program);
        GL15C.glBindBuffer(37102, (int)drawCountBuffer);
        GL42C.glMemoryBarrier(8256);
        GL43C.glDispatchComputeIndirect(0L);
        GL42C.glMemoryBarrier(8192);
        GL20C.glUseProgram((int)previous);
        if (!logged) {
            logged = true;
            WhrvEnv.LOGGER.info("Section visibility computed with the compute fallback (raster occlusion test skipped)");
        }
        return true;
    }

    public static void trackCountBuffer() {
        if (countBuffer == 0) {
            countBuffer = GL15C.glGetInteger(36675);
        }
    }

    public static void requestSnapshot() {
        snapshotRequested = true;
    }

    public static void takeSnapshot() {
        if (!snapshotRequested || countBuffer == 0) {
            return;
        }
        snapshotRequested = false;
        long data = MemoryUtil.nmemAlloc(44L);
        try {
            GL42C.glMemoryBarrier(8192);
            WhrvBuffers.read(countBuffer, 0L, 44L, data);
            snapshot = "dispatchX=" + MemoryUtil.memGetInt((long)data) + " opaque=" + MemoryUtil.memGetInt((long)(data + 12L)) + " translucent=" + MemoryUtil.memGetInt((long)(data + 16L)) + " temporal=" + MemoryUtil.memGetInt((long)(data + 20L)) + " cullCount=" + MemoryUtil.memGetInt((long)(data + 24L)) + " cullInstances=" + MemoryUtil.memGetInt((long)(data + 28L));
        }
        finally {
            MemoryUtil.nmemFree((long)data);
        }
    }

    static {
        snapshot = "-";
    }
}

