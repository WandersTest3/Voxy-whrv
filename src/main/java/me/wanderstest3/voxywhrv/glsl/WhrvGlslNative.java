package me.wanderstest3.voxywhrv.glsl;

public final class WhrvGlslNative {
    private WhrvGlslNative() {
    }

    public static void load(String path) {
        System.load(path);
    }

    public static native String translate(String var0, int var1, int var2, String[] var3);

    public static native String version();
}

