package com.rfidm;

import android.util.Log;

import androidx.annotation.NonNull;

import com.facebook.react.bridge.Arguments;
import com.facebook.react.bridge.ReactApplicationContext;
import com.facebook.react.bridge.ReactContextBaseJavaModule;
import com.facebook.react.bridge.ReactMethod;
import com.facebook.react.bridge.WritableMap;
import com.facebook.react.modules.core.DeviceEventManagerModule;

import device.sdk.rfid.RFIDController;
import device.sdk.rfid.data.enums.state.ConnectState;
import device.sdk.rfid.data.listener.OnInventoryResultChangedListener;
import device.sdk.rfid.data.listener.OnStateChangedListener;
import device.sdk.rfid.model.InventoryResponse;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class UhfBridgeModule extends ReactContextBaseJavaModule implements OnStateChangedListener, OnInventoryResultChangedListener {

    private static final String MODULE_NAME = "UHFBridge";
    private static final String TAG = "UhfBridgeModule";
    
    private final ReactApplicationContext reactContext;
    private RFIDController controller;
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    
    private int currentPower = 25;
    private boolean isInitialized = false;
    private volatile boolean isSingleScanMode = false;
    private volatile boolean isContinuousModeEnabled = false;

    public UhfBridgeModule(ReactApplicationContext reactContext) {
        super(reactContext);
        this.reactContext = reactContext;
    }
    
    private RFIDController getController() {
        if (controller == null) {
            controller = RFIDController.getInstance();
        }
        return controller;
    }

    @Override
    @NonNull
    public String getName() {
        return MODULE_NAME;
    }

    @ReactMethod
    public void init() {
        if (isInitialized) {
            Log.d(TAG, "Already initialized");
            return;
        }
        
        executorService.execute(() -> {
            try {
                getController().setOnStateChangedListener(this);
                getController().setOnInventoryResultChangedListener(this);
                isInitialized = true;
                Log.d(TAG, "UHF Bridge initialized");
            } catch (Exception e) {
                Log.e(TAG, "Error initializing UHF Bridge", e);
            }
        });
    }

    @ReactMethod
    public void connect() {
        executorService.execute(() -> {
            try {
                getController().connect();
                Log.d(TAG, "Connect requested");
            } catch (Exception e) {
                Log.e(TAG, "Error connecting", e);
            }
        });
    }

    @ReactMethod
    public void disconnect() {
        executorService.execute(() -> {
            try {
                getController().disconnect();
                Log.d(TAG, "Disconnect requested");
            } catch (Exception e) {
                Log.e(TAG, "Error disconnecting", e);
            }
        });
    }

    @ReactMethod
    public void setPower(int power) {
        currentPower = power;
        executorService.execute(() -> {
            try {
                getController().setPower(String.valueOf(power));
                Log.d(TAG, "Power set to: " + power);
            } catch (Exception e) {
                Log.e(TAG, "Error setting power", e);
            }
        });
    }

    @ReactMethod
    public void inventorySingle() {
        executorService.execute(() -> {
            try {
                isSingleScanMode = true;
                ensureContinuousMode(false);
                getController().setPower(String.valueOf(currentPower));
                getController().inventory();
                Log.d(TAG, "Single inventory started");
            } catch (Exception e) {
                Log.e(TAG, "Error starting single inventory", e);
                isSingleScanMode = false;
            }
        });
    }

    @ReactMethod
    public void startInventoryLoop() {
        executorService.execute(() -> {
            try {
                isSingleScanMode = false;
                ensureContinuousMode(true);
                getController().setPower(String.valueOf(currentPower));
                getController().inventory();
                Log.d(TAG, "Continuous inventory started");
            } catch (Exception e) {
                Log.e(TAG, "Error starting continuous inventory", e);
            }
        });
    }

    @ReactMethod
    public void stopInventory() {
        executorService.execute(() -> {
            try {
                isSingleScanMode = false;
                ensureContinuousMode(false);
                getController().stop();
                Log.d(TAG, "Inventory stopped");
            } catch (Exception e) {
                Log.e(TAG, "Error stopping inventory", e);
            }
        });
    }

    @ReactMethod
    public void free() {
        executorService.execute(() -> {
            try {
                if (controller != null) {
                controller.setOnStateChangedListener(null);
                controller.setOnInventoryResultChangedListener(null);
                }
                isInitialized = false;
                isContinuousModeEnabled = false;
                Log.d(TAG, "UHF Bridge freed");
            } catch (Exception e) {
                Log.e(TAG, "Error freeing UHF Bridge", e);
            }
        });
    }

    @Override
    public void onConnectState(@NonNull ConnectState connectState) {
        try {
        WritableMap params = Arguments.createMap();
            params.putString("state", connectState != null ? connectState.name() : "UNKNOWN");
        
        sendEvent("uhf_onState", params);
        } catch (Exception e) {
            Log.e(TAG, "Error processing connect state", e);
        }
    }

    @Override
    public void onInventoryResultChanged(@NonNull InventoryResponse inventoryResponse) {
        try {
            // In single scan mode, stop immediately after first tag
            boolean shouldStop = isSingleScanMode;
            if (shouldStop) {
                isSingleScanMode = false; // Reset flag immediately
                executorService.execute(() -> {
                    try {
                        getController().stop();
                        Log.d(TAG, "Single scan stopped after first tag");
                    } catch (Exception e) {
                        Log.e(TAG, "Error stopping single scan", e);
                    }
                });
            }
            
        WritableMap params = Arguments.createMap();
            String epc = inventoryResponse.getReadLine();
            if (epc != null && !epc.isEmpty()) {
                params.putString("epc", epc);
            }
        
            // Extract RSSI if available (getRssi returns primitive double, so check if not zero)
            double rssi = inventoryResponse.getRssi();
            if (rssi != 0.0) {
                params.putInt("rssi", (int) rssi);
        }
        
            // Extract frequency if available (getFrequency returns String)
            String frequency = inventoryResponse.getFrequency();
            if (frequency != null && !frequency.isEmpty()) {
                params.putString("frequency", frequency);
        }
        
        sendEvent("uhf_onTag", params);
        } catch (Exception e) {
            Log.e(TAG, "Error processing inventory result", e);
        }
    }

    private void ensureContinuousMode(boolean enable) {
        if (isContinuousModeEnabled == enable) {
            return;
        }
        try {
            getController().setEnableContinuousMode(enable);
            isContinuousModeEnabled = enable;
            Log.d(TAG, "Continuous mode set to " + enable);
        } catch (Exception e) {
            Log.e(TAG, "Error setting continuous mode to " + enable, e);
        }
    }

    private void sendEvent(String eventName, WritableMap params) {
        try {
            if (reactContext != null && reactContext.hasActiveCatalystInstance()) {
        reactContext
            .getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter.class)
            .emit(eventName, params);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error sending event: " + eventName, e);
        }
    }

    @Override
    public void onCatalystInstanceDestroy() {
        super.onCatalystInstanceDestroy();
        free();
        executorService.shutdown();
    }
}

