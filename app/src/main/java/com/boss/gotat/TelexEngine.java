package com.boss.gotat;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Bộ chuyển Telex: nhận chuỗi phím của MỘT từ, trả về chữ có dấu.
 * Chép y từ GoTat (Mac) TelexEngine.swift — 2 bản phải giống nhau, sửa bên này thì sửa bên kia.
 * Luôn tính lại từ đầu theo chuỗi phím, nên không bị lệch trạng thái.
 */
public final class TelexEngine {
    private TelexEngine() {}

    /** Kết quả: chữ hiện ra + cờ traVe = từ không hợp lệ nên đang hiện NGUYÊN các phím đã gõ (vd "vieejtk"). */
    public static final class KQ {
        public final String chu;
        public final boolean traVe;
        KQ(String chu, boolean traVe) { this.chu = chu; this.traVe = traVe; }
    }

    // nguyên âm gốc -> [không dấu, sắc, huyền, hỏi, ngã, nặng]
    static final Map<Character, char[]> TONE_FORMS = new HashMap<>();
    static {
        TONE_FORMS.put('a', "aáàảãạ".toCharArray());
        TONE_FORMS.put('ă', "ăắằẳẵặ".toCharArray());
        TONE_FORMS.put('â', "âấầẩẫậ".toCharArray());
        TONE_FORMS.put('e', "eéèẻẽẹ".toCharArray());
        TONE_FORMS.put('ê', "êếềểễệ".toCharArray());
        TONE_FORMS.put('i', "iíìỉĩị".toCharArray());
        TONE_FORMS.put('o', "oóòỏõọ".toCharArray());
        TONE_FORMS.put('ô', "ôốồổỗộ".toCharArray());
        TONE_FORMS.put('ơ', "ơớờởỡợ".toCharArray());
        TONE_FORMS.put('u', "uúùủũụ".toCharArray());
        TONE_FORMS.put('ư', "ưứừửữự".toCharArray());
        TONE_FORMS.put('y', "yýỳỷỹỵ".toCharArray());
    }
    static final String VOWELS = "aăâeêioôơuưy";
    static final String MARKED = "ăâêôơư";
    static final String TONE_KEYS = "sfrxj";   // vị trí + 1 = dấu: sắc huyền hỏi ngã nặng
    static final Set<String> INITIALS = new HashSet<>(Arrays.asList(
            "", "b", "c", "ch", "d", "đ", "g", "gh", "gi", "h", "k", "kh", "l", "m", "n", "ng", "ngh",
            "nh", "p", "ph", "q", "qu", "r", "s", "t", "th", "tr", "v", "x"));
    static final Set<String> FINALS = new HashSet<>(Arrays.asList("", "c", "ch", "m", "n", "ng", "nh", "p", "t"));

    /** 1 chữ: chữ thường chưa có dấu thanh + có viết hoa không. */
    static final class L {
        char c;
        final boolean up;
        L(char c, boolean up) { this.c = c; this.up = up; }
    }

    static boolean isVowel(char c) { return VOWELS.indexOf(c) >= 0; }

    public static String convert(String raw, boolean modern) { return convertKQ(raw, modern).chu; }

