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
    // 27/12 (như Mac) · các từ đã chốt bằng MỘT dấu cách, mới nhất ở cuối: xoá lùi tới đâu lấy lại từ đó để bỏ dấu tiếp
    private final java.util.ArrayList<TuCu> tuTruoc = new java.util.ArrayList<>();

    public BoGo(DuLieu du) { this.du = du; }

    public boolean dangGo() { return !out.isEmpty(); }

    /** chữ GoTat đang nhớ ngay trước con trỏ (phần đã chốt của chữ tắt + từ đang gõ) */
    public String dangHien() { return prefixScreen + out; }

    public void reset() {
        raw = ""; out = ""; frozen = false; traVe = false;
        prefixTyped = ""; prefixScreen = ""; tuTruoc.clear();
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
        java.util.List<TuCu> cacTuTruoc = new java.util.ArrayList<>(tuTruoc);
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
        // Enter (gửi tin, sang ô khác) và 2 dấu cách liền: không chắc chữ trên màn hình → quên (như Mac)
        if (c.equals(" ") && (!word.isEmpty() || !pT.isEmpty())) {
            int tu = Math.max(0, cacTuTruoc.size() - 49);
            tuTruoc.addAll(cacTuTruoc.subList(tu, cacTuTruoc.size()));
            tuTruoc.add(new TuCu(word, fin, pT, pS, c));
        }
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
        // xoá dấu cách → lấy lại từ trước để bỏ dấu tiếp (a ␣ ⌫ s → á); lùi tiếp qua nhiều từ cũng được
        if (raw.isEmpty() && out.isEmpty() && prefixScreen.isEmpty() && !tuTruoc.isEmpty()) {
            TuCu t = tuTruoc.get(tuTruoc.size() - 1);
            if ((t.out + t.cach).equals(o.truoc((t.out + t.cach).length()))) {   // con trỏ vẫn ngay sau từ đó
                tuTruoc.remove(tuTruoc.size() - 1);
                o.xoaTruoc(t.cach.length() + t.out.length());
                raw = t.raw; out = t.out; prefixTyped = t.pT; prefixScreen = t.pS;
                TelexEngine.KQ kq = TelexEngine.convertKQ(raw, ch.dauKieuMoi);
                if (!ch.tiengViet) { raw = out; frozen = true; }
                else if (kq.chu.equals(out) && !(du != null && du.luonGiu(raw.toLowerCase()))) traVe = kq.traVe;
                else khopLai();
                o.datTam(out);
                return;
            }
            tuTruoc.clear();                       // chữ trên màn hình đã khác → quên
        }
        if (!out.isEmpty()) {
            out = boChuCuoi(out);
            khopLai();                             // 27/12 · khớp lại theo đúng chữ còn lại, không giữ khoá cũ
            o.datTam(out);
            return;
        }
        if (!prefixScreen.isEmpty()) {
            String cu = prefixScreen;
            prefixScreen = boChuCuoi(prefixScreen);
            if (!prefixTyped.isEmpty()) prefixTyped = boChuCuoi(prefixTyped);
            o.xoaTruoc(cu.length() - prefixScreen.length());
            // xoá dấu câu / số → chữ đứng trước nó lại là từ đang gõ (anh, ⌫ s → ánh)
            int k = prefixScreen.length();
            while (k > 0 && Character.isLetter(prefixScreen.charAt(k - 1))) k--;
            String duoi = prefixScreen.substring(k);
            if (!duoi.isEmpty() && duoi.equals(o.truoc(duoi.length()))) {
                prefixScreen = prefixScreen.substring(0, k);
                prefixTyped = prefixScreen;
                out = duoi;
                khopLai();
                o.xoaTruoc(duoi.length());
                o.datTam(out);
            }
            return;
        }
        o.phimXoa();
    }

    /** 27/12 (như Mac) · sau khi xoá: chữ còn lại là `out` → đặt raw, frozen như vừa gõ thẳng ra chữ đó */
    private void khopLai() {
        if (out.isEmpty()) {
            raw = ""; frozen = false;
        } else if (!ch.tiengViet) {
            raw = out;
        } else {
            String r = (du != null && du.luonGiu(out.toLowerCase())) ? null : TelexEngine.rawTheoChu(out, ch.dauKieuMoi);
            if (r != null) { raw = r; frozen = false; }
            else { raw = out; frozen = true; }
        }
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
