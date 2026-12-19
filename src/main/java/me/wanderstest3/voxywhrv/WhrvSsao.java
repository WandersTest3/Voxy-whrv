package me.wanderstest3.voxywhrv;

import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL20C;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.opengl.GL42C;
import org.lwjgl.opengl.GL43C;
import org.lwjgl.opengl.GL45C;

public final class WhrvSsao {
    private static final String RESOLVE = "#version 320 es\nlayout(local_size_x = 8, local_size_y = 8) in;\nlayout(binding = 0, rgba8) uniform writeonly highp image2D colourOut;\nlayout(binding = 1) uniform highp sampler2D colourIn;\nlayout(binding = 2) uniform highp sampler2D depthTex;\nvoid main() {\n    ivec2 p = ivec2(gl_GlobalInvocationID.xy);\n    ivec2 size = imageSize(colourOut);\n    if (p.x >= size.x || p.y >= size.y) {\n        return;\n    }\n    float depth = texelFetch(depthTex, p, 0).r;\n    vec4 colour = vec4(0.0);\n    if (depth != 0.0 && depth != 1.0) {\n        colour = texelFetch(colourIn, p, 0);\n        colour = colour == vec4(0.0) ? vec4(1.0, 0.0, 0.0, 1.0) : vec4(colour.rgb, 1.0);\n    }\n    imageStore(colourOut, p, colour);\n}\n";
    private static final int GL_COMPUTE_SHADER = 37305;
    private static final int GL_WRITE_ONLY = 35001;
    private static final int GL_RGBA8 = 32856;
    private static final int GL_RESOLVE_BARRIERS = 0x8 | 0x20 | 0x400;
    private static int program;
    private static boolean failed;
    private static int readFb;
    private static int drawFb;
    private static boolean logged;
    private static boolean useBlit;

    private WhrvSsao() {
    }

    public static boolean bypass() {
        return switch (WhrvConfig.ssaoMode()) {
            case ON -> false;
            case OFF -> true;
            case AUTO -> WhrvStatus.glesMode;
        };
    }

    private static int program() {
        if (program != 0 || failed) {
            return program;
        }
        int shader = GL20C.glCreateShader(GL_COMPUTE_SHADER);
        GL20C.glShaderSource(shader, RESOLVE);
        GL20C.glCompileShader(shader);
        if (GL20C.glGetShaderi(shader, GL20C.GL_COMPILE_STATUS) == 0) {
            WhrvEnv.LOGGER.warn("SSAO resolve shader failed: {}", GL20C.glGetShaderInfoLog(shader));
            GL20C.glDeleteShader(shader);
            failed = true;
            return 0;
        }
        int linked = GL20C.glCreateProgram();
        GL20C.glAttachShader(linked, shader);
        GL20C.glLinkProgram(linked);
        GL20C.glDeleteShader(shader);
        if (GL20C.glGetProgrami(linked, GL20C.GL_LINK_STATUS) == 0) {
            WhrvEnv.LOGGER.warn("SSAO resolve link failed: {}", GL20C.glGetProgramInfoLog(linked));
            GL20C.glDeleteProgram(linked);
            failed = true;
            return 0;
        }
        program = linked;
        return program;
    }

    public static void resolve(int source, int target, int depth, int width, int height) {
        int resolve = WhrvConfig.ssaoResolveEnabled() ? WhrvSsao.program() : 0;
        if (resolve == 0) {
            WhrvSsao.copy(source, target, width, height);
            return;
        }
        int previous = GL11C.glGetInteger(GL20C.GL_CURRENT_PROGRAM);
        GL20C.glUseProgram(resolve);
        GL42C.glBindImageTexture(0, target, 0, false, 0, GL_WRITE_ONLY, GL_RGBA8);
        GL45C.glBindTextureUnit(1, source);
        GL33C.glBindSampler(1, 0);
        GL45C.glBindTextureUnit(2, depth);
        WhrvSamplers.bindDepth(2);
        GL43C.glDispatchCompute((width + 7) / 8, (height + 7) / 8, 1);
        GL42C.glMemoryBarrier(GL_RESOLVE_BARRIERS);
        GL42C.glBindImageTexture(0, 0, 0, false, 0, GL_WRITE_ONLY, GL_RGBA8);
        GL45C.glBindTextureUnit(1, 0);
        GL45C.glBindTextureUnit(2, 0);
        GL33C.glBindSampler(2, 0);
        GL20C.glUseProgram(previous);
        if (!logged) {
            logged = true;
            WhrvEnv.LOGGER.info("SSAO replaced with an opaque resolve pass (LoD alpha restored to 1)");
        }
    }

    public static void copy(int source, int target, int width, int height) {
        if (!useBlit) {
            while (GL11C.glGetError() != 0) {
            }
            GL43C.glCopyImageSubData(source, 3553, 0, 0, 0, 0, target, 3553, 0, 0, 0, 0, width, height, 1);
            int error = GL11C.glGetError();
            if (error == 0) {
                if (!logged) {
                    logged = true;
                    WhrvEnv.LOGGER.info("SSAO replaced with a direct colour copy (glCopyImageSubData)");
                }
                return;
            }
            useBlit = true;
            WhrvEnv.LOGGER.warn("glCopyImageSubData failed (0x{}), using a framebuffer blit", Integer.toHexString(error));
        }
        if (readFb == 0) {
            readFb = GL45C.glCreateFramebuffers();
            drawFb = GL45C.glCreateFramebuffers();
        }
        GL45C.glNamedFramebufferTexture(readFb, 36064, source, 0);
        GL45C.glNamedFramebufferTexture(drawFb, 36064, target, 0);
        GL45C.glNamedFramebufferReadBuffer(readFb, 36064);
        GL45C.glNamedFramebufferDrawBuffer(drawFb, 36064);
        GL45C.glBlitNamedFramebuffer(readFb, drawFb, 0, 0, width, height, 0, 0, width, height, 16384, 9728);
    }
}
