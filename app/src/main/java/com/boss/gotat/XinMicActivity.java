package com.boss.gotat;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Toast;

/** Bàn phím không tự xin quyền được → mở màn trong suốt này xin quyền micro 1 lần, xong quay lại nghe luôn. */
public class XinMicActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            GoTatIME.ngheSauKhiXin = true;
            dong();
        } else {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 1);
        }
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] q, int[] kq) {
        if (kq.length > 0 && kq[0] == PackageManager.PERMISSION_GRANTED) {
            GoTatIME.ngheSauKhiXin = true;
        } else {
            Toast.makeText(this, "Cần quyền micro để nói ra chữ", Toast.LENGTH_SHORT).show();
        }
        dong();
    }

    private void dong() {
        finish();
        overridePendingTransition(0, 0);
    }
}
