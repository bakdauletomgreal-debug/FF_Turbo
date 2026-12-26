package com.bakdaulet.ffturbo;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Intent;
import android.os.Bundle;
import android.os.BatteryManager;
import android.os.PowerManager;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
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
        public String powerStatus() {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            boolean saver = pm != null && pm.isPowerSaveMode();
            String thermal = "unknown";
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && pm != null) {
                int t = pm.getCurrentThermalStatus();
                thermal = t >= 4 ? "critical" : t >= 3 ? "high" : t >= 2 ? "moderate" : "normal";
            }
            ActivityManager.MemoryInfo m = new ActivityManager.MemoryInfo();
            ((ActivityManager) getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(m);
            double free = m.availMem / 1073741824.0;
            return (saver ? "saver" : "normal") + "|" + thermal + "|" +
                    String.format(java.util.Locale.US, "%.1f", free);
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
        public String getGuide() {
            StringBuilder result = new StringBuilder();
            try (java.io.BufferedReader reader = new java.io.BufferedReader(
                    new java.io.InputStreamReader(getAssets().open("turbo_guide.txt"), "UTF-8"))) {
                String line;
                while ((line = reader.readLine()) != null) result.append(line).append("\n");
            } catch (Exception e) {
                return "Не удалось открыть офлайн-справочник.";
            }
            return result.toString();
        }

        @JavascriptInterface
        public String battery() {
            android.content.IntentFilter filter = new android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED);
            android.content.Intent status = registerReceiver(null, filter);
            if (status == null) return "н/д";
            int level = status.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = status.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            int percent = scale > 0 ? Math.round(level * 100f / scale) : -1;
            int plugged = status.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);
            return percent + "%" + (plugged != 0 ? " ⚡" : "");
        }

        @JavascriptInterface
        public String storage() {
            try {
                StatFs stat = new StatFs(Environment.getDataDirectory().getPath());
                double free = stat.getAvailableBytes() / 1073741824.0;
                double total = stat.getTotalBytes() / 1073741824.0;
                return String.format(java.util.Locale.US, "%.1f / %.1f GB", free, total);
            } catch (Exception e) { return "н/д"; }
        }

        @JavascriptInterface
        public String device() {
            return Build.MANUFACTURER + " " + Build.MODEL + " • Android " + Build.VERSION.RELEASE;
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
