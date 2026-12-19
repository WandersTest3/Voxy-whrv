package me.wanderstest3.voxywhrv;

import org.lwjgl.opengl.GL11C;

public final class WhrvTrace {
    private static final int FRAMES = 3;
    private static int frame;
    private static boolean started;

    private WhrvTrace() {
    }

    public static void minecraftStep(String name) {
        if (started) {
            WhrvTrace.step(name);
        }
    }

    public static void step(String name) {
        if (name.equals("pipeline setup")) {
            started = true;
        }
        if (frame >= 3 || !WhrvEnv.ANDROID) {
            return;
        }
        GL11C.glFinish();
        int error = GL11C.glGetError();
        WhrvEnv.LOGGER.info("Frame {} reached {} (glError={})", frame, name, error);
    }

    public static void rearm(String reason) {
        frame = 0;
        if (WhrvEnv.ANDROID) {
            GL11C.glFinish();
            WhrvEnv.LOGGER.info("Frame trace restarted: {} (glError={})", reason, GL11C.glGetError());
        }
    }

    public static void endFrame() {
        if (frame < 3) {
            WhrvTrace.step("frame end");
            ++frame;
        }
    }
}

