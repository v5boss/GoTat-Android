package com.boss.gotat;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/**
 * Bàn phím vẽ tay (sáng, gọn kiểu Gboard): QWERTY + trang số / ký hiệu.
 * Hàng dưới: ?123 · VI/EN · 🎤 · Space · . · ↵
 * Bấm là ăn ngay lúc chạm (gõ nhanh nhiều ngón không sót phím). Giữ ⌫ = xoá liên tục.
 */
public class BanPhimView extends View {

    public interface Nghe { void phim(String ma); }

    static final String SHIFT = "SHIFT", DEL = "DEL", SO = "SO", CHU = "CHU", VE = "VE", MIC = "MIC", SPACE = "SPACE", ENTER = "ENTER";

    static final class Phim {
        final String ma;
        final float rong;
        final RectF o = new RectF();
        Phim(String ma, float rong) { this.ma = ma; this.rong = rong; }
        boolean dacBiet() { return ma.length() > 1 || ma.isEmpty(); }
    }

    private final List<List<Phim>> trangChu = new ArrayList<>();
    private final List<List<Phim>> trangSo = new ArrayList<>();
    private List<List<Phim>> trang;

    private Nghe nghe;
    private int shift = 0;           // 0 thường · 1 hoa 1 chữ · 2 khoá hoa
    private long lanShift = 0;
    private boolean tiengViet = true;
    private String nhanEnter = "↵";
    private final Phim[] dangBam = new Phim[10];

    private final Paint nen = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint chu = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bong = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float dp;
    private final float caoPhim, khe, bo;

    private final Handler h = new Handler(Looper.getMainLooper());
    private final Runnable lapXoa = new Runnable() {
        @Override public void run() {
            if (nghe != null) nghe.phim(DEL);
            h.postDelayed(this, 55);
        }
    };

