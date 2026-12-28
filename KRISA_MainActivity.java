package com.galaxy.liveoverlay;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final int OVERLAY_REQUEST = 251;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(28, 36, 28, 28);
        layout.setBackgroundColor(0xFF101820);

        TextView title = new TextView(this);
        title.setText("KRISA — Floating Trading Signals");
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(22);
        title.setPadding(0, 0, 0, 24);
        layout.addView(title);

        TextView info = new TextView(this);
        info.setText("Разрешите отображение поверх других приложений, затем запустите плавающее окно. Сервер GALAXY должен работать в Termux на порту 8768.");
        info.setTextColor(0xFFD7E0E8);
        info.setTextSize(15);
        info.setPadding(0, 0, 0, 24);
        layout.addView(info);

        Button start = new Button(this);
        start.setText("Разрешить и запустить окно");
        layout.addView(start);

        Button stop = new Button(this);
        stop.setText("Остановить окно");
        layout.addView(stop);

        setContentView(layout);

        start.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
                Intent permission = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName()));
                startActivityForResult(permission, OVERLAY_REQUEST);
            } else {
                startOverlay();
            }
        });

        stop.setOnClickListener(v -> {
            stopService(new Intent(this, OverlayService.class));
            Toast.makeText(this, "Плавающее окно остановлено", Toast.LENGTH_SHORT).show();
        });
    }

    private void startOverlay() {
        Intent service = new Intent(this, OverlayService.class);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(service);
        else startService(service);
        Toast.makeText(this, "KRISA overlay запущен", Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == OVERLAY_REQUEST) {
            if (Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(this)) startOverlay();
            else Toast.makeText(this, "Разрешение не выдано", Toast.LENGTH_LONG).show();
        }
    }
}
