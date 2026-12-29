package com.boss.gotat;

/**
 * Bộ xử lý phím — cùng logic với GoTat (Mac) KeyMonitor / SpiKeyBo SKMonitor:
 * nhớ từ đang gõ, bỏ dấu Telex, gõ tắt, ô "Luôn giữ Tiếng Anh", ⌫ sau Space vẫn bỏ dấu tiếp,
 * gõ nhầm rồi ⌫ thì bỏ dấu lại (#456).
 * Trên Android, từ đang gõ là "chữ tạm" (composing) của ô nhập → thay chữ chính xác, không phải giả lập phím xoá.
 * Lớp này không dính Android (chạy thử được bằng Java thường); GoTatIME nối nó với ô nhập thật.
 */
public final class BoGo {

    /** Ô chữ đang gõ (GoTatIME cài bằng InputConnection). */
    public interface O {
        void datTam(String s);     // đặt chữ tạm (từ đang gõ)
        void chot();               // chốt chữ tạm thành chữ thật
        void chen(String s);       // chèn chữ thật tại con trỏ
        void xoaTruoc(int n);      // xoá n ký tự (UTF-16) ngay trước con trỏ
        void phimXoa();            // gửi phím ⌫ bình thường
        String truoc(int n);       // n ký tự (UTF-16) ngay trước con trỏ, để kiểm trước khi xoá
    }

    /** Tuỳ chọn (đọc từ cài đặt). */
    public static final class CauHinh {
        public boolean tiengViet = true;
        public boolean dauKieuMoi = false;   // hoà / thuý
        public boolean bungNgay = false;     // bung chữ tắt ngay khi gõ đủ, không cần Space
        public boolean goTat = true;
    }

    private static final class TuCu {
        final String raw, out, pT, pS, cach;
        TuCu(String raw, String out, String pT, String pS, String cach) {
            this.raw = raw; this.out = out; this.pT = pT; this.pS = pS; this.cach = cach;
        }
    }

    public DuLieu du;
    public final CauHinh ch = new CauHinh();

    private String raw = "";       // phím đã gõ của từ hiện tại
    private String out = "";       // chữ đang hiện (chữ tạm)
    private boolean frozen = false;
    private boolean traVe = false; // từ đang hiện nguyên phím vì gõ nhầm
    private String prefixTyped = "", prefixScreen = "";   // phần đã chốt tính từ khoảng trắng (chữ tắt có dấu câu)
    private TuCu tuCu;             // từ vừa xong trước Space/Enter

    public BoGo(DuLieu du) { this.du = du; }

    public boolean dangGo() { return !out.isEmpty(); }

    /** chữ GoTat đang nhớ ngay trước con trỏ (phần đã chốt của chữ tắt + từ đang gõ) */
    public String dangHien() { return prefixScreen + out; }

    public void reset() {
        raw = ""; out = ""; frozen = false; traVe = false;
        prefixTyped = ""; prefixScreen = ""; tuCu = null;
    }

    /** chữ tắt khớp — chỉ khi phần đã chốt trước đó (vd ";" của ";ok") vẫn nằm ngay trước con trỏ */
    private DuLieu.Muc timTat(O o, String typed, String screen, String daChot) {
        if (!daChot.isEmpty() && !daChot.equals(o.truoc(daChot.length()))) return null;
        return timTat(typed, screen);
    }

    private DuLieu.Muc timTat(String typed, String screen) {
        if (!ch.goTat || du == null) return null;
        DuLieu.Muc m = du.tim(typed);
        if (m == null) m = du.tim(screen);
        if (m == null) m = du.timKhongHoa(typed);
        if (m == null) m = du.timKhongHoa(screen);
        return m;
    }

