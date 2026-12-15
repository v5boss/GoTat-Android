package com.boss.gotat;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.SystemClock;
import android.text.TextUtils;
import android.text.TextPaint;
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
 * 🎤: chạm = nghe ngay trong bàn phím (không đổi bàn phím → không giật); giữ = bàn phím giọng nói Google.
 */
public class BanPhimView extends View {

    public interface Nghe { void phim(String ma); }

    static final String SHIFT = "SHIFT", DEL = "DEL", SO = "SO", CHU = "CHU", VE = "VE", MIC = "MIC", MIC_GIU = "MIC_GIU",
            NGHE_HUY = "NGHE_HUY", NGHE_XONG = "NGHE_XONG", NGHE_TRON = "NGHE_TRON", SPACE = "SPACE", ENTER = "ENTER";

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

    // ---- chế độ nghe giọng nói ----
    private boolean dangNghe = false;      // true: đang hiện màn nghe
    private boolean micMo = false;          // true: micro đang thu (vòng tròn xanh), false: đang chờ / xử lý
    private float hienNghe = 0;             // 0 = bàn phím, 1 = màn nghe (chuyển mờ dần cho êm)
    private long lanDoi = 0;
    private float mucDich = 0, muc = 0;     // độ to giọng nói (làm mượt)
    private String chuNghe = "";
    private final RectF oHuy = new RectF(), oXong = new RectF();
    private final TextPaint chuNho = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Path duongMic = new Path();
    private final RectF oCung = new RectF();
    private static final long CHUYEN = 160;   // ms chuyển cảnh

    private final Handler h = new Handler(Looper.getMainLooper());
    private boolean daGiuMic = false;
    private final Runnable giuMic = new Runnable() {
        @Override public void run() {
            daGiuMic = true;
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            if (nghe != null) nghe.phim(MIC_GIU);
        }
    };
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
        chuNho.setTextAlign(Paint.Align.CENTER);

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

    /** bật / tắt màn nghe (mờ dần qua lại, kích thước bàn phím giữ nguyên → không nhảy) */
    public void batNghe(boolean bat) {
        if (bat == dangNghe) return;
        dangNghe = bat;
        lanDoi = SystemClock.uptimeMillis() - (long) ((bat ? hienNghe : 1 - hienNghe) * CHUYEN);
        if (bat) { chuNghe = ""; micMo = false; muc = mucDich = 0; }
        h.removeCallbacks(lapXoa);
        for (int k = 0; k < dangBam.length; k++) dangBam[k] = null;
        postInvalidateOnAnimation();
    }

    public boolean dangNghe() { return dangNghe; }

    public void datMicMo(boolean mo) { micMo = mo; if (!mo) mucDich = 0; postInvalidateOnAnimation(); }

    /** độ to 0..1 từ micro */
    public void datMuc(float m) { mucDich = Math.max(0, Math.min(1, m)); }

    public void datChuNghe(String s) { chuNghe = s == null ? "" : s; postInvalidateOnAnimation(); }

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
        // tiến độ chuyển cảnh
        float t = Math.min(1f, (SystemClock.uptimeMillis() - lanDoi) / (float) CHUYEN);
        float dich = dangNghe ? 1 : 0;
        hienNghe = dangNghe ? Math.max(hienNghe, t) : Math.min(hienNghe, 1 - t);
        if (t >= 1) hienNghe = dich;
        float e = hienNghe * hienNghe * (3 - 2 * hienNghe);   // êm đầu êm cuối

