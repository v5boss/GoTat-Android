package com.boss.gotat;

import android.content.Intent;
import android.inputmethodservice.InputMethodService;
import android.os.Build;
import android.os.IBinder;
import android.text.InputType;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.view.inputmethod.InputMethodSubtype;
import android.widget.Toast;

import java.util.List;

/**
 * Bàn phím GoTat cho Android: Telex giống GoTat Mac + gõ tắt + Luôn giữ Tiếng Anh + nút 🎤 gọi giọng nói Google.
 * Từ đang gõ là chữ tạm (composing) → thay chữ chính xác trong mọi app, không cần giả lập phím xoá như trên Mac.
 */
public class GoTatIME extends InputMethodService implements BanPhimView.Nghe {

    /** chữ nói được từ màn hình giọng nói, chèn vào khi bàn phím mở lại */
    static String choChen = null;

    private BanPhimView banPhim;
    private BoGo bo;
    private boolean oThuong = false;   // ô mật khẩu / email / web: không bỏ dấu, không gõ tắt

    private final BoGo.O o = new BoGo.O() {
        @Override public void datTam(String s) {
            InputConnection ic = getCurrentInputConnection();
            if (ic != null) ic.setComposingText(s, 1);
        }
        @Override public void chot() {
            InputConnection ic = getCurrentInputConnection();
            if (ic != null) ic.finishComposingText();
        }
        @Override public void chen(String s) {
            InputConnection ic = getCurrentInputConnection();
            if (ic != null && !s.isEmpty()) ic.commitText(s, 1);
        }
        @Override public void xoaTruoc(int n) {
            InputConnection ic = getCurrentInputConnection();
            if (ic != null && n > 0) ic.deleteSurroundingText(n, 0);
        }
        @Override public void phimXoa() {
            InputConnection ic = getCurrentInputConnection();
            if (ic == null) return;
            ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL));
            ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL));
        }
        @Override public String truoc(int n) {
            InputConnection ic = getCurrentInputConnection();
            if (ic == null || n <= 0) return "";
            CharSequence s = ic.getTextBeforeCursor(n, 0);
            return s == null ? "" : s.toString();
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        bo = new BoGo(Kho.lay(this));
        Kho.napCauHinh(this, bo.ch);
    }

    @Override
    public View onCreateInputView() {
        banPhim = new BanPhimView(this);
        banPhim.datNghe(this);
        banPhim.datTiengViet(bo.ch.tiengViet);
        return banPhim;
    }

    @Override
    public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        bo.du = Kho.lay(this);            // sửa danh sách ở màn cài đặt → đọc lại
        Kho.napCauHinh(this, bo.ch);
        bo.reset();

        int lop = info.inputType & InputType.TYPE_MASK_CLASS;
        int kieu = info.inputType & InputType.TYPE_MASK_VARIATION;
        oThuong = lop != InputType.TYPE_CLASS_TEXT
                || kieu == InputType.TYPE_TEXT_VARIATION_PASSWORD
                || kieu == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                || kieu == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
                || kieu == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
                || kieu == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS
                || kieu == InputType.TYPE_TEXT_VARIATION_URI;

        if (banPhim != null) {
            banPhim.trangSo(lop == InputType.TYPE_CLASS_NUMBER || lop == InputType.TYPE_CLASS_PHONE
                    || lop == InputType.TYPE_CLASS_DATETIME);
            banPhim.datTiengViet(bo.ch.tiengViet && !oThuong);
            banPhim.datNhanEnter(nhanEnter(info));
        }
        capNhatHoa();

        if (choChen != null) {                 // vừa nói xong ở màn hình giọng nói
            InputConnection ic = getCurrentInputConnection();
            if (ic != null) ic.commitText(choChen, 1);
            choChen = null;
        }
    }

    @Override
    public void onFinishInputView(boolean finishingInput) {
        InputConnection ic = getCurrentInputConnection();
        if (ic != null && bo.dangGo()) ic.finishComposingText();
        bo.reset();
        super.onFinishInputView(finishingInput);
    }

    /** người dùng chạm chỗ khác trong ô / kéo con trỏ → quên từ đang gõ */
    @Override
    public void onUpdateSelection(int oldSelStart, int oldSelEnd, int newSelStart, int newSelEnd,
                                  int candidatesStart, int candidatesEnd) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd);
        if (bo.dangGo() && (candidatesStart < 0 || newSelStart != candidatesEnd || newSelEnd != candidatesEnd)) {
            InputConnection ic = getCurrentInputConnection();
            if (ic != null) ic.finishComposingText();
            bo.reset();
        } else if (newSelStart != newSelEnd) {
            bo.reset();
        }
        capNhatHoa();
    }

    // ---------- phím ----------

    @Override
    public void phim(String ma) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        switch (ma) {
            case BanPhimView.DEL:
                if (oThuong) o.phimXoa(); else bo.xoa(o);
                break;
            case BanPhimView.SPACE:
                if (oThuong) o.chen(" "); else bo.cach(o, " ");
                break;
            case BanPhimView.ENTER:
                bamEnter(ic);
                break;
            case BanPhimView.VE:
                bo.doiCheDo(o);
                Kho.dat(this, "tiengViet", bo.ch.tiengViet);
                banPhim.datTiengViet(bo.ch.tiengViet && !oThuong);
                break;
            case BanPhimView.MIC:
                if (bo.dangGo()) ic.finishComposingText();
                bo.reset();
                moGiongNoi();
                break;
            default:
                if (oThuong) {
                    o.chen(ma);
                } else if (ma.length() == 1 && ma.charAt(0) < 128 && Character.isLetter(ma.charAt(0))) {
                    bo.chuCai(o, ma);
                } else {
                    bo.kyTu(o, ma);
                }
        }
        capNhatHoa();
    }

    private void bamEnter(InputConnection ic) {
        EditorInfo info = getCurrentInputEditorInfo();
        int hanhDong = info == null ? EditorInfo.IME_ACTION_NONE : info.imeOptions & EditorInfo.IME_MASK_ACTION;
        boolean coHanhDong = info != null && (info.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) == 0
                && hanhDong != EditorInfo.IME_ACTION_NONE && hanhDong != EditorInfo.IME_ACTION_UNSPECIFIED;
        boolean nhieuDong = info != null && (info.inputType & InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0;
        if (coHanhDong && !nhieuDong) {
            if (!oThuong) bo.cach(o, "");        // chốt từ đang gõ (gõ tắt, Luôn giữ) rồi mới Gửi / Tìm
            ic.performEditorAction(hanhDong);
        } else {
            if (oThuong) o.chen("\n"); else bo.cach(o, "\n");
        }
    }

    private static String nhanEnter(EditorInfo info) {
        if (info == null || (info.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0) return "↵";
        switch (info.imeOptions & EditorInfo.IME_MASK_ACTION) {
            case EditorInfo.IME_ACTION_SEND: return "Gửi";
            case EditorInfo.IME_ACTION_SEARCH: return "Tìm";
            case EditorInfo.IME_ACTION_GO: return "Đi";
            case EditorInfo.IME_ACTION_NEXT: return "→";
            case EditorInfo.IME_ACTION_DONE: return "✓";
            default: return "↵";
        }
    }

    /** viết hoa tự động đầu câu theo ô nhập */
    private void capNhatHoa() {
        if (banPhim == null || bo.dangGo()) return;
        InputConnection ic = getCurrentInputConnection();
        EditorInfo info = getCurrentInputEditorInfo();
        if (ic == null || info == null || info.inputType == InputType.TYPE_NULL) return;
        banPhim.hoaTuDong(ic.getCursorCapsMode(info.inputType) != 0);
    }

    // ---------- 🎤 giọng nói Google ----------

    /**
     * 1. Có bàn phím giọng nói đang bật (Nhập liệu bằng giọng nói của Google) → chuyển sang nó,
     *    nói xong bấm nút bàn phím trên đó để về GoTat.
     * 2. Không có → mở màn hình nhận giọng nói của Google, nói xong tự chèn chữ.
     */
    private void moGiongNoi() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) {
            List<InputMethodInfo> ds = imm.getEnabledInputMethodList();
            for (InputMethodInfo info : ds) {
                if (info.getPackageName().equals(getPackageName())) continue;
                for (InputMethodSubtype st : imm.getEnabledInputMethodSubtypeList(info, true)) {
                    if ("voice".equals(st.getMode())) {
                        if (Build.VERSION.SDK_INT >= 28) {
                            switchInputMethod(info.getId(), st);
                        } else {
                            IBinder token = getWindow().getWindow() != null ? getWindow().getWindow().getAttributes().token : null;
                            if (token == null) break;
                            imm.setInputMethodAndSubtype(token, info.getId(), st);
                        }
                        return;
                    }
                }
            }
        }
        try {
            Intent i = new Intent(this, GiongNoiActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION);
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, "Máy chưa có giọng nói Google", Toast.LENGTH_SHORT).show();
        }
    }
}
