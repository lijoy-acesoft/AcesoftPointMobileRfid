package com.rfidm;

import android.app.Application;
import com.facebook.react.PackageList;
import com.facebook.react.ReactApplication;
import com.facebook.react.ReactNativeHost;
import com.facebook.react.ReactPackage;
import com.facebook.react.defaults.DefaultNewArchitectureEntryPoint;
import com.facebook.react.defaults.DefaultReactNativeHost;
import com.facebook.soloader.SoLoader;
import com.facebook.react.soloader.OpenSourceMergedSoMapping;
import com.rfidm.modules.RFIDPackage;

import java.io.IOException;
import java.util.List;

public class RFIDSampleV2 extends Application implements ReactApplication {

    private BaseViewModel baseViewModel;

    private final ReactNativeHost mReactNativeHost =
        new DefaultReactNativeHost(this) {
            @Override
            public boolean getUseDeveloperSupport() {
                return BuildConfig.DEBUG;
            }

            @Override
            protected List<ReactPackage> getPackages() {
                @SuppressWarnings("UnnecessaryLocalVariable")
                List<ReactPackage> packages = new PackageList(this).getPackages();
                // Add your custom RFID package
                packages.add(new RFIDPackage());
                return packages;
            }

            @Override
            protected String getJSMainModuleName() {
                return "index";
            }

            @Override
            protected boolean isNewArchEnabled() {
                return DefaultNewArchitectureEntryPoint.getFabricEnabled();
            }

            @Override
            protected Boolean isHermesEnabled() {
                return true;
            }
        };

    @Override
    public ReactNativeHost getReactNativeHost() {
        return mReactNativeHost;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        try {
            SoLoader.init(this, OpenSourceMergedSoMapping.INSTANCE);
        } catch (IOException e) {
            throw new RuntimeException("Failed to initialize SoLoader", e);
        }
        if (DefaultNewArchitectureEntryPoint.getFabricEnabled()) {
            DefaultNewArchitectureEntryPoint.load();
        }
        
    baseViewModel = new BaseViewModel();
    }

    public BaseViewModel getBaseViewModel() {
        return baseViewModel;
    }
}