    public BanPhimView(Context c) {
        super(c);
        dp = c.getResources().getDisplayMetrics().density;
        caoPhim = 52 * dp;
        khe = 5 * dp;
        bo = 7 * dp;
        chu.setTextAlign(Paint.Align.CENTER);
        chu.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));

        hang(trangChu, "q w e r t y u i o p");
        List<Phim> r2 = new ArrayList<>();
        r2.add(new Phim("", 0.5f));
        for (String s : "a s d f g h j k l".split(" ")) r2.add(new Phim(s, 1));
        r2.add(new Phim("", 0.5f));
        trangChu.add(r2);
        List<Phim> r3 = new ArrayList<>();
        r3.add(new Phim(SHIFT, 1.5f));
        for (String s : "z x c v b n m".split(" ")) r3.add(new Phim(s, 1));
        r3.add(new Phim(DEL, 1.5f));
        trangChu.add(r3);
        trangChu.add(hangDuoi(SO, "."));

        hang(trangSo, "1 2 3 4 5 6 7 8 9 0");
        hang(trangSo, "@ # $ _ & - + ( ) /");
        List<Phim> s3 = new ArrayList<>();
        s3.add(new Phim("=", 1.5f));
        for (String s : "* \" ' : ; ! ?".split(" ")) s3.add(new Phim(s, 1));
        s3.add(new Phim(DEL, 1.5f));
        trangSo.add(s3);
        List<Phim> s4 = hangDuoi(CHU, ".");
        s4.add(1, new Phim(",", 1));
        s4.remove(2);                 // trang số: "," thay chỗ VI/EN
        trangSo.add(s4);

        trang = trangChu;
        setHapticFeedbackEnabled(true);
    }

    private static void hang(List<List<Phim>> t, String keys) {
        List<Phim> r = new ArrayList<>();
        for (String s : keys.split(" ")) r.add(new Phim(s, 1));
        t.add(r);
    }

    private static List<Phim> hangDuoi(String doiTrang, String cham) {
        List<Phim> r = new ArrayList<>();
        r.add(new Phim(doiTrang, 1.5f));
        r.add(new Phim(VE, 1));
        r.add(new Phim(MIC, 1));
        r.add(new Phim(SPACE, 4));
        r.add(new Phim(cham, 1));
        r.add(new Phim(ENTER, 1.5f));
        return r;
    }

    // ---------- trạng thái từ bàn phím ----------

    public void datNghe(Nghe n) { nghe = n; }

    public void datTiengViet(boolean v) { tiengViet = v; invalidate(); }

    public void datNhanEnter(String s) { nhanEnter = s; invalidate(); }

    public void trangSo(boolean so) { trang = so ? trangSo : trangChu; tinhViTri(); invalidate(); }

    /** viết hoa tự động đầu câu (không đè khi đang khoá hoa) */
    public void hoaTuDong(boolean hoa) {
        if (shift == 2) return;
        int moi = hoa ? 1 : 0;
        if (moi != shift) { shift = moi; invalidate(); }
    }

    public boolean chuHoa() { return shift > 0; }

    /** gõ xong 1 chữ: hoa 1 chữ thì tắt */
    public void daGoChu() { if (shift == 1) { shift = 0; invalidate(); } }

    // ---------- kích thước ----------

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        int hgt = (int) (4 * caoPhim + 5 * khe + 2 * bo);
        setMeasuredDimension(w, hgt);
    }

    @Override
    protected void onSizeChanged(int w, int hgt, int ow, int oh) { tinhViTri(); }

    private void tinhViTri() {
        float w = getWidth();
        if (w <= 0) return;
        float y = bo;
        for (List<Phim> r : trang) {
            float tong = 0;
            for (Phim p : r) tong += p.rong;
            float donVi = (w - 2 * khe) / 10f;   // mọi hàng chia theo 10 đơn vị
            float x = khe + (10 - tong) * donVi / 2;
            for (Phim p : r) {
                p.o.set(x + khe / 2, y, x + p.rong * donVi - khe / 2, y + caoPhim);
                x += p.rong * donVi;
            }
            y += caoPhim + khe;
        }
    }

    // ---------- vẽ ----------

    @Override
    protected void onDraw(Canvas c) {
        c.drawColor(0xFFE8EAED);
        float r = 7 * dp;
        for (List<Phim> hang : trang) {
            for (Phim p : hang) {
                if (p.ma.isEmpty()) continue;
                boolean bam = false;
                for (Phim d : dangBam) if (d == p) bam = true;
                int mau;
                if (p.ma.equals(ENTER)) mau = bam ? 0xFF237A43 : 0xFF2E9E57;
                else if (p.dacBiet() && !p.ma.equals(SPACE)) mau = bam ? 0xFFB4BAC2 : 0xFFD0D4DA;
                else mau = bam ? 0xFFD0D4DA : 0xFFFFFFFF;
                bong.setColor(0x33000000);
                c.drawRoundRect(p.o.left, p.o.top + dp, p.o.right, p.o.bottom + dp, r, r, bong);
                nen.setColor(mau);
                c.drawRoundRect(p.o, r, r, nen);
                veNhan(c, p);
            }
        }
    }

    private void veNhan(Canvas c, Phim p) {
        String t;
        float co = 22 * dp;
        int mau = 0xFF202124;
        boolean dam = false;
        switch (p.ma) {
            case SHIFT: t = shift == 2 ? "⇪" : "⇧"; if (shift > 0) mau = 0xFF2E9E57; dam = shift > 0; break;
            case DEL: t = "⌫"; break;
            case SO: t = "?123"; co = 15 * dp; break;
            case CHU: t = "ABC"; co = 15 * dp; break;
            case VE: t = tiengViet ? "VI" : "EN"; co = 15 * dp; dam = true; mau = tiengViet ? 0xFF2E9E57 : 0xFF5F6368; break;
            case MIC: t = "🎤"; co = 20 * dp; break;
            case SPACE: t = tiengViet ? "🍀 GoTat" : "GoTat · EN"; co = 13 * dp; mau = 0xFF80868B; break;
            case ENTER: t = nhanEnter; co = nhanEnter.length() > 1 ? 14 * dp : 22 * dp; mau = 0xFFFFFFFF; dam = true; break;
            default:
                t = shift > 0 ? p.ma.toUpperCase() : p.ma;
        }
        chu.setTextSize(co);
        chu.setColor(mau);
        chu.setFakeBoldText(dam);
        Paint.FontMetrics fm = chu.getFontMetrics();
        float y = p.o.centerY() - (fm.ascent + fm.descent) / 2;
        c.drawText(t, p.o.centerX(), y, chu);
    }

    // ---------- chạm ----------

    private Phim timPhim(float x, float y) {
        Phim gan = null;
        float kc = Float.MAX_VALUE;
        for (List<Phim> hang : trang) {
            for (Phim p : hang) {
                if (p.ma.isEmpty()) continue;
                if (p.o.contains(x, y)) return p;
                // chạm vào khe giữa 2 phím → phím gần nhất
                float dx = Math.max(Math.max(p.o.left - x, 0), x - p.o.right);
                float dy = Math.max(Math.max(p.o.top - y, 0), y - p.o.bottom);
                float d = dx * dx + dy * dy;
                if (d < kc) { kc = d; gan = p; }
            }
        }
        return kc < (khe * 2) * (khe * 2) ? gan : null;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int a = e.getActionMasked();
        int i = e.getActionIndex();
        int id = e.getPointerId(i);
        if (id >= dangBam.length) return true;
        switch (a) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN: {
                Phim p = timPhim(e.getX(i), e.getY(i));
                if (p == null) return true;
                dangBam[id] = p;
                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                bam(p);
                if (p.ma.equals(DEL)) h.postDelayed(lapXoa, 400);
                invalidate();
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP:
                if (dangBam[id] != null && dangBam[id].ma.equals(DEL)) h.removeCallbacks(lapXoa);
                dangBam[id] = null;
                invalidate();
                return true;
            case MotionEvent.ACTION_CANCEL:
                h.removeCallbacks(lapXoa);
                for (int k = 0; k < dangBam.length; k++) dangBam[k] = null;
                invalidate();
                return true;
            default:
                return true;
        }
    }

    private void bam(Phim p) {
        if (p.ma.equals(SHIFT)) {
            long now = System.currentTimeMillis();
            if (shift == 2) shift = 0;
            else if (now - lanShift < 350) shift = 2;          // chạm đúp = khoá hoa
            else shift = shift == 0 ? 1 : 0;
            lanShift = now;
            invalidate();
            return;
        }
        if (p.ma.equals(SO)) { trangSo(true); return; }
        if (p.ma.equals(CHU)) { trangSo(false); return; }
        if (nghe == null) return;
        if (!p.dacBiet() && Character.isLetter(p.ma.charAt(0))) {
            nghe.phim(shift > 0 ? p.ma.toUpperCase() : p.ma);
            daGoChu();
        } else {
            nghe.phim(p.ma);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        h.removeCallbacks(lapXoa);
    }
}
