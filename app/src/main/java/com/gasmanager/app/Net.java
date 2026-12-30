package com.gasmanager.app;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** All talking to the server (the LPG Manager program on the office computer). The phone keeps no business data of its own. */
final class Net {
    static final String PREFS = "gm", KEY_URL = "url", KEY_TOKEN = "token";
    private static final ExecutorService POOL = Executors.newCachedThreadPool();

    static class ApiException extends Exception {
        final int code;
        ApiException(int code, String msg) { super(msg); this.code = code; }
    }

    interface Job<T> { T run() throws Exception; }
    interface Done<T> { void done(T result, String error); }

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE); }
    static String base(Context c) { return prefs(c).getString(KEY_URL, null); }
    static String token(Context c) { return prefs(c).getString(KEY_TOKEN, null); }
    static void save(Context c, String url, String token) { prefs(c).edit().putString(KEY_URL, url).putString(KEY_TOKEN, token).apply(); }
    static void logout(Context c) { prefs(c).edit().remove(KEY_TOKEN).apply(); }

    static String normalize(String u) {
        u = u.trim();
        if (u.isEmpty()) return u;
        if (!u.startsWith("http://") && !u.startsWith("https://")) u = "http://" + u;
        if (!u.endsWith("/")) u = u + "/";
        return u;
    }

    /** Runs the job on a background thread and hands the result (or an error text) back on the screen thread. */
    static <T> void run(final Activity a, final Job<T> job, final Done<T> done) {
        POOL.execute(new Runnable() {
            @Override public void run() {
                T res = null;
                String err = null;
                try {
                    res = job.run();
                } catch (ApiException e) {
                    err = e.code == 401 ? "AUTH" : e.getMessage();
                } catch (Exception e) {
                    err = "Cannot reach the server. Check that the office computer is ON, the program is running, and this phone is connected (same Wi-Fi or Tailscale).";
                }
                final T r = res;
                final String er = err;
                a.runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (a.isFinishing()) return;
                        if ("AUTH".equals(er)) {
                            Net.logout(a);
                            a.startActivity(new android.content.Intent(a, LoginActivity.class).addFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK | android.content.Intent.FLAG_ACTIVITY_NEW_TASK));
                            return;
                        }
                        done.done(r, er);
                    }
                });
            }
        });
    }

    private static HttpURLConnection open(Context c, String path, String method, boolean auth) throws Exception {
        String b = base(c);
        if (b == null) throw new ApiException(400, "Server address is not set.");
        HttpURLConnection h = (HttpURLConnection) new URL(b + "api/v1/" + path).openConnection();
        h.setConnectTimeout(15000);
        h.setReadTimeout(60000);
        h.setRequestMethod(method);
        h.setRequestProperty("Accept", "application/json");
        if (auth && token(c) != null) h.setRequestProperty("Authorization", "Bearer " + token(c));
        return h;
    }

    private static byte[] readAll(InputStream in) throws Exception {
        if (in == null) return new byte[0];
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) o.write(buf, 0, n);
        in.close();
        return o.toByteArray();
    }

    private static JSONObject parse(HttpURLConnection h) throws Exception {
        int code = h.getResponseCode();
        byte[] body = readAll(code >= 400 ? h.getErrorStream() : h.getInputStream());
        JSONObject j;
        try {
            j = new JSONObject(new String(body, "UTF-8"));
        } catch (Exception e) {
            throw new ApiException(code, "Unexpected answer from the server (code " + code + "). Is the server address correct?");
        }
        if (code >= 400 || !j.optBoolean("ok", true)) {
            String msg = j.optString("message", "");
            if (msg.isEmpty()) msg = j.optString("error", "Error " + code);
            if ("licence".equals(j.optString("error"))) msg = "The program is not licensed on the office computer: " + j.optString("message");
            throw new ApiException(code, msg);
        }
        return j;
    }

    static JSONObject get(Context c, String path) throws Exception {
        return parse(open(c, path, "GET", true));
    }

    static JSONObject post(Context c, String path, JSONObject body, boolean auth) throws Exception {
        HttpURLConnection h = open(c, path, "POST", auth);
        h.setDoOutput(true);
        h.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        OutputStream o = h.getOutputStream();
        o.write(body.toString().getBytes("UTF-8"));
        o.close();
        return parse(h);
    }

    /** Downloads a PDF into the app's cache folder and returns the file. */
    static File downloadPdf(Context c, String path) throws Exception {
        HttpURLConnection h = open(c, path, "GET", true);
        int code = h.getResponseCode();
        if (code >= 400) {
            byte[] body = readAll(h.getErrorStream());
            String msg = "Error " + code;
            try { JSONObject j = new JSONObject(new String(body, "UTF-8")); msg = j.optString("error", msg); } catch (Exception ignore) { }
            throw new ApiException(code, msg);
        }
        String name = "report.pdf";
        String cd = h.getHeaderField("Content-Disposition");
        if (cd != null && cd.contains("filename=")) name = cd.substring(cd.indexOf("filename=") + 9).replace("\"", "").trim();
        name = name.replaceAll("[^A-Za-z0-9._-]", "_");
        File dir = new File(c.getCacheDir(), "pdfs");
        dir.mkdirs();
        File f = new File(dir, name);
        FileOutputStream out = new FileOutputStream(f);
        out.write(readAll(h.getInputStream()));
        out.close();
        return f;
    }
}
