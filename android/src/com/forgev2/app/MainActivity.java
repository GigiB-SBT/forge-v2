package com.forgev2.app;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Window;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class MainActivity extends Activity {

    private static final String LIVE_URL = "https://gigib-sbt.github.io/forge-v2/";
    private static final String LOCAL_FALLBACK = "file:///android_asset/index.html";
    private WebView webView;
    private String pendingGo = null;

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Window w = getWindow();
        w.setStatusBarColor(Color.parseColor("#07090F"));
        w.setNavigationBarColor(Color.parseColor("#07090F"));

        if (Build.VERSION.SDK_INT >= 33) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1001);
            }
        }

        webView = new WebView(this);
        webView.setBackgroundColor(Color.parseColor("#07090F"));
        setContentView(webView);

        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(true);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        }

        webView.addJavascriptInterface(new WidgetBridge(), "ForgeAndroidWidget");
        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                if (url.startsWith(LIVE_URL) || url.startsWith("file:///android_asset/")) {
                    return false;
                }
                try {
                    Intent ext = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                    startActivity(ext);
                    return true;
                } catch (Exception e) {
                    return false;
                }
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request != null && request.isForMainFrame()) {
                    String cur = view.getUrl();
                    if (cur != null && cur.startsWith(LIVE_URL)) {
                        String fallback = pendingGo != null ? (LOCAL_FALLBACK + "?go=" + pendingGo) : LOCAL_FALLBACK;
                        view.loadUrl(fallback);
                    }
                }
            }
        });

        pendingGo = getIntent() != null ? getIntent().getStringExtra("go") : null;
        String url = (pendingGo != null && !pendingGo.isEmpty()) ? (LIVE_URL + "?go=" + pendingGo) : LIVE_URL;
        webView.loadUrl(url);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        String go = intent != null ? intent.getStringExtra("go") : null;
        if (go != null && !go.isEmpty() && webView != null) {
            pendingGo = go;
            webView.evaluateJavascript("try{if(typeof forgeHandleDeepLink==='function')forgeHandleDeepLink('" + go + "');}catch(e){}", null);
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    private PendingIntent makeWalkAlarmIntent(int targetMin) {
        Intent i = new Intent(this, ForgeWalkAlarmReceiver.class);
        i.putExtra("targetMin", targetMin);
        return PendingIntent.getBroadcast(
            this,
            901,
            i,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }

    private class WidgetBridge {
        @JavascriptInterface
        public void update(final String title, final String week, final String streak) {
            update(title, week, streak, "kb");
        }

        @JavascriptInterface
        public void update(final String title, final String week, final String streak, final String bgType) {
            saveAndRefresh(title, week, streak, bgType, -1, -1, null);
        }

        @JavascriptInterface
        public void updateBento(final String title, final String week, final String streak, final String bgType, final int ringPct, final String weekDots) {
            saveAndRefresh(title, week, streak, bgType, -1, Math.max(0, Math.min(100, ringPct)), weekDots);
        }

        @JavascriptInterface
        public void updateLive(final String title, final String status, final int progress, final String bgType) {
            saveAndRefresh(title, status, "0", bgType, Math.max(0, Math.min(100, progress)), -1, null);
        }

        @JavascriptInterface
        public void scheduleWalkAlert(final int targetMin, final long triggerAtMs) {
            try {
                AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
                if (am == null) return;
                PendingIntent pi = makeWalkAlarmIntent(targetMin);
                am.cancel(pi);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi);
                } else {
                    am.set(AlarmManager.RTC_WAKEUP, triggerAtMs, pi);
                }
            } catch (Exception ignored) {}
        }

        @JavascriptInterface
        public void cancelWalkAlert() {
            try {
                AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
                if (am == null) return;
                am.cancel(makeWalkAlarmIntent(30));
            } catch (Exception ignored) {}
        }

        private void saveAndRefresh(String title, String week, String streak, String bgType, int progress, int ringPct, String weekDots) {
            SharedPreferences prefs = getSharedPreferences("forge_widget", MODE_PRIVATE);
            SharedPreferences.Editor ed = prefs.edit()
                .putString("title", title != null ? title : "Pronto")
                .putString("week", week != null ? week : "0/4 gg")
                .putString("streak", streak != null ? streak : "0")
                .putString("bgType", bgType != null ? bgType : "kb")
                .putInt("progress", progress);
            if (ringPct >= 0) ed.putInt("ringPct", ringPct);
            if (weekDots != null && weekDots.length() == 7) ed.putString("weekDots", weekDots);
            ed.apply();
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    ForgeWidgetProvider.updateAll(MainActivity.this);
                }
            });
        }
    }
}
