package com.boss.gotat;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.SystemClock;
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
 * 🎤: chạm = phím tô xanh + thở theo giọng, chữ vào thẳng ô; chạm lần nữa = tắt. Giữ = bàn phím giọng nói Google.
 */
public class BanPhimView extends View {

    public interface Nghe { void phim(String ma); }

    static final String SHIFT = "SHIFT", DEL = "DEL", SO = "SO", CHU = "CHU", VE = "VE", MIC = "MIC", MIC_GIU = "MIC_GIU", TRAI = "TRAI", PHAI = "PHAI", SPACE = "SPACE", ENTER = "ENTER", KH = "KH";

    static final class Phim {
        final String ma;
        final float rong;            // chỗ chiếm trong hàng (đơn vị = 1/10 bề ngang)
        float than = -1;             // bề rộng phím nhìn thấy (đơn vị), -1 = rong − khe; nhỏ hơn → khe rộng kiểu iPhone
        int canh = 0;                // than nhỏ hơn chỗ: -1 sát trái, 1 sát phải
        boolean xanh = false;        // hàng phép tính riêng của Tài Chính Xanh
        boolean cao2 = false;        // phím cao 2 hàng (↵ bàn phím số)
        final RectF o = new RectF();         // phím vẽ
        final RectF vung = new RectF();      // vùng chạm (cả khe) → chạm khe vẫn ăn phím gần nhất, không có chỗ chết
        Phim(String ma, float rong) { this.ma = ma; this.rong = rong; }
        Phim(String ma, float rong, float than, int canh) { this(ma, rong); this.than = than; this.canh = canh; }
        boolean dacBiet() { return ma.length() > 1 || ma.isEmpty(); }
    }

    private final List<List<Phim>> trangChu = new ArrayList<>();
    private final List<List<Phim>> trangSo = new ArrayList<>();     // trang 123 (giống iPhone)
    private final List<List<Phim>> trangKH = new ArrayList<>();     // trang #+=
    private final List<List<Phim>> trangPhim = new ArrayList<>();   // bàn phím số kiểu điện thoại (ô OTP, PIN, số, SĐT)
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
    // kích thước theo tỷ lệ bàn phím iPhone (đo từ ảnh Boss gửi), tính lại theo bề ngang máy:
    // bước phím = ngang/10 · khe ngang = 14% bước · phím cao = 1,19 × bề rộng phím · khe dọc = 1,85 × khe ngang
    private float khe, caoPhim, kheDoc, leTren, bo;
    private float tl = 1f;            // cỡ phím Boss chỉnh trong app GoTat (0,9 – 1,3)
    private float rongMan = 0;

    // ---- kéo phím cách để dời con trỏ ----
    private final float[] spaceX = new float[10];     // x lúc bắt đầu / lần dời gần nhất, theo từng ngón
    private final boolean[] spaceKeo = new boolean[10];
    private final boolean[] spaceDaGo = new boolean[10];
    private final float buocKeo, nguongKeo;

    // ---- 🎤 đang nghe: phím mic tô xanh + thở ----
    private boolean dangNghe = false;      // đang bật chế độ micro
    private boolean micMo = false;          // micro đang thu thật (false: đang chờ / xử lý giữa 2 câu)
    private float mucDich = 0, muc = 0;     // độ to giọng nói (làm mượt)
    private float sang = 0;                 // 0 xám → 1 xanh (đổi màu êm)
    private long lanVe = 0;
    private final Path duongMic = new Path();
    private final RectF oCung = new RectF(), oSang = new RectF();

    private final Handler h = new Handler(Looper.getMainLooper());
    private boolean daGiuMic = false;
    private String phimGiu = MIC;                    // phím đang chờ giữ lâu: 🎤 (giọng nói Google) hoặc # (đổi VI/EN)
    private final Runnable giuMic = new Runnable() {
        @Override public void run() {
            daGiuMic = true;
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            if (nghe != null) nghe.phim(phimGiu.equals(SO) ? VE : MIC_GIU);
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
        tinhCo(c.getResources().getDisplayMetrics().widthPixels);
        buocKeo = 10 * dp;     // trượt 10dp = dời 1 chữ
        nguongKeo = 12 * dp;   // trượt quá 12dp mới tính là kéo (chạm lệch nhẹ vẫn là gõ cách)
        chu.setTextAlign(Paint.Align.CENTER);
        chu.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));

