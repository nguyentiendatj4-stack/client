package com.tlnt.android;

import android.content.ComponentCallbacks2;
import android.content.Context;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;
import com.badlogic.gdx.backends.android.AndroidInput;
import com.tlnt.core.GameMain;
import com.tlnt.core.asset.SkeletonLoader;
import com.tlnt.engine.render.TextureAsset;

/** Android entry point. 2D RGBA8888 + 8-bit stencil (0 depth buffer saves full-screen mobile VRAM/bandwidth). */
public class AndroidLauncher extends AndroidApplication {
    private KeyboardHeightProvider keyboardHeight;
    private AndroidImeBridge imeBridge;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        imeBridge = new AndroidImeBridge(this);

        AndroidApplicationConfiguration config = new AndroidApplicationConfiguration();
        config.r = 8;
        config.g = 8;
        config.b = 8;
        config.a = 8;
        config.depth = 0;
        config.stencil = 8;
        config.useImmersiveMode = true;
        config.useAccelerometer = false;
        config.useCompass = false;
        config.useGyroscope = false;
        config.useWakelock = true;
        initialize(new GameMain(), config);

        imeBridge.attach();
        keyboardHeight = new KeyboardHeightProvider(this);
    }

    @Override
    public AndroidInput createInput(Application activity, Context context, Object view,
            AndroidApplicationConfiguration config) {
        return new ReliableAndroidInput(this, activity, context, view, config);
    }

    AndroidImeBridge getImeBridge() {
        return imeBridge;
    }

    View getGraphicsViewSafe() {
        return graphics != null ? graphics.getView() : null;
    }

    void restoreImmersiveIfNeeded() {
        if (imeBridge == null || !imeBridge.isSoftKeyboardWanted()) {
            useImmersiveMode(true);
        }
    }

    @Override
    public void useImmersiveMode(boolean use) {
        // Do not fight the system IME with aggressive system-UI hiding while soft keyboard is opening/visible.
        if (use && imeBridge != null && imeBridge.isSoftKeyboardWanted()) {
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (!use) return;
            View decor = getWindow().getDecorView();
            WindowInsetsController wic = decor != null ? decor.getWindowInsetsController() : null;
            if (wic != null) {
                wic.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                wic.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
                return;
            }
        }
        super.useImmersiveMode(use);
    }

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW && Gdx.app != null) {
            Gdx.app.postRunnable(new Runnable() {
                @Override
                public void run() {
                    TextureAsset.trimIdleNow();
                    SkeletonLoader.trimIdleNow();
                }
            });
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (keyboardHeight != null) keyboardHeight.start();
    }

    @Override
    protected void onPause() {
        if (imeBridge != null) imeBridge.hideImmediatelyOnPause();
        if (keyboardHeight != null) keyboardHeight.stop();
        super.onPause();
    }
}