    public static KQ convertKQ(String raw, boolean modern) {
        List<L> ls = new ArrayList<>();
        int tone = 0;
        boolean[] escaped = {false};   // đã gõ đúp để huỷ: phần còn lại giữ nguyên
        int[] bareW = {-1};            // vị trí chữ ư sinh ra từ phím w đứng riêng

        for (int idx = 0; idx < raw.length(); idx++) {
            char ch = raw.charAt(idx);
            boolean up = Character.isUpperCase(ch);
            char k = Character.toLowerCase(ch);
            if (escaped[0]) { ls.add(new L(k, up)); continue; }
            boolean ok = isValid(ls);   // từ không hợp lệ (tiếng Anh…) thì không biến đổi

            int t = TONE_KEYS.indexOf(k) + 1;
            if (ok && t > 0 && hasVowel(ls)) {
                if (tone == t) { tone = 0; ls.add(new L(k, up)); escaped[0] = true; }
                else tone = t;
                continue;
            }
            if (ok && k == 'z' && tone != 0) { tone = 0; continue; }
            // d … d cách chữ vẫn thành đ (dod → đo · gõ thêm d → dod)
            if (ok && k == 'd' && !ls.isEmpty() && (ls.get(0).c == 'd' || ls.get(0).c == 'đ')) {
                if (ls.get(0).c == 'd') { ls.get(0).c = 'đ'; continue; }
                ls.get(0).c = 'd'; ls.add(new L(k, up)); escaped[0] = true; continue;
            }
            if (ok && (k == 'a' || k == 'e' || k == 'o')) {
                if (circumflex(ls, k, up, escaped)) continue;
            }
            if (ok && k == 'w') {
                if (horn(ls, up, bareW, escaped)) continue;
            }
            ls.add(new L(k, up));
        }

        if (!escaped[0] && ls.size() >= 3) {
            // uơ + chữ theo sau → ươ (đươc → được, thương), trừ "quơ"
            for (int i = 0; i < ls.size() - 2; i++) {
                if (ls.get(i).c == 'u' && ls.get(i + 1).c == 'ơ' && !(i == 1 && ls.get(0).c == 'q')) ls.get(i).c = 'ư';
            }
        }
        if (!escaped[0] && !isValid(ls)) return new KQ(raw, true);
        return new KQ(render(ls, tone, modern), false);
    }

    static boolean hasVowel(List<L> ls) {
        for (L l : ls) if (isVowel(l.c)) return true;
        return false;
    }

    /** aa → â, ee → ê, oo → ô (gõ lần nữa để huỷ) */
    static boolean circumflex(List<L> ls, char k, boolean up, boolean[] escaped) {
        char hat = k == 'a' ? 'â' : (k == 'e' ? 'ê' : 'ô');
        String family = k == 'a' ? "aăâ" : (k == 'e' ? "eê" : "oôơ");
        List<Integer> run = nucleus(ls);
        int i = -1;
        for (int n = run.size() - 1; n >= 0; n--) {
            if (family.indexOf(ls.get(run.get(n)).c) >= 0) { i = run.get(n); break; }
        }
        if (i < 0) return false;
        if (ls.get(i).c == hat) {
            ls.get(i).c = k;
            ls.add(new L(k, up));
            escaped[0] = true;
            return true;
        }
        ls.get(i).c = hat;
        if (hat == 'ô' && i > 0 && ls.get(i - 1).c == 'ư') ls.get(i - 1).c = 'u';   // ươ + o → uô
        return true;
    }

    static int lastIn(List<L> ls, List<Integer> run, String set) {
        for (int n = run.size() - 1; n >= 0; n--) if (set.indexOf(ls.get(run.get(n)).c) >= 0) return run.get(n);
        return -1;
    }

    /** w: uo → ươ, u → ư, o → ơ, a → ă; đứng riêng → ư (gõ lần nữa để huỷ) */
    static boolean horn(List<L> ls, boolean up, int[] bareW, boolean[] escaped) {
        List<Integer> run = nucleus(ls);

        // 1. cặp uo → ươ
        if (run.size() >= 2) {
            for (int n = 0; n < run.size() - 1; n++) {
                char a = ls.get(run.get(n)).c;
                char b = ls.get(run.get(n + 1)).c;
                if (a == 'u' && b == 'ơ') {   // uơ + w → huỷ
                    ls.get(run.get(n + 1)).c = 'o';
                    ls.add(new L('w', up));
                    escaped[0] = true;
                    return true;
                }
                if ((a == 'u' || a == 'ư') && (b == 'o' || b == 'ô' || b == 'ơ') && !(a == 'ư' && b == 'ơ')) {
                    if (a == 'u' && run.get(n + 1) == ls.size() - 1) {
                        ls.get(run.get(n + 1)).c = 'ơ';   // cuối từ: thuở, huơ (có chữ theo sau sẽ thành ươ)
                    } else {
                        ls.get(run.get(n)).c = 'ư';
                        ls.get(run.get(n + 1)).c = 'ơ';
                    }
                    return true;
                }
            }
        }

        // 2. chọn nguyên âm để thêm móc / trăng
        int target = -1;
        if (run.size() >= 2) {
            for (int n = 1; n < run.size(); n++) {
                if (ls.get(run.get(n)).c == 'a' && ls.get(run.get(n - 1)).c == 'o') target = run.get(n);   // oa → oă
            }
        }
        if (target < 0) target = lastIn(ls, run, "u");
        if (target < 0) target = lastIn(ls, run, "oô");
        if (target < 0) target = lastIn(ls, run, "aâ");
        if (target >= 0) {
            char c = ls.get(target).c;
            ls.get(target).c = c == 'u' ? 'ư' : ((c == 'o' || c == 'ô') ? 'ơ' : 'ă');
            return true;
        }

        // 3. đã có móc / trăng → huỷ
        int t = lastIn(ls, run, "ươă");
        if (t >= 0) {
            if (t == bareW[0]) {
                ls.get(t).c = 'w';
                bareW[0] = -1;
            } else {
                for (int i : run) {
                    char c = ls.get(i).c;
                    if (c == 'ư') ls.get(i).c = 'u';
                    else if (c == 'ơ') ls.get(i).c = 'o';
                    else if (c == 'ă') ls.get(i).c = 'a';
                }
                ls.add(new L('w', up));
            }
            escaped[0] = true;
            return true;
        }

        // 4. chưa có nguyên âm: w → ư
        if (run.isEmpty()) {
            ls.add(new L('ư', up));
            bareW[0] = ls.size() - 1;
            return true;
        }
        return false;
    }