    /** chữ bung ra: gõ hoa chữ đầu mà chữ tắt viết thường ("Ss") → hoa chữ đầu ("Sửa file") */
    private static String bung(DuLieu.Muc m, String typed) {
        String t = m.text;
        if (t.isEmpty() || typed.isEmpty() || m.abbr.equals(typed)) return t;
        if (Character.isUpperCase(typed.charAt(0)) && !Character.isUpperCase(m.abbr.isEmpty() ? 'a' : m.abbr.charAt(0)))
            return t.substring(0, t.offsetByCodePoints(0, 1)).toUpperCase() + t.substring(t.offsetByCodePoints(0, 1));
        return t;
    }

    /** từ cuối ngay trước con trỏ (tính từ khoảng trắng gần nhất) */
    private static String tuCuoi(String truoc) {
        int i = truoc.length();
        while (i > 0 && !Character.isWhitespace(truoc.charAt(i - 1))) i--;
        return truoc.substring(i);
    }

    // ---------- phím ----------

    /** 1 chữ cái a–z / A–Z */
    public void chuCai(O o, String c) {
        tuCu = null;
        String newRaw = raw + c;
        TelexEngine.KQ kq = (ch.tiengViet && !frozen)
                ? TelexEngine.convertKQ(newRaw, ch.dauKieuMoi)
                : new TelexEngine.KQ(out + c, false);
        String newOut = kq.chu;
        boolean newTraVe = kq.traVe;
        if (ch.tiengViet && !frozen && du != null && du.luonGiu(newRaw.toLowerCase())) {
            newOut = newRaw;            // ô "Luôn giữ Tiếng Anh"
            newTraVe = false;
            frozen = true;
        }
        if (ch.bungNgay) {
            DuLieu.Muc m = timTat(o, prefixTyped + newRaw, prefixScreen + newOut, prefixScreen);
            if (m != null) {
                o.datTam("");
                o.xoaTruoc(prefixScreen.length());
                o.chen(bung(m, prefixTyped + newRaw));
                reset();
                return;
            }
        }
        raw = newRaw;
        out = newOut;
        traVe = newTraVe;
        o.datTam(out);
    }

    /** số, dấu câu: ngắt từ tiếng Việt nhưng vẫn thuộc chữ tắt (vd ";ok") */
    public void kyTu(O o, String c) {
        tuCu = null;
        String shown = out;
        String fixed = finalWord(raw, out);
        if (fixed != null) shown = fixed;
        if (!out.isEmpty()) { o.datTam(shown); o.chot(); }
        prefixTyped += raw + c;
        prefixScreen += shown + c;
        raw = ""; out = ""; frozen = false; traVe = false;
        if (ch.bungNgay) {
            DuLieu.Muc m = timTat(o, prefixTyped, prefixScreen, prefixScreen.substring(0, prefixScreen.length() - c.length()));
            if (m != null) {
                o.xoaTruoc(prefixScreen.length() - c.length());   // c chưa được chèn
                o.chen(bung(m, prefixTyped));
                reset();
                return;
            }
        }
        o.chen(c);
    }

    /** Space / Enter: kết thúc từ */
    public void cach(O o, String c) {
        String typed = prefixTyped + raw, screen = prefixScreen + out;
        String word = raw, shown = out, pT = prefixTyped, pS = prefixScreen;
        reset();
        if (!ch.bungNgay) {
            DuLieu.Muc m = timTat(o, typed, screen, pS);
            if (m != null) {
                o.datTam("");
                o.xoaTruoc(pS.length());
                o.chen(bung(m, typed) + c);
                return;
            }
            // GoTat lỡ quên từ đang gõ (app báo con trỏ lạ…) → đọc chính chữ trong ô để bung
            if (ch.goTat && du != null) {
                String tu = tuCuoi(o.truoc(64));             // gồm cả chữ tạm đang hiện
                DuLieu.Muc m2 = tu.isEmpty() || tu.equals(screen) || !tu.endsWith(shown) ? null : du.timKhongHoa(tu);
                if (m2 != null) {
                    o.datTam("");                              // bỏ chữ tạm (phần cuối của tu)
                    o.xoaTruoc(tu.length() - shown.length());  // xoá phần đã chốt còn lại
                    o.chen(bung(m2, tu) + c);
                    return;
                }
            }
        }
        String fin = shown;
        String fixed = finalWord(word, shown);
        if (fixed != null) fin = fixed;
        if (!shown.isEmpty()) { o.datTam(fin); o.chot(); }
        o.chen(c);
        if (!word.isEmpty() || !pT.isEmpty()) tuCu = new TuCu(word, fin, pT, pS, c);
    }

