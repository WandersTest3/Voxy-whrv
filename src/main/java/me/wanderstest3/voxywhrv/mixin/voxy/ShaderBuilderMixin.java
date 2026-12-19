package me.wanderstest3.voxywhrv.mixin.voxy;

import me.cortex.voxy.client.core.gl.shader.ShaderType;
import me.wanderstest3.voxywhrv.WhrvConfig;
import me.wanderstest3.voxywhrv.WhrvEnv;
import me.wanderstest3.voxywhrv.WhrvStatus;
import me.wanderstest3.voxywhrv.glsl.WhrvShaderTranslator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(targets={"me.cortex.voxy.client.core.gl.shader.Shader$Builder"})
public abstract class ShaderBuilderMixin {
    @ModifyVariable(method={"createShader"}, at={@At(value="HEAD")}, argsOnly=true)
    private static String voxywhrv$translate(String source, ShaderType type) {
        if (!WhrvStatus.glesMode) {
            return source;
        }
        String input = source;
        if (WhrvConfig.debugNoDiscard() && type.gl == 35632 && (input.contains("blockModelAtlas") || input.contains("gl_FragDepth") && input.contains("colourTex"))) {
            input = input.replaceAll("\\bdiscard\\s*;", "{}");
            WhrvEnv.LOGGER.info("Debug: discard removed from a Voxy fragment shader");
        }
        return WhrvShaderTranslator.process(type.gl, input);
    }
}