        hang(trangChu, "1 2 3 4 5 6 7 8 9 0");
        hang(trangChu, "q w e r t y u i o p");
        List<Phim> r2 = new ArrayList<>();
        r2.add(new Phim("", 0.5f));
        for (String s : "a s d f g h j k l".split(" ")) r2.add(new Phim(s, 1));
        r2.add(new Phim("", 0.5f));
        trangChu.add(r2);
        List<Phim> r3 = new ArrayList<>();
        r3.add(new Phim(SHIFT, 1.5f, THAN_DB, -1));          // ⇧ / ⌫ hẹp, khe tới Z / M rộng như iPhone
        for (String s : "z x c v b n m".split(" ")) r3.add(new Phim(s, 1));
        r3.add(new Phim(DEL, 1.5f, THAN_DB, 1));
        trangChu.add(r3);
        trangChu.add(hangDuoi(SO));

        // 2 trang ký hiệu theo bàn phím iPhone tiếng Việt (₫ thay $), mỗi trang 5 hàng như trang chữ →
        // hàng số trên cùng và hàng micro / Space / Enter dưới cùng đứng yên ở cả 3 trang
        hang(trangSo, "1 2 3 4 5 6 7 8 9 0");
        hang(trangSo, "£ ° × ÷ ± ≈ ≠ ≤ ≥ …");
        for (Phim p : trangSo.get(trangSo.size() - 1)) p.xanh = true;      // hàng phép tính riêng TCX: tô xanh, ngay dưới hàng số
        hang(trangSo, "- / : ; ( ) ₫ & @ \"");
        trangSo.add(hangDau(KH));
        trangSo.add(hangDuoiKH());

        hang(trangKH, "1 2 3 4 5 6 7 8 9 0");
        hang(trangKH, "[ ] { } # % ^ * + =");                              // trang #+= y hệt iPhone
        hang(trangKH, "_ \\ | ~ < > $ ¥ € •");
        trangKH.add(hangDau(SO));

        // bàn phím số: 4 hàng phím to, cao bằng bàn phím thường
        trangPhim.add(hangPhim("1 2 3", new Phim(DEL, 2.2f)));
        trangPhim.add(hangPhim("4 5 6", new Phim(SPACE, 2.2f)));
        Phim nhap = new Phim(ENTER, 2.2f);
        nhap.cao2 = true;
        trangPhim.add(hangPhim("7 8 9", nhap));
        List<Phim> cuoi = new ArrayList<>();
        cuoi.add(new Phim(CHU, 2.6f));
        cuoi.add(new Phim("0", 2.6f));
        cuoi.add(new Phim("", 2.6f));                // ./+ tuỳ ô — đặt ở datBanPhimSo()
        cuoi.add(new Phim("", 2.2f));                // chỗ của ↵ cao 2 hàng
        trangPhim.add(cuoi);
        trangKH.add(hangDuoiKH());

