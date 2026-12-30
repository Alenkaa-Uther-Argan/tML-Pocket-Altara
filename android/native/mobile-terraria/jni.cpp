#include <jni.h>
#include <lz4.h>
#include "../include/jni_utf8.hpp"

extern "C" {
typedef int (*RsProgressFn)(const char *stage, int current, int total, void *userdata);
int rs_terraria_convert(
    const char *workspace,
    const char *output,
    int mode,
    RsProgressFn progress_cb,
    void *userdata,
    char **out_report,
    char **out_error);
void rs_terraria_free_string(char *ptr);
}

namespace {
struct JniProgressCtx {
    JNIEnv *env;
    jobject callback;
    jmethodID update;
};

int jni_progress_cb(const char *stage, int current, int total, void *userdata)
{
    auto *ctx = static_cast<JniProgressCtx *>(userdata);
    jstring label = mobile_launcher::jni::utf8_to_jstring(ctx->env, stage ? stage : "");
    if (label == nullptr) {
        return -1;
    }
    const jboolean active = ctx->env->CallBooleanMethod(ctx->callback, ctx->update, label, current, total);
    ctx->env->DeleteLocalRef(label);
    if (ctx->env->ExceptionCheck()) {
        return -1;
    }
    return active != JNI_FALSE ? 1 : 0;
}

void throw_io_exception(JNIEnv *env, const char *message)
{
    mobile_launcher::jni::throw_exception_utf8(
        env, "java/io/IOException", message, "Mobile Terraria conversion failed");
}
}  // namespace

extern "C" JNIEXPORT jstring JNICALL
Java_app_com_tmlpocket_feature_installation_MobileTerrariaConverter_convertNative(
    JNIEnv *env, jobject, jstring workspace, jstring output, jobject callback, jint mode)
{
    if (workspace == nullptr || output == nullptr || callback == nullptr) {
        throw_io_exception(env, "Unable to read converter path");
        return nullptr;
    }
    jclass type = env->GetObjectClass(callback);
    if (type == nullptr) {
        throw_io_exception(env, "Mobile conversion progress method is missing");
        return nullptr;
    }
    jmethodID update = env->GetMethodID(type, "update", "(Ljava/lang/String;II)Z");
    env->DeleteLocalRef(type);
    if (update == nullptr) {
        throw_io_exception(env, "Mobile conversion progress method is missing");
        return nullptr;
    }

    const std::string ws_utf8 = mobile_launcher::jni::jstring_to_utf8(env, workspace);
    if (ws_utf8.empty()) {
        throw_io_exception(env, "Unable to read converter path");
        return nullptr;
    }
    const std::string out_utf8 = mobile_launcher::jni::jstring_to_utf8(env, output);
    if (out_utf8.empty()) {
        throw_io_exception(env, "Unable to read converter path");
        return nullptr;
    }

    JniProgressCtx ctx{env, callback, update};
    char *report = nullptr;
    char *error = nullptr;
    const int rc = rs_terraria_convert(ws_utf8.c_str(), out_utf8.c_str(), mode, jni_progress_cb, &ctx, &report, &error);

    if (rc != 0) {
        throw_io_exception(env, error);
        rs_terraria_free_string(error);
        rs_terraria_free_string(report);
        return nullptr;
    }

    jstring result = mobile_launcher::jni::utf8_to_jstring(env, report ? report : "");
    rs_terraria_free_string(report);
    rs_terraria_free_string(error);
    return result;
}

extern "C" JNIEXPORT int tml_pe_decode_lz4(const void *source, int sourceLength, void *output, int outputLength)
{
    if (!source || !output || sourceLength <= 0 || outputLength <= 0) return -1;
    return LZ4_decompress_safe(static_cast<const char *>(source), static_cast<char *>(output),
        sourceLength, outputLength);
}
