// SPDX-License-Identifier: GPL-3.0-or-later
#include "scrypt.h"
#include <jni.h>

namespace {
const armine::Path path = armine::best_path();
}

extern "C" JNIEXPORT jint JNICALL
Java_dev_armine_NativeMiner_path(JNIEnv*, jobject) {
    return static_cast<jint>(path);
}

extern "C" JNIEXPORT jboolean JNICALL
Java_dev_armine_NativeMiner_scryptAsm(JNIEnv*, jobject) {
    return armine::has_scrypt_asm(path);
}

extern "C" JNIEXPORT jboolean JNICALL
Java_dev_armine_NativeMiner_selfTest(JNIEnv*, jobject) {
    return armine::self_test(armine::Path::Portable) && armine::self_test(path) &&
           armine::scrypt_self_test(armine::Path::Portable) && armine::scrypt_self_test(path);
}

extern "C" JNIEXPORT jint JNICALL
Java_dev_armine_NativeMiner_scanNative(JNIEnv* env, jobject, jint algorithm, jbyteArray header, jlong start,
                                jint count, jbyteArray target, jintArray hits) {
    constexpr int max_hits = 16;
    if (algorithm != 0 && algorithm != 1) return -1;
    const int batch_limit = algorithm == 0 ? 8192 : 32;
    if (!header || !target || !hits || count < 1 || count > batch_limit || start < 0 ||
        start > 0x100000000LL - count || env->GetArrayLength(header) != 80 ||
        env->GetArrayLength(target) != 32 || env->GetArrayLength(hits) != max_hits + 1) return -1;

    uint8_t data[80], limit[32];
    env->GetByteArrayRegion(header, 0, 80, reinterpret_cast<jbyte*>(data));
    if (env->ExceptionCheck()) return -1;
    env->GetByteArrayRegion(target, 0, 32, reinterpret_cast<jbyte*>(limit));
    if (env->ExceptionCheck()) return -1;

    uint32_t found[max_hits];
    const auto result = algorithm == 0
        ? armine::scan(path, data, uint32_t(start), count, limit, found, max_hits)
        : armine::scan_scrypt(path, data, uint32_t(start), count, limit, found, max_hits);
    if (result.hits < 0 || result.hits > max_hits || result.scanned < 1 || result.scanned > count) return -1;
    jint out[max_hits + 1];
    out[0] = result.hits;
    for (int i = 0; i < result.hits; ++i) out[i + 1] = static_cast<jint>(found[i]);
    env->SetIntArrayRegion(hits, 0, result.hits + 1, out);
    return env->ExceptionCheck() ? -1 : result.scanned;
}
