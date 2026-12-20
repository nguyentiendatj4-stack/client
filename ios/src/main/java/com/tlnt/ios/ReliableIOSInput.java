package com.tlnt.ios;

import java.util.concurrent.TimeUnit;

import org.robovm.apple.coregraphics.CGRect;
import org.robovm.apple.dispatch.DispatchQueue;
import org.robovm.apple.foundation.NSRange;
import org.robovm.apple.foundation.NSThread;
import org.robovm.apple.uikit.UIColor;
import org.robovm.apple.uikit.UIReturnKeyType;
import org.robovm.apple.uikit.UITextAutocapitalizationType;
import org.robovm.apple.uikit.UITextAutocorrectionType;
import org.robovm.apple.uikit.UITextBorderStyle;
import org.robovm.apple.uikit.UITextField;
import org.robovm.apple.uikit.UITextFieldDelegate;
import org.robovm.apple.uikit.UITextFieldDelegateAdapter;
import org.robovm.apple.uikit.UITextSmartDashesType;
import org.robovm.apple.uikit.UITextSmartQuotesType;
import org.robovm.apple.uikit.UITextSpellCheckingType;
import org.robovm.apple.uikit.UIView;
import org.robovm.apple.uikit.UIViewController;
import org.robovm.apple.uikit.UIWindow;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.backends.iosrobovm.DefaultIOSInput;
import com.badlogic.gdx.backends.iosrobovm.IOSApplication;

/**
 * Reliable iOS soft keyboard input over libGDX 1.12.1's DefaultIOSInput.
 *
 * <p>libGDX 1.12.1 calls {@code textfield.setHidden(true)} on its internal UITextField and sets
 * the delegate AFTER {@code becomeFirstResponder()}. On iOS 16/17/18/26 (especially with UIScene,
 * iPadOS, and Vietnamese / third-party keyboards), a hidden UITextField fails or drops
 * {@code becomeFirstResponder()}, leaving users unable to open the keyboard.
 *
 * <p>This subclass keeps the UITextField {@code hidden = false}, {@code alpha = 1.0},
 * {@code userInteractionEnabled = true}, visually clear and off-screen at {@code (-200, -200)},
 * guarantees key window + view hierarchy attachment, debounces hide so switching TextFields never
 * cancels the keyboard, retries {@code becomeFirstResponder()} asynchronously if needed, and
 * emits full {@code keyDown/keyTyped/keyUp} on Return/Done.
 */
final class ReliableIOSInput extends DefaultIOSInput {
    private static final String SENTINEL = " ";

    private final IOSApplication iosApp;
    private boolean closeOnReturn = true;
    private int keyboardGen;
    private boolean wantVisible;

    private final UITextFieldDelegate reliableDelegate = new UITextFieldDelegateAdapter() {
        @Override
        public boolean shouldChangeCharacters(UITextField textField, NSRange range, String string) {
            InputProcessor processor = getInputProcessor();
            long deleteCount = range != null ? range.getLength() : 0L;
            if (processor != null && deleteCount > 0L) {
                for (long i = 0L; i < deleteCount; i++) {
                    processor.keyTyped('\b');
                }
            }

            if (string == null || string.isEmpty()) {
                if (Gdx.graphics != null) Gdx.graphics.requestRendering();
                String current = textField.getText();
                int currentLen = current != null ? current.length() : 0;
                // Keep sentinel space in place so subsequent Backspace presses always fire,
                // while still letting UITextField delete typed chars above the sentinel so Vietnamese Telex stays synced.
                if (currentLen - deleteCount < SENTINEL.length()) {
                    if (currentLen < SENTINEL.length()) {
                        textField.setText(SENTINEL);
                    }
                    return false;
                }
                return true;
            }

            if (processor != null) {
                int len = string.length();
                for (int i = 0; i < len; i++) {
                    char ch = string.charAt(i);
                    processor.keyTyped(ch == '\n' ? '\r' : ch);
                }
            }
            if (Gdx.graphics != null) Gdx.graphics.requestRendering();

            String current = textField.getText();
            if (current != null && current.length() > 64 && string.endsWith(" ")) {
                textField.setText(SENTINEL);
                return false;
            }
            return true;
        }

        @Override
        public boolean shouldEndEditing(UITextField textField) {
            textField.setText(SENTINEL);
            if (Gdx.graphics != null) Gdx.graphics.requestRendering();
            return true;
        }

        @Override
        public boolean shouldReturn(UITextField textField) {
            if (closeOnReturn) {
                setOnscreenKeyboardVisible(false);
            }
            InputProcessor processor = getInputProcessor();
            if (processor != null) {
                processor.keyDown(Input.Keys.ENTER);
                processor.keyTyped('\r');
                processor.keyUp(Input.Keys.ENTER);
            }
            if (Gdx.graphics != null) Gdx.graphics.requestRendering();
            return false;
        }
    };

    ReliableIOSInput(IOSApplication app) {
        super(app);
        this.iosApp = app;
    }

