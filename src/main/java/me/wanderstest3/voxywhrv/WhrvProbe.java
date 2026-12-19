package me.wanderstest3.voxywhrv;

import java.nio.ByteBuffer;
import java.util.Locale;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL13C;
import org.lwjgl.opengl.GL15C;
import org.lwjgl.opengl.GL20C;
import org.lwjgl.opengl.GL30C;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.opengl.GL42C;
import org.lwjgl.opengl.GL43C;
import org.lwjgl.opengl.GL45C;
import org.lwjgl.system.MemoryUtil;

public final class WhrvProbe {
    private static final String SOURCE = "#version 320 es\nlayout(local_size_x = 8, local_size_y = 8) in;\nlayout(binding = 0) uniform highp sampler2D tex0;\nlayout(binding = 1) uniform highp sampler2D tex1;\nlayout(binding = 2) uniform highp sampler2D tex2;\nlayout(binding = 0, std430) buffer ProbeOut {\n    float values[15];\n    uint lodPixels;\n    uint skyPixels;\n};\nconst vec2 POINTS[5] = vec2[5](vec2(0.50, 0.50), vec2(0.25, 0.25), vec2(0.75, 0.25), vec2(0.25, 0.75), vec2(0.75, 0.75));\nvoid main() {\n    ivec2 s0 = textureSize(tex0, 0);\n    ivec2 s1 = textureSize(tex1, 0);\n    ivec2 s2 = textureSize(tex2, 0);\n    ivec2 p = ivec2(gl_GlobalInvocationID.xy);\n    if (p.x == 0 && p.y == 0) {\n        for (int i = 0; i < 5; i++) {\n            values[i] = texelFetch(tex0, ivec2(vec2(s0) * POINTS[i]), 0).x;\n            values[5 + i] = texelFetch(tex1, ivec2(vec2(s1) * POINTS[i]), 0).x;\n            values[10 + i] = texelFetch(tex2, ivec2(vec2(s2) * POINTS[i]), 0).x;\n        }\n    }\n    if (p.x >= s1.x || p.y >= s1.y) {\n        return;\n    }\n    float d = texelFetch(tex1, p, 0).x;\n    if (d > 0.0 && d < 1.0) {\n        atomicAdd(lodPixels, 1u);\n    }\n    ivec2 q = ivec2(vec2(p) * vec2(s0) / vec2(s1));\n    if (texelFetch(tex0, q, 0).x == 0.0) {\n        atomicAdd(skyPixels, 1u);\n    }\n}\n";
    private static final int GL_COMPUTE_SHADER = 37305;
    private static final int MAX_REQUESTS = 6;
    private static int requests;
    private static final int GL_PACK_ROW_LENGTH = 3330;
    private static final int GL_PACK_SKIP_ROWS = 3331;
    private static final int GL_PACK_SKIP_PIXELS = 3332;
    private static final int GL_PACK_ALIGNMENT = 3333;
    private static final int GL_PIXEL_PACK_BUFFER = 35051;
    private static final int GL_PIXEL_PACK_BUFFER_BINDING = 35053;
    private static final int GL_SHADER_STORAGE_BUFFER = 37074;
    private static int program;
    private static int buffer;
    private static int sampler;
    private static int readFb;
    private static boolean failed;
    private static volatile boolean requested;
    public static volatile String result;
    private static ByteBuffer before;
    private static int outputFb;
    private static int outputWidth;
    private static int outputHeight;
    private static int probeWidth;
    private static int probeHeight;

    private WhrvProbe() {
    }

    public static void request() {
        if (requests >= MAX_REQUESTS) {
            requested = false;
            result = "off";
            return;
        }
        ++requests;
        requested = WhrvConfig.debugProbe();
    }

    public static boolean pending() {
        return requested && !failed;
    }

    private static boolean init() {
        if (program != 0) {
            return true;
        }
        int shader = GL20C.glCreateShader(37305);
        GL20C.glShaderSource((int)shader, SOURCE);
        GL20C.glCompileShader((int)shader);
        if (GL20C.glGetShaderi((int)shader, 35713) == 0) {
            WhrvEnv.LOGGER.warn("Depth probe shader failed: {}", GL20C.glGetShaderInfoLog((int)shader));
            GL20C.glDeleteShader((int)shader);
            failed = true;
            return false;
        }
        program = GL20C.glCreateProgram();
        GL20C.glAttachShader((int)program, (int)shader);
        GL20C.glLinkProgram((int)program);
        GL20C.glDeleteShader((int)shader);
        if (GL20C.glGetProgrami((int)program, 35714) == 0) {
            WhrvEnv.LOGGER.warn("Depth probe link failed: {}", GL20C.glGetProgramInfoLog((int)program));
            failed = true;
            return false;
        }
        buffer = GL45C.glCreateBuffers();
        GL45C.nglNamedBufferData((int)buffer, 128L, 0L, 35048);
        sampler = GL33C.glGenSamplers();
        GL33C.glSamplerParameteri((int)sampler, 10241, 9728);
        GL33C.glSamplerParameteri((int)sampler, 10240, 9728);
        GL33C.glSamplerParameteri((int)sampler, 34892, 0);
        readFb = GL45C.glCreateFramebuffers();
        return true;
    }

    private static String depths(int vanilla, int voxy, int bounding) {
        int active = GL11C.glGetInteger(34016);
        int[] textures = new int[3];
        int[] samplers = new int[3];
        for (int i = 0; i < 3; ++i) {
            GL13C.glActiveTexture((int)(33984 + i));
            textures[i] = GL11C.glGetInteger(32873);
            samplers[i] = GL11C.glGetInteger(35097);
        }
        GL13C.glActiveTexture((int)active);
        int previousProgram = GL11C.glGetInteger(35725);
        int previousSsbo = GL30C.glGetIntegeri(37075, 0);
        GL45C.glBindTextureUnit(0, (int)vanilla);
        GL45C.glBindTextureUnit(1, (int)voxy);
        GL45C.glBindTextureUnit(2, (int)bounding);
        for (int i = 0; i < 3; ++i) {
            GL33C.glBindSampler((int)i, (int)sampler);
        }
        GL20C.glUseProgram((int)program);
        GL30C.glBindBufferBase(37074, 0, (int)buffer);
        long zero = MemoryUtil.nmemCalloc(1L, 68L);
        GL45C.nglNamedBufferSubData((int)buffer, 0L, 68L, (long)zero);
        MemoryUtil.nmemFree((long)zero);
        GL42C.glMemoryBarrier(-1);
        GL43C.glDispatchCompute((int)((probeWidth + 7) / 8), (int)((probeHeight + 7) / 8), 1);
        GL42C.glMemoryBarrier(-1);
        long data = MemoryUtil.nmemAlloc(68L);
        StringBuilder out = new StringBuilder();
        try {
            WhrvBuffers.read(buffer, 0L, 68L, data);
            String[] names = new String[]{"vanilla", "voxy", "bounding"};
            for (int t = 0; t < 3; ++t) {
                out.append(names[t]).append('=');
                for (int i = 0; i < 5; ++i) {
                    out.append(String.format(Locale.ROOT, "%.4f", Float.valueOf(MemoryUtil.memGetFloat((long)(data + ((long)t * 5L + (long)i) * 4L)))));
                    out.append(i < 4 ? "," : " ");
                }
            }
            out.append("lodDepthPixels=").append(Integer.toUnsignedLong(MemoryUtil.memGetInt((long)(data + 60L))));
            out.append(" skyPixels=").append(Integer.toUnsignedLong(MemoryUtil.memGetInt((long)(data + 64L))));
        }
        finally {
            MemoryUtil.nmemFree((long)data);
        }
        GL30C.glBindBufferBase(37074, 0, (int)previousSsbo);
        GL20C.glUseProgram((int)previousProgram);
        for (int i = 0; i < 3; ++i) {
            GL45C.glBindTextureUnit((int)i, (int)textures[i]);
            GL33C.glBindSampler((int)i, (int)samplers[i]);
        }
        return out.toString().trim();
    }

    private static String colour(String name, int texture, int width, int height) {
        if (texture == 0 || width <= 0 || height <= 0) {
            return name + "=-";
        }
        int previousRead = GL11C.glGetInteger(36010);
        GL45C.glNamedFramebufferTexture((int)readFb, 36064, (int)texture, 0);
        GL30C.glBindFramebuffer(36008, (int)readFb);
        ByteBuffer pixels = MemoryUtil.memAlloc((int)(width * height * 4));
        long visible = 0L;
        long coloured = 0L;
        try {
            WhrvProbe.readPixels(width, height, pixels);
            for (int i = 0; i < width * height; ++i) {
                int a = pixels.get(i * 4 + 3) & 0xFF;
                int rgb = pixels.get(i * 4) & 0xFF | pixels.get(i * 4 + 1) & 0xFF | pixels.get(i * 4 + 2) & 0xFF;
                if (a != 0) {
                    ++visible;
                }
                if (rgb == 0) continue;
                ++coloured;
            }
        }
        finally {
            MemoryUtil.memFree((ByteBuffer)pixels);
        }
        GL30C.glBindFramebuffer(36008, (int)previousRead);
        return name + "=" + visible + "a/" + coloured + "c of " + (long)width * (long)height;
    }

