// UAC Direct native bridge.
// Derived from UAC SNI Spoofer (https://github.com/Floxu1/UAC-SNI-Spoofer-Android),
// Copyright (c) Floxu1 (behroozuac), licensed under AGPL-3.0-only with additional terms.
// CatNG keeps only the JNI declarations needed to run the engine as a loopback SOCKS proxy.

package com.uacspoofer.mobile.engine.direct;

import java.io.File;

public final class DirectNative {
    private static boolean loaded = false;
    private static String loadError = null;

    private DirectNative() {}

    public static synchronized String load(File directory) {
        if (loaded) return null;
        if (loadError != null) return loadError;
        try {
            System.load(new File(directory, "Direct.dll").getAbsolutePath());
            System.load(new File(directory, "direct_jni.dll").getAbsolutePath());
            loaded = true;
            return null;
        } catch (Throwable error) {
            loadError = error.getClass().getSimpleName() + ": " + error.getMessage();
            return loadError;
        }
    }

    public static synchronized boolean isLoaded() {
        return loaded;
    }

    public static native int nativeStart(String config);
    public static native int nativeStop();
    public static native boolean nativeIsRunning();
    public static native boolean nativeIsReady();
    public static native String nativeLastError();
    public static native String nativeLastLog();
    public static native void nativeSetIdle(boolean idle);
    public static native void nativeDetach();
    public static native String nativeTakeScan();
}
