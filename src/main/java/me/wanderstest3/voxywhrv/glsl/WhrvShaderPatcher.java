package me.wanderstest3.voxywhrv.glsl;

import me.wanderstest3.voxywhrv.WhrvConfig;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import me.wanderstest3.voxywhrv.WhrvEnv;
import me.wanderstest3.voxywhrv.WhrvGpuIndirect;

public final class WhrvShaderPatcher {
    public static final int BASE_INSTANCE_LOCATION = 31;
    private static final Pattern PRINTF = Pattern.compile("\\bprintf\\s*\\(");
    private static final Pattern PROVOKING_VERTEX = Pattern.compile("\\(\\s*gl_VertexID\\s*&\\s*3\\s*\\)\\s*==\\s*1");
    private static boolean provokingLogged;
    private static final Pattern INT64_EXTENSION = Pattern.compile("(?m)^[ \\t]*#extension[ \\t]+GL_ARB_gpu_shader_int64[ \\t]*:[ \\t]*\\w+[ \\t]*$");

    private WhrvShaderPatcher() {
    }

    private static String stripPrintf(String src) {
        StringBuilder out = new StringBuilder(src.length());
        Matcher m = PRINTF.matcher(src);
        int pos = 0;
        while (m.find(pos)) {
            out.append(src, pos, m.start());
            int j = m.end();
            int depth = 1;
            boolean inString = false;
            while (j < src.length() && depth > 0) {
                char c = src.charAt(j);
                if (inString) {
                    if (c == '\\') {
                        ++j;
                    } else if (c == '"') {
                        inString = false;
                    }
                } else if (c == '"') {
                    inString = true;
                } else if (c == '(') {
                    ++depth;
                } else if (c == ')') {
                    --depth;
                }
                ++j;
            }
            int k = j;
            while (k < src.length() && (src.charAt(k) == ' ' || src.charAt(k) == '\t')) {
                ++k;
            }
            if (k < src.length() && src.charAt(k) == ';') {
                ++k;
            }
            out.append(';');
            pos = k;
        }
        out.append(src, pos, src.length());
        return out.toString();
    }

    private static String atlasRows(String src) {
        int rows = WhrvConfig.modelAtlasRows();
        if (rows >= 256) {
            return src;
        }
        String scale = "vec2(256.0, " + rows + ".0)";
        String out = src.replace("vec2(modelId&0xFFu, (modelId>>8)&0xFFu)*(1.0/(256.0))", "vec2(modelId&0xFFu, (modelId>>8)&0xFFu)*(1.0/" + scale + ")").replace("(1.0/(vec2(3.0, 2.0)*256.0))", "(1.0/(vec2(3.0, 2.0)*" + scale + "))").replace("(1.0/(vec2(3.0,2.0)*256.0))", "(1.0/(vec2(3.0,2.0)*" + scale + "))");
        if (out.contains("256.0))")) {
            WhrvEnv.LOGGER.warn("Model atlas coordinates not fully patched, LoD textures may be misplaced");
        }
        return out;
    }

    private static String insertAfterVersion(String src, String text) {
        int nl = src.indexOf(10);
        if (nl < 0 || !src.startsWith("#version")) {
            return text + src;
        }
        return src.substring(0, nl + 1) + text + src.substring(nl + 1);
    }

    public static boolean usesBaseInstance(String src) {
        return src.contains("gl_BaseInstance");
    }

    private static String flatAttributes(String src) {
        if (!WhrvConfig.quadFixEnabled() || !src.contains("setupQuad(")) {
            return src;
        }
        Matcher m = PROVOKING_VERTEX.matcher(src);
        if (!m.find()) {
            return src;
        }
        if (!provokingLogged) {
            provokingLogged = true;
            WhrvEnv.LOGGER.info("Quad attributes generated on every vertex (GLES takes flat varyings from the last vertex)");
        }
        return m.replaceAll("true");
    }

    public static String patch(String src, int glType) {
        if (glType == WhrvShaderTranslator.GL_VERTEX_SHADER) {
            src = WhrvShaderPatcher.flatAttributes(src);
        }
        if (src.contains("printf")) {
            src = WhrvShaderPatcher.stripPrintf(src);
        }
        if (src.contains("(modelId>>8)&0xFFu")) {
            src = WhrvShaderPatcher.atlasRows(src);
        }
        src = INT64_EXTENSION.matcher(src).replaceAll("");
        src = src.replace("#ifdef GL_ARB_gpu_shader_int64", "#if 0");
        if ((src = src.replace("gl_DepthRange.diff", "1.0").replace("gl_DepthRange.near", "0.0").replace("gl_DepthRange.far", "1.0")).contains("textureQueryLevels")) {
            src = src.replace("textureQueryLevels(", "whrv_textureQueryLevels(");
            src = WhrvShaderPatcher.insertAfterVersion(src, "#define whrv_textureQueryLevels(s) int(ceil(log2(float(max(textureSize(s, 0).x, textureSize(s, 0).y)))))\n");
        }
        if (WhrvShaderPatcher.usesBaseInstance(src)) {
            if (glType == WhrvShaderTranslator.GL_VERTEX_SHADER && WhrvGpuIndirect.supported()) {
                src = WhrvShaderPatcher.insertAfterVersion(src, "#define gl_BaseInstance (whrv_DrawSlot > 0 ? whrv_DrawBase[whrv_DrawSlot - 1] : whrv_BaseInstance)\nlayout(location = 31) uniform int whrv_BaseInstance;\nlayout(location = 30) uniform int whrv_DrawSlot;\nlayout(std430, binding = 12) readonly buffer WhrvDrawBases { int whrv_DrawBase[]; };\n");
            } else {
                src = WhrvShaderPatcher.insertAfterVersion(src, "#define gl_BaseInstance whrv_BaseInstance\nlayout(location = 31) uniform int whrv_BaseInstance;\n");
            }
        }
        return src;
    }
}

