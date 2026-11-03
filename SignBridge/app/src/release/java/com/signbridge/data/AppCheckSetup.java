package com.signbridge.data;

import com.google.firebase.appcheck.FirebaseAppCheck;
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory;

/** Bản phát hành: chỉ app thật cài từ Google Play mới gọi được Cloud Functions (chống lạm dụng proxy AI). */
final class AppCheckSetup {
    private AppCheckSetup() {}

    static void install() {
        FirebaseAppCheck.getInstance().installAppCheckProviderFactory(PlayIntegrityAppCheckProviderFactory.getInstance());
    }
}
