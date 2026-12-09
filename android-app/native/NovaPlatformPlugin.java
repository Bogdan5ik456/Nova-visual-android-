package com.novavisuals.mobile;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.Settings;

import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** Рідні можливості для Nova Visuals: запуск Java-лаунчера, доступ до файлів, завантаження модів у папку гри. */
@CapacitorPlugin(name = "NovaPlatform")
public class NovaPlatformPlugin extends Plugin {
    private static final String[][] APPS = {
            {"pojav", "net.kdt.pojavlaunch"},
            {"zalith", "com.movtery.zalithlauncher"},
            {"fcl", "com.tungsten.fcl"}
    };

    private boolean allFiles() {
        return Build.VERSION.SDK_INT < 30 || Environment.isExternalStorageManager();
    }

    private boolean installed(String pkg) {
        try {
            getContext().getPackageManager().getPackageInfo(pkg, 0);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** Дозволяємо писати лише у спільне сховище (без «..»). */
    private File safe(String path) throws IOException {
        if (path == null || path.contains("..")) throw new IOException("Невірний шлях");
        File f = new File(path);
        String root = Environment.getExternalStorageDirectory().getCanonicalPath();
        if (!f.getCanonicalPath().startsWith(root)) throw new IOException("Шлях має бути у спільному сховищі телефону");
        return f;
    }

    @PluginMethod
    public void info(PluginCall call) {
        JSObject r = new JSObject();
        r.put("sdk", Build.VERSION.SDK_INT);
        r.put("allFiles", allFiles());
        JSObject apps = new JSObject();
        for (String[] a : APPS) apps.put(a[0], installed(a[1]));
        r.put("apps", apps);
        call.resolve(r);
    }

    @PluginMethod
    public void requestAllFiles(PluginCall call) {
        try {
            Intent i;
            Uri pkg = Uri.parse("package:" + getContext().getPackageName());
            if (Build.VERSION.SDK_INT >= 30) i = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, pkg);
            else i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(i);
            call.resolve();
        } catch (Exception e) {
            call.reject("Не вдалося відкрити налаштування: " + e.getMessage());
        }
    }

    @PluginMethod
    public void launch(PluginCall call) {
        JSObject r = new JSObject();
        try {
            JSArray list = call.getArray("packages");
            PackageManager pm = getContext().getPackageManager();
            for (int i = 0; list != null && i < list.length(); i++) {
                Intent in = pm.getLaunchIntentForPackage(list.getString(i));
                if (in != null) {
                    in.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    getContext().startActivity(in);
                    r.put("launched", list.getString(i));
                    break;
                }
            }
        } catch (Exception e) {
            call.reject("Не вдалося запустити: " + e.getMessage());
            return;
        }
        call.resolve(r);
    }

    @PluginMethod
    public void download(final PluginCall call) {
        final String url = call.getString("url");
        final String path = call.getString("path");
        if (url == null || path == null) { call.reject("Немає адреси або шляху"); return; }
        new Thread(() -> {
            HttpURLConnection c = null;
            try {
                File dst = safe(path);
                File dir = dst.getParentFile();
                if (dir != null && !dir.exists() && !dir.mkdirs()) throw new IOException("Не вдалося створити папку " + dir.getPath());
                File tmp = new File(dst.getPath() + ".part");
                c = (HttpURLConnection) new URL(url).openConnection();
                c.setConnectTimeout(15000);
                c.setReadTimeout(30000);
                c.setInstanceFollowRedirects(true);
                c.setRequestProperty("User-Agent", "NovaVisuals-Android/1.0");
                int code = c.getResponseCode();
                if (code >= 400) throw new IOException("Сервер відповів " + code);
                long n = 0;
                try (InputStream in = c.getInputStream(); OutputStream out = new FileOutputStream(tmp)) {
                    byte[] buf = new byte[16384];
                    int k;
                    while ((k = in.read(buf)) > 0) { out.write(buf, 0, k); n += k; }
                }
                if (dst.exists() && !dst.delete()) throw new IOException("Не вдалося замінити файл");
                if (!tmp.renameTo(dst)) throw new IOException("Не вдалося зберегти файл");
                JSObject r = new JSObject();
                r.put("path", dst.getPath());
                r.put("size", n);
                call.resolve(r);
            } catch (Exception e) {
                call.reject(e.getMessage() == null ? e.toString() : e.getMessage());
            } finally {
                if (c != null) c.disconnect();
            }
        }).start();
    }

    /** Копіює файл, вбудований у застосунок (наприклад, мод Nova Visuals), у папку гри. */
    @PluginMethod
    public void installAsset(final PluginCall call) {
        final String asset = call.getString("asset");
        final String path = call.getString("path");
        if (asset == null || asset.contains("..") || path == null) { call.reject("Невірні параметри"); return; }
        new Thread(() -> {
            try {
                File dst = safe(path);
                File dir = dst.getParentFile();
                if (dir != null && !dir.exists() && !dir.mkdirs()) throw new IOException("Не вдалося створити папку " + dir.getPath());
                long n = 0;
                try (InputStream in = getContext().getAssets().open("public/" + asset); OutputStream out = new FileOutputStream(dst)) {
                    byte[] buf = new byte[16384];
                    int k;
                    while ((k = in.read(buf)) > 0) { out.write(buf, 0, k); n += k; }
                }
                JSObject r = new JSObject();
                r.put("path", dst.getPath());
                r.put("size", n);
                call.resolve(r);
            } catch (Exception e) {
                call.reject(e.getMessage() == null ? e.toString() : e.getMessage());
            }
        }).start();
    }

    /** Відкриває посилання в браузері телефону (лише http/https). */
    @PluginMethod
    public void openUrl(PluginCall call) {
        try {
            String url = call.getString("url");
            if (url == null || !(url.startsWith("https://") || url.startsWith("http://"))) { call.reject("Невірне посилання"); return; }
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(i);
            call.resolve();
        } catch (Exception e) {
            call.reject("Не вдалося відкрити посилання: " + e.getMessage());
        }
    }

    /** Видаляє файл у спільному сховищі (наприклад, пак меча). */
    @PluginMethod
    public void deleteFile(PluginCall call) {
        try {
            File f = safe(call.getString("path"));
            JSObject r = new JSObject();
            r.put("deleted", !f.exists() || f.delete());
            call.resolve(r);
        } catch (Exception e) {
            call.reject(e.getMessage() == null ? e.toString() : e.getMessage());
        }
    }

    @PluginMethod
    public void readText(PluginCall call) {
        try {
            File f = safe(call.getString("path"));
            JSObject r = new JSObject();
            if (!f.isFile()) { r.put("exists", false); call.resolve(r); return; }
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            try (InputStream in = new FileInputStream(f)) {
                byte[] buf = new byte[8192];
                int k;
                while ((k = in.read(buf)) > 0) bo.write(buf, 0, k);
            }
            r.put("exists", true);
            r.put("text", new String(bo.toByteArray(), StandardCharsets.UTF_8));
            call.resolve(r);
        } catch (Exception e) {
            call.reject(e.getMessage() == null ? e.toString() : e.getMessage());
        }
    }

    @PluginMethod
    public void writeText(PluginCall call) {
        try {
            File f = safe(call.getString("path"));
            String text = call.getString("text");
            if (text == null) { call.reject("Немає тексту"); return; }
            File dir = f.getParentFile();
            if (dir != null && !dir.exists() && !dir.mkdirs()) throw new IOException("Не вдалося створити папку " + dir.getPath());
            try (OutputStream out = new FileOutputStream(f)) { out.write(text.getBytes(StandardCharsets.UTF_8)); }
            call.resolve();
        } catch (Exception e) {
            call.reject(e.getMessage() == null ? e.toString() : e.getMessage());
        }
    }
}