    /** Vị trí các nguyên âm chính (bỏ u của "qu", i của "gi"). */
    static List<Integer> nucleus(List<L> ls) {
        List<Integer> run = new ArrayList<>();
        int s = -1;
        for (int i = 0; i < ls.size(); i++) if (isVowel(ls.get(i).c)) { s = i; break; }
        if (s < 0) return run;
        int e = s;
        while (e + 1 < ls.size() && isVowel(ls.get(e + 1).c)) e++;
        for (int i = s; i <= e; i++) run.add(i);
        if (run.size() > 1 && s == 1) {
            if (ls.get(0).c == 'q' && ls.get(1).c == 'u') run.remove(0);
            else if (ls.get(0).c == 'g' && ls.get(1).c == 'i') run.remove(0);
        }
        return run;
    }

    static String chuoi(List<L> ls, int from, int to) {
        StringBuilder b = new StringBuilder();
        for (int i = from; i < to; i++) b.append(ls.get(i).c);
        return b.toString();
    }

    static boolean isValid(List<L> ls) {
        int s = -1;
        for (int i = 0; i < ls.size(); i++) if (isVowel(ls.get(i).c)) { s = i; break; }
        if (s < 0) {
            // không có nguyên âm: phụ âm đầu thật, hoặc chữ tắt bắt đầu bằng đ (đc, đk, đt…)
            return INITIALS.contains(chuoi(ls, 0, ls.size())) || (!ls.isEmpty() && ls.get(0).c == 'đ');
        }
        int e = s;
        while (e + 1 < ls.size() && isVowel(ls.get(e + 1).c)) e++;
        if (e - s + 1 > 3) return false;
        return INITIALS.contains(chuoi(ls, 0, s)) && FINALS.contains(chuoi(ls, e + 1, ls.size()));
    }

    /** Chọn nguyên âm mang dấu thanh. */
    static int toneIndex(List<L> ls, boolean modern) {
        List<Integer> run = nucleus(ls);
        if (run.isEmpty()) return -1;
        int lastV = run.get(run.size() - 1);
        for (int n = run.size() - 1; n >= 0; n--) if (MARKED.indexOf(ls.get(run.get(n)).c) >= 0) return run.get(n);
        if (run.size() == 1) return run.get(0);
        if (run.size() >= 3) return run.get(1);
        boolean hasFinal = lastV < ls.size() - 1;
        if (hasFinal) return run.get(1);
        String pair = "" + ls.get(run.get(0)).c + ls.get(run.get(1)).c;
        if (pair.equals("oa") || pair.equals("oe") || pair.equals("uy")) return modern ? run.get(1) : run.get(0);   // hoà / hòa
        return run.get(0);
    }

