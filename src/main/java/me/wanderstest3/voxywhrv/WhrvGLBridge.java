package me.wanderstest3.voxywhrv;

import java.lang.reflect.Field;
import java.util.Locale;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL30C;
import org.lwjgl.opengl.GL32C;
import org.lwjgl.opengl.GLCapabilities;
import org.lwjgl.system.FunctionProvider;

public final class WhrvGLBridge {
    private static final String[] FUNCTIONS = new String[]{"glAttachShader", "glBindBuffer", "glBindBufferBase", "glBindBufferRange", "glBindFramebuffer", "glBindImageTexture", "glBindSampler", "glBindTextureUnit", "glBindVertexArray", "glBlendEquation", "glBlendFunc", "glBlendFuncSeparate", "glBlendFuncSeparateiARB", "glBlitNamedFramebuffer", "glCheckNamedFramebufferStatus", "glClearNamedBufferData", "glClearNamedBufferSubData", "glClearNamedFramebufferfi", "glClearNamedFramebufferfv", "glClearNamedFramebufferiv", "glClearTexImage", "glColorMask", "glCopyImageSubData", "glNamedFramebufferReadBuffer", "glCompileShader", "glCopyNamedBufferSubData", "glCreateBuffers", "glCreateFramebuffers", "glCreateProgram", "glCreateRenderbuffers", "glCreateSamplers", "glCreateShader", "glCreateTextures", "glCreateVertexArrays", "glDeleteBuffers", "glDeleteFramebuffers", "glDeleteProgram", "glDeleteQueries", "glDeleteRenderbuffers", "glDeleteSamplers", "glDeleteShader", "glDeleteSync", "glDeleteTextures", "glDeleteVertexArrays", "glDepthFunc", "glDepthMask", "glDetachShader", "glDisable", "glDisablei", "glDispatchCompute", "glDispatchComputeIndirect", "glDrawArrays", "glDrawElements", "glDrawElementsIndirect", "glDrawElementsInstanced", "glDrawElementsInstancedBaseInstance", "glEnable", "glEnableVertexArrayAttrib", "glEnablei", "glFenceSync", "glFinish", "glFlush", "glFlushMappedNamedBufferRange", "glFrontFace", "glGenQueries", "glGenSamplers", "glGenTextures", "glGenVertexArrays", "glGetError", "glGetInteger64v", "glGetIntegeri_v", "glGetIntegerv", "glGetNamedBufferSubData", "glGetProgramInfoLog", "glGetProgramiv", "glGetQueryObjecti64v", "glGetQueryObjectiv", "glGetShaderInfoLog", "glGetShaderiv", "glGetString", "glGetSynciv", "glGetTextureImage", "glGetTextureLevelParameteriv", "glLinkProgram", "glMapNamedBuffer", "glMapNamedBufferRange", "glMemoryBarrier", "glMultiDrawElementsIndirect", "glMultiDrawElementsIndirectCount", "glMultiDrawElementsIndirectCountARB", "glNamedBufferStorage", "glNamedFramebufferDrawBuffer", "glNamedFramebufferDrawBuffers", "glNamedFramebufferRenderbuffer", "glNamedFramebufferTexture", "glNamedRenderbufferStorage", "glObjectLabel", "glPixelStorei", "glPolygonMode", "glProvokingVertex", "glQueryCounter", "glSamplerParameteri", "glShaderSource", "glStencilFunc", "glStencilMask", "glStencilOp", "glTextureBarrier", "glTextureParameterf", "glTextureParameteri", "glTextureStorage2D", "glTextureSubImage2D", "glTextureView", "glUniform1f", "glUniform1i", "glUniform1ui", "glUniform2f", "glUniform4f", "glUniformMatrix4fv", "glUnmapNamedBuffer", "glUseProgram", "glVertexArrayAttribFormat", "glVertexArrayAttribIFormat", "glVertexArrayElementBuffer", "glVertexArrayVertexBuffer", "glViewport", "glGetNamedBufferParameteriv", "glNamedBufferData", "glNamedBufferSubData"};
    private static final String[] SUFFIXES = new String[]{"ARB", "EXT", "OES", "KHR"};
    private static boolean done;

    private WhrvGLBridge() {
    }

