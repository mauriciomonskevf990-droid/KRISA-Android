package com.galaxy.liveoverlay;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class OverlayService extends Service {
    private static final String CHANNEL = "krisa_overlay";
    private WindowManager windowManager;
    private View overlay;
    private TextView content;
    private final Handler handler = new Handler();
    private final Runnable refreshTask = new Runnable() {
        @Override public void run() {
            loadSignals();
            handler.postDelayed(this, 5000);
        }
    };

    @Override public void onCreate() {
        super.onCreate();
        createNotificationChannel();
        startForeground(1, buildNotification());
        showOverlay();
        handler.post(refreshTask);
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL, "KRISA floating window", NotificationManager.IMPORTANCE_LOW);
            getSystemService(NotificationManager.class).createNotificationChannel(channel);
        }
    }

    private Notification buildNotification() {
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open,
                Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
        return b.setContentTitle("KRISA Floating Signals")
                .setContentText("Плавающее окно активно")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentIntent(pi).setOngoing(true).build();
    }

    private void showOverlay() {
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(16, 12, 16, 12);
        panel.setBackgroundColor(0xEE101820);

        TextView heading = new TextView(this);
        heading.setText("KRISA  •  SIGNALS     [перетащите]");
        heading.setTextColor(Color.WHITE);
        heading.setTextSize(14);
        heading.setPadding(0, 0, 0, 10);
        panel.addView(heading);

        content = new TextView(this);
        content.setText("Подключение к GALAXY API…");
        content.setTextColor(0xFF20D080);
        content.setTextSize(13);
        panel.addView(content);

        int type = Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = 20;
        params.y = 120;

        panel.setOnTouchListener(new View.OnTouchListener() {
            private int startX, startY;
            private float downX, downY;
            @Override public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    startX = params.x; startY = params.y;
                    downX = e.getRawX(); downY = e.getRawY(); return true;
                }
                if (e.getAction() == MotionEvent.ACTION_MOVE) {
                    params.x = startX + (int)(e.getRawX() - downX);
                    params.y = startY + (int)(e.getRawY() - downY);
                    windowManager.updateViewLayout(panel, params); return true;
                }
                return true;
            }
        });

        overlay = panel;
        windowManager.addView(overlay, params);
    }

    private void loadSignals() {
        new Thread(() -> {
            HttpURLConnection connection = null;
            try {
                URL url = new URL("http://127.0.0.1:8768/api/sync");
                connection = (HttpURLConnection) url.openConnection();
                connection.setConnectTimeout(2500);
                connection.setReadTimeout(2500);
                connection.setRequestMethod("GET");
                StringBuilder body = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(connection.getInputStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) body.append(line);
                }
                String result = formatSignals(body.toString());
                handler.post(() -> { if (content != null) content.setText(result); });
            } catch (Exception ex) {
                handler.post(() -> {
                    if (content != null) content.setText(
                            "Нет связи с GALAXY API\n127.0.0.1:8768/api/sync\nЗапустите сервер в Termux.");
                });
            } finally {
                if (connection != null) connection.disconnect();
            }
        }).start();
    }

    private String formatSignals(String raw) {
        try {
            JSONObject root = new JSONObject(raw);
            JSONArray signals = root.optJSONArray("signals");
            if (signals == null) signals = root.optJSONArray("data");
            if (signals == null) return "API доступен, но массив signals/data не найден.";
            StringBuilder out = new StringBuilder();
            for (int i = 0; i < Math.min(signals.length(), 8); i++) {
                JSONObject s = signals.optJSONObject(i);
                if (s == null) continue;
                String symbol = s.optString("symbol", s.optString("coin", "—"));
                String side = s.optString("side", s.optString("signal", ""));
                String tf = s.optString("timeframe", s.optString("tf", ""));
                out.append(symbol).append("  ").append(side);
                if (!tf.isEmpty()) out.append("  ").append(tf);
                out.append('\n');
            }
            return out.length() == 0 ? "Сигналов пока нет." : out.toString();
        } catch (Exception e) {
            return "Ответ API получен, но формат JSON не распознан.";
        }
    }

    @Override public void onDestroy() {
        handler.removeCallbacks(refreshTask);
        if (windowManager != null && overlay != null) {
            try { windowManager.removeView(overlay); } catch (Exception ignored) {}
        }
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
