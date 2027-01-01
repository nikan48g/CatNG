// CatNG UAC PoW JNI bridge.
// The UAC Aether/WARP core is loaded at runtime from a renamed library so it can
// coexist with CatNG's own Aether core. The native core is AGPL-3.0-only;
// see platform/android/third-party/uac/.

#include <jni.h>
#include <dlfcn.h>
#include <mutex>
#include <string>

namespace {
typedef int (*JsonIntFn)(const char*);
typedef int (*IntFn)();
typedef const char* (*TextFn)();
typedef void (*BoolFn)(int);
typedef void (*ProtectorFn)(int (*)(int));

void* g_handle = nullptr;
JsonIntFn g_prepare = nullptr;
JsonIntFn g_start = nullptr;
IntFn g_stop = nullptr;
IntFn g_running = nullptr;
IntFn g_ready = nullptr;
IntFn g_cancelPrepare = nullptr;
TextFn g_lastResult = nullptr;
TextFn g_lastError = nullptr;
TextFn g_lastLog = nullptr;
BoolFn g_setIdle = nullptr;
ProtectorFn g_setProtector = nullptr;

JavaVM* g_vm = nullptr;
jobject g_service = nullptr;
jmethodID g_protect = nullptr;
std::mutex g_mutex;
std::string g_loadError;

int protect_socket(int fd) {
    JavaVM* vm = g_vm;
    if (vm == nullptr) return 0;
    JNIEnv* env = nullptr;
    bool attached = false;
    if (vm->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK) {
        if (vm->AttachCurrentThread(&env, nullptr) != JNI_OK) return 0;
        attached = true;
    }
    bool ok = false;
    {
        std::lock_guard<std::mutex> lock(g_mutex);
        if (g_service != nullptr && g_protect != nullptr) {
            ok = env->CallBooleanMethod(g_service, g_protect, fd);
            if (env->ExceptionCheck()) {
                env->ExceptionClear();
                ok = false;
            }
        }
    }
    if (attached) vm->DetachCurrentThread();
    return ok ? 1 : 0;
}

jstring to_jstring(JNIEnv* env, const char* value) {
    return env->NewStringUTF(value == nullptr ? "" : value);
}

bool load_core(const char* path) {
    std::lock_guard<std::mutex> lock(g_mutex);
    if (g_handle != nullptr) return true;
    g_loadError.clear();
    void* handle = dlopen(path, RTLD_NOW | RTLD_LOCAL);
    if (handle == nullptr) {
        const char* err = dlerror();
        g_loadError = std::string("UAC Aether core could not be loaded: ") + (err ? err : "unknown error");
        return false;
    }
    g_prepare = reinterpret_cast<JsonIntFn>(dlsym(handle, "aether_prepare_json"));
    g_start = reinterpret_cast<JsonIntFn>(dlsym(handle, "aether_start_json"));
    g_stop = reinterpret_cast<IntFn>(dlsym(handle, "aether_stop"));
    g_running = reinterpret_cast<IntFn>(dlsym(handle, "aether_is_running"));
    g_ready = reinterpret_cast<IntFn>(dlsym(handle, "aether_is_ready"));
    g_cancelPrepare = reinterpret_cast<IntFn>(dlsym(handle, "aether_cancel_prepare"));
    g_lastResult = reinterpret_cast<TextFn>(dlsym(handle, "aether_last_result"));
    g_lastError = reinterpret_cast<TextFn>(dlsym(handle, "aether_last_error"));
    g_lastLog = reinterpret_cast<TextFn>(dlsym(handle, "aether_last_log"));
    g_setIdle = reinterpret_cast<BoolFn>(dlsym(handle, "aether_set_idle"));
    g_setProtector = reinterpret_cast<ProtectorFn>(dlsym(handle, "aether_set_socket_protector"));
    if (g_prepare == nullptr || g_start == nullptr || g_stop == nullptr ||
        g_running == nullptr || g_ready == nullptr || g_lastResult == nullptr ||
        g_lastError == nullptr || g_lastLog == nullptr) {
        dlclose(handle);
        g_handle = nullptr;
        g_loadError = "UAC Aether core is missing a required native symbol";
        return false;
    }
    g_handle = handle;
    return true;
}
}  // namespace

