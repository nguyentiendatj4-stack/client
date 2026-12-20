package com.tlnt.android;

import android.app.Activity;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.PopupWindow;

import com.tlnt.ui.widget.KeyboardInsets;

/**
 * Measures the soft keyboard height -> KeyboardInsets (core shifts the UI up when the focused field is covered).
 *
 * <p>On Android 11+ (API 30+), uses native WindowInsets.Type.ime() on DecorView with ZERO PopupWindow
 * (avoids PopupWindow/SOFT_INPUT_STATE_ALWAYS_VISIBLE stealing or confusing IME focus on Android 11-15).
 * On Android 8-10 (API 26-29), falls back to a 0px-wide ADJUST_RESIZE PopupWindow without STATE_ALWAYS_VISIBLE.
 */
final class KeyboardHeightProvider {
    private final Activity activity;
    private final boolean useNativeInsets;
    private LegacyPopupTracker legacyPopup;
    private boolean insetsAttached;

    KeyboardHeightProvider(Activity activity) {
        this.activity = activity;
        this.useNativeInsets = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R;
        if (!useNativeInsets) {
            this.legacyPopup = new LegacyPopupTracker(activity);
        }
    }

    void start() {
        if (useNativeInsets) {
            attachWindowInsetsListener();
        } else if (legacyPopup != null) {
            legacyPopup.start();
        }
    }

    void stop() {
        KeyboardInsets.setHeightFraction(0f);
        if (!useNativeInsets && legacyPopup != null) {
            legacyPopup.stop();
        }
    }

    private void attachWindowInsetsListener() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return;
        final View decor = activity.getWindow().getDecorView();
        if (!insetsAttached) {
            insetsAttached = true;
            decor.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
                @Override
                public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                    int screenHeight = v.getHeight();
                    if (screenHeight > 0 && insets != null) {
                        int imeBottom = insets.getInsets(WindowInsets.Type.ime()).bottom;
                        float fraction = imeBottom > 0 ? (imeBottom / (float) screenHeight) : 0f;
                        KeyboardInsets.setHeightFraction(fraction > 0.05f ? fraction : 0f);
                    }
                    return v.onApplyWindowInsets(insets);
                }
            });
        }
        decor.post(new Runnable() {
            @Override
            public void run() {
                decor.requestApplyInsets();
            }
        });
    }

    private static final class LegacyPopupTracker extends PopupWindow implements ViewTreeObserver.OnGlobalLayoutListener {
        private final Activity activity;
        private final View popupView;
        private final Rect visible = new Rect();

        @SuppressWarnings("deprecation")
        LegacyPopupTracker(Activity activity) {
            super(activity);
            this.activity = activity;
            popupView = new View(activity);
            setContentView(popupView);
            // Do NOT combine with SOFT_INPUT_STATE_ALWAYS_VISIBLE: it confuses OEM IME state tracking.
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            setInputMethodMode(PopupWindow.INPUT_METHOD_NEEDED);
            setWidth(0);
            setHeight(ViewGroup.LayoutParams.MATCH_PARENT);
            setBackgroundDrawable(new ColorDrawable(0));
            setFocusable(false);
            setTouchable(false);
            popupView.getViewTreeObserver().addOnGlobalLayoutListener(this);
        }

        void start() {
            final View parent = activity.getWindow().getDecorView();
            parent.post(new Runnable() {
                @Override
                public void run() {
                    if (!isShowing() && parent.getWindowToken() != null && !activity.isFinishing()) {
                        showAtLocation(parent, Gravity.NO_GRAVITY, 0, 0);
                    }
                }
            });
        }

        void stop() {
            if (isShowing()) dismiss();
        }

        @Override
        public void onGlobalLayout() {
            int screenHeight = activity.getWindow().getDecorView().getHeight();
            if (screenHeight <= 0) return;
            popupView.getWindowVisibleDisplayFrame(visible);
            int keyboard = screenHeight - visible.bottom;
            float fraction = keyboard / (float) screenHeight;
            KeyboardInsets.setHeightFraction(fraction > 0.15f ? fraction : 0f);
        }
    }
}
