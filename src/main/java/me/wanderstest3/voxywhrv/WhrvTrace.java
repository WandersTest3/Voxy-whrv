package me.wanderstest3.voxywhrv;

import java.nio.file.Files;
import java.nio.file.Path;
import org.lwjgl.opengl.GL11C;

public final class WhrvTrace {
    private static final int FRAMES = 3;
    private static int frame;
    private static boolean started;

    private WhrvTrace() {
    }

    public static String memory() {
        StringBuilder out = new StringBuilder();
        try {
            for (String line : Files.readAllLines(Path.of("/proc/self/status"))) {
                if (line.startsWith("VmRSS:") || line.startsWith("VmSwap:")) {
                    out.append(line.replaceAll("\\s+", " ")).append("; ");
                }
            }
            for (String line : Files.readAllLines(Path.of("/proc/meminfo"))) {
                if (line.startsWith("MemAvailable:") || line.startsWith("MemTotal:")) {
                    out.append(line.replaceAll("\\s+", " ")).append("; ");
                }
            }
        } catch (Exception e) {
            out.append("memory unavailable");
        }
        Runtime runtime = Runtime.getRuntime();
        out.append("heap ").append((runtime.totalMemory() - runtime.freeMemory()) >> 20).append("/").append(runtime.maxMemory() >> 20).append(" MB");
        return out.toString();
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
        WhrvEnv.LOGGER.info("Frame {} reached {} (glError={}) [{}]", frame, name, error, WhrvTrace.memory());
    }

    private static volatile long monitorUntil;
    private static Thread monitor;

    private static synchronized void startMonitor() {
        monitorUntil = System.currentTimeMillis() + 60000L;
        if (monitor != null && monitor.isAlive()) {
            return;
        }
        monitor = new Thread(() -> {
            while (System.currentTimeMillis() < monitorUntil) {
                WhrvEnv.LOGGER.info("Memory: {}", WhrvTrace.memory());
                try {
                    Thread.sleep(1000L);
                } catch (InterruptedException e) {
                    return;
                }
            }
        }, "voxywhrv-memory");
        monitor.setDaemon(true);
        monitor.start();
    }

    public static void rearm(String reason) {
        frame = 0;
        if (WhrvEnv.ANDROID) {
            WhrvTrace.startMonitor();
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

