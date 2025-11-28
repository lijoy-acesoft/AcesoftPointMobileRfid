package com.rfidm.main;

import android.os.Bundle;
import android.view.KeyEvent;
import com.facebook.react.ReactActivity;
import com.facebook.react.ReactActivityDelegate;
import com.facebook.react.defaults.DefaultNewArchitectureEntryPoint;
import com.facebook.react.defaults.DefaultReactActivityDelegate;
import com.rfidm.BaseViewModel;
import com.rfidm.RFIDSampleV2;
import com.rfidm.HardwareButtonModule;

public class MainActivity extends ReactActivity {

    private BaseViewModel _viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        _viewModel = ((RFIDSampleV2) getApplication()).getBaseViewModel();
        _viewModel.launch();
    }

    @Override
    protected String getMainComponentName() {
        return "RFIDM";
    }

    @Override
    protected ReactActivityDelegate createReactActivityDelegate() {
        return new DefaultReactActivityDelegate(
            this,
            getMainComponentName(),
            DefaultNewArchitectureEntryPoint.getFabricEnabled()
        );
    }

    public BaseViewModel getViewModel() {
        return _viewModel;
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        HardwareButtonModule module = HardwareButtonModule.getInstance();
        if (module != null && module.handleKeyEvent(keyCode, true)) {
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        HardwareButtonModule module = HardwareButtonModule.getInstance();
        if (module != null && module.handleKeyEvent(keyCode, false)) {
            return true;
        }
        return super.onKeyUp(keyCode, event);
    }
}