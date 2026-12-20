package com.tlnt.android;

import android.content.Context;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputConnectionWrapper;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputProcessor;
import com.tlnt.ui.widget.KeyboardInsets;

/**
 * Native invisible 1x1 Android EditText bridge for soft keyboard input.
 *
 * <p>libGDX 1.12.1's DefaultAndroidInput calls InputMethodManager.showSoftInput(glSurfaceView, 0)
 * without view.requestFocus(), without onCheckIsTextEditor() == true, and with invalid inputType 144
 * (TYPE_CLASS == TYPE_NULL). On Android 11-15 (Samsung OneUI, Xiaomi HyperOS/MIUI, Oppo ColorOS,
 * Vivo, Pixel targetSdk 35), IMM silently rejects showSoftInput() on GLSurfaceView20.
 *
 * <p>A real, VISIBLE 1x1 transparent EditText attached to android.R.id.content is recognized as a
 * genuine text editor by every Android OEM keyboard, supports Vietnamese Telex/VNI composition via
 * prefix diffing, keeps landscape no-fullscreen mode cleanly, and uses debounced hide so switching
 * between TextFields never flickers or drops the keyboard.
 */
final class AndroidImeBridge {
    private static final String SENTINEL = " ";

    private final AndroidLauncher activity;
    private final Handler uiHandler = new Handler(Looper.getMainLooper());
    private ImeBridgeEditText editText;

    private int keyboardGen;
    private boolean wantVisible;
    private int currentInputType = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS;
    private Runnable pendingHide;

    private String lastSynced = SENTINEL;
    private boolean hasSentinel = true;
    private boolean ignoringTextChange;
    private long lastEnterMs;

    AndroidImeBridge(AndroidLauncher activity) {
        this.activity = activity;
    }

    boolean isSoftKeyboardWanted() {
        return wantVisible;
    }

    void attach() {
        uiHandler.post(new Runnable() {
            @Override
            public void run() {
                ensureEditTextAttached();
            }
        });
    }

