package com.rfidm;

import android.util.Log;

import androidx.annotation.Nullable;

import com.facebook.react.bridge.Arguments;
import com.facebook.react.bridge.ReactApplicationContext;
import com.facebook.react.bridge.ReactContextBaseJavaModule;
import com.facebook.react.bridge.ReactMethod;
import com.facebook.react.bridge.WritableMap;
import com.facebook.react.modules.core.DeviceEventManagerModule;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public class HardwareButtonModule extends ReactContextBaseJavaModule {

    private static final String TAG = "HardwareButtonModule";
    private static final String EVENT_NAME = "hardware_trigger";

    private static final Set<Integer> SUPPORTED_KEYS = new HashSet<>(Arrays.asList(
        139, // KEYCODE_BUTTON_START / SCAN
        280,
        291,
        293,
        294,
        311,
        312,
        313,
        315
    ));

    private static HardwareButtonModule instance;
    private final ReactApplicationContext reactContext;

    private boolean isEnabled = false;

    public HardwareButtonModule(ReactApplicationContext reactContext) {
        super(reactContext);
        this.reactContext = reactContext;
        instance = this;
    }

    public static HardwareButtonModule getInstance() {
        return instance;
    }

    @Override
    public String getName() {
        return "HardwareButton";
    }

    @ReactMethod
    public void setEnabled(boolean enabled) {
        isEnabled = enabled;
        Log.d(TAG, "Hardware trigger " + (enabled ? "enabled" : "disabled"));
    }

    @ReactMethod
    public void enable() {
        setEnabled(true);
    }

    @ReactMethod
    public void disable() {
        setEnabled(false);
    }

    @ReactMethod
    public boolean isSupportedKey(int keyCode) {
        return SUPPORTED_KEYS.contains(keyCode);
    }

    public boolean handleKeyEvent(int keyCode, boolean pressed) {
        if (!isEnabled || !SUPPORTED_KEYS.contains(keyCode)) {
            return false;
        }
        WritableMap params = Arguments.createMap();
        params.putBoolean("pressed", pressed);
        params.putInt("keyCode", keyCode);
        sendEvent(params);
        return true;
    }

    private void sendEvent(@Nullable WritableMap params) {
        if (reactContext.hasActiveCatalystInstance()) {
            reactContext
                .getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter.class)
                .emit(EVENT_NAME, params);
        }
    }
}

