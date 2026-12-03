package com.danryu.rias;

import androidx.browser.customtabs.CustomTabsIntent;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.view.WindowInsets;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;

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
 *
 * Jembatan native (RiasBridge): panggilan API TIDAK dilakukan lewat
 * fetch JavaScript — halaman file:// diblokir CORS oleh sebagian
 * penyedia (100MilionSeek: "Failed to fetch" di Tes Koneksi v1.2).
 * JavaScript memanggil RiasBridge.post(), kode native Android yang
 * melakukan POST (dengan User-Agent browser, karena Cloudflare di
 * 100MilionSeek memblokir User-Agent non-browser) lalu mengembalikan
 * hasilnya lewat window.__riasBridgeResult. Jembatan ini hanya bisa
 * dipanggil halaman lokal aplikasi ini, dan hanya untuk URL https.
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
        // Jembatan native untuk panggilan API (lihat komentar kelas di
        // atas): tanpa ini, fetch dari halaman file:// kena blokir CORS.
        webView.addJavascriptInterface(new RiasBridge(), "RiasBridge");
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

    /** Jembatan native: POST/GET https dari kode Android (bukan fetch JS). */
    public class RiasBridge {
        // User-Agent browser WAJIB: Cloudflare di 100MilionSeek memblokir
        // User-Agent non-browser (pelajaran dari konektor 100MilionSeek).
        private static final String BROWSER_UA =
                "Mozilla/5.0 (Linux; Android 15; Mobile) AppleWebKit/537.36 "
                + "(KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36";

        @JavascriptInterface
        public void post(final String id, final String url,
                         final String headersJson, final String body) {
            request(id, url, headersJson, body, true);
        }

        @JavascriptInterface
        public void get(final String id, final String url,
                        final String headersJson) {
            request(id, url, headersJson, null, false);
        }

        /**
         * Buka URL di browser HP (bukan di WebView aplikasi): login
         * Google di WebView sering diblokir Google ("disallowed
         * useragent"), sedangkan di browser user sudah login. Dipakai
         * tombol Buka Gemini — gambar/video gratis di gemini.google.com
         * hanya ada di web/aplikasi Gemini, bukan lewat API (API-nya
         * berbayar semua: Nano Banana & Veo tanpa jatah gratis).
         */
        @JavascriptInterface
        public void openExternal(final String url) {
            try {
                if (!url.startsWith("https://")) {
                    return;
                }
                Intent intent = new Intent(Intent.ACTION_VIEW,
                        Uri.parse(url));
                startActivity(intent);
            } catch (Exception e) {
                // Abaikan: tidak ada browser yang bisa menangani.
            }
        }

        /**
         * Buka URL sebagai tab Chrome di DALAM aplikasi (Custom Tab):
         * tampil menutupi Rias, tombol X kembali ke Rias, dan memakai
         * login Chrome HP (user sudah login Google di sana) sehingga
         * Gemini langsung terbuka tanpa login ulang. Ini perbaikan dari
         * openExternal: ACTION_VIEW biasa malah membuka aplikasi
         * Gemini (App Links), bukan browser — user maunya tetap di
         * dalam APK Rias. Kalau Custom Tabs tidak tersedia, jatuh ke
         * browser biasa.
         */
        @JavascriptInterface
        public void openTab(final String url) {
            try {
                if (!url.startsWith("https://")) {
                    return;
                }
                CustomTabsIntent intent = new CustomTabsIntent.Builder()
                        .setShowTitle(true)
                        .build();
                intent.launchUrl(MainActivity.this, Uri.parse(url));
            } catch (Exception e) {
                openExternal(url);
            }
        }

        /**
         * GET gambar lewat native (dipakai /gambar). Pollinations membalas
         * prompt yang ditolak sebagai kartu gambar "Image refused"
         * (HTTP 200) kalau diminta sebagai <img> biasa — aplikasi tidak
         * bisa membedakannya dari gambar sukses. Dengan header
         * Accept: application/json, server membalas penolakan sebagai
         * JSON error (sesuai APIDOCS Classic: "a JSON error for
         * scripts"). Gambar sukses dikembalikan sebagai data URI
         * base64; error dikembalikan sebagai teks JSON.
         */
        @JavascriptInterface
        public void getImage(final String id, final String url) {
            new Thread(() -> {
                int status = 0;
                String resp = "";
                try {
                    if (!url.startsWith("https://")) {
                        throw new IllegalArgumentException(
                                "hanya URL https yang diizinkan");
                    }
                    HttpURLConnection conn =
                            (HttpURLConnection) new URL(url).openConnection();
                    conn.setRequestMethod("GET");
                    conn.setConnectTimeout(30000);
                    conn.setReadTimeout(60000);
                    conn.setRequestProperty("User-Agent", BROWSER_UA);
                    conn.setRequestProperty("Accept", "application/json");
                    status = conn.getResponseCode();
                    String contentType = conn.getContentType();
                    InputStream is = (status >= 200 && status < 300)
                            ? conn.getInputStream() : conn.getErrorStream();
                    if (is != null) {
                        ByteArrayOutputStream baos = new ByteArrayOutputStream();
                        byte[] buf = new byte[4096];
                        int n;
                        while ((n = is.read(buf)) != -1) {
                            baos.write(buf, 0, n);
                        }
                        byte[] bytes = baos.toByteArray();
                        if (contentType != null
                                && contentType.startsWith("image/")) {
                            String mime = contentType.split(";")[0].trim();
                            resp = "data:" + mime + ";base64,"
                                    + Base64.encodeToString(
                                            bytes, Base64.NO_WRAP);
                        } else {
                            resp = new String(bytes, StandardCharsets.UTF_8);
                        }
                    }
                    conn.disconnect();
                } catch (Exception e) {
                    resp = e.getMessage() != null
                            ? e.getMessage() : e.toString();
                }
                final int fStatus = status;
                final String fResp = resp;
                new Handler(Looper.getMainLooper()).post(() -> {
                    String js = "window.__riasBridgeResult("
                            + JSONObject.quote(id) + ", " + fStatus + ", "
                            + JSONObject.quote(fResp) + ");";
                    webView.evaluateJavascript(js, null);
                });
            }).start();
        }

        private void request(final String id, final String url,
                             final String headersJson, final String body,
                             final boolean isPost) {
            new Thread(() -> {
                int status = 0;
                String resp = "";
                try {
                    if (!url.startsWith("https://")) {
                        throw new IllegalArgumentException(
                                "hanya URL https yang diizinkan");
                    }
                    HttpURLConnection conn =
                            (HttpURLConnection) new URL(url).openConnection();
                    conn.setRequestMethod(isPost ? "POST" : "GET");
                    conn.setConnectTimeout(30000);
                    conn.setReadTimeout(60000);
                    conn.setRequestProperty("User-Agent", BROWSER_UA);
                    conn.setRequestProperty("Accept", "application/json");
                    JSONObject headers = new JSONObject(headersJson);
                    Iterator<String> keys = headers.keys();
                    while (keys.hasNext()) {
                        String k = keys.next();
                        conn.setRequestProperty(k, headers.getString(k));
                    }
                    if (isPost) {
                        conn.setDoOutput(true);
                        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                        conn.setFixedLengthStreamingMode(bytes.length);
                        try (OutputStream os = conn.getOutputStream()) {
                            os.write(bytes);
                        }
                    }
                    status = conn.getResponseCode();
                    InputStream is = (status >= 200 && status < 300)
                            ? conn.getInputStream() : conn.getErrorStream();
                    if (is != null) {
                        ByteArrayOutputStream baos = new ByteArrayOutputStream();
                        byte[] buf = new byte[4096];
                        int n;
                        while ((n = is.read(buf)) != -1) {
                            baos.write(buf, 0, n);
                        }
                        resp = baos.toString(StandardCharsets.UTF_8.name());
                    }
                    conn.disconnect();
                } catch (Exception e) {
                    resp = e.getMessage() != null
                            ? e.getMessage() : e.toString();
                }
                final int fStatus = status;
                final String fResp = resp;
                new Handler(Looper.getMainLooper()).post(() -> {
                    String js = "window.__riasBridgeResult("
                            + JSONObject.quote(id) + ", " + fStatus + ", "
                            + JSONObject.quote(fResp) + ");";
                    webView.evaluateJavascript(js, null);
                });
            }).start();
        }
    }
}
