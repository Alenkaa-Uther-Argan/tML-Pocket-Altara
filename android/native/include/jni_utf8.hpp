#pragma once

#include <jni.h>

#include <cstdint>
#include <string>
#include <vector>

namespace mobile_launcher::jni {

inline jstring utf8_to_jstring(JNIEnv* env, const char* utf8) {
    if (env == nullptr || utf8 == nullptr) return nullptr;
    std::vector<jchar> out;
    const auto* p = reinterpret_cast<const uint8_t*>(utf8);
    while (*p != 0) {
        uint32_t cp = 0xFFFDu;
        const uint8_t c0 = *p++;
        if (c0 < 0x80u) {
            cp = c0;
        } else if ((c0 & 0xE0u) == 0xC0u) {
            const uint8_t c1 = p[0];
            if ((c1 & 0xC0u) == 0x80u) {
                const uint32_t v = ((c0 & 0x1Fu) << 6) | (c1 & 0x3Fu);
                if (v >= 0x80u) {
                    cp = v;
                    p += 1;
                }
            }
        } else if ((c0 & 0xF0u) == 0xE0u) {
            const uint8_t c1 = p[0];
            const uint8_t c2 = c1 ? p[1] : 0;
            if ((c1 & 0xC0u) == 0x80u && (c2 & 0xC0u) == 0x80u) {
                const uint32_t v = ((c0 & 0x0Fu) << 12) | ((c1 & 0x3Fu) << 6) | (c2 & 0x3Fu);
                if (v >= 0x800u && (v < 0xD800u || v > 0xDFFFu)) {
                    cp = v;
                    p += 2;
                }
            }
        } else if ((c0 & 0xF8u) == 0xF0u) {
            const uint8_t c1 = p[0];
            const uint8_t c2 = c1 ? p[1] : 0;
            const uint8_t c3 = c2 ? p[2] : 0;
            if ((c1 & 0xC0u) == 0x80u && (c2 & 0xC0u) == 0x80u && (c3 & 0xC0u) == 0x80u) {
                const uint32_t v = ((c0 & 0x07u) << 18) | ((c1 & 0x3Fu) << 12) |
                                   ((c2 & 0x3Fu) << 6) | (c3 & 0x3Fu);
                if (v >= 0x10000u && v <= 0x10FFFFu) {
                    cp = v;
                    p += 3;
                }
            }
        }
        if (cp <= 0xFFFFu) {
            out.push_back(static_cast<jchar>(cp));
        } else {
            const uint32_t u = cp - 0x10000u;
            out.push_back(static_cast<jchar>(0xD800u + (u >> 10)));
            out.push_back(static_cast<jchar>(0xDC00u + (u & 0x3FFu)));
        }
    }
    return env->NewString(out.data(), static_cast<jsize>(out.size()));
}

inline std::string jstring_to_utf8(JNIEnv* env, jstring js) {
    if (env == nullptr || js == nullptr) return {};
    const jsize len = env->GetStringLength(js);
    if (len <= 0) return {};
    std::vector<jchar> buf(static_cast<size_t>(len));
    env->GetStringRegion(js, 0, len, buf.data());
    if (env->ExceptionCheck()) {
        env->ExceptionClear();
        return {};
    }
    std::string out;
    out.reserve(static_cast<size_t>(len));
    for (size_t i = 0; i < buf.size(); ++i) {
        uint32_t cp = buf[i];
        if (cp >= 0xD800u && cp <= 0xDBFFu) {
            if (i + 1 < buf.size() && buf[i + 1] >= 0xDC00u && buf[i + 1] <= 0xDFFFu) {
                cp = 0x10000u + (((cp - 0xD800u) << 10) | (buf[++i] - 0xDC00u));
            } else {
                cp = 0xFFFDu;
            }
        } else if (cp >= 0xDC00u && cp <= 0xDFFFu) {
            cp = 0xFFFDu;
        }
        if (cp < 0x80u) {
            out.push_back(static_cast<char>(cp));
        } else if (cp < 0x800u) {
            out.push_back(static_cast<char>(0xC0u | (cp >> 6)));
            out.push_back(static_cast<char>(0x80u | (cp & 0x3Fu)));
        } else if (cp < 0x10000u) {
            out.push_back(static_cast<char>(0xE0u | (cp >> 12)));
            out.push_back(static_cast<char>(0x80u | ((cp >> 6) & 0x3Fu)));
            out.push_back(static_cast<char>(0x80u | (cp & 0x3Fu)));
        } else {
            out.push_back(static_cast<char>(0xF0u | (cp >> 18)));
            out.push_back(static_cast<char>(0x80u | ((cp >> 12) & 0x3Fu)));
            out.push_back(static_cast<char>(0x80u | ((cp >> 6) & 0x3Fu)));
            out.push_back(static_cast<char>(0x80u | (cp & 0x3Fu)));
        }
    }
    return out;
}

inline void throw_exception_utf8(JNIEnv* env, const char* class_name, const char* message, const char* fallback_ascii) {
    if (env == nullptr || env->ExceptionCheck()) return;
    jclass cls = env->FindClass(class_name);
    if (cls == nullptr) return;
    const char* text = message != nullptr ? message : fallback_ascii;
    jmethodID ctor = env->GetMethodID(cls, "<init>", "(Ljava/lang/String;)V");
    jstring jmsg = ctor != nullptr ? utf8_to_jstring(env, text) : nullptr;
    if (ctor != nullptr && jmsg != nullptr) {
        jobject ex = env->NewObject(cls, ctor, jmsg);
        env->DeleteLocalRef(jmsg);
        if (ex != nullptr) {
            env->Throw(static_cast<jthrowable>(ex));
            env->DeleteLocalRef(ex);
            env->DeleteLocalRef(cls);
            return;
        }
    }
    if (jmsg != nullptr) env->DeleteLocalRef(jmsg);
    if (env->ExceptionCheck()) env->ExceptionClear();
    env->ThrowNew(cls, fallback_ascii);
    env->DeleteLocalRef(cls);
}

}  // namespace mobile_launcher::jni
