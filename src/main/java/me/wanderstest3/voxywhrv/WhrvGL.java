package me.wanderstest3.voxywhrv;

import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GLCapabilities;

public final class WhrvGL {
    public static volatile boolean CORE_INDIRECT_COUNT;

    private WhrvGL() {
    }

    public static long resolveIndirectCount(long arbAddress) {
        long placeholder;
        if (!WhrvStatus.dsaWorking) {
            CORE_INDIRECT_COUNT = false;
            return 0L;
        }
        if (arbAddress != 0L) {
            CORE_INDIRECT_COUNT = false;
            return arbAddress;
        }
        GLCapabilities caps = GL.getCapabilities();
        long core = caps.glMultiDrawElementsIndirectCount;
        if (core != 0L) {
            CORE_INDIRECT_COUNT = true;
            WhrvEnv.LOGGER.info("GL_ARB_indirect_parameters missing, using core OpenGL 4.6 glMultiDrawElementsIndirectCount");
            return core;
        }
        if (WhrvStatus.glesMode && (placeholder = GL.getFunctionProvider().getFunctionAddress("glDrawElements")) != 0L) {
            WhrvEnv.LOGGER.info("Indirect count not exported by the renderer, using the CPU emulation of the GLES layer");
            return placeholder;
        }
        WhrvEnv.LOGGER.warn("Renderer exposes neither GL_ARB_indirect_parameters nor OpenGL 4.6 indirect count. Voxy will stay disabled. Use Zink (Turnip) or MobileGlues with OpenGL 4.6 enabled");
        return 0L;
    }
}

