package me.wanderstest3.voxywhrv;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import org.lwjgl.opengl.GL20C;
import org.lwjgl.opengl.GL31C;
import org.lwjgl.opengl.GL32C;
import org.lwjgl.opengl.GL42C;
import org.lwjgl.system.MemoryUtil;

public final class WhrvIndirect {
    public static final int GL_DRAW_INDIRECT_BUFFER = 36671;
    public static final int GL_PARAMETER_BUFFER = 33006;
    private static final int COMMAND_SIZE = 20;
    private static final int GL_COMMAND_BARRIER_BIT = 64;
    private static final int GL_BUFFER_UPDATE_BARRIER_BIT = 512;
    public static int drawBuffer;
    public static int parameterBuffer;
    private static ByteBuffer scratch;
    private static ByteBuffer countScratch;
    private static boolean locationChecked;

    private WhrvIndirect() {
    }

    public static void onBind(int target, int buffer) {
        if (target == 36671) {
            drawBuffer = buffer;
        } else if (target == 33006) {
            parameterBuffer = buffer;
        }
    }

    public static void reset() {
        drawBuffer = 0;
        parameterBuffer = 0;
    }

    private static ByteBuffer scratch(int bytes) {
        if (scratch == null || scratch.capacity() < bytes) {
            if (scratch != null) {
                MemoryUtil.memFree((ByteBuffer)scratch);
            }
            scratch = MemoryUtil.memAlloc((int)Math.max(bytes, 65536)).order(ByteOrder.nativeOrder());
        }
        scratch.clear().limit(bytes);
        return scratch;
    }

    public static void multiDrawElementsIndirectCount(int mode, int type, long indirect, long drawCountOffset, int maxDrawCount, int stride) {
        int count;
        if (!locationChecked) {
            locationChecked = true;
            int program = GL20C.glGetInteger(35725);
            int location = program == 0 ? -2 : GL20C.glGetUniformLocation((int)program, "whrv_BaseInstance");
            WhrvEnv.LOGGER.info("Base instance uniform location in program {}: {} (expected {})", program, location, 31);
        }
        if (drawBuffer == 0 || parameterBuffer == 0 || maxDrawCount <= 0) {
            ++WhrvStatus.indirectSkipped;
            return;
        }
        if (WhrvGpuIndirect.draw(mode, type, indirect, drawCountOffset, maxDrawCount, stride, drawBuffer, parameterBuffer)) {
            return;
        }
        ++WhrvStatus.indirectCalls;
        GL42C.glMemoryBarrier(GL_BUFFER_UPDATE_BARRIER_BIT | GL_COMMAND_BARRIER_BIT);
        if (countScratch == null) {
            countScratch = MemoryUtil.memAlloc(4).order(ByteOrder.nativeOrder());
        }
        countScratch.clear();
        WhrvBuffers.read(parameterBuffer, drawCountOffset, 4L, MemoryUtil.memAddress((ByteBuffer)countScratch));
        WhrvStatus.lastDrawCount = count = Math.min(countScratch.getInt(0), maxDrawCount);
        if (count > 0) {
            WhrvStatus.indirectDraws += (long)count;
        }
        if (count <= 0) {
            return;
        }
        int step = stride == 0 ? 20 : stride;
        ByteBuffer commands = WhrvIndirect.scratch(count * step);
        WhrvBuffers.read(drawBuffer, indirect, (long)count * (long)step, MemoryUtil.memAddress((ByteBuffer)commands));
        int indexSize = type == 5125 ? 4 : (type == 5123 ? 2 : 1);
        int lastBase = Integer.MIN_VALUE;
        for (int i = 0; i < count; ++i) {
            int base = i * step;
            int elements = commands.getInt(base);
            int instances = commands.getInt(base + 4);
            if (elements == 0 || instances == 0) continue;
            long firstIndex = Integer.toUnsignedLong(commands.getInt(base + 8));
            int baseVertex = commands.getInt(base + 12);
            int baseInstance = commands.getInt(base + 16);
            if (baseInstance != lastBase) {
                GL20C.glUniform1i(31, (int)baseInstance);
                lastBase = baseInstance;
            }
            if (instances == 1) {
                GL32C.glDrawElementsBaseVertex((int)mode, (int)elements, (int)type, (long)(firstIndex * (long)indexSize), (int)baseVertex);
                continue;
            }
            GL32C.glDrawElementsInstancedBaseVertex((int)mode, (int)elements, (int)type, (long)(firstIndex * (long)indexSize), (int)instances, (int)baseVertex);
        }
    }

    public static void drawElementsInstancedBaseInstance(int mode, int count, int type, long indices, int instances, int baseInstance) {
        GL20C.glUniform1i(31, (int)baseInstance);
        GL31C.glDrawElementsInstanced((int)mode, (int)count, (int)type, (long)indices, (int)instances);
        GL20C.glUniform1i(31, 0);
    }
}

