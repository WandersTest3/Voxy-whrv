#include <jni.h>
#include <mutex>
#include <string>
#include <vector>
#include <glslang/Public/ShaderLang.h>
#include <glslang/Public/ResourceLimits.h>
#include <SPIRV/GlslangToSpv.h>
#include <spirv_glsl.hpp>

static std::once_flag g_init;

static EShLanguage toStage(jint stage) {
    switch (stage) {
        case 0: return EShLangVertex;
        case 1: return EShLangFragment;
        case 2: return EShLangCompute;
        case 3: return EShLangGeometry;
        case 4: return EShLangTessControl;
        default: return EShLangTessEvaluation;
    }
}

static void setError(JNIEnv* env, jobjectArray err, const std::string& msg) {
    if (err != nullptr && env->GetArrayLength(err) > 0) {
        env->SetObjectArrayElement(err, 0, env->NewStringUTF(msg.c_str()));
    }
}

extern "C" JNIEXPORT jstring JNICALL Java_me_wanderstest3_voxywhrv_glsl_WhrvGlslNative_translate(JNIEnv* env, jclass, jstring jsrc, jint jstage, jint esVersion, jobjectArray err) {
    std::call_once(g_init, [] { glslang::InitializeProcess(); });
    const char* raw = env->GetStringUTFChars(jsrc, nullptr);
    std::string src(raw);
    env->ReleaseStringUTFChars(jsrc, raw);
    EShLanguage lang = toStage(jstage);
    std::vector<uint32_t> spirv;
    {
        glslang::TShader shader(lang);
        const char* strings[] = {src.c_str()};
        shader.setStrings(strings, 1);
        shader.setEnvInput(glslang::EShSourceGlsl, lang, glslang::EShClientOpenGL, 100);
        shader.setEnvClient(glslang::EShClientOpenGL, glslang::EShTargetOpenGL_450);
        shader.setEnvTarget(glslang::EShTargetSpv, glslang::EShTargetSpv_1_0);
        shader.setAutoMapLocations(true);
        shader.setAutoMapBindings(true);
        if (!shader.parse(GetDefaultResources(), 100, false, EShMsgDefault)) {
            setError(env, err, std::string("glslang: ") + shader.getInfoLog());
            return nullptr;
        }
        glslang::TProgram program;
        program.addShader(&shader);
        if (!program.link(EShMsgDefault)) {
            setError(env, err, std::string("link: ") + program.getInfoLog());
            return nullptr;
        }
        glslang::SpvOptions options;
        options.disableOptimizer = true;
        options.generateDebugInfo = false;
        glslang::GlslangToSpv(*program.getIntermediate(lang), spirv, &options);
    }
    try {
        spirv_cross::CompilerGLSL compiler(std::move(spirv));
        spirv_cross::CompilerGLSL::Options opts = compiler.get_common_options();
        opts.es = true;
        opts.version = (uint32_t) esVersion;
        opts.vulkan_semantics = false;
        opts.enable_420pack_extension = false;
        opts.fragment.default_float_precision = spirv_cross::CompilerGLSL::Options::Highp;
        opts.fragment.default_int_precision = spirv_cross::CompilerGLSL::Options::Highp;
        compiler.set_common_options(opts);
        std::string out = compiler.compile();
        return env->NewStringUTF(out.c_str());
    } catch (const std::exception& e) {
        setError(env, err, std::string("spirv-cross: ") + e.what());
        return nullptr;
    }
}

extern "C" JNIEXPORT jstring JNICALL Java_me_wanderstest3_voxywhrv_glsl_WhrvGlslNative_version(JNIEnv* env, jclass) {
    return env->NewStringUTF("glslang+spirv-cross");
}