    void show(final Input.OnscreenKeyboardType type) {
        uiHandler.post(new Runnable() {
            @Override
            public void run() {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                ImeBridgeEditText et = ensureEditTextAttached();
                if (et == null) return;

                if (pendingHide != null) {
                    uiHandler.removeCallbacks(pendingHide);
                    pendingHide = null;
                }

                wantVisible = true;
                final int myGen = ++keyboardGen;

                int desiredType = resolveInputType(type);
                InputMethodManager imm = (InputMethodManager) activity.getSystemService(Context.INPUT_METHOD_SERVICE);
                if (desiredType != currentInputType) {
                    currentInputType = desiredType;
                    et.setInputType(desiredType);
                    et.setImeOptions(EditorInfo.IME_ACTION_DONE
                            | EditorInfo.IME_FLAG_NO_EXTRACT_UI
                            | EditorInfo.IME_FLAG_NO_FULLSCREEN);
                    if (imm != null) {
                        imm.restartInput(et);
                    }
                }

                resetSentinel(et);
                et.setFocusable(true);
                et.setFocusableInTouchMode(true);
                et.requestFocus();
                showKeyboardNow(et, imm, false);

                // Retry once after focus & window IME target settle (critical on Android 13-15 & OEM ROMs).
                uiHandler.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        if (keyboardGen != myGen || !wantVisible || activity.isFinishing() || activity.isDestroyed()) {
                            return;
                        }
                        if (KeyboardInsets.getHeightFraction() <= 0.01f && editText != null) {
                            editText.requestFocus();
                            InputMethodManager retryImm = (InputMethodManager) activity.getSystemService(Context.INPUT_METHOD_SERVICE);
                            showKeyboardNow(editText, retryImm, true);
                        }
                    }
                }, 90L);
            }
        });
    }

    void hide() {
        uiHandler.post(new Runnable() {
            @Override
            public void run() {
                wantVisible = false;
                final int myGen = ++keyboardGen;
                if (pendingHide != null) {
                    uiHandler.removeCallbacks(pendingHide);
                }
                // Short debounce prevents hide->show race when tapping from one TextField directly to another.
                pendingHide = new Runnable() {
                    @Override
                    public void run() {
                        pendingHide = null;
                        if (keyboardGen != myGen || wantVisible || activity.isFinishing() || activity.isDestroyed()) {
                            return;
                        }
                        hideKeyboardNow();
                    }
                };
                uiHandler.postDelayed(pendingHide, 70L);
            }
        });
    }

    void hideImmediatelyOnPause() {
        uiHandler.post(new Runnable() {
            @Override
            public void run() {
                wantVisible = false;
                keyboardGen++;
                if (pendingHide != null) {
                    uiHandler.removeCallbacks(pendingHide);
                    pendingHide = null;
                }
                hideKeyboardNow();
            }
        });
    }

    @SuppressWarnings("deprecation")
    private void showKeyboardNow(ImeBridgeEditText et, InputMethodManager imm, boolean allowForcedFallback) {
        boolean shown = false;
        if (imm != null) {
            shown = imm.showSoftInput(et, InputMethodManager.SHOW_IMPLICIT);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowInsetsController wic = et.getWindowInsetsController();
            if (wic != null) {
                wic.show(WindowInsets.Type.ime());
            }
        }
        if (!shown && allowForcedFallback && imm != null) {
            imm.showSoftInput(et, InputMethodManager.SHOW_FORCED);
        }
    }

    private void hideKeyboardNow() {
        InputMethodManager imm = (InputMethodManager) activity.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (editText != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                WindowInsetsController wic = editText.getWindowInsetsController();
                if (wic != null) {
                    wic.hide(WindowInsets.Type.ime());
                }
            }
            if (imm != null && editText.getWindowToken() != null) {
                imm.hideSoftInputFromWindow(editText.getWindowToken(), 0);
            }
            editText.clearFocus();
        }
        View glView = activity.getGraphicsViewSafe();
        if (glView != null) {
            if (imm != null && glView.getWindowToken() != null) {
                imm.hideSoftInputFromWindow(glView.getWindowToken(), 0);
            }
            glView.requestFocus();
        }
        activity.restoreImmersiveIfNeeded();
    }

    private ImeBridgeEditText ensureEditTextAttached() {
        if (editText != null && editText.getParent() != null) {
            return editText;
        }
        View root = activity.findViewById(android.R.id.content);
        if (!(root instanceof ViewGroup)) {
            return null;
        }
        ImeBridgeEditText et = new ImeBridgeEditText(activity);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(1, 1, Gravity.TOP | Gravity.START);
        ((ViewGroup) root).addView(et, lp);
        resetSentinel(et);
        this.editText = et;
        return et;
    }

    private void resetSentinel(EditText et) {
        ignoringTextChange = true;
        try {
            et.setText(SENTINEL);
            et.setSelection(SENTINEL.length());
            lastSynced = SENTINEL;
            hasSentinel = true;
        } catch (Throwable ignored) {
        } finally {
            ignoringTextChange = false;
        }
    }

    private static int resolveInputType(Input.OnscreenKeyboardType type) {
        if (type == null) {
            return InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS;
        }
        switch (type) {
            case NumberPad:
                return InputType.TYPE_CLASS_NUMBER;
            case PhonePad:
                return InputType.TYPE_CLASS_PHONE;
            case Email:
                return InputType.TYPE_CLASS_TEXT
                        | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
                        | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS;
            case Password:
                return InputType.TYPE_CLASS_TEXT
                        | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                        | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS;
            case URI:
                return InputType.TYPE_CLASS_TEXT
                        | InputType.TYPE_TEXT_VARIATION_URI
                        | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS;
            case Default:
            default:
                return InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS;
        }
    }

    private void emitBackspaces(final int count) {
        if (count <= 0 || Gdx.app == null) return;
        Gdx.app.postRunnable(new Runnable() {
            @Override
            public void run() {
                InputProcessor processor = Gdx.input != null ? Gdx.input.getInputProcessor() : null;
                if (processor == null) return;
                for (int i = 0; i < count; i++) {
                    processor.keyTyped('\b');
                }
            }
        });
    }

    private void emitTypedString(final String text) {
        if (text == null || text.isEmpty() || Gdx.app == null) return;
        Gdx.app.postRunnable(new Runnable() {
            @Override
            public void run() {
                InputProcessor processor = Gdx.input != null ? Gdx.input.getInputProcessor() : null;
                if (processor == null) return;
                for (int i = 0; i < text.length(); i++) {
                    char ch = text.charAt(i);
                    if (ch != '\r' && ch != '\n') {
                        processor.keyTyped(ch);
                    }
                }
            }
        });
    }

    private void dispatchEnter() {
        long now = System.currentTimeMillis();
        if (now - lastEnterMs < 60L) {
            return;
        }
        lastEnterMs = now;
        if (Gdx.app == null) return;
        Gdx.app.postRunnable(new Runnable() {
            @Override
            public void run() {
                InputProcessor processor = Gdx.input != null ? Gdx.input.getInputProcessor() : null;
                if (processor != null) {
                    processor.keyDown(Input.Keys.ENTER);
                    processor.keyTyped('\r');
                    processor.keyUp(Input.Keys.ENTER);
                }
            }
        });
    }

    private final class ImeBridgeEditText extends EditText {
        ImeBridgeEditText(Context context) {
            super(context);
            setBackground(null);
            setPadding(0, 0, 0, 0);
            setAlpha(0f);
            setTextColor(0);
            setHighlightColor(0);
            setCursorVisible(false);
            setFocusable(true);
            setFocusableInTouchMode(true);
            setClickable(false);
            setLongClickable(false);
            setSingleLine(true);
            setVisibility(View.VISIBLE);
            setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
            setInputType(currentInputType);
            setImeOptions(EditorInfo.IME_ACTION_DONE
                    | EditorInfo.IME_FLAG_NO_EXTRACT_UI
                    | EditorInfo.IME_FLAG_NO_FULLSCREEN);

            setOnEditorActionListener(new OnEditorActionListener() {
                @Override
                public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                    boolean isAction = actionId == EditorInfo.IME_ACTION_DONE
                            || actionId == EditorInfo.IME_ACTION_GO
                            || actionId == EditorInfo.IME_ACTION_SEND
                            || actionId == EditorInfo.IME_ACTION_NEXT
                            || actionId == EditorInfo.IME_ACTION_SEARCH
                            || (actionId == EditorInfo.IME_NULL && event != null && event.getAction() == KeyEvent.ACTION_DOWN);
                    if (isAction) {
                        dispatchEnter();
                        resetSentinel(ImeBridgeEditText.this);
                        return true;
                    }
                    return false;
                }
            });

            addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                }

                @Override
                public void afterTextChanged(Editable s) {
                    if (ignoringTextChange) return;
                    String raw = s != null ? s.toString() : "";

                    boolean hasNewline = raw.indexOf('\n') >= 0 || raw.indexOf('\r') >= 0;
                    if (hasNewline) {
                        String cleaned = raw.replace("\r", "").replace("\n", "");
                        syncDelta(cleaned);
                        dispatchEnter();
                        resetSentinel(ImeBridgeEditText.this);
                        return;
                    }

                    syncDelta(raw);

                    if (raw.isEmpty()) {
                        resetSentinel(ImeBridgeEditText.this);
                    } else if (raw.length() > 48 && raw.endsWith(" ")) {
                        resetSentinel(ImeBridgeEditText.this);
                    }
                }
            });
        }

        private void syncDelta(String raw) {
            String oldUser = (hasSentinel && lastSynced.startsWith(SENTINEL))
                    ? lastSynced.substring(SENTINEL.length())
                    : lastSynced;

            if (raw.isEmpty()) {
                if (oldUser.isEmpty() && hasSentinel) {
                    emitBackspaces(1);
                } else if (!oldUser.isEmpty()) {
                    emitBackspaces(oldUser.length());
                }
                lastSynced = "";
                hasSentinel = false;
                return;
            }

            boolean nextHasSentinel = hasSentinel && raw.startsWith(SENTINEL);
            String newUser = nextHasSentinel ? raw.substring(SENTINEL.length()) : raw;

            int prefix = 0;
            int minLen = Math.min(oldUser.length(), newUser.length());
            while (prefix < minLen && oldUser.charAt(prefix) == newUser.charAt(prefix)) {
                prefix++;
            }

            int deletes = oldUser.length() - prefix;
            String added = newUser.substring(prefix);

            if (deletes > 0) {
                emitBackspaces(deletes);
            }
            if (!added.isEmpty()) {
                emitTypedString(added);
            }

            lastSynced = raw;
            hasSentinel = nextHasSentinel;
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            return false;
        }

        @Override
        public boolean onCheckIsTextEditor() {
            return true;
        }

        @Override
        public InputConnection onCreateInputConnection(EditorInfo outAttrs) {
            InputConnection base = super.onCreateInputConnection(outAttrs);
            if (outAttrs != null) {
                outAttrs.imeOptions |= EditorInfo.IME_FLAG_NO_EXTRACT_UI | EditorInfo.IME_FLAG_NO_FULLSCREEN;
            }
            if (base == null) {
                return null;
            }
            return new InputConnectionWrapper(base, true) {
                @Override
                public boolean deleteSurroundingText(int beforeLength, int afterLength) {
                    if (beforeLength > 0 && getSelectionStart() <= 0 && getSelectionEnd() <= 0) {
                        emitBackspaces(beforeLength);
                        return true;
                    }
                    return super.deleteSurroundingText(beforeLength, afterLength);
                }

                @Override
                public boolean deleteSurroundingTextInCodePoints(int beforeLength, int afterLength) {
                    if (beforeLength > 0 && getSelectionStart() <= 0 && getSelectionEnd() <= 0) {
                        emitBackspaces(beforeLength);
                        return true;
                    }
                    return super.deleteSurroundingTextInCodePoints(beforeLength, afterLength);
                }

                @Override
                public boolean sendKeyEvent(KeyEvent event) {
                    if (event != null && event.getAction() == KeyEvent.ACTION_DOWN) {
                        int code = event.getKeyCode();
                        if (code == KeyEvent.KEYCODE_DEL && getSelectionStart() <= 0 && getSelectionEnd() <= 0) {
                            emitBackspaces(1);
                            return true;
                        }
                        if (code == KeyEvent.KEYCODE_ENTER || code == KeyEvent.KEYCODE_NUMPAD_ENTER) {
                            dispatchEnter();
                            return true;
                        }
                    }
                    return super.sendKeyEvent(event);
                }
            };
        }

        @Override
        public boolean onKeyPreIme(int keyCode, KeyEvent event) {
            if (keyCode == KeyEvent.KEYCODE_BACK && event != null && event.getAction() == KeyEvent.ACTION_UP) {
                wantVisible = false;
            }
            return super.onKeyPreIme(keyCode, event);
        }

        @Override
        public boolean onKeyDown(int keyCode, KeyEvent event) {
            if (keyCode == KeyEvent.KEYCODE_ENTER || keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER) {
                dispatchEnter();
                return true;
            }
            if (keyCode == KeyEvent.KEYCODE_DEL && getSelectionStart() <= 0 && getSelectionEnd() <= 0) {
                emitBackspaces(1);
                return true;
            }
            return super.onKeyDown(keyCode, event);
        }
    }
}
