package com.boss.gotat;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * Nơi lưu trên điện thoại: GoTat.txt trong bộ nhớ riêng của app + tuỳ chọn (SharedPreferences).
 * Bàn phím và màn hình cài đặt dùng chung; sửa ở cài đặt thì bàn phím tự đọc lại lần mở tới.
 */
final class Kho {
    private Kho() {}

    private static DuLieu du;
    private static long lanSua = -1;

    static File file(Context c) { return new File(c.getFilesDir(), "GoTat.txt"); }

    static synchronized DuLieu lay(Context c) {
        File f = file(c);
        if (!f.exists()) {
            du = DuLieu.macDinh();
            luu(c);
        } else if (du == null || f.lastModified() != lanSua) {
            try {
                du = DuLieu.docChuoi(docHet(new FileInputStream(f)));
            } catch (IOException e) {
                if (du == null) du = DuLieu.macDinh();
            }
            lanSua = f.lastModified();
        }
        return du;
    }

    static synchronized void luu(Context c) {
        if (du == null) return;
        File f = file(c);
        try (OutputStream o = new FileOutputStream(f)) {
            o.write(du.ghiChuoi().getBytes(StandardCharsets.UTF_8));
        } catch (IOException ignored) {
        }
        lanSua = f.lastModified();
    }

    static String docHet(InputStream in) throws IOException {
        try (InputStream i = in) {
            byte[] buf = new byte[8192];
            java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
            int n;
            while ((n = i.read(buf)) > 0) b.write(buf, 0, n);
            return new String(b.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    // ---------- tuỳ chọn ----------

    static SharedPreferences tc(Context c) { return c.getSharedPreferences("gotat", Context.MODE_PRIVATE); }

    static void napCauHinh(Context c, BoGo.CauHinh h) {
        SharedPreferences p = tc(c);
        h.tiengViet = p.getBoolean("tiengViet", true);
        h.dauKieuMoi = p.getBoolean("dauKieuMoi", false);
        h.bungNgay = p.getBoolean("bungNgay", false);
        h.goTat = p.getBoolean("goTat", true);
    }

    static void dat(Context c, String key, boolean v) { tc(c).edit().putBoolean(key, v).apply(); }
}
