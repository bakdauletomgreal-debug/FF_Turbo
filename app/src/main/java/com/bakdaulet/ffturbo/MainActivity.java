package com.bakdaulet.ffturbo;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.Toast;
import java.net.InetSocketAddress;
import java.net.Socket;

public class MainActivity extends Activity {
    private WebView web;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        web.addJavascriptInterface(new Bridge(), "Android");
        web.setBackgroundColor(0xFF07070F);
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
    }

    class Bridge {
        @JavascriptInterface
        public void launch(final String pkg) {
            runOnUiThread(() -> {
                Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
                if (i != null) startActivity(i);
                else Toast.makeText(MainActivity.this, "Game is not installed", Toast.LENGTH_SHORT).show();
            });
        }

        @JavascriptInterface
        public void openSettings(final String name) {
            runOnUiThread(() -> {
                String action = Settings.ACTION_SETTINGS;
                if ("wifi".equals(name)) action = Settings.ACTION_WIFI_SETTINGS;
                if ("display".equals(name)) action = Settings.ACTION_DISPLAY_SETTINGS;
                if ("battery".equals(name)) action = Settings.ACTION_BATTERY_SAVER_SETTINGS;
                if ("apps".equals(name)) action = Settings.ACTION_APPLICATION_SETTINGS;
                try {
                    startActivity(new Intent(action));
                } catch (Exception e) {
                    startActivity(new Intent(Settings.ACTION_SETTINGS));
                }
            });
        }

        @JavascriptInterface
        public void telegram() {
            runOnUiThread(() -> {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://t.me/ungums")));
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this, "Telegram: @ungums", Toast.LENGTH_LONG).show();
                }
            });
        }

        @JavascriptInterface
        public String ram() {
            ActivityManager.MemoryInfo m = new ActivityManager.MemoryInfo();
            ((ActivityManager) getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(m);
            return String.format(java.util.Locale.US, "%.1f / %.1f GB",
                    m.availMem / 1073741824.0, m.totalMem / 1073741824.0);
        }

        @JavascriptInterface
        public String displayHz() {
            float rate = getWindowManager().getDefaultDisplay().getRefreshRate();
            return String.format(java.util.Locale.US, "%.0f", rate);
        }

        @JavascriptInterface
        public void ping() {
            new Thread(() -> {
                long ms = -1;
                try (Socket socket = new Socket()) {
                    long start = System.nanoTime();
                    socket.connect(new InetSocketAddress("1.1.1.1", 443), 2000);
                    ms = (System.nanoTime() - start) / 1000000;
                } catch (Exception ignored) {
                }
                final long result = ms;
                runOnUiThread(() -> web.evaluateJavascript("showPing(" + result + ")", null));
            }).start();
        }
    }
}
