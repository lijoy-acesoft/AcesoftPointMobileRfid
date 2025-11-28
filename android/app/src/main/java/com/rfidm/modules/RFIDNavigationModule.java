package com.rfidm.modules;

import android.content.Intent;

import com.facebook.react.bridge.ReactApplicationContext;
import com.facebook.react.bridge.ReactContextBaseJavaModule;
import com.facebook.react.bridge.ReactMethod;
import com.rfidm.sample.barcode.BarcodeActivity;
import com.rfidm.sample.bluetooth.BluetoothActivity;
import com.rfidm.sample.configuration.ConfigActivity;
import com.rfidm.sample.inventory.InventoryActivity;
import com.rfidm.sample.nfc.NfcActivity;
import com.rfidm.sample.wired.WiredActivity;

public class RFIDNavigationModule extends ReactContextBaseJavaModule {

    public RFIDNavigationModule(ReactApplicationContext reactContext) {
        super(reactContext);
    }

    @Override
    public String getName() {
        return "RFIDNavigation";
    }

    @ReactMethod
    public void openBluetoothConnection() {
        Intent intent = new Intent(getCurrentActivity(), BluetoothActivity.class);
        getCurrentActivity().startActivity(intent);
    }

    @ReactMethod
    public void openWiredConnection() {
        Intent intent = new Intent(getCurrentActivity(), WiredActivity.class);
        getCurrentActivity().startActivity(intent);
    }

    @ReactMethod
    public void openConfiguration() {
        Intent intent = new Intent(getCurrentActivity(), ConfigActivity.class);
        getCurrentActivity().startActivity(intent);
    }

    @ReactMethod
    public void openNFC() {
        Intent intent = new Intent(getCurrentActivity(), NfcActivity.class);
        getCurrentActivity().startActivity(intent);
    }

    @ReactMethod
    public void openInventory() {
        Intent intent = new Intent(getCurrentActivity(), InventoryActivity.class);
        getCurrentActivity().startActivity(intent);
    }

    @ReactMethod
    public void openBarcodeScanner() {
        Intent intent = new Intent(getCurrentActivity(), BarcodeActivity.class);
        getCurrentActivity().startActivity(intent);
    }
}