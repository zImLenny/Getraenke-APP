package de.getraenke.app;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.URLUtil;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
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
        setContentView(web);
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