    @Override
    public void setKeyboardCloseOnReturnKey(boolean shouldClose) {
        this.closeOnReturn = shouldClose;
        super.setKeyboardCloseOnReturnKey(shouldClose);
    }

    @Override
    public void setOnscreenKeyboardVisible(boolean visible) {
        setOnscreenKeyboardVisible(visible, OnscreenKeyboardType.Default);
    }

    @Override
    public void setOnscreenKeyboardVisible(final boolean visible, final OnscreenKeyboardType type) {
        if (!NSThread.isCurrentThreadMainThread()) {
            DispatchQueue.getMainQueue().async(new Runnable() {
                @Override
                public void run() {
                    applyKeyboardVisibility(visible, type);
                }
            });
            return;
        }
        applyKeyboardVisibility(visible, type);
    }

    private void applyKeyboardVisibility(final boolean visible, final OnscreenKeyboardType type) {
        if (visible) {
            wantVisible = true;
            final int myGen = ++keyboardGen;

            UITextField tf = prepareTextField();
            if (tf == null) return;

            tf.setText(SENTINEL);
            tf.setDelegate(reliableDelegate);

            // Call super so DefaultIOSInput.softkeyboardActive and keyboardType stay in sync.
            super.setOnscreenKeyboardVisible(true, type);

            // Re-apply our fixes (super sets hidden=true on lazy init and replaces delegate).
            configureTextFieldAppearance(tf);
            tf.setDelegate(reliableDelegate);

            if (!tf.isFirstResponder()) {
                tf.becomeFirstResponder();
            }

            if (!tf.isFirstResponder()) {
                DispatchQueue.getMainQueue().async(new Runnable() {
                    @Override
                    public void run() {
                        if (keyboardGen != myGen || !wantVisible) return;
                        retryBecomeFirstResponder(myGen, true);
                    }
                });
            }
        } else {
            wantVisible = false;
            final int myGen = ++keyboardGen;
            // Defer resign by one main-queue turn so tapping directly from one TextField to another
            // does not tear down and abort the keyboard on iOS 16-26.
            DispatchQueue.getMainQueue().async(new Runnable() {
                @Override
                public void run() {
                    if (keyboardGen != myGen || wantVisible) return;
                    ReliableIOSInput.super.setOnscreenKeyboardVisible(false, type);
                }
            });
        }
    }

    private void retryBecomeFirstResponder(final int myGen, boolean scheduleDelayedRetry) {
        UITextField tf = prepareTextField();
        if (tf == null) return;
        tf.setDelegate(reliableDelegate);
        if (!tf.isFirstResponder()) {
            tf.becomeFirstResponder();
        }
        if (scheduleDelayedRetry && !tf.isFirstResponder()) {
            DispatchQueue.getMainQueue().after(80L, TimeUnit.MILLISECONDS, new Runnable() {
                @Override
                public void run() {
                    if (keyboardGen != myGen || !wantVisible) return;
                    retryBecomeFirstResponder(myGen, false);
                }
            });
        }
    }

    private UITextField prepareTextField() {
        UITextField tf = super.getKeyboardTextField();
        if (tf == null) return null;

        configureTextFieldAppearance(tf);

        UIViewController vc = iosApp.getUIViewController();
        UIView rootView = vc != null ? vc.getView() : null;
        if (rootView != null && tf.getSuperview() != rootView) {
            if (tf.getSuperview() != null) {
                tf.removeFromSuperview();
            }
            rootView.addSubview(tf);
        }

        UIWindow window = iosApp.getUIWindow();
        if (window != null && !window.isKeyWindow()) {
            window.makeKeyAndVisible();
        }

        String cur = tf.getText();
        if (cur == null || cur.isEmpty()) {
            tf.setText(SENTINEL);
        }
        return tf;
    }

    private static void configureTextFieldAppearance(UITextField tf) {
        // CRITICAL: hidden=false, alpha=1.0, userInteractionEnabled=true so UIKit responder chain
        // accepts becomeFirstResponder() on iOS 16/17/18/26, iPadOS, and UIScene apps.
        tf.setHidden(false);
        tf.setAlpha(1.0);
        tf.setEnabled(true);
        tf.setUserInteractionEnabled(true);
        tf.setBackgroundColor(UIColor.clear());
        tf.setTextColor(UIColor.clear());
        tf.setTintColor(UIColor.clear());
        tf.setBorderStyle(UITextBorderStyle.None);
        tf.setFrame(new CGRect(-200.0, -200.0, 100.0, 44.0));
        tf.setReturnKeyType(UIReturnKeyType.Done);
        tf.setAutocapitalizationType(UITextAutocapitalizationType.None);
        tf.setAutocorrectionType(UITextAutocorrectionType.No);
        tf.setSpellCheckingType(UITextSpellCheckingType.No);
        try {
            tf.setSmartQuotesType(UITextSmartQuotesType.No);
            tf.setSmartDashesType(UITextSmartDashesType.No);
        } catch (Throwable ignored) {
        }
    }
}
