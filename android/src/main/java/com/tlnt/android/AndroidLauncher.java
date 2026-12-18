package com.tlnt.android;

import android.content.ComponentCallbacks2;
import android.os.Bundle;
import android.view.WindowManager;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;
import com.tlnt.core.GameMain;
import com.tlnt.core.asset.SkeletonLoader;
import com.tlnt.engine.render.TextureAsset;

/** Android entry point. 2D RGBA8888 + 8-bit stencil (0 depth buffer saves full-screen mobile VRAM/bandwidth). */
public class AndroidLauncher extends AndroidApplication {
    private KeyboardHeightProvider keyboardHeight;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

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
        keyboardHeight = new KeyboardHeightProvider(this);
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
        keyboardHeight.start();
    }

    @Override
    protected void onPause() {
        keyboardHeight.stop();
        super.onPause();
    }
}