    private static void readPixels(int width, int height, ByteBuffer pixels) {
        int[] names = {GL_PACK_ROW_LENGTH, GL_PACK_SKIP_ROWS, GL_PACK_SKIP_PIXELS, GL_PACK_ALIGNMENT};
        int[] saved = new int[names.length];
        for (int i = 0; i < names.length; ++i) {
            saved[i] = GL11C.glGetInteger(names[i]);
        }
        int packBuffer = GL11C.glGetInteger(GL_PIXEL_PACK_BUFFER_BINDING);
        GL15C.glBindBuffer(GL_PIXEL_PACK_BUFFER, 0);
        GL11C.glPixelStorei(GL_PACK_ROW_LENGTH, 0);
        GL11C.glPixelStorei(GL_PACK_SKIP_ROWS, 0);
        GL11C.glPixelStorei(GL_PACK_SKIP_PIXELS, 0);
        GL11C.glPixelStorei(GL_PACK_ALIGNMENT, 1);
        try {
            GL11C.glReadPixels(0, 0, width, height, 6408, 5121, pixels);
        } finally {
            for (int i = 0; i < names.length; ++i) {
                GL11C.glPixelStorei(names[i], saved[i]);
            }
            GL15C.glBindBuffer(GL_PIXEL_PACK_BUFFER, packBuffer);
        }
    }

    private static ByteBuffer readOutput(int fb, int width, int height) {
        int previousRead = GL11C.glGetInteger(36010);
        GL30C.glBindFramebuffer(36008, (int)fb);
        ByteBuffer pixels = MemoryUtil.memAlloc((int)(width * height * 4));
        WhrvProbe.readPixels(width, height, pixels);
        GL30C.glBindFramebuffer(36008, (int)previousRead);
        return pixels;
    }

    public static void beginOutput(int fb, int width, int height) {
        if (before != null || fb == 0 || width <= 0 || height <= 0) {
            return;
        }
        try {
            before = WhrvProbe.readOutput(fb, width, height);
            outputFb = fb;
            outputWidth = width;
            outputHeight = height;
        }
        catch (Throwable t) {
            before = null;
            WhrvEnv.LOGGER.warn("Output probe failed", t);
        }
    }

    public static void endOutput() {
        if (before == null) {
            return;
        }
        ByteBuffer after = null;
        try {
            GL11C.glFinish();
            after = WhrvProbe.readOutput(outputFb, outputWidth, outputHeight);
            long changed = 0L;
            for (int i = 0; i < outputWidth * outputHeight; ++i) {
                if (before.getInt(i * 4) == after.getInt(i * 4)) continue;
                ++changed;
            }
            result = result + " blitted=" + changed + " of " + (long)outputWidth * (long)outputHeight;
        }
        catch (Throwable t) {
            WhrvEnv.LOGGER.warn("Output probe failed", t);
        }
        finally {
            MemoryUtil.memFree((ByteBuffer)before);
            before = null;
            if (after != null) {
                MemoryUtil.memFree((ByteBuffer)after);
            }
        }
    }

    public static void run(int vanillaDepth, int voxyDepth, int boundingDepth, int colourTex, int ssaoTex, int width, int height) {
        if (!WhrvProbe.pending()) {
            return;
        }
        requested = false;
        try {
            if (!WhrvProbe.init()) {
                return;
            }
            GL11C.glFinish();
            probeWidth = width;
            probeHeight = height;
            String depth = WhrvProbe.depths(vanillaDepth, voxyDepth, boundingDepth);
            String colours = WhrvProbe.colour("opaque", colourTex, width, height) + " " + WhrvProbe.colour("composite", ssaoTex, width, height);
            result = depth + " | " + colours;
        }
        catch (Throwable t) {
            failed = true;
            WhrvEnv.LOGGER.warn("Render probe failed", t);
        }
    }

    static {
        result = "-";
        probeWidth = 1;
        probeHeight = 1;
    }
}

