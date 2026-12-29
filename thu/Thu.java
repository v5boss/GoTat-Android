package com.boss.gotat;
public class Thu {
    static class Man implements BoGo.O {
        StringBuilder t = new StringBuilder(); int tam = 0;   // tam = độ dài chữ tạm ở cuối
        public void datTam(String s) { t.setLength(t.length() - tam); t.append(s); tam = s.length(); }
        public void chot() { tam = 0; }
        public void chen(String s) { chot(); t.append(s); }
        public void xoaTruoc(int n) { chot(); t.setLength(Math.max(0, t.length() - n)); }
        public void phimXoa() { chot(); if (t.length() > 0) t.setLength(t.length() - 1); }
        public String truoc(int n) { return t.substring(Math.max(0, t.length() - n)); }
    }
    static int dung = 0, tong = 0;
    static void ca(String go, String mong) { ca(go, mong, false); }
    static void ca(String go, String mong, boolean moi) {
        DuLieu du = DuLieu.docChuoi("ss = sửa file\n;ok = Đồng ý nhé\ntks = Cảm ơn nhiều 🙏\n[LUÔN GIỮ]\ntest, ddc=đc, class, windows\n");
        BoGo b = new BoGo(du); b.ch.dauKieuMoi = moi; Man m = new Man();
        for (char c : go.toCharArray()) {
            if (c == '<') b.xoa(m);
            else if (c == ' ') b.cach(m, " ");
            else if (c == '\n') b.cach(m, "");
            else if (Character.isLetter(c)) b.chuCai(m, String.valueOf(c));
            else b.kyTu(m, String.valueOf(c));
        }
        tong++;
        String kq = m.t.toString();
        if (kq.equals(mong)) dung++; else System.out.println("✗ [" + go.replace("\n","⏎") + "] → [" + kq + "] mong [" + mong + "]");
    }
    public static void main(String[] a) {
        // ca cũ
        ca("vieejt nam", "việt nam"); ca("vieejtk<", "việt"); ca("dduwowcjk<", "được"); ca("a <s", "á");
        ca("sachjs", "sách"); ca("ss ", "sửa file "); ca("ss  <<", "sửa file"); ca("test ", "test ");
        ca("ddc ", "đc "); ca("dod", "đo"); ca("class ", "class "); ca("windows ", "windows ");
        ca("hoaf", "hòa"); ca("hoaf", "hoà", true); ca("thuys", "thuý", true); ca("thuowr", "thuở");
        ca("hello<<<<<x", "x"); ca("abc ab<<<", "abc"); ca("tks ", "Cảm ơn nhiều 🙏 ");
        // ca mới (Mac 27/12)
        ca("vieejt nam<<<< ", "việt ");                          // xoá hết từ sau rồi cách
        ca("vieejt nam<<<<s", "viết");                           // lùi về "việt" rồi đổi dấu
        ca("toi di hocj<<<<<<<j", "tọi");                     // lùi qua 2 từ
        ca("anh,<s", "ánh");                                      // xoá dấu câu → lấy lại từ
        ca("ban, anh<<<<<s", "bán");                              // xoá qua dấu phẩy rồi bỏ dấu
        ca("goir<<ix", "gĩ");
        ca("tes<s", "ts");
        ca("a  <s", "a s");                                       // 2 dấu cách → quên từ cũ
        ca("a\n<s", "s");                                         // Enter → quên
        ca("muoons<<r", "mủ");
        System.out.println(dung + "/" + tong + " đúng");
    }
}