extern "C" JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM* vm, void*) {
    g_vm = vm;
    return JNI_VERSION_1_6;
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_v2ray_ang_core_uac_UacPowNative_nativeInit(JNIEnv* env, jclass, jstring path) {
    if (path == nullptr) return JNI_FALSE;
    const char* chars = env->GetStringUTFChars(path, nullptr);
    if (chars == nullptr) return JNI_FALSE;
    const bool ok = load_core(chars);
    env->ReleaseStringUTFChars(path, chars);
    return ok ? JNI_TRUE : JNI_FALSE;
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_v2ray_ang_core_uac_UacPowNative_nativeLoadError(JNIEnv* env, jclass) {
    std::lock_guard<std::mutex> lock(g_mutex);
    return to_jstring(env, g_loadError.c_str());
}

extern "C" JNIEXPORT jint JNICALL
Java_com_v2ray_ang_core_uac_UacPowNative_nativePrepare(JNIEnv* env, jclass, jstring config) {
    if (g_prepare == nullptr || config == nullptr) return -1;
    const char* text = env->GetStringUTFChars(config, nullptr);
    if (text == nullptr) return -1;
    const int result = g_prepare(text);
    env->ReleaseStringUTFChars(config, text);
    return result;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_v2ray_ang_core_uac_UacPowNative_nativeCancelPrepare(JNIEnv*, jclass) {
    return g_cancelPrepare == nullptr ? 0 : g_cancelPrepare();
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_v2ray_ang_core_uac_UacPowNative_nativeLastResult(JNIEnv* env, jclass) {
    return to_jstring(env, g_lastResult == nullptr ? "" : g_lastResult());
}

extern "C" JNIEXPORT jint JNICALL
Java_com_v2ray_ang_core_uac_UacPowNative_nativeStart(JNIEnv* env, jclass, jstring config) {
    if (g_start == nullptr || config == nullptr) return -1;
    const char* text = env->GetStringUTFChars(config, nullptr);
    if (text == nullptr) return -1;
    const int result = g_start(text);
    env->ReleaseStringUTFChars(config, text);
    return result;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_v2ray_ang_core_uac_UacPowNative_nativeStop(JNIEnv*, jclass) {
    return g_stop == nullptr ? 0 : g_stop();
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_v2ray_ang_core_uac_UacPowNative_nativeIsRunning(JNIEnv*, jclass) {
    return (g_running != nullptr && g_running() != 0) ? JNI_TRUE : JNI_FALSE;
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_v2ray_ang_core_uac_UacPowNative_nativeIsReady(JNIEnv*, jclass) {
    return (g_ready != nullptr && g_ready() != 0) ? JNI_TRUE : JNI_FALSE;
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_v2ray_ang_core_uac_UacPowNative_nativeLastError(JNIEnv* env, jclass) {
    return to_jstring(env, g_lastError == nullptr ? "" : g_lastError());
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_v2ray_ang_core_uac_UacPowNative_nativeLastLog(JNIEnv* env, jclass) {
    return to_jstring(env, g_lastLog == nullptr ? "" : g_lastLog());
}

extern "C" JNIEXPORT void JNICALL
Java_com_v2ray_ang_core_uac_UacPowNative_nativeSetIdle(JNIEnv*, jclass, jboolean idle) {
    if (g_setIdle != nullptr) g_setIdle(idle ? 1 : 0);
}

extern "C" JNIEXPORT void JNICALL
Java_com_v2ray_ang_core_uac_UacPowNative_nativeAttach(JNIEnv* env, jclass, jobject service) {
    if (service == nullptr) return;
    jclass cls = env->GetObjectClass(service);
    if (cls == nullptr) return;
    jmethodID method = env->GetMethodID(cls, "protectSocket", "(I)Z");
    if (method == nullptr) {
        env->ExceptionClear();
        method = env->GetMethodID(cls, "vpnProtect", "(I)Z");
    }
    env->DeleteLocalRef(cls);
    if (method == nullptr) {
        env->ExceptionClear();
        return;
    }
    jobject ref = env->NewGlobalRef(service);
    if (ref == nullptr) return;
    {
        std::lock_guard<std::mutex> lock(g_mutex);
        if (g_service != nullptr) env->DeleteGlobalRef(g_service);
        g_service = ref;
        g_protect = method;
    }
    if (g_setProtector != nullptr) g_setProtector(protect_socket);
}

extern "C" JNIEXPORT void JNICALL
Java_com_v2ray_ang_core_uac_UacPowNative_nativeDetach(JNIEnv* env, jclass) {
    if (g_setProtector != nullptr) g_setProtector(nullptr);
    std::lock_guard<std::mutex> lock(g_mutex);
    if (g_service != nullptr) env->DeleteGlobalRef(g_service);
    g_service = nullptr;
    g_protect = nullptr;
}