    static String render(List<L> ls, int tone, boolean modern) {
        char[] cs = new char[ls.size()];
        for (int i = 0; i < ls.size(); i++) cs[i] = ls.get(i).c;
        if (tone > 0) {
            int i = toneIndex(ls, modern);
            if (i >= 0 && TONE_FORMS.containsKey(cs[i])) cs[i] = TONE_FORMS.get(cs[i])[tone];
        }
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < cs.length; i++) b.append(ls.get(i).up ? Character.toUpperCase(cs[i]) : cs[i]);
        return Normalizer.normalize(b.toString(), Normalizer.Form.NFC);
    }

    /** Ngược lại: chữ → phím (dùng khi bấm xoá giữa chừng). */
    public static String toRaw(String word) {
        StringBuilder raw = new StringBuilder();
        char toneKey = 0;
        for (int idx = 0; idx < word.length(); idx++) {
            char ch = word.charAt(idx);
            boolean up = Character.isUpperCase(ch);
            char c = Character.toLowerCase(ch);
            for (Map.Entry<Character, char[]> en : TONE_FORMS.entrySet()) {
                char[] f = en.getValue();
                boolean found = false;
                for (int t = 1; t < f.length; t++) {
                    if (f[t] == c) { c = en.getKey(); toneKey = TONE_KEYS.charAt(t - 1); found = true; break; }
                }
                if (found) break;
            }
            String piece;
            switch (c) {
                case 'ă': piece = "aw"; break;
                case 'â': piece = "aa"; break;
                case 'ê': piece = "ee"; break;
                case 'ô': piece = "oo"; break;
                case 'ơ': piece = "ow"; break;
                case 'ư': piece = "uw"; break;
                case 'đ': piece = "dd"; break;
                default: piece = String.valueOf(c);
            }
            if (up) piece = piece.substring(0, 1).toUpperCase() + piece.substring(1);
            raw.append(piece);
        }
        if (toneKey != 0) raw.append(toneKey);
        return raw.toString();
    }

    // 27/12 (chép từ GoTat Mac) · Dùng khi bấm xoá: chữ còn lại trên màn hình → phím phải bấm để ra đúng chữ đó.
    /** null = không có cách gõ nào ra chữ này */
    public static String rawTheoChu(String chu, boolean modern) {
        String r = toRaw(chu);
        // chỉ lệch chỗ đặt dấu thanh (goỉ · mié, còn lại sau khi xoá chữ cuối) hoặc uơ/ươ cũng tính là khớp
        if (tachThanh(convert(r, modern)).equals(tachThanh(chu))) return r;
        // chữ có phím dấu để nguyên (tes, boo, thuw): phải gõ đúp phím đó để huỷ dấu
        for (int i = 0; i < chu.length(); i++) {
            char c = chu.charAt(i);
            if ("sfrxjaeowd".indexOf(Character.toLowerCase(c)) < 0) continue;
            String thu = toRaw(chu.substring(0, i)) + c + c + chu.substring(i + 1);
            if (convert(thu, modern).equals(chu)) return thu;
        }
        return null;
    }

    /** "goỉ" → "goi|r" */
    private static String tachThanh(String s) {
        StringBuilder chu = new StringBuilder(), thanh = new StringBuilder();
        for (int idx = 0; idx < s.length(); idx++) {
            char ch = s.charAt(idx);
            char k = Character.toLowerCase(ch);
            char goc = 0; int t = -1;
            for (Map.Entry<Character, char[]> en : TONE_FORMS.entrySet()) {
                char[] f = en.getValue();
                for (int j = 1; j < f.length; j++) if (f[j] == k) { goc = en.getKey(); t = j; break; }
                if (t > 0) break;
            }
            if (t > 0) {
                chu.append(Character.isUpperCase(ch) ? Character.toUpperCase(goc) : goc);
                thanh.append(TONE_KEYS.charAt(t - 1));
            } else {
                chu.append(ch);
            }
        }
        // huỷ dấu thanh (nguowiff → nguơif) làm ươ hiện thành uơ: coi như một
        String c2 = chu.toString().replace("uơ", "ươ").replace("Uơ", "Ươ").replace("UƠ", "ƯƠ");
        return c2 + "|" + thanh;
    }
}
