package com.boss.gotat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Bảng gõ tắt + ô "Luôn giữ Tiếng Anh" — cùng định dạng GoTat.txt trên Mac:
 *   ss = sửa file | GoTat-1.jpg      (xuống dòng ghi \n · # đầu dòng = mục đang tắt · // = ghi chú)
 *   [LUÔN GIỮ]
 *   test
 *   ddc=đc
 * Bản Android chưa dán hình: tên hình vẫn được giữ lại khi đọc/ghi để chép qua lại với Mac không mất.
 */
public final class DuLieu {

    public static final class Muc {
        public String abbr;
        public String text;
        public String hinh;      // tên file hình (chỉ giữ lại, Android chưa dùng)
        public boolean bat = true;

        public Muc(String abbr, String text) { this.abbr = abbr; this.text = text; }
    }

    public final List<Muc> muc = new ArrayList<>();
    private String teach = "";
    private final Set<String> keep = new HashSet<>();
    private final Map<String, String> teachMap = new HashMap<>();

    public String getTeach() { return teach; }

    public void setTeach(String t) {
        teach = t == null ? "" : t;
        keep.clear();
        teachMap.clear();
        for (String part : teach.split("[\n,]")) {
            String line = part.trim();
            if (line.isEmpty()) continue;
            int eq = line.indexOf('=');
            if (eq >= 0) {
                String k = line.substring(0, eq).trim().toLowerCase();
                String v = line.substring(eq + 1).trim();
                if (!k.isEmpty() && !v.isEmpty()) teachMap.put(k, v);
            } else {
                keep.add(line.toLowerCase());
            }
        }
    }

    public boolean luonGiu(String rawLower) { return keep.contains(rawLower); }

    public String day(String key) { return teachMap.get(key); }

    /** chữ tắt đang bật, khớp đúng */
    public Muc tim(String typed) {
        if (typed == null || typed.isEmpty()) return null;
        for (Muc m : muc) if (m.bat && m.abbr.equals(typed)) return m;
        return null;
    }

    /** như tim() nhưng không phân biệt hoa thường (ô tự viết hoa đầu câu: "Ss" vẫn ra) */
    public Muc timKhongHoa(String typed) {
        if (typed == null || typed.isEmpty()) return null;
        Muc m = tim(typed);
        if (m != null) return m;
        for (Muc x : muc) if (x.bat && x.abbr.equalsIgnoreCase(typed)) return x;
        return null;
    }

    // ---------- đọc / ghi ----------

    public static DuLieu docChuoi(String content) {
        DuLieu d = new DuLieu();
        List<String> teachLines = new ArrayList<>();
        boolean inTeach = false;
        for (String rawLine : content.split("\r?\n", -1)) {
            String line = rawLine.trim();
            if (line.startsWith("//")) continue;
            if (line.startsWith("[") && line.endsWith("]")) { inTeach = true; continue; }
            if (inTeach) { if (!line.isEmpty()) teachLines.add(line); continue; }
            if (line.isEmpty()) continue;
            boolean bat = true;
            String body = line;
            if (body.startsWith("#")) { bat = false; body = body.substring(1); }
            int eq = body.indexOf('=');
            if (eq < 0) continue;
            String abbr = body.substring(0, eq).replaceAll("\\s", "");
            if (abbr.isEmpty()) continue;
            String rest = body.substring(eq + 1);
            String hinh = null;
            int bar = viTriGachCuoi(rest);
            if (bar >= 0) {
                String name = rest.substring(bar + 1).trim();
                if (!name.isEmpty()) hinh = name;
                rest = rest.substring(0, bar);
            }
            Muc m = new Muc(abbr, boThoat(rest.trim()));
            m.hinh = hinh;
            m.bat = bat;
            d.muc.add(m);
        }
        d.setTeach(String.join("\n", teachLines));
        return d;
    }

    public String ghiChuoi() {
        StringBuilder b = new StringBuilder();
        b.append("// Gõ Tắt — mỗi dòng: chữ tắt = nội dung | hình\n");
        b.append("// Xuống dòng ghi \\n · # đầu dòng = mục đang tắt\n\n");
        for (Muc m : muc) {
            if (m.abbr.isEmpty()) continue;
            b.append(m.bat ? "" : "#").append(m.abbr).append(" = ").append(thoat(m.text));
            if (m.hinh != null) b.append(" | ").append(m.hinh);
            b.append('\n');
        }
        b.append("\n[LUÔN GIỮ]\n").append(teach).append('\n');
        return b.toString();
    }

    /** Nhập: thêm vào, chữ tắt trùng thì thay; ô Luôn giữ thêm dòng chưa có. Trả về số mục đã nhập. */
    public int nhap(String content) {
        DuLieu p = docChuoi(content);
        int n = 0;
        for (Muc s : p.muc) {
            Muc cu = null;
            for (Muc m : muc) if (m.abbr.equals(s.abbr)) { cu = m; break; }
            if (cu != null) {
                cu.text = s.text;
                cu.bat = s.bat;
                if (s.hinh != null) cu.hinh = s.hinh;
            } else {
                muc.add(s);
            }
            n++;
        }
        Set<String> coSan = new HashSet<>();
        for (String l : teach.split("[\n,]")) coSan.add(l.trim());
        StringBuilder them = new StringBuilder();
        for (String l : p.teach.split("[\n,]")) {
            String x = l.trim();
            if (!x.isEmpty() && !coSan.contains(x)) them.append(them.length() == 0 ? "" : "\n").append(x);
        }
        if (them.length() > 0) setTeach(teach.isEmpty() ? them.toString() : teach + "\n" + them);
        return n;
    }

    public static DuLieu macDinh() {
        DuLieu d = new DuLieu();
        d.muc.add(new Muc("ss", "sửa file"));
        d.muc.add(new Muc("tks", "Cảm ơn nhiều 🙏"));
        d.setTeach("test\nddc=đc");
        return d;
    }

    static String thoat(String t) {
        return t.replace("\\", "\\\\").replace("\n", "\\n").replace("|", "\\|");
    }

    static String boThoat(String s) {
        StringBuilder out = new StringBuilder();
        boolean esc = false;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (esc) { out.append(ch == 'n' ? '\n' : ch); esc = false; }
            else if (ch == '\\') esc = true;
            else out.append(ch);
        }
        if (esc) out.append('\\');
        return out.toString();
    }

    static int viTriGachCuoi(String s) {
        int r = -1;
        boolean esc = false;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (esc) esc = false;
            else if (ch == '\\') esc = true;
            else if (ch == '|') r = i;
        }
        return r;
    }
}
