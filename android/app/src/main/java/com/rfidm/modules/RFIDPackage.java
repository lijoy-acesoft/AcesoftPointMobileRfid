package com.rfidm.modules;

import com.facebook.react.ReactPackage;
import com.facebook.react.bridge.NativeModule;
import com.facebook.react.bridge.ReactApplicationContext;
import com.facebook.react.uimanager.ViewManager;
import com.rfidm.UhfBridgeModule;
import com.rfidm.HardwareButtonModule;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class RFIDPackage implements ReactPackage {

    @Override
    public List<NativeModule> createNativeModules(ReactApplicationContext reactContext) {
        List<NativeModule> modules = new ArrayList<>();
        modules.add(new RFIDNavigationModule(reactContext));
        modules.add(new RFIDConnectionModule(reactContext));
        modules.add(new UhfBridgeModule(reactContext));
        modules.add(new HardwareButtonModule(reactContext));
        return modules;
    }

    @Override
    public List<ViewManager> createViewManagers(ReactApplicationContext reactContext) {
        return Collections.emptyList();
    }
}
