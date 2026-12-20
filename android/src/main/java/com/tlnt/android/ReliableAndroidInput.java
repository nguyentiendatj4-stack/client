package com.tlnt.android;

import android.content.Context;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;
import com.badlogic.gdx.backends.android.DefaultAndroidInput;

/**
 * AndroidInput subclass routing soft-keyboard visibility through AndroidImeBridge (a native VISIBLE
 * 1x1 transparent EditText) instead of libGDX 1.12.1's broken GLSurfaceView20.showSoftInput().
 */
final class ReliableAndroidInput extends DefaultAndroidInput {
    private final AndroidLauncher launcher;

    ReliableAndroidInput(AndroidLauncher launcher, Application activity, Context context, Object view,
            AndroidApplicationConfiguration config) {
        super(activity, context, view, config);
        this.launcher = launcher;
    }

    @Override
    public void setOnscreenKeyboardVisible(boolean visible) {
        setOnscreenKeyboardVisible(visible, OnscreenKeyboardType.Default);
    }

    @Override
    public void setOnscreenKeyboardVisible(boolean visible, OnscreenKeyboardType type) {
        AndroidImeBridge bridge = launcher.getImeBridge();
        if (bridge != null) {
            if (visible) {
                bridge.show(type);
            } else {
                bridge.hide();
            }
            return;
        }
        super.setOnscreenKeyboardVisible(visible, type);
    }
}
