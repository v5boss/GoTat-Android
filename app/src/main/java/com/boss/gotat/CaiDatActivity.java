package com.boss.gotat;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * Màn hình GoTat (bấm icon app): bật bàn phím · tuỳ chọn · danh sách gõ tắt · Luôn giữ Tiếng Anh · Nhập / Xuất GoTat.txt.
 */
public class CaiDatActivity extends Activity {
    private static final int NHAP = 1, XUAT = 2;
    private static final int XANH = 0xFF2E9E57;

    private LinearLayout goc, dsTat;
    private TextView trangThai;
    private DuLieu du;
    private float dp;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        dp = getResources().getDisplayMetrics().density;
        du = Kho.lay(this);

        ScrollView cuon = new ScrollView(this);
        cuon.setBackgroundColor(0xFFF5F6F8);
        goc = new LinearLayout(this);
        goc.setOrientation(LinearLayout.VERTICAL);
        int p = (int) (16 * dp);
        goc.setPadding(p, p, p, p * 2);
        cuon.addView(goc);
        setContentView(cuon);

        TextView ten = chu("🍀 GoTat", 26, true);
        goc.addView(ten);
        goc.addView(chu("Bàn phím Telex · gõ tắt · 🎤 giọng nói Google", 14, false));

        // ----- bật bàn phím -----
        tieuDe("BẬT BÀN PHÍM");
        trangThai = chu("", 14, false);
        goc.addView(trangThai);
        LinearLayout h1 = hang();
        h1.addView(nut("1. Bật GoTat", v -> startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))));
        h1.addView(nut("2. Chọn GoTat", v -> {
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) imm.showInputMethodPicker();
        }));
        goc.addView(h1);
        goc.addView(chu("🎤: muốn nói ngay trên bàn phím thì ở bước 1 bật thêm \"Nhập liệu bằng giọng nói của Google\". "
                + "Chưa bật thì GoTat mở màn hình nói của Google, nói xong tự chèn chữ.", 13, false));

        // ----- tuỳ chọn -----
        tieuDe("TUỲ CHỌN");
        cong("Gõ tiếng Việt (Telex)", "tiengViet", true);
        cong("Bung khi gõ đủ (không cần Space)", "bungNgay", false);
        cong("Bật gõ tắt", "goTat", true);
        cong("Bỏ dấu kiểu mới (hoà, thuý)", "dauKieuMoi", false);
        thanhCo();

        // ----- gõ tắt -----
        tieuDe("GÕ TẮT");
        LinearLayout h2 = hang();
        h2.addView(nut("＋ Thêm", v -> suaMuc(null)));
        h2.addView(nut("Nhập…", v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("text/*");
            startActivityForResult(i, NHAP);
        }));
        h2.addView(nut("Xuất", v -> {
            Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TITLE, "GoTatBK.txt");
            startActivityForResult(i, XUAT);
        }));
        goc.addView(h2);
        goc.addView(chu("Nhập: chọn GoTat.txt chép từ Mac (mục mới thêm vào, chữ tắt trùng thì thay). Gõ tắt kèm hình chưa dán được trên Android.", 12, false));
        dsTat = new LinearLayout(this);
        dsTat.setOrientation(LinearLayout.VERTICAL);
        goc.addView(dsTat);
        veDanhSach();

        // ----- Luôn giữ Tiếng Anh -----
        tieuDe("LUÔN GIỮ TIẾNG ANH");
        goc.addView(chu("Mỗi dòng 1 từ (test) hoặc dạy đổi chữ (ddc=đc).", 12, false));
        EditText giu = new EditText(this);
        giu.setText(du.getTeach());
        giu.setMinLines(3);
        giu.setGravity(Gravity.TOP);
        giu.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        giu.setTypeface(Typeface.MONOSPACE);
        giu.setBackground(khung(0xFFFFFFFF));
        giu.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int c, int d) {}
            @Override public void onTextChanged(CharSequence s, int a, int c, int d) {}
            @Override public void afterTextChanged(Editable e) { du.setTeach(e.toString()); Kho.luu(CaiDatActivity.this); }
        });
        goc.addView(giu, rong());

        // ----- gõ thử -----
        tieuDe("GÕ THỬ");
        EditText thu = new EditText(this);
        thu.setHint("Gõ thử: vieejt nam → việt nam");
        thu.setBackground(khung(0xFFFFFFFF));
        goc.addView(thu, rong());
    }

    @Override
    protected void onResume() {
        super.onResume();
        capNhatTrangThai();
    }

    private void capNhatTrangThai() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        boolean daBat = false;
        if (imm != null) for (InputMethodInfo i : imm.getEnabledInputMethodList()) if (i.getPackageName().equals(getPackageName())) daBat = true;
        String macDinh = Settings.Secure.getString(getContentResolver(), Settings.Secure.DEFAULT_INPUT_METHOD);
        boolean dangDung = macDinh != null && macDinh.startsWith(getPackageName() + "/");
        trangThai.setText(dangDung ? "✅ GoTat đang là bàn phím chính"
                : daBat ? "☑️ Đã bật · bấm \"2. Chọn GoTat\" để dùng" : "⚠️ Chưa bật · bấm \"1. Bật GoTat\"");
    }

    // ---------- danh sách gõ tắt ----------

    private void veDanhSach() {
        dsTat.removeAllViews();
        if (du.muc.isEmpty()) dsTat.addView(chu("(chưa có mục nào)", 13, false));
        for (DuLieu.Muc m : du.muc) {
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            r.setGravity(Gravity.CENTER_VERTICAL);
            int p = (int) (10 * dp);
            r.setPadding(p, p, p, p);
            r.setBackground(khung(0xFFFFFFFF));
            TextView a = chu(m.abbr, 16, true);
            a.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            a.setMinWidth((int) (70 * dp));
            TextView t = chu(m.text.replace("\n", " ⏎ ") + (m.hinh != null ? "  🖼" : ""), 15, false);
            t.setSingleLine(true);
            r.addView(a);
            r.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            r.setAlpha(m.bat ? 1f : 0.45f);
            r.setOnClickListener(v -> suaMuc(m));
            LinearLayout.LayoutParams lp = rong();
            lp.topMargin = (int) (6 * dp);
            dsTat.addView(r, lp);
        }
    }

    private void suaMuc(DuLieu.Muc m) {
        LinearLayout f = new LinearLayout(this);
        f.setOrientation(LinearLayout.VERTICAL);
        int p = (int) (20 * dp);
        f.setPadding(p, p / 2, p, 0);
        EditText tat = new EditText(this);
        tat.setHint("chữ tắt (vd ss)");
        tat.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        EditText noi = new EditText(this);
        noi.setHint("chữ / icon sẽ gõ ra");
        noi.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        noi.setMinLines(2);
        CheckBox bat = new CheckBox(this);
        bat.setText("Bật");
        bat.setChecked(m == null || m.bat);
        if (m != null) { tat.setText(m.abbr); noi.setText(m.text); }
        f.addView(tat);
        f.addView(noi);
        f.addView(bat);

        AlertDialog.Builder d = new AlertDialog.Builder(this)
                .setTitle(m == null ? "Thêm gõ tắt" : "Sửa gõ tắt")
                .setView(f)
                .setPositiveButton("Lưu", (x, y) -> {
                    String a = tat.getText().toString().replaceAll("\\s", "");
                    if (a.isEmpty()) return;
                    DuLieu.Muc muc = m;
                    if (muc == null) {
                        for (DuLieu.Muc c : du.muc) if (c.abbr.equals(a)) muc = c;   // trùng → sửa mục cũ
                        if (muc == null) { muc = new DuLieu.Muc(a, ""); du.muc.add(muc); }
                    }
                    muc.abbr = a;
                    muc.text = noi.getText().toString();
                    muc.bat = bat.isChecked();
                    Kho.luu(this);
                    veDanhSach();
                })
                .setNegativeButton("Huỷ", null);
        if (m != null) d.setNeutralButton("Xoá", (x, y) -> { du.muc.remove(m); Kho.luu(this); veDanhSach(); });
        d.show();
    }

    // ---------- nhập / xuất ----------

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null || data.getData() == null) return;
        Uri u = data.getData();
        try {
            if (req == NHAP) {
                String s = Kho.docHet(getContentResolver().openInputStream(u));
                int n = du.nhap(s);
                Kho.luu(this);
                veDanhSach();
                recreate();   // vẽ lại cả ô Luôn giữ
                Toast.makeText(this, "Đã nhập " + n + " mục", Toast.LENGTH_SHORT).show();
            } else if (req == XUAT) {
                try (OutputStream o = getContentResolver().openOutputStream(u, "wt")) {
                    o.write(du.ghiChuoi().getBytes(StandardCharsets.UTF_8));
                }
                Toast.makeText(this, "Đã xuất " + du.muc.size() + " mục", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, "Lỗi: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    // ---------- giao diện ----------

    private TextView chu(String s, float co, boolean dam) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(co);
        t.setTextColor(dam ? 0xFF202124 : 0xFF5F6368);
        if (dam) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private void tieuDe(String s) {
        TextView t = chu(s, 12, true);
        t.setTextColor(XANH);
        t.setLetterSpacing(0.05f);
        LinearLayout.LayoutParams lp = rong();
        lp.topMargin = (int) (22 * dp);
        lp.bottomMargin = (int) (6 * dp);
        goc.addView(t, lp);
    }

    private LinearLayout hang() {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        return r;
    }

    private Button nut(String s, View.OnClickListener f) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        GradientDrawable g = new GradientDrawable();
        g.setColor(XANH);
        g.setCornerRadius(8 * dp);
        b.setBackground(g);
        b.setOnClickListener(f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, (int) (40 * dp));
        lp.rightMargin = (int) (8 * dp);
        lp.topMargin = (int) (4 * dp);
        b.setLayoutParams(lp);
        b.setPadding((int) (14 * dp), 0, (int) (14 * dp), 0);
        return b;
    }

    private void cong(String nhan, String key, boolean macDinh) {
        Switch s = new Switch(this);
        s.setText(nhan);
        s.setTextSize(15);
        s.setChecked(Kho.tc(this).getBoolean(key, macDinh));
        s.setOnCheckedChangeListener((v, on) -> Kho.dat(this, key, on));
        LinearLayout.LayoutParams lp = rong();
        lp.topMargin = (int) (6 * dp);
        goc.addView(s, lp);
    }

    /** Cỡ phím 90% – 130% (bước 5%) — chạm ô thử bên dưới để xem ngay */
    private void thanhCo() {
        int hien = Kho.tc(this).getInt("coPhim", 100);
        TextView nhan = chu("Cỡ phím: " + hien + "%", 15, false);
        LinearLayout.LayoutParams lp = rong();
        lp.topMargin = (int) (12 * dp);
        goc.addView(nhan, lp);
        SeekBar sb = new SeekBar(this);
        sb.setMax(8);                                   // 0..8 → 90..130
        sb.setProgress(Math.max(0, Math.min(8, (hien - 90) / 5)));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar b, int v, boolean user) {
                int pt = 90 + v * 5;
                nhan.setText("Cỡ phím: " + pt + "%");
                Kho.tc(CaiDatActivity.this).edit().putInt("coPhim", pt).apply();
            }
            @Override public void onStartTrackingTouch(SeekBar b) { }
            @Override public void onStopTrackingTouch(SeekBar b) { }
        });
        goc.addView(sb, rong());
    }

    private GradientDrawable khung(int mau) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(mau);
        g.setCornerRadius(8 * dp);
        g.setStroke((int) Math.max(1, dp), 0xFFDADCE0);
        return g;
    }

    private static LinearLayout.LayoutParams rong() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }
}
