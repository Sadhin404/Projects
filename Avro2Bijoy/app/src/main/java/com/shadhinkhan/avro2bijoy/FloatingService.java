package com.shadhinkhan.avro2bijoy;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Shows the small floating "বি" button over other apps.
 * Tap = convert the selected text in place (via the accessibility service).
 * Long-press = convert the clipboard text.
 * Drag = move the button.
 */
public class FloatingService extends Service {

    public static boolean running = false;

    private WindowManager wm;
    private TextView button;
    private WindowManager.LayoutParams params;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        running = true;
        startForegroundWithNotification();
        showButton();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        running = false;
        if (wm != null && button != null) {
            try {
                wm.removeView(button);
            } catch (Exception ignored) {
            }
        }
        super.onDestroy();
    }

    private void startForegroundWithNotification() {
        String channelId = "bijoy_float";
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(channelId, "Bijoy floating button",
                    NotificationManager.IMPORTANCE_LOW);
            nm.createNotificationChannel(ch);
        }
        Intent open = new Intent(this, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, channelId)
                : new Notification.Builder(this);
        Notification n = b.setContentTitle("Avro2Bijoy চালু আছে")
                .setContentText("Floating button বন্ধ করতে এখানে চাপো")
                .setSmallIcon(android.R.drawable.ic_menu_edit)
                .setContentIntent(pi)
                .build();
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(77, n, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(77, n);
        }
    }

    private void showButton() {
        wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        if (wm == null) return;

        int size = dp(52);
        button = new TextView(this);
        button.setText("বি");
        button.setTextSize(20);
        button.setTextColor(0xFFFFFFFF);
        button.setGravity(Gravity.CENTER);
        button.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(0xFF6D28D9);
        bg.setStroke(dp(2), 0xFFDDD6FE);
        button.setBackground(bg);
        button.setElevation(dp(6));

        int type = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        params = new WindowManager.LayoutParams(size, size, type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = dp(12);
        params.y = dp(160);

        button.setOnTouchListener(new DragTapListener());
        wm.addView(button, params);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    private void onTap() {
        BijoyAccessibilityService svc = BijoyAccessibilityService.get();
        if (svc != null) {
            svc.convertSelection();
        } else {
            toast("আগে app থেকে Accessibility service চালু করো");
            Intent i = new Intent(this, MainActivity.class);
            i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        }
    }

    private void onLongPress() {
        BijoyAccessibilityService svc = BijoyAccessibilityService.get();
        if (svc != null) {
            svc.convertClipboard(null);
            return;
        }
        // Clipboard conversion does not strictly need accessibility
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm == null || !cm.hasPrimaryClip() || cm.getPrimaryClip() == null
                || cm.getPrimaryClip().getItemCount() == 0) {
            toast("Clipboard খালি — আগে লেখা copy করো");
            return;
        }
        CharSequence clip = cm.getPrimaryClip().getItemAt(0).getText();
        if (clip == null || !BijoyConverter.hasBangla(clip.toString())) {
            toast("Clipboard এ বাংলা (ইউনিকোড) লেখা পাইনি");
            return;
        }
        cm.setPrimaryClip(ClipData.newPlainText("bijoy", BijoyConverter.convert(clip.toString())));
        toast("Clipboard এর লেখা Bijoy হয়ে গেছে ✓ paste করো");
    }

    /** Drag to move; tap and long-press handled by timing + movement threshold. */
    private class DragTapListener implements View.OnTouchListener {
        private int startX, startY;
        private float touchX, touchY;
        private long downTime;
        private boolean longPressed;
        private final Runnable longPressRunnable = () -> {
            longPressed = true;
            onLongPress();
        };

        @Override
        public boolean onTouch(View v, MotionEvent e) {
            switch (e.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    startX = params.x;
                    startY = params.y;
                    touchX = e.getRawX();
                    touchY = e.getRawY();
                    downTime = System.currentTimeMillis();
                    longPressed = false;
                    handler.postDelayed(longPressRunnable, 550);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    int dx = (int) (e.getRawX() - touchX);
                    int dy = (int) (e.getRawY() - touchY);
                    if (Math.abs(dx) > dp(8) || Math.abs(dy) > dp(8)) {
                        handler.removeCallbacks(longPressRunnable);
                    }
                    params.x = startX + dx;
                    params.y = startY + dy;
                    try {
                        wm.updateViewLayout(button, params);
                    } catch (Exception ignored) {
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    handler.removeCallbacks(longPressRunnable);
                    if (!longPressed) {
                        int udx = (int) (e.getRawX() - touchX);
                        int udy = (int) (e.getRawY() - touchY);
                        if (Math.abs(udx) <= dp(8) && Math.abs(udy) <= dp(8)
                                && System.currentTimeMillis() - downTime < 550) {
                            onTap();
                        }
                    }
                    return true;
                default:
                    return false;
            }
        }
    }
}