    /** ⌫ */
    public void xoa(O o) {
        // gõ nhầm làm từ hiện nguyên phím (vd "vieejtk") → bỏ phím vừa gõ, bỏ dấu lại cả từ ("việt")
        if (traVe && !frozen && ch.tiengViet && !raw.isEmpty()) {
            raw = raw.substring(0, raw.length() - 1);
            TelexEngine.KQ kq = TelexEngine.convertKQ(raw, ch.dauKieuMoi);
            out = kq.chu;
            traVe = kq.traVe;
            o.datTam(out);
            return;
        }
        traVe = false;
        // vừa Space xong bấm ⌫ → lấy lại từ trước để bỏ dấu tiếp (a ␣ ⌫ s → á)
        if (raw.isEmpty() && out.isEmpty() && prefixScreen.isEmpty() && tuCu != null
                && (tuCu.out + tuCu.cach).equals(o.truoc((tuCu.out + tuCu.cach).length()))) {   // con trỏ vẫn ngay sau từ đó
            TuCu t = tuCu;
            tuCu = null;
            o.xoaTruoc(t.cach.length() + t.out.length());
            raw = t.raw; out = t.out; prefixTyped = t.pT; prefixScreen = t.pS;
            frozen = !(ch.tiengViet && TelexEngine.convert(raw, ch.dauKieuMoi).equals(out));
            if (frozen) raw = out;
            o.datTam(out);
            return;
        }
        tuCu = null;
        if (!out.isEmpty()) {
            out = boChuCuoi(out);
            if (ch.tiengViet && !frozen) {
                // thử đổi ngược chữ → phím; không khớp thì thử "bỏ phím cuối"; cả 2 không khớp mới khoá từ
                String[] thu = {TelexEngine.toRaw(out), raw.isEmpty() ? "" : raw.substring(0, raw.length() - 1)};
                String chon = null;
                for (String r : thu) if (TelexEngine.convert(r, ch.dauKieuMoi).equals(out)) { chon = r; break; }
                if (chon != null) raw = chon; else { raw = out; frozen = true; }
            } else {
                raw = out;
            }
            o.datTam(out);
            if (out.isEmpty()) { raw = ""; frozen = false; }
            return;
        }
        if (!prefixScreen.isEmpty()) {
            prefixScreen = boChuCuoi(prefixScreen);
            if (!prefixTyped.isEmpty()) prefixTyped = boChuCuoi(prefixTyped);
        }
        o.phimXoa();
    }

    /** chữ cuối cùng của 1 từ khi gõ xong (ô Luôn giữ: test · ddc=đc). null = giữ nguyên */
    private String finalWord(String r, String o) {
        if (!ch.tiengViet || r.isEmpty() || du == null) return null;
        String key = r.toLowerCase();
        String taught = du.day(key);
        if (taught == null) taught = du.day(o.toLowerCase());
        if (taught != null) {
            if (Character.isUpperCase(r.charAt(0)) && !taught.isEmpty()) taught = taught.substring(0, 1).toUpperCase() + taught.substring(1);
            return taught.equals(o) ? null : taught;
        }
        if (r.equals(o)) return null;
        if (du.luonGiu(key)) return r;
        return null;
    }

    static String boChuCuoi(String s) {
        if (s.isEmpty()) return s;
        return s.substring(0, s.offsetByCodePoints(s.length(), -1));
    }

    /** đổi Việt / Anh */
    public void doiCheDo(O o) {
        if (!out.isEmpty()) o.chot();
        reset();
        ch.tiengViet = !ch.tiengViet;
    }
}
