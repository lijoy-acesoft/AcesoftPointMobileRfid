package com.rfidm.modules;

import androidx.annotation.Nullable;

import com.facebook.react.bridge.Arguments;
import com.facebook.react.bridge.ReactApplicationContext;
import com.facebook.react.bridge.ReactContextBaseJavaModule;
import com.facebook.react.bridge.ReactMethod;
import com.facebook.react.bridge.WritableMap;
import com.facebook.react.modules.core.DeviceEventManagerModule;
import com.rfidm.BaseViewModel;
import com.rfidm.RFIDSampleV2;
import com.rfidm.main.MainActivity;

import device.sdk.rfid.data.enums.state.ConnectState;

public class RFIDConnectionModule extends ReactContextBaseJavaModule {

    private final ReactApplicationContext reactContext;

    public RFIDConnectionModule(ReactApplicationContext reactContext) {
        super(reactContext);
        this.reactContext = reactContext;
        observeConnectionState();
    }

    @Override
    public String getName() {
        return "RFIDConnection";
    }

    private void observeConnectionState() {
        MainActivity activity = (MainActivity) getCurrentActivity();
        if (activity != null) {
            BaseViewModel viewModel = activity.getViewModel();
            if (viewModel != null) {
                viewModel.connectState.observeForever(state -> {
                    sendConnectionEvent(state == ConnectState.CONNECTED);
                });
            }
        }
    }

    private void sendConnectionEvent(boolean isConnected) {
        WritableMap params = Arguments.createMap();
        params.putBoolean("isConnected", isConnected);
        sendEvent("onConnectionStateChanged", params);
    }

    private void sendEvent(String eventName, @Nullable WritableMap params) {
        reactContext
            .getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter.class)
            .emit(eventName, params);
    }

    @ReactMethod
    public void addListener(String eventName) {
        // Required for RN built-in Event Emitter Calls
    }

    @ReactMethod
    public void removeListeners(Integer count) {
        // Required for RN built-in Event Emitter Calls
    }
}