    public static synchronized void patch() {
        FunctionProvider provider;
        GLCapabilities caps;
        if (done) {
            return;
        }
        done = true;
        try {
            WhrvStatus.glVendor = String.valueOf(GL11C.glGetString(7936));
            WhrvStatus.glRenderer = String.valueOf(GL11C.glGetString(7937));
            WhrvStatus.glVersion = String.valueOf(GL11C.glGetString(7938));
        }
        catch (Throwable t) {
            WhrvEnv.LOGGER.warn("Failed to query GL strings", t);
        }
        WhrvEnv.LOGGER.info("GL: {} | {} | {}", WhrvStatus.glVendor, WhrvStatus.glRenderer, WhrvStatus.glVersion);
        String id = (WhrvStatus.glVendor + " " + WhrvStatus.glRenderer + " " + WhrvStatus.glVersion).toLowerCase(Locale.ROOT);
        boolean desktopDriver = id.contains("mesa") || id.contains("zink");
        WhrvStatus.glesMode = switch (WhrvConfig.glesCompat()) {
            case ON -> true;
            case OFF -> false;
            case AUTO -> WhrvEnv.ANDROID && !desktopDriver;
        };
        WhrvStatus.mgFork = WhrvGLBridge.hasExtension("GL_WHRV_mobileglues");
        if (WhrvStatus.mgFork) {
            WhrvEnv.LOGGER.info("MobileGlues WHRV fork detected: native buffer clears, buffer readback and depth filtering");
        }
        WhrvEnv.LOGGER.info("GLES compatibility layer: {}", (WhrvStatus.glesMode ? "enabled (shader translation + base instance emulation)" : "disabled"));
        try {
            caps = GL.getCapabilities();
            provider = GL.getFunctionProvider();
        }
        catch (Throwable t) {
            WhrvEnv.LOGGER.error("GL capabilities unavailable", t);
            return;
        }
        if (provider == null) {
            WhrvEnv.LOGGER.error("GL function provider unavailable");
            return;
        }
        int patched = 0;
        StringBuilder missing = new StringBuilder();
        StringBuilder recovered = new StringBuilder();
        for (String name : FUNCTIONS) {
            try {
                Field field = GLCapabilities.class.getField(name);
                if (field.getLong(caps) != 0L) continue;
                long address = WhrvGLBridge.resolve(provider, name);
                if (address != 0L) {
                    WhrvUnsafe.putLong(caps, field, address);
                    ++patched;
                    recovered.append(' ').append(name);
                    continue;
                }
                missing.append(' ').append(name);
            }
            catch (NoSuchFieldException field) {
            }
            catch (Throwable t) {
                WhrvEnv.LOGGER.warn("Failed to bridge {}", name, t);
            }
        }
        WhrvStatus.glPatched = patched;
        WhrvEnv.LOGGER.info("GL bridge: {} functions recovered from the driver:{}", patched, recovered);
        if (WhrvEnv.ANDROID) {
            WhrvGLBridge.limitGeometryBuffer();
            WhrvStatus.dsaWorking = WhrvBuffers.probeDsa();
            if (WhrvStatus.dsaWorking) {
                WhrvBuffers.probe();
            } else {
                WhrvEnv.LOGGER.error("The renderer does not implement Direct State Access (glCreateBuffers returned 0). Voxy will be disabled to avoid a crash. Enable 'Direct State Access' (enableExtDirectStateAccess) in MobileGlues settings or update MobileGlues");
            }
        }
        if (!missing.isEmpty()) {
            WhrvEnv.LOGGER.warn("GL functions not exported by the renderer:{}", missing);
        }
    }

    private static long resolve(FunctionProvider provider, String name) {
        long address = provider.getFunctionAddress(name);
        if (address != 0L) {
            return address;
        }
        String base = name;
        for (String suffix : SUFFIXES) {
            if (!name.endsWith(suffix) || (address = provider.getFunctionAddress((base = name.substring(0, name.length() - suffix.length())))) == 0L) continue;
            return address;
        }
        for (String suffix : SUFFIXES) {
            address = provider.getFunctionAddress((base + suffix));
            if (address == 0L) continue;
            return address;
        }
        return 0L;
    }

    private static void limitGeometryBuffer() {
        try {
            long currentMB;
            long limit;
            WhrvStatus.maxStorageBlock = limit = GL32C.glGetInteger64(37086);
            WhrvEnv.LOGGER.info("GL_MAX_SHADER_STORAGE_BLOCK_SIZE: {} MB", (limit >> 20));
            if (limit <= 0L) {
                return;
            }
            long limitMB = limit >> 20;
            String current = System.getProperty("voxy.geometryBufferSizeOverrideMB", "");
            long l = currentMB = current.isEmpty() ? Long.MAX_VALUE : Long.parseLong(current);
            if (currentMB > limitMB) {
                System.setProperty("voxy.geometryBufferSizeOverrideMB", Long.toString(limitMB));
                WhrvEnv.LOGGER.info("Voxy geometry buffer reduced to {} MB to fit the shader storage block limit", limitMB);
            }
        }
        catch (Throwable t) {
            WhrvEnv.LOGGER.warn("Failed to query the shader storage block limit", t);
        }
    }

    private static boolean hasExtension(String name) {
        try {
            String all = GL11C.glGetString(7939);
            if (all != null && (" " + all + " ").contains(" " + name + " ")) {
                return true;
            }
        }
        catch (Throwable all) {

        }
        try {
            int count = GL11C.glGetInteger(33309);
            for (int i = 0; i < count; ++i) {
                if (!name.equals(GL30C.glGetStringi(7939, (int)i))) continue;
                return true;
            }
        }
        catch (Throwable throwable) {

        }
        return false;
    }
}

