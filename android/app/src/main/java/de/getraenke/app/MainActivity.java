package de.getraenke.app;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.Gravity;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.URLUtil;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

/** Zeigt die Web-App im Vollbild. Fremde Links (PayPal, Banking) öffnen außerhalb. */
public class MainActivity extends Activity {
    private WebView web;
    private String host;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        String url = getString(R.string.app_url);
        host = Uri.parse(url).getHost();

        web = new WebView(this);
        setContentView(layout());
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        CookieManager.getInstance().setAcceptCookie(true);

        // Die Web-App kopiert Texte über navigator.clipboard. Die WebView erlaubt das nicht überall.
        web.addJavascriptInterface(new Bridge(), "AndroidApp");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                Uri uri = req.getUrl();
                if (host.equals(uri.getHost())) return false;
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, uri));
                } catch (ActivityNotFoundException e) {
                    Toast.makeText(MainActivity.this, "Keine App für diesen Link", Toast.LENGTH_SHORT).show();
                }
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String u) {
                view.evaluateJavascript("if(window.AndroidApp&&navigator.clipboard){navigator.clipboard.writeText="
                        + "function(t){AndroidApp.copy(String(t));return Promise.resolve();};}", null);
            }
        });
        // CSV-Export: Download mit dem Login-Cookie.
        web.setDownloadListener((u, agent, disposition, mime, length) -> {
            DownloadManager.Request r = new DownloadManager.Request(Uri.parse(u));
            r.addRequestHeader("Cookie", CookieManager.getInstance().getCookie(u));
            r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            r.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, URLUtil.guessFileName(u, disposition, mime));
            ((DownloadManager) getSystemService(DOWNLOAD_SERVICE)).enqueue(r);
            Toast.makeText(this, "Download gestartet", Toast.LENGTH_SHORT).show();
        });

        if (state != null) web.restoreState(state);
        else web.loadUrl(url);
    }

    /** Oben eine Leiste mit dem Schalter „Server wach halten“, darunter die Web-App. */
    private LinearLayout layout() {
        SharedPreferences prefs = getPreferences(MODE_PRIVATE);
        boolean on = prefs.getBoolean("keepAwake", false);
        if (on) setKeepAwake(true); // Dienst nach Neustart der App wieder anwerfen.

        TextView label = new TextView(this);
        label.setText("Server wach halten");
        label.setTextColor(Color.parseColor("#1c1917"));
        Switch sw = new Switch(this);
        sw.setChecked(on);
        sw.setContentDescription("Server wach halten");
        sw.setOnCheckedChangeListener((b, checked) -> {
            prefs.edit().putBoolean("keepAwake", checked).apply();
            setKeepAwake(checked);
            if (checked) askPermissions();
        });

        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        int pad = (int) (12 * getResources().getDisplayMetrics().density);
        bar.setPadding(pad * 4 / 3, pad / 2, pad, pad / 2);
        bar.setBackgroundColor(Color.parseColor("#fafaf9"));
        bar.addView(label, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        bar.addView(sw);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.addView(bar);
        root.addView(web, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        return root;
    }

    private void setKeepAwake(boolean on) {
        Intent i = new Intent(this, KeepAwakeService.class);
        if (!on) stopService(i);
        else if (Build.VERSION.SDK_INT >= 26) startForegroundService(i);
        else startService(i);
    }

    // Ohne Ausnahme von der Akku-Optimierung stoppt Android den Dienst irgendwann.
    private void askPermissions() {
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[] { "android.permission.POST_NOTIFICATIONS" }, 1);
        if (((PowerManager) getSystemService(POWER_SERVICE)).isIgnoringBatteryOptimizations(getPackageName())) return;
        try {
            startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName())));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "Bitte Akku-Optimierung für die App in den Einstellungen ausschalten.", Toast.LENGTH_LONG).show();
        }
    }

    private class Bridge {
        @JavascriptInterface
        public void copy(String text) {
            ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Getränke", text));
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    @Override
    protected void onPause() {
        super.onPause();
        CookieManager.getInstance().flush();
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }
}
