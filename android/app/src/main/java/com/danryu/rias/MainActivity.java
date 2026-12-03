package com.danryu.rias;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/**
 * Rias — Pembuka Chat. Layar awal lokal (assets/index.html) dengan tombol
 * "Buka Chat Rias" yang membuka chat Rias di web Muse (https://muse.ai)
 * di dalam WebView ini.
 *
 * Batasan jujur: aplikasi ini BUKAN Rias. Rias tidak punya API publik,
 * jadi chat berjalan di web Muse; aplikasi ini hanya membukakan jalannya.
 * Login (kalau diminta web Muse) dilakukan user sendiri di WebView.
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
