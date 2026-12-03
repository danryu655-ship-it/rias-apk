package com.danryu.rias;

import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.view.WindowInsets;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/**
 * Rias — satu layar chat yang menyatu dengan koneksi AI. Layar awal
 * (assets/index.html) adalah chat Rias: pilih otak (100MilionSeek,
 * OpenRouter, Gemini, Claude, Kustom), tempel key sendiri, langsung
 * ngobrol. Rias yang asli tetap di web Muse (https://muse.ai) — ada
 * tautan kecil ke sana di layar chat.
 *
 * Batasan jujur: otak yang menjawab adalah model yang dipilih, bukan
 * Rias. Key hanya tersimpan di localStorage HP user, tidak ada key
 * yang tertanam di aplikasi ini.
 */
public class MainActivity extends Activity {

    private WebView webView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        webView = new WebView(this);
        setContentView(webView);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        webView.setWebViewClient(new WebViewClient());
        // Jarak aman dari status bar (jam) & tombol navigasi bawah:
        // env(safe-area-inset-*) di CSS saja TIDAK cukup — di WebView
        // nilainya sering 0. Jadi jarak diambil langsung dari Android
        // (WindowInsets systemBars) dan dipasang sebagai padding WebView,
        // supaya konten tidak pernah mentok ke jam di atas atau tombol
        // kembali di bawah, di HP apa pun (tombol 3 / gesture / poni).
        webView.setOnApplyWindowInsetsListener((v, insets) -> {
            int top;
            int bottom;
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars =
                        insets.getInsets(WindowInsets.Type.systemBars());
                top = bars.top;
                bottom = bars.bottom;
            } else {
                top = insets.getSystemWindowInsetTop();
                bottom = insets.getSystemWindowInsetBottom();
            }
            v.setPadding(0, top, 0, bottom);
            return insets;
        });
        webView.loadUrl("file:///android_asset/index.html");
    }

    @Override
    public void onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
