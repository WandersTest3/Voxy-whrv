package me.wanderstest3.voxywhrv;

import java.lang.reflect.Field;
import sun.misc.Unsafe;

public final class WhrvUnsafe {
    private static final Unsafe UNSAFE;

    private WhrvUnsafe() {
    }

    public static void putLong(Object target, Field field, long value) {
        UNSAFE.putLongVolatile(target, UNSAFE.objectFieldOffset(field), value);
    }

    static {
        try {
            Field f = Unsafe.class.getDeclaredField("theUnsafe");
            f.setAccessible(true);
            UNSAFE = (Unsafe)f.get(null);
        }
        catch (Exception e) {
            throw new ExceptionInInitializerError(e);
        }
    }
}

