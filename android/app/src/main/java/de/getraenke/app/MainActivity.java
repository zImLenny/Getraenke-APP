package de.getraenke.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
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
import java.net.URI;
import java.net.URISyntaxException;

/** Zeigt die Web-App im Vollbild. Fremde Links (PayPal, Banking) öffnen außerhalb. */
public class MainActivity extends Activity {
    private WebView web;
    private String host = "";

    /** Die Adresse steht nicht im Code, denn das Repo ist öffentlich. Jede Person trägt sie beim ersten Start ein. */
    static String savedUrl(Context c) {
        return c.getSharedPreferences("app", MODE_PRIVATE).getString("url", null);
    }

    /** "meine-app.onrender.com" → "https://meine-app.onrender.com". null = ungültig. */
    static String normalizeUrl(String input) {
        String s = input.trim();
        if (!s.contains("://")) s = "https://" + s;
        while (s.endsWith("/")) s = s.substring(0, s.length() - 1);
        try {
            URI u = new URI(s);
            // Nur HTTPS: Android blockt unverschlüsselte Seiten in der WebView.
            return "https".equals(u.getScheme()) && u.getHost() != null ? s : null;
        } catch (URISyntaxException e) {
            return null;
        }
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        web = new WebView(this);
        web.setBackgroundColor(getColor(R.color.bar_bg));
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

        String url = savedUrl(this);
        if (url == null) askUrl();
        else {
            host = Uri.parse(url).getHost();
            if (state != null) web.restoreState(state);
            else web.loadUrl(url);
        }
    }

    private void askUrl() {
        String current = savedUrl(this);
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        input.setHint("meine-app.onrender.com");
        if (current != null) input.setText(current);
        AlertDialog d = new AlertDialog.Builder(this)
                .setTitle("Adresse der Webseite")
                .setMessage("Wo liegt die Getränke-App? Die Adresse bekommst du vom Admin.")
                .setView(input)
                .setCancelable(current != null)
                .setPositiveButton("Speichern", null)
                .create();
        // Eigener Klick-Handler: Bei falscher Eingabe bleibt der Dialog offen.
        d.setOnShowListener((x) -> d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener((v) -> {
            String url = normalizeUrl(input.getText().toString());
            if (url == null) {
                input.setError("Bitte eine https-Adresse eingeben.");
                return;
            }
            getSharedPreferences("app", MODE_PRIVATE).edit().putString("url", url).apply();
            host = Uri.parse(url).getHost();
            web.loadUrl(url);
            d.dismiss();
        }));
        d.show();
    }

    /** Oben eine Leiste mit dem Schalter „Server wach halten“, darunter die Web-App. */
    private LinearLayout layout() {
        SharedPreferences prefs = getSharedPreferences("app", MODE_PRIVATE);
        boolean on = prefs.getBoolean("keepAwake", false);
        if (on) setKeepAwake(true); // Dienst nach Neustart der App wieder anwerfen.

        TextView label = new TextView(this);
        label.setText("Server wach halten");
        label.setTextColor(getColor(R.color.bar_fg));
        Button address = new Button(this, null, android.R.attr.borderlessButtonStyle);
        address.setText("Adresse");
        address.setOnClickListener((v) -> askUrl());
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
        bar.setBackgroundColor(getColor(R.color.bar_bg));
        bar.addView(label, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        bar.addView(sw);
        bar.addView(address);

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
