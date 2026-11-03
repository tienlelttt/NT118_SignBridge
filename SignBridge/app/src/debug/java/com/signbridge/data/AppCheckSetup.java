package com.signbridge.data;

import com.google.firebase.appcheck.FirebaseAppCheck;
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory;

/** Bản debug: App Check dùng debug token (in ra Logcat, thêm vào Firebase Console khi test với máy chủ thật). */
final class AppCheckSetup {
    private AppCheckSetup() {}

    static void install() {
        FirebaseAppCheck.getInstance().installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance());
    }
}
