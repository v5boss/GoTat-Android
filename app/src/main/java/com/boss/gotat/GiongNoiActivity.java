package com.boss.gotat;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.widget.Toast;

import java.util.ArrayList;

/**
 * 🎤 khi máy CHƯA bật bàn phím giọng nói Google: mở màn hình nói của Google (tiếng Việt),
 * nói xong chữ được chèn vào ô đang gõ lúc bàn phím GoTat hiện lại.
 */
public class GiongNoiActivity extends Activity {
    private static final int MA = 7;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN");
        i.putExtra(RecognizerIntent.EXTRA_PROMPT, "Nói đi Boss…");
        try {
            startActivityForResult(i, MA);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "Máy chưa có giọng nói Google (cài app Google)", Toast.LENGTH_LONG).show();
            finish();
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == MA && res == RESULT_OK && data != null) {
            ArrayList<String> r = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (r != null && !r.isEmpty()) GoTatIME.choChen = r.get(0);
        }
        finish();
        overridePendingTransition(0, 0);
    }
}