        trang = trangChu;
        setHapticFeedbackEnabled(true);
    }

    private static List<Phim> hangPhim(String so, Phim phai) {
        List<Phim> r = new ArrayList<>();
        for (String c : so.split(" ")) r.add(new Phim(c, 2.6f));
        r.add(phai);
        return r;
    }

    /** phím đặc biệt ⇧ ⌫ #+= 123 trên iPhone rộng 166/142 bước */
    private static final float THAN_DB = 1.165f;

    /** hàng 4 kiểu iPhone: [đổi trang] . , ? ! ' [⌫] */
    private static List<Phim> hangDau(String doiTrang) {
        List<Phim> r = new ArrayList<>();
        r.add(new Phim(doiTrang, 1.5f, THAN_DB, -1));
        for (String s : ". , ? ! '".split(" ")) r.add(new Phim(s, 1.4f));
        r.add(new Phim(DEL, 1.5f, THAN_DB, 1));
        return r;
    }

    /** hàng dưới trang ký hiệu: y hệt trang chữ (ABC thay #) → 🎤, Space, ".", Enter đúng chỗ ở cả 3 trang */
    private static List<Phim> hangDuoiKH() {
        return hangDuoi(CHU);
    }

    private static void hang(List<List<Phim>> t, String keys) {
        List<Phim> r = new ArrayList<>();
        for (String s : keys.split(" ")) r.add(new Phim(s, 1));
        t.add(r);
    }

    /** hàng dưới y như iPhone: 123 · 😀 · Space · Nhập = 1,25 · 1,25 · 5 · 2,5 (GoTat: # · 🎤 · Space · ↵).
     *  Không có phím "." → hết bấm lộn; chấm = chạm Space 2 lần nhanh (như iPhone) hoặc trang #. */
    private static List<Phim> hangDuoi(String doiTrang) {
        List<Phim> r = new ArrayList<>();
        r.add(new Phim(doiTrang, 1.25f));
        r.add(new Phim(MIC, 1.25f));
        r.add(new Phim(SPACE, 5));
        r.add(new Phim(ENTER, 2.5f));
        return r;
    }

    // ---------- trạng thái từ bàn phím ----------

    public void datNghe(Nghe n) { nghe = n; }

    public void datTiengViet(boolean v) { tiengViet = v; invalidate(); }

    public void datNhanEnter(String s) { nhanEnter = s; invalidate(); }

    public void trangSo(boolean so) { datTrang(so ? trangSo : trangChu); }

    /** mở bàn phím số; phimThem = "+" (ô SĐT), "." (ô số thập phân) hoặc "" (OTP / PIN) */
    public void datBanPhimSo(String phimThem) {
        List<Phim> cuoi = trangPhim.get(3);
        cuoi.set(2, new Phim(phimThem, 2.6f));
        datTrang(trangPhim);
    }

    private void datTrang(List<List<Phim>> t) { trang = t; tinhViTri(); invalidate(); }

    /** viết hoa tự động đầu câu (không đè khi đang khoá hoa) */
    public void hoaTuDong(boolean hoa) {
        if (shift == 2) return;
        int moi = hoa ? 1 : 0;
        if (moi != shift) { shift = moi; invalidate(); }
    }

    public boolean chuHoa() { return shift > 0; }

    /** bật / tắt chế độ micro: chỉ phím 🎤 đổi, bàn phím giữ nguyên */
    public void batNghe(boolean bat) {
        if (bat == dangNghe) return;
        dangNghe = bat;
        if (!bat) { micMo = false; mucDich = 0; }
        lanVe = SystemClock.uptimeMillis();
        postInvalidateOnAnimation();
    }

    public boolean dangNghe() { return dangNghe; }

    public void datMicMo(boolean mo) { micMo = mo; if (!mo) mucDich = 0; postInvalidateOnAnimation(); }

    /** độ to 0..1 từ micro */
    public void datMuc(float m) { mucDich = Math.max(0, Math.min(1, m)); }

    /** gõ xong 1 chữ: hoa 1 chữ thì tắt */
    public void daGoChu() { if (shift == 1) { shift = 0; invalidate(); } }

    // ---------- kích thước ----------

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        if (w > 0) tinhCo(w);
        int n = trangChu.size();                  // cả 3 trang đều 5 hàng
        int hgt = (int) (leTren + n * caoPhim + (n - 1) * kheDoc + bo);
        setMeasuredDimension(w, hgt);
    }

    /** cỡ phím 90–130% (thanh trượt trong app GoTat) */
    public void datCo(float tiLe) {
        tiLe = Math.max(0.9f, Math.min(1.3f, tiLe));
        if (Math.abs(tiLe - tl) < 0.001f) return;
        tl = tiLe;
        if (rongMan > 0) tinhCo(rongMan);
        requestLayout();
        invalidate();
    }

    /** tính cỡ phím theo bề ngang (khung kiểu iPhone, phím to hơn cho dễ nhìn); xoay ngang thì giới hạn chiều cao */
    private void tinhCo(float w) {
        rongMan = w;
        float buoc = w / 10f;
        khe = buoc * 0.11f;
        caoPhim = Math.max(40 * dp, Math.min(58 * dp, (buoc - khe) * 1.38f)) * tl;
        kheDoc = khe * 1.85f;
        leTren = kheDoc * 0.8f;
        bo = kheDoc * 0.8f;
    }

    @Override
    protected void onSizeChanged(int w, int hgt, int ow, int oh) { tinhViTri(); }

    private void tinhViTri() {
        float w = getWidth();
        if (w <= 0) return;
        float donVi = w / 10f;                  // mọi hàng chia theo 10 đơn vị; lề trái/phải = ½ khe như iPhone
        float y = leTren;
        int n = trang.size(), nMax = trangChu.size();
        float ch = (nMax * caoPhim + (nMax - n) * kheDoc) / n;   // trang ít hàng (bàn phím số) → phím cao hơn, tổng chiều cao không đổi
        for (List<Phim> r : trang) {
            float tong = 0;
            for (Phim p : r) tong += p.rong;
            float x = (10 - tong) * donVi / 2;
            for (Phim p : r) {
                float trai = x + khe / 2, phai = x + p.rong * donVi - khe / 2;
                if (p.than > 0) {
                    float rong = p.than * donVi - khe;
                    if (p.canh < 0) phai = trai + rong; else if (p.canh > 0) trai = phai - rong;
                }
                float day = y + ch + (p.cao2 ? ch + kheDoc : 0);
                p.o.set(trai, y, phai, day);
                p.vung.set(x, y - kheDoc / 2, x + p.rong * donVi, day + kheDoc / 2);
                x += p.rong * donVi;
            }
            // phím hẹp (⇧ ⌫ # . …) chừa khe rộng: vùng chạm chia đôi khe → chạm lệch vào khe ăn phím bên cạnh
            for (int k = 0; k < r.size(); k++) {
                Phim p = r.get(k);
                if (p.than <= 0) continue;
                if (p.canh > 0 && k > 0) {
                    float bien = (r.get(k - 1).o.right + p.o.left) / 2;
                    p.vung.left = bien; r.get(k - 1).vung.right = bien;
                } else if (p.canh < 0 && k + 1 < r.size()) {
                    float bien = (p.o.right + r.get(k + 1).o.left) / 2;
                    p.vung.right = bien; r.get(k + 1).vung.left = bien;
                }
            }
            y += ch + kheDoc;
        }
    }

    // ---------- vẽ ----------

    @Override
    protected void onDraw(Canvas c) {
        c.drawColor(0xFFE8EAED);
        long now = SystemClock.uptimeMillis();
        float buoc = Math.min(1f, (now - lanVe) / 150f);       // ~150 ms để đổi màu xám ↔ xanh
        lanVe = now;
        sang += ((dangNghe ? 1 : 0) - sang) * Math.min(1f, buoc * 1.6f + 0.08f);
        if (Math.abs(sang - (dangNghe ? 1 : 0)) < 0.01f) sang = dangNghe ? 1 : 0;
        muc += (mucDich - muc) * 0.2f;                          // làm mượt độ to, không nhảy
        vePhim(c);
        if (dangNghe || sang > 0 || muc > 0.01f) postInvalidateOnAnimation();
    }

    private void vePhim(Canvas c) {
        float r = Math.min(7 * dp, (getWidth() / 10f - khe) * 0.16f);   // bo góc theo cỡ phím
        for (List<Phim> hang : trang) {
            for (Phim p : hang) {
                if (p.ma.isEmpty()) continue;
                boolean bam = false;
                for (Phim d : dangBam) if (d == p) bam = true;
                if (p.ma.equals(MIC)) { veMicPhim(c, p, bam, r); continue; }
                int mau;
                if (p.ma.equals(ENTER)) mau = bam ? 0xFF237A43 : 0xFF2E9E57;
                else if (p.xanh) mau = bam ? 0xFFC9E8D3 : 0xFFE8F5EC;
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

    /** phím 🎤: xám bình thường; bật → xanh, quầng sáng thở nhẹ + phồng theo giọng nói */
    private void veMicPhim(Canvas c, Phim p, boolean bam, float r) {
        if (sang <= 0) {
            nen.setColor(bam ? 0xFFB4BAC2 : 0xFFD0D4DA);
            c.drawRoundRect(p.o, r, r, nen);
            veMic(c, p.o.centerX(), p.o.centerY(), 14 * dp * tl, 0xFF3C4043);
            return;
        }
        float tho = micMo ? (float) (0.5 + 0.5 * Math.sin(SystemClock.uptimeMillis() / 380.0)) : 0;
        float lan = (1f + 1.5f * tho + 2.5f * muc) * dp * sang;    // quầng sáng lan ra khe giữa phím
        oSang.set(p.o.left - lan, p.o.top - lan, p.o.right + lan, p.o.bottom + lan);
        nen.setColor(tron(0x002E9E57, micMo ? 0x552E9E57 : 0x332E9E57, sang));
        c.drawRoundRect(oSang, r + lan, r + lan, nen);
        nen.setColor(tron(0xFFD0D4DA, micMo ? 0xFF2E9E57 : 0xFF5DB57E, sang));
        c.drawRoundRect(p.o, r, r, nen);
        float co = 14 * dp * tl * (1 + 0.06f * tho + 0.14f * muc);
        veMic(c, p.o.centerX(), p.o.centerY(), co, tron(0xFF3C4043, 0xFFFFFFFF, sang));
    }

    private static int tron(int a, int b, float t) {
        int r = 0;
        for (int sh = 0; sh < 32; sh += 8) {
            int x = (a >>> sh) & 0xFF, y = (b >>> sh) & 0xFF;
            r |= (Math.round(x + (y - x) * t) & 0xFF) << sh;
        }
        return r;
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
        float co = (trang == trangPhim ? 30 : 25) * dp * tl;   // bàn phím số: số to hơn
        int mau = 0xFF202124;
        boolean dam = false;
        switch (p.ma) {
            case SHIFT: t = shift == 2 ? "⇪" : "⇧"; if (shift > 0) mau = 0xFF2E9E57; dam = shift > 0; break;
            case DEL: t = "⌫"; break;
            case SO:
                if (trang == trangKH) { t = "123"; co = 16 * dp * tl; dam = true; break; }
                t = "#"; co = 22 * dp * tl;
                if (!tiengViet) {                          // đang gõ tiếng Anh: góc phím có chữ "EN" nhỏ
                    chu.setTextSize(9.5f * dp * tl);
                    chu.setFakeBoldText(true);
                    chu.setColor(0xFF80868B);
                    c.drawText("EN", p.o.right - 11 * dp * tl, p.o.top + 12 * dp * tl, chu);
                }
                break;
            case KH: t = "#+="; co = 16 * dp * tl; dam = true; break;
            case CHU: t = "ABC"; co = 16 * dp * tl; dam = true; break;
            case SPACE: {                 // 2 dòng: tên + số điện thoại
                if (p.rong < 3) { t = "␣"; co = 22 * dp * tl; mau = 0xFF5F6368; break; }   // bàn phím số: phím cách nhỏ
                chu.setFakeBoldText(true);
                chu.setTextSize(14 * dp * tl);
                chu.setColor(0xFF2E9E57);         // cùng màu nền phím Enter
                c.drawText("Tài Chính Xanh", p.o.centerX(), p.o.centerY() - 2 * dp * tl, chu);
                chu.setFakeBoldText(false);
                chu.setTextSize(12.5f * dp * tl);
                chu.setColor(0xFF2E9E57);
                c.drawText("0961.390.340", p.o.centerX(), p.o.centerY() + 14 * dp * tl, chu);
                return;
            }
            case ENTER: t = nhanEnter; co = nhanEnter.length() > 1 ? 16 * dp * tl : 25 * dp * tl; mau = 0xFFFFFFFF; dam = true; break;
            default:
                t = shift > 0 ? p.ma.toUpperCase() : p.ma;
                if (p.xanh) mau = 0xFF2E9E57;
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
                if (p.o.contains(x, y) || p.vung.contains(x, y)) return p;
                // chạm ngoài mọi vùng (mép bàn phím) → phím gần nhất
                float dx = Math.max(Math.max(p.o.left - x, 0), x - p.o.right);
                float dy = Math.max(Math.max(p.o.top - y, 0), y - p.o.bottom);
                float d = dx * dx + dy * dy;
                if (d < kc) { kc = d; gan = p; }
            }
        }
        return kc < (kheDoc * 2) * (kheDoc * 2) ? gan : null;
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
                goSpaceDangCho();                 // ngón khác đang đè Space chưa nhấc → gõ cách trước, giữ đúng thứ tự
                dangBam[id] = p;
                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                if (p.ma.equals(SPACE)) {         // Space: ăn lúc nhấc tay; trượt ngang = dời con trỏ
                    spaceX[id] = e.getX(i); spaceKeo[id] = false; spaceDaGo[id] = false;
                    invalidate();
                    return true;
                }
                if (p.ma.equals(MIC) || (p.ma.equals(SO) && trang == trangChu)) {   // ăn lúc nhấc tay; giữ lâu = việc khác
                    daGiuMic = false; phimGiu = p.ma; h.postDelayed(giuMic, 450); invalidate(); return true;
                }
                bam(p);
                if (p.ma.equals(DEL)) h.postDelayed(lapXoa, 400);
                invalidate();
                return true;
            }
            case MotionEvent.ACTION_MOVE:
                for (int k = 0; k < e.getPointerCount(); k++) {
                    int pid = e.getPointerId(k);
                    if (pid >= dangBam.length || dangBam[pid] == null || !dangBam[pid].ma.equals(SPACE) || spaceDaGo[pid]) continue;
                    float dx = e.getX(k) - spaceX[pid];
                    if (!spaceKeo[pid]) {
                        if (Math.abs(dx) < nguongKeo) continue;
                        spaceKeo[pid] = true;
                        spaceX[pid] += Math.signum(dx) * (nguongKeo - buocKeo);   // bước đầu dời ngay khi vượt ngưỡng
                        dx = e.getX(k) - spaceX[pid];
                    }
                    while (Math.abs(dx) >= buocKeo) {
                        if (nghe != null) nghe.phim(dx < 0 ? TRAI : PHAI);
                        performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                        spaceX[pid] += Math.signum(dx) * buocKeo;
                        dx = e.getX(k) - spaceX[pid];
                    }
                }
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP:
                if (dangBam[id] != null && dangBam[id].ma.equals(SPACE)) {
                    if (!spaceKeo[id] && !spaceDaGo[id] && nghe != null) nghe.phim(SPACE);
                    spaceKeo[id] = false; spaceDaGo[id] = false;
                }
                if (dangBam[id] != null && dangBam[id].ma.equals(DEL)) h.removeCallbacks(lapXoa);
                if (dangBam[id] != null && dangBam[id].ma.equals(MIC)) {
                    h.removeCallbacks(giuMic);
                    if (!daGiuMic && nghe != null) { dangBam[id] = null; nghe.phim(MIC); return true; }
                }
                if (dangBam[id] != null && dangBam[id].ma.equals(SO) && trang == trangChu) {
                    h.removeCallbacks(giuMic);
                    Phim so = dangBam[id];
                    dangBam[id] = null;
                    if (!daGiuMic) bam(so);              // chạm nhanh = sang trang 123
                    invalidate();
                    return true;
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

    /** có ngón đang đè Space (chưa kéo) mà phím khác được chạm → gõ cách ngay */
    private void goSpaceDangCho() {
        for (int k = 0; k < dangBam.length; k++) {
            if (dangBam[k] != null && dangBam[k].ma.equals(SPACE) && !spaceKeo[k] && !spaceDaGo[k]) {
                spaceDaGo[k] = true;
                if (nghe != null) nghe.phim(SPACE);
            }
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
        if (p.ma.equals(KH)) { datTrang(trangKH); return; }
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
