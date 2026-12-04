package com.shadhinkhan.avro2bijoy;

import android.accessibilityservice.AccessibilityService;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Toast;

/**
 * Reads the currently focused editable field, takes its selected text,
 * converts Unicode (Avro) Bangla to Bijoy ANSI and writes it back in place.
 * Falls back to converting the clipboard when there is no editable selection.
 */
public class BijoyAccessibilityService extends AccessibilityService {

    private static BijoyAccessibilityService instance;

    public static BijoyAccessibilityService get() {
        return instance;
    }

    public static boolean isRunning() {
        return instance != null;
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
    }

    @Override
    public void onDestroy() {
        if (instance == this) instance = null;
        super.onDestroy();
    }

    @Override
    public boolean onUnbind(android.content.Intent intent) {
        if (instance == this) instance = null;
        return super.onUnbind(intent);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // No event handling needed; conversion is triggered by the floating button.
    }

    @Override
    public void onInterrupt() {
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    /** Called by the floating button: convert the current selection in place. */
    public void convertSelection() {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        AccessibilityNodeInfo node = null;
        if (root != null) {
            node = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
            if (node == null) {
                node = root.findFocus(AccessibilityNodeInfo.FOCUS_ACCESSIBILITY);
            }
        }

        if (node == null || !node.isEditable() || node.isPassword()) {
            convertClipboard("কোনো লেখার জায়গায় সিলেকশন পাইনি — clipboard convert করলাম, paste করো");
            recycle(root, node);
            return;
        }

        CharSequence textCs = node.getText();
        int selStart = node.getTextSelectionStart();
        int selEnd = node.getTextSelectionEnd();

        if (textCs == null || selStart < 0 || selEnd <= selStart || selEnd > textCs.length()) {
            toast("আগে বাংলা লেখাটা সিলেক্ট করো, তারপর button চাপো");
            recycle(root, node);
            return;
        }

        String full = textCs.toString();
        String selected = full.substring(selStart, selEnd);
        if (!BijoyConverter.hasBangla(selected)) {
            toast("সিলেক্ট করা লেখায় বাংলা (ইউনিকোড) পাইনি");
            recycle(root, node);
            return;
        }

        String converted = BijoyConverter.convert(selected);
        String newText = full.substring(0, selStart) + converted + full.substring(selEnd);

        Bundle args = new Bundle();
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, newText);
        boolean ok = node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args);

        if (ok) {
            // Re-select the converted part so he can see what changed
            Bundle sel = new Bundle();
            sel.putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT, selStart);
            sel.putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT, selStart + converted.length());
            node.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION, sel);
            toast("হয়ে গেছে — Bijoy তে convert হলো ✓");
        } else {
            // This editor refused in-place edit: hand him the result on the clipboard
            setClipboard(converted);
            toast("এই app এ সরাসরি বদলানো গেল না — convert করে clipboard এ রাখলাম, paste করো");
        }
        recycle(root, node);
    }

    /** Convert whatever Bangla text is on the clipboard (long-press on the button). */
    public void convertClipboard(String donePrefix) {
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
        setClipboard(BijoyConverter.convert(clip.toString()));
        toast(donePrefix != null ? donePrefix : "Clipboard এর লেখা Bijoy হয়ে গেছে ✓ paste করো");
    }

    private void setClipboard(String text) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("bijoy", text));
        }
    }

    private void recycle(AccessibilityNodeInfo root, AccessibilityNodeInfo node) {
        if (node != null && node != root) node.recycle();
        if (root != null) root.recycle();
    }
}
