package com.shadhinkhan.avro2bijoy;

import android.Manifest;
import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {

    private TextView overlayStatus;
    private TextView accStatus;
    private Button toggleBtn;

    private static final int BG = 0xFF12081F;
    private static final int CARD = 0xFF1E1233;
    private static final int VIOLET = 0xFF7C3AED;
    private static final int TEXT = 0xFFF5F3FF;
    private static final int MUTED = 0xFFC4B5FD;
    private static final int OK = 0xFF34D399;
    private static final int NO = 0xFFF87171;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(24), dp(20), dp(24));
        scroll.addView(root);

        TextView title = tv("Avro → Bijoy", 26, TEXT, true);
        root.addView(title);
        TextView sub = tv("যেকোনো app এ বাংলা লেখা সিলেক্ট করে floating button চাপলেই Bijoy (ANSI) হয়ে যাবে।", 14, MUTED, false);
        sub.setPadding(0, dp(6), 0, dp(18));
        root.addView(sub);

        // Step 1: overlay
        root.addView(stepLabel("Step 1 — Floating button এর permission"));
        overlayStatus = tv("", 14, MUTED, false);
        root.addView(overlayStatus);
        Button overlayBtn = btn("Overlay permission দাও");
        overlayBtn.setOnClickListener(v -> {
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            startActivity(i);
        });
        root.addView(overlayBtn);

        // Step 2: accessibility
        root.addView(stepLabel("Step 2 — Accessibility service চালু করো"));
        accStatus = tv("", 14, MUTED, false);
        root.addView(accStatus);
        Button accBtn = btn("Accessibility settings খোলো");
        accBtn.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        root.addView(accBtn);
        TextView accHint = tv("Settings এ Avro2Bijoy খুঁজে On করো — এটা ছাড়া সিলেক্ট করা লেখা বদলানো যাবে না।", 13, MUTED, false);
        accHint.setPadding(0, dp(4), 0, 0);
        root.addView(accHint);

        // Step 3: toggle
        root.addView(stepLabel("Step 3 — Floating button"));
        toggleBtn = btn("");
        toggleBtn.setOnClickListener(v -> toggleFloating());
        root.addView(toggleBtn);
        TextView use = tv("ব্যবহার: অন্য app এ গিয়ে বাংলা লাইনটা সিলেক্ট করো → ভাসমান বি button চাপো → লেখাটা জায়গাতেই Bijoy হয়ে যাবে।\nButton টা ধরে টেনে সরানো যায়। লম্বা চাপ (long-press) দিলে clipboard এর লেখা convert হবে।", 13, MUTED, false);
        use.setPadding(0, dp(6), 0, 0);
        root.addView(use);

        // Test converter (like the website)
        root.addView(stepLabel("এখানে test করো"));
        final EditText input = new EditText(this);
        input.setHint("ইউনিকোড বাংলা লেখো বা paste করো… যেমন: আমার সোনার বাংলা");
        input.setHintTextColor(0xFF8B7BB8);
        input.setTextColor(TEXT);
        input.setTextSize(15);
        input.setMinLines(2);
        input.setBackground(cardBg());
        input.setPadding(dp(12), dp(10), dp(12), dp(10));
        root.addView(input);

        final TextView output = new TextView(this);
        output.setTextColor(0xFFFDE68A);
        output.setTextSize(15);
        output.setTextIsSelectable(true);
        output.setBackground(cardBg());
        output.setPadding(dp(12), dp(10), dp(12), dp(10));
        output.setMinHeight(dp(56));
        LinearLayout.LayoutParams op = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        op.topMargin = dp(10);
        root.addView(output, op);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(10), 0, 0);
        Button conv = btn("Bijoy করো");
        conv.setOnClickListener(v -> {
            String t = input.getText().toString();
            if (t.trim().isEmpty()) {
                toast("আগে কিছু লেখো");
                return;
            }
            output.setText(BijoyConverter.convert(t));
        });
        Button copy = btn("Copy");
        copy.setOnClickListener(v -> {
            String t = output.getText().toString();
            if (t.isEmpty()) {
                toast("আগে convert করো");
                return;
            }
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("bijoy", t));
            toast("Copy হয়েছে ✓");
        });
        LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        row.addView(conv, half);
        LinearLayout.LayoutParams half2 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        half2.leftMargin = dp(10);
        row.addView(copy, half2);
        root.addView(row);

        TextView note = tv("নোট: Bijoy লেখা অন্য app এ Latin অক্ষরের মতো দেখাতে পারে — এটাই ঠিক। Word বা Bijoy software এ SutonnyMJ font দিলে আসল বাংলা দেখা যাবে।", 12, MUTED, false);
        note.setPadding(0, dp(16), 0, 0);
        root.addView(note);

        setContentView(scroll);
        refreshStatus();
    }

    private void toggleFloating() {
        if (FloatingService.running) {
            stopService(new Intent(this, FloatingService.class));
            toast("Floating button বন্ধ হলো");
        } else {
            if (!Settings.canDrawOverlays(this)) {
                toast("আগে Step 1 এর overlay permission দাও");
                Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName()));
                startActivity(i);
                return;
            }
            if (Build.VERSION.SDK_INT >= 33
                    && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 5);
            }
            Intent i = new Intent(this, FloatingService.class);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(i);
            } else {
                startService(i);
            }
            toast("Floating button চালু হলো ✓");
        }
        // give the service a moment to flip its running flag
        toggleBtn.postDelayed(this::refreshStatus, 300);
        refreshStatus();
    }

    private void refreshStatus() {
        if (overlayStatus == null) return;
        boolean overlay = Settings.canDrawOverlays(this);
        overlayStatus.setText(overlay ? "✓ Permission দেওয়া আছে" : "✗ এখনো দেওয়া হয়নি");
        overlayStatus.setTextColor(overlay ? OK : NO);

        boolean acc = isAccessibilityEnabled();
        accStatus.setText(acc ? "✓ Service চালু আছে" : "✗ এখনো চালু হয়নি");
        accStatus.setTextColor(acc ? OK : NO);

        toggleBtn.setText(FloatingService.running ? "Floating button বন্ধ করো" : "Floating button চালু করো");
    }

    private boolean isAccessibilityEnabled() {
        if (BijoyAccessibilityService.isRunning()) return true;
        try {
            String enabled = Settings.Secure.getString(getContentResolver(),
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            if (TextUtils.isEmpty(enabled)) return false;
            ComponentName mine = new ComponentName(this, BijoyAccessibilityService.class);
            for (String part : enabled.split(":")) {
                ComponentName c = ComponentName.unflattenFromString(part);
                if (c != null && c.equals(mine)) return true;
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    // ---------- small UI helpers ----------

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private TextView tv(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        return t;
    }

    private TextView stepLabel(String s) {
        TextView t = tv(s, 16, TEXT, true);
        t.setPadding(0, dp(18), 0, dp(6));
        return t;
    }

    private GradientDrawable cardBg() {
        GradientDrawable g = new GradientDrawable();
        g.setColor(CARD);
        g.setCornerRadius(dp(12));
        g.setStroke(dp(1), 0xFF4C1D95);
        return g;
    }

    private Button btn(String s) {
        Button b = new Button(this);
        b.setText(s);
        b.setTextColor(0xFFFFFFFF);
        b.setTextSize(15);
        b.setAllCaps(false);
        GradientDrawable g = new GradientDrawable();
        g.setColor(VIOLET);
        g.setCornerRadius(dp(12));
        b.setBackground(g);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(8);
        b.setLayoutParams(lp);
        b.setGravity(Gravity.CENTER);
        return b;
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}
