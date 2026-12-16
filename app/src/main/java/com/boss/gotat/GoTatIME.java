package com.boss.gotat;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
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

import java.util.ArrayList;
import java.util.List;

/**
 * Bàn phím GoTat cho Android: Telex giống GoTat Mac + gõ tắt + Luôn giữ Tiếng Anh + nút 🎤 gọi giọng nói Google.
 * Từ đang gõ là chữ tạm (composing) → thay chữ chính xác trong mọi app, không cần giả lập phím xoá như trên Mac.
 */
public class GoTatIME extends InputMethodService implements BanPhimView.Nghe {

    /** chữ nói được từ màn hình giọng nói, chèn vào khi bàn phím mở lại */
    static String choChen = null;
    /** vừa cho phép micro xong → bàn phím hiện lại là nghe luôn */
    static boolean ngheSauKhiXin = false;
    private long lanCach = 0;            // lúc chạm Space gần nhất (chạm 2 lần nhanh = ". ")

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
        banPhim.datCo(Kho.tc(this).getInt("coPhim", 100) / 100f);
        return banPhim;
    }

    @Override
    public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        bo.du = Kho.lay(this);            // sửa danh sách ở màn cài đặt → đọc lại
        Kho.napCauHinh(this, bo.ch);
        bo.reset();
        if (banPhim != null) banPhim.datCo(Kho.tc(this).getInt("coPhim", 100) / 100f);   // chỉnh cỡ phím → áp ngay lần mở sau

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
            if (lop == InputType.TYPE_CLASS_PHONE) banPhim.datBanPhimSo("+");
            else if (lop == InputType.TYPE_CLASS_NUMBER)
                banPhim.datBanPhimSo((info.inputType & InputType.TYPE_NUMBER_FLAG_DECIMAL) != 0 ? "." : "");
            else if (lop == InputType.TYPE_CLASS_TEXT && laOMa(info)) banPhim.datBanPhimSo("");
            else banPhim.trangSo(lop == InputType.TYPE_CLASS_DATETIME);
            banPhim.datTiengViet(bo.ch.tiengViet && !oThuong);
            banPhim.datNhanEnter(nhanEnter(info));
        }
        capNhatHoa();

        if (ngheSauKhiXin) {
            ngheSauKhiXin = false;
            h.post(this::batNghe);
        }

        if (choChen != null) {                 // vừa nói xong ở màn hình giọng nói
            InputConnection ic = getCurrentInputConnection();
            if (ic != null) ic.commitText(choChen, 1);
            choChen = null;
        }
    }

    @Override
    public void onFinishInputView(boolean finishingInput) {
        tatNghe();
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
        if (banPhim != null && banPhim.dangNghe()) {            // chữ đang nói tự đổi → không phải người chạm
            // ô chat đang có chữ bỗng trống trơn → đã bấm nút gửi của app → tắt micro
            if (oldSelStart > 0 && newSelStart == 0 && newSelEnd == 0 && o.truoc(1).isEmpty()) {
                InputConnection ic = getCurrentInputConnection();
                CharSequence sau = ic == null ? null : ic.getTextAfterCursor(1, 0);
                if (sau != null && sau.length() == 0) tatNghe();
            }
            return;
        }
        // app báo con trỏ trễ (gõ nhanh) / app không báo vùng chữ tạm: chữ ngay trước con trỏ vẫn đúng là
        // chữ GoTat đang nhớ → con trỏ chưa đi đâu, giữ nguyên (trước đây quên từ → gõ tắt không bung)
        String nho = bo.dangHien();
        if (newSelStart == newSelEnd && !nho.isEmpty() && nho.equals(o.truoc(nho.length()))) {
            capNhatHoa();
            return;
        }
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
        // đang bật micro mà bấm phím khác → tắt micro, giữ chữ đã nói, rồi gõ bình thường
        if (!ma.equals(BanPhimView.SPACE)) lanCach = 0;      // phím khác xen giữa → không tính chạm Space 2 lần
        boolean vuaTatMic = banPhim != null && banPhim.dangNghe() && !ma.equals(BanPhimView.MIC);
        if (vuaTatMic) tatNghe();          // Enter lúc đang nói: chốt câu, tắt micro (rung), rồi gửi
        switch (ma) {
            case BanPhimView.DEL:
                if (oThuong) o.phimXoa(); else bo.xoa(o);
                break;
            case BanPhimView.SPACE: {
                long bay = SystemClock.uptimeMillis();
                // như iPhone: chạm Space 2 lần nhanh sau chữ → ". " rồi viết hoa chữ sau
                if (!oThuong && bay - lanCach < 500) {
                    String t2 = o.truoc(2);
                    if (t2.length() == 2 && t2.charAt(1) == ' '
                            && (Character.isLetterOrDigit(t2.charAt(0)) || ")\"'”’".indexOf(t2.charAt(0)) >= 0)) {
                        ic.deleteSurroundingText(1, 0);
                        ic.commitText(". ", 1);
                        bo.reset();
                        lanCach = 0;
                        if (banPhim != null) banPhim.hoaTuDong(true);
                        return;
                    }
                }
                if (oThuong) o.chen(" "); else bo.cach(o, " ");
                lanCach = bay;
                break;
            }
            case BanPhimView.ENTER:
                bamEnter(ic, !vuaTatMic);          // vừa rung báo tắt micro thì không rung thêm lần gửi
                break;
            case BanPhimView.VE:
                bo.doiCheDo(o);
                Kho.dat(this, "tiengViet", bo.ch.tiengViet);
                banPhim.datTiengViet(bo.ch.tiengViet && !oThuong);
                break;
            case BanPhimView.MIC:
                if (banPhim != null && banPhim.dangNghe()) { tatNghe(); break; }   // chạm lần nữa = tắt
                if (bo.dangGo()) ic.finishComposingText();
                bo.reset();
                batNghe();
                break;
            case BanPhimView.TRAI:                         // kéo phím cách: dời con trỏ
            case BanPhimView.PHAI:
                if (bo.dangGo()) ic.finishComposingText();
                bo.reset();
                sendDownUpKeyEvents(ma.equals(BanPhimView.TRAI) ? KeyEvent.KEYCODE_DPAD_LEFT : KeyEvent.KEYCODE_DPAD_RIGHT);
                break;
            case BanPhimView.MIC_GIU:                       // giữ 🎤 = bàn phím giọng nói Google như cũ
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

    private void bamEnter(InputConnection ic, boolean rungKhiGui) {
        EditorInfo info = getCurrentInputEditorInfo();
        int hanhDong = info == null ? EditorInfo.IME_ACTION_NONE : info.imeOptions & EditorInfo.IME_MASK_ACTION;
        boolean coHanhDong = info != null && (info.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) == 0
                && hanhDong != EditorInfo.IME_ACTION_NONE && hanhDong != EditorInfo.IME_ACTION_UNSPECIFIED;
        if (coHanhDong) {                        // cả ô nhiều dòng (Zalo, Messenger…): app có Gửi thì gửi, giống Gboard
            if (!oThuong) bo.cach(o, "");        // chốt từ đang gõ (gõ tắt, Luôn giữ) rồi mới Gửi / Tìm
            ic.performEditorAction(hanhDong);
            if (hanhDong == EditorInfo.IME_ACTION_SEND && rungKhiGui) rung();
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
    /** ô chữ mà gợi ý / nhãn / tên ô nói là mã OTP, mã xác nhận, PIN… → bàn phím số */
    private static boolean laOMa(EditorInfo info) {
        StringBuilder b = new StringBuilder();
        if (info.hintText != null) b.append(info.hintText).append(' ');
        if (info.label != null) b.append(info.label).append(' ');
        if (info.fieldName != null) b.append(info.fieldName);
        String t = b.toString().toLowerCase();
        return t.matches("(?s).*(otp|mã xác (nhận|thực|minh)|ma xac (nhan|thuc|minh)|verification|verify code|\\bpin\\b|passcode|one[- ]time).*");
    }

    private void capNhatHoa() {
        if (banPhim == null || bo.dangGo()) return;
        InputConnection ic = getCurrentInputConnection();
        EditorInfo info = getCurrentInputEditorInfo();
        if (ic == null || info == null || info.inputType == InputType.TYPE_NULL) return;
        banPhim.hoaTuDong(ic.getCursorCapsMode(info.inputType) != 0);
    }

    // ---------- 🎤 nghe ngay trong bàn phím (dùng bộ nhận giọng nói Google) ----------

    private final Handler h = new Handler(Looper.getMainLooper());
    private SpeechRecognizer sr;
    private boolean dangThu = false;     // micro đang mở
    private int lanIm = 0;               // số lần liền không nghe thấy gì → tự tắt micro
    private String tienTo = "";          // dấu cách / viết hoa đầu đoạn
    private boolean hoaDau = false;
    private boolean daNhanKQ = false;    // lượt nghe này đã nhận kết quả → Google gửi lần 2 thì bỏ (chống lặp câu)
    private boolean coTam = false;       // lượt nghe này đã hiện chữ tạm


    // ---- tắt tiếng bíp của Google: tạm câm loa trong lúc micro bật, tắt micro xong mới mở lại ----
    private static final int[] LUONG_CAM = { AudioManager.STREAM_MUSIC, AudioManager.STREAM_SYSTEM, AudioManager.STREAM_NOTIFICATION };
    private boolean daCam = false;
    private final Runnable moTieng = this::moLaiTieng;

    /** rung nhẹ 1 cái (bật / tắt micro) — không phụ thuộc cài đặt "rung khi chạm" của máy */
    @SuppressWarnings("deprecation")
    private void rung() {
        try {
            Vibrator v = (Vibrator) getSystemService(VIBRATOR_SERVICE);
            if (v == null || !v.hasVibrator()) return;
            if (Build.VERSION.SDK_INT >= 29) v.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK));
            else if (Build.VERSION.SDK_INT >= 26) v.vibrate(VibrationEffect.createOneShot(18, 90));
            else v.vibrate(18);
        } catch (Exception ignored) { }
    }

    private void camTieng() {
        h.removeCallbacks(moTieng);
        if (daCam) return;
        AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
        if (am == null) return;
        for (int luong : LUONG_CAM) {
            try { am.adjustStreamVolume(luong, AudioManager.ADJUST_MUTE, 0); } catch (Exception ignored) { }
        }
        daCam = true;
    }

    private void moLaiTieng() {
        if (!daCam) return;
        AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
        if (am != null) {
            for (int luong : LUONG_CAM) {
                try { am.adjustStreamVolume(luong, AudioManager.ADJUST_UNMUTE, 0); } catch (Exception ignored) { }
            }
        }
        daCam = false;
    }

    private void batNghe() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            try {
                Intent i = new Intent(this, XinMicActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION);
                startActivity(i);
            } catch (Exception e) { moGiongNoi(); }
            return;
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) { moGiongNoi(); return; }
        if (banPhim == null) return;
        if (sr == null) {
            sr = SpeechRecognizer.createSpeechRecognizer(this);
            sr.setRecognitionListener(ngheGiong);
        }
        lanIm = 0;
        rung();
        boolean coTieng = phatTach();          // "tách" nhẹ trước, rồi mới câm loa (giấu bíp Google) và nghe
        banPhim.batNghe(true);
        h.postDelayed(() -> {
            if (banPhim == null || !banPhim.dangNghe()) return;
            camTieng();
            nghe();
        }, coTieng ? 120 : 0);
    }

    // ---- tiếng "tách" khi bật micro: 2 nốt đi lên ~90ms, tự tạo, âm lượng nhỏ ----
    private static short[] tiengTach;

    private static short[] taoTach() {
        int hz = 44100;
        int n1 = hz * 40 / 1000, n2 = hz * 50 / 1000;
        short[] a = new short[n1 + n2];
        for (int i = 0; i < a.length; i++) {
            boolean dau = i < n1;
            int j = dau ? i : i - n1, n = dau ? n1 : n2;
            double f = dau ? 880 : 1320;
            double t = i / (double) hz;
            double env = Math.min(1, j / (hz * 0.004)) * Math.min(1, (n - j) / (hz * 0.012));   // vào / ra êm, không "bụp"
            a[i] = (short) (Math.sin(2 * Math.PI * f * t) * env * 0.3 * Short.MAX_VALUE);
        }
        return a;
    }

    /** phát tiếng "tách"; máy đang im lặng / rung thì thôi. Trả về true nếu có phát */
    private boolean phatTach() {
        try {
            AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
            if (am == null || am.getRingerMode() != AudioManager.RINGER_MODE_NORMAL) return false;
            if (tiengTach == null) tiengTach = taoTach();
            AudioTrack at = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                    .setAudioFormat(new AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(44100)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setBufferSizeInBytes(tiengTach.length * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build();
            at.write(tiengTach, 0, tiengTach.length);
            at.play();
            new Handler(Looper.getMainLooper()).postDelayed(() -> { try { at.release(); } catch (Exception ignored) { } }, 400);   // handler riêng: tatNghe không xoá mất
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void nghe() {
        if (sr == null || banPhim == null || !banPhim.dangNghe()) return;
        // chèn dấu cách trước nếu chữ trước con trỏ không phải khoảng trắng; viết hoa nếu đầu câu
        String truoc = o.truoc(1);
        tienTo = (!truoc.isEmpty() && !Character.isWhitespace(truoc.charAt(0))) ? " " : "";
        InputConnection ic = getCurrentInputConnection();
        EditorInfo info = getCurrentInputEditorInfo();
        hoaDau = ic != null && info != null && info.inputType != InputType.TYPE_NULL
                && ic.getCursorCapsMode(info.inputType) != 0;

        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        String ngu = bo.ch.tiengViet ? "vi-VN" : "en-US";
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, ngu);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, ngu);
        i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        i.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, getPackageName());
        // xin Google chờ lâu hơn mới coi là hết câu → ít phải mở lượt mới → ít mất chữ đầu câu (máy nào hỗ trợ thì ăn)
        i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2000L);
        i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L);
        daNhanKQ = false;
        coTam = false;
        try {
            sr.startListening(i);
            dangThu = true;
            banPhim.datMicMo(true);
        } catch (Exception e) {
            tatNghe();
            moGiongNoi();
        }
    }

    private void tatNghe() {
        if (banPhim != null && banPhim.dangNghe()) rung();     // đang bật mới rung báo tắt
        h.removeCallbacksAndMessages(null);
        dangThu = false;
        if (sr != null) {
            try { sr.cancel(); sr.destroy(); } catch (Exception ignored) { }
            sr = null;
        }
        if (daCam) h.postDelayed(moTieng, 700);     // chờ tiếng bíp kết thúc của Google qua rồi mới mở loa
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) ic.finishComposingText();
        if (banPhim != null) banPhim.batNghe(false);
        capNhatHoa();
    }

    private String sua(String s) {
        if (s == null) return "";
        s = s.trim();
        if (s.isEmpty()) return "";
        if (hoaDau) s = s.substring(0, 1).toUpperCase() + s.substring(1);
        return tienTo + s;
    }

    private static String dauTien(Bundle b) {
        if (b == null) return null;
        ArrayList<String> r = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        return r == null || r.isEmpty() ? null : r.get(0);
    }

    private final RecognitionListener ngheGiong = new RecognitionListener() {
        @Override public void onReadyForSpeech(Bundle b) { if (banPhim != null) banPhim.datMicMo(true); }
        @Override public void onBeginningOfSpeech() { }
        @Override public void onRmsChanged(float db) { if (banPhim != null) banPhim.datMuc((db + 2f) / 12f); }
        @Override public void onBufferReceived(byte[] b) { }
        @Override public void onEndOfSpeech() {
            dangThu = false;
            if (banPhim != null) banPhim.datMicMo(false);
        }
        @Override public void onPartialResults(Bundle b) {
            if (daNhanKQ) return;
            String t = dauTien(b);
            if (t == null || t.trim().isEmpty()) return;
            InputConnection ic = getCurrentInputConnection();
            if (ic != null) { ic.setComposingText(sua(t), 1); coTam = true; }   // chữ hiện dần ngay trong ô
        }
        @Override public void onResults(Bundle b) {
            if (daNhanKQ) return;                           // Google báo kết quả 2 lần → bỏ lần sau
            daNhanKQ = true;
            dangThu = false;
            String t = sua(dauTien(b));
            InputConnection ic = getCurrentInputConnection();
            // chưa hiện chữ tạm mà câu y hệt đã nằm ngay trước con trỏ → là câu cũ bị báo lại, bỏ
            if (!coTam && !t.isEmpty() && t.equals(o.truoc(t.length()))) t = "";
            if (ic != null) {
                if (t.isEmpty()) ic.finishComposingText();
                else { ic.setComposingText(t, 1); ic.finishComposingText(); }
            }
            if (banPhim == null || !banPhim.dangNghe()) return;
            if (t.isEmpty()) lanIm++; else lanIm = 0;
            if (lanIm >= 3) { tatNghe(); return; }
            h.post(GoTatIME.this::nghe);                 // mở lượt mới ngay, không chờ                 
        }
        @Override public void onError(int loi) {
            if (daNhanKQ) return;                           // lỗi báo sau khi đã có kết quả → bỏ
            dangThu = false;
            if (banPhim == null || !banPhim.dangNghe()) return;
            banPhim.datMicMo(false);
            InputConnection ic = getCurrentInputConnection();
            if (ic != null) ic.finishComposingText();
            switch (loi) {
                case SpeechRecognizer.ERROR_NO_MATCH:
                case SpeechRecognizer.ERROR_SPEECH_TIMEOUT:
                    if (++lanIm >= 3) { tatNghe(); return; }
                    h.post(GoTatIME.this::nghe);                 // mở lượt mới ngay, không chờ
                    return;
                case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS:
                    tatNghe();
                    batNghe();
                    return;
                case SpeechRecognizer.ERROR_NETWORK:
                case SpeechRecognizer.ERROR_NETWORK_TIMEOUT:
                case SpeechRecognizer.ERROR_SERVER:
                    tatNghe();
                    Toast.makeText(GoTatIME.this, "Giọng nói cần mạng — thử lại sau", Toast.LENGTH_SHORT).show();
                    return;
                default:
                    tatNghe();
            }
        }
        @Override public void onEvent(int t, Bundle b) { }
    };

    @Override
    public void onDestroy() {
        tatNghe();
        h.removeCallbacks(moTieng);
        moLaiTieng();
        super.onDestroy();
    }

    // ---------- 🎤 giữ lâu: chuyển sang bàn phím giọng nói Google ----------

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