        if (e < 1) {
            if (e > 0) c.saveLayerAlpha(0, 0, getWidth(), getHeight(), (int) (255 * (1 - e)));
            vePhim(c);
            if (e > 0) c.restore();
        }
        if (e > 0) {
            if (e < 1) c.saveLayerAlpha(0, 0, getWidth(), getHeight(), (int) (255 * e));
            veNghe(c);
            if (e < 1) c.restore();
        }
        if (hienNghe != dich || dangNghe) postInvalidateOnAnimation();
    }

    private void vePhim(Canvas c) {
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

    private void veNghe(Canvas c) {
        float w = getWidth(), hgt = getHeight();
        long now = SystemClock.uptimeMillis();
        muc += (mucDich - muc) * 0.22f;                     // làm mượt độ to, không nhảy giật
        float cx = w / 2, cy = hgt * 0.47f;
        float R = 36 * dp;

        // vòng sóng theo giọng nói + nhịp thở nhẹ
        if (micMo) {
            float tho = (float) (0.5 + 0.5 * Math.sin(now / 420.0));
            nen.setColor(0x1A2E9E57);
            c.drawCircle(cx, cy, R + (14 + 10 * tho) * dp + 34 * dp * muc, nen);
            nen.setColor(0x332E9E57);
            c.drawCircle(cx, cy, R + (6 + 4 * tho) * dp + 18 * dp * muc, nen);
        }
        nen.setColor(micMo ? 0xFF2E9E57 : 0xFFB4BAC2);
        c.drawCircle(cx, cy, R, nen);
        veMic(c, cx, cy, R * 0.5f, 0xFFFFFFFF);

        // chữ: đang nói gì / trạng thái
        String dong = chuNghe.isEmpty() ? (micMo ? (tiengViet ? "Mời nói… (Tiếng Việt)" : "Speak now… (English)") : "Chạm vòng tròn để nói") : chuNghe;
        chuNho.setTextSize((chuNghe.isEmpty() ? 15 : 18) * dp);
        chuNho.setColor(chuNghe.isEmpty() ? 0xFF5F6368 : 0xFF202124);
        float rongMax = w - 32 * dp;
        CharSequence hien = TextUtils.ellipsize(dong, chuNho, rongMax, TextUtils.TruncateAt.START);
        c.drawText(hien, 0, hien.length(), cx, bo + 30 * dp, chuNho);

        // 2 nút dưới: ⌨ về bàn phím · Xong
        float y0 = hgt - bo - caoPhim, r = 7 * dp;
        oHuy.set(khe + 8 * dp, y0, khe + 8 * dp + w * 0.28f, y0 + caoPhim);
        oXong.set(w - khe - 8 * dp - w * 0.28f, y0, w - khe - 8 * dp, y0 + caoPhim);
        nen.setColor(0xFFD0D4DA);
        c.drawRoundRect(oHuy, r, r, nen);
        nen.setColor(0xFF2E9E57);
        c.drawRoundRect(oXong, r, r, nen);
        chu.setFakeBoldText(true);
        chu.setTextSize(15 * dp);
        Paint.FontMetrics fm = chu.getFontMetrics();
        float dy = -(fm.ascent + fm.descent) / 2;
        chu.setColor(0xFF202124);
        c.drawText("⌨  Bàn phím", oHuy.centerX(), oHuy.centerY() + dy, chu);
        chu.setColor(0xFFFFFFFF);
        c.drawText("Xong", oXong.centerX(), oXong.centerY() + dy, chu);
    }

    /** vẽ hình micro bằng nét (rõ, đều trên mọi máy — không phụ thuộc emoji) */
    private void veMic(Canvas c, float cx, float cy, float s, int mau) {
        Paint p = bong;
        int cu = p.getColor();
        p.setColor(mau);
        float bw = s * 0.42f, top = cy - s * 0.95f, day = cy + s * 0.15f;
        c.drawRoundRect(cx - bw, top, cx + bw, day, bw, bw, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(s * 0.16f);
        p.setStrokeCap(Paint.Cap.ROUND);
        duongMic.reset();
        oCung.set(cx - s * 0.72f, cy - s * 0.65f, cx + s * 0.72f, cy + s * 0.45f);
        duongMic.addArc(oCung, 0, 180);
        c.drawPath(duongMic, p);
        c.drawLine(cx, cy + s * 0.45f, cx, cy + s * 0.8f, p);
        c.drawLine(cx - s * 0.35f, cy + s * 0.8f, cx + s * 0.35f, cy + s * 0.8f, p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(cu);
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
            case MIC: veMic(c, p.o.centerX(), p.o.centerY(), 13 * dp, 0xFF3C4043); return;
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
        if (dangNghe) { chamNghe(e, a, i); return true; }
        switch (a) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN: {
                Phim p = timPhim(e.getX(i), e.getY(i));
                if (p == null) return true;
                dangBam[id] = p;
                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                if (p.ma.equals(MIC)) { daGiuMic = false; h.postDelayed(giuMic, 450); invalidate(); return true; }
                bam(p);
                if (p.ma.equals(DEL)) h.postDelayed(lapXoa, 400);
                invalidate();
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP:
                if (dangBam[id] != null && dangBam[id].ma.equals(DEL)) h.removeCallbacks(lapXoa);
                if (dangBam[id] != null && dangBam[id].ma.equals(MIC)) {
                    h.removeCallbacks(giuMic);
                    if (!daGiuMic && nghe != null) { dangBam[id] = null; nghe.phim(MIC); return true; }
                }
                dangBam[id] = null;
                invalidate();
                return true;
            case MotionEvent.ACTION_CANCEL:
                h.removeCallbacks(lapXoa);
                h.removeCallbacks(giuMic);
                for (int k = 0; k < dangBam.length; k++) dangBam[k] = null;
                invalidate();
                return true;
            default:
                return true;
        }
    }

    private void chamNghe(MotionEvent e, int a, int i) {
        if (a != MotionEvent.ACTION_UP && a != MotionEvent.ACTION_POINTER_UP) return;
        if (hienNghe < 0.6f || nghe == null) return;           // đang chuyển cảnh: bỏ qua chạm lỡ
        float x = e.getX(i), y = e.getY(i);
        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        if (oHuy.contains(x, y)) nghe.phim(NGHE_HUY);
        else if (oXong.contains(x, y)) nghe.phim(NGHE_XONG);
        else nghe.phim(NGHE_TRON);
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
        h.removeCallbacks(giuMic);
    }
}
