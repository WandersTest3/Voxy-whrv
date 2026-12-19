package me.wanderstest3.voxywhrv;

import org.lwjgl.opengl.GL33C;

public final class WhrvSamplers {
    private static final int GL_TEXTURE_MAG_FILTER = 10240;
    private static final int GL_TEXTURE_MIN_FILTER = 10241;
    private static final int GL_TEXTURE_WRAP_S = 10242;
    private static final int GL_TEXTURE_WRAP_T = 10243;
    private static final int GL_TEXTURE_COMPARE_MODE = 34892;
    private static final int GL_NEAREST = 9728;
    private static final int GL_CLAMP_TO_EDGE = 33071;
    private static int depth;
    private static boolean logged;

    private WhrvSamplers() {
    }

    public static int depth() {
        if (depth == 0) {
            depth = GL33C.glGenSamplers();
            GL33C.glSamplerParameteri(depth, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
            GL33C.glSamplerParameteri(depth, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
            GL33C.glSamplerParameteri(depth, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
            GL33C.glSamplerParameteri(depth, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
            GL33C.glSamplerParameteri(depth, GL_TEXTURE_COMPARE_MODE, 0);
        }
        return depth;
    }

    public static void bindDepth(int unit) {
        if (!WhrvConfig.depthSamplerEnabled()) {
            return;
        }
        GL33C.glBindSampler(unit, WhrvSamplers.depth());
        if (!logged) {
            logged = true;
            WhrvEnv.LOGGER.info("Depth textures sampled by Voxy use a nearest sampler (samplers left bound by Minecraft made them incomplete on GLES)");
        }
    }
}
