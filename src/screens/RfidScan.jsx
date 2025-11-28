import React, { useCallback, useEffect, useRef, useState } from 'react';
import { View, Text, TouchableOpacity, StyleSheet, NativeEventEmitter, NativeModules, FlatList, DeviceEventEmitter, Alert } from 'react-native';
import Slider from '@react-native-community/slider';

const { UHFBridge, RFIDNavigation, HardwareButton } = NativeModules;
const MODES = {
  SINGLE: 'single',
  CONTINUOUS: 'continuous',
};

const RfidScan = () => {
  const [connected, setConnected] = useState(false);
  const [scanning, setScanning] = useState(false);
  const [mode, setMode] = useState(MODES.SINGLE);
  const [power, setPower] = useState(25);
  const [status, setStatus] = useState('Idle');
  const [tags, setTags] = useState([]);
  const tagMapRef = useRef(new Map());
  const singleScanActiveRef = useRef(false);

  useEffect(() => {
    if (UHFBridge?.setPower) {
      UHFBridge.setPower(Math.round(power));
    }
  }, [power]);

  useEffect(() => {
    HardwareButton?.enable?.();
    return () => {
      HardwareButton?.disable?.();
    };
  }, []);

  const handleTag = useCallback((event) => {
    const epc = event?.epc;
    if (!epc) {
      return;
    }

    // Process the tag
    const nextMap = new Map(tagMapRef.current);
    const prev = nextMap.get(epc) || { epc, count: 0, rssi: event?.rssi ?? 0 };
    const next = {
      ...prev,
      count: prev.count + 1,
      rssi: event?.rssi ?? prev.rssi,
      frequency: event?.frequency,
    };
    nextMap.set(epc, next);
    tagMapRef.current = nextMap;
    setTags(Array.from(nextMap.values()));

    // In single scan mode, update status after first tag
    // (Native module will stop the scan automatically)
    if (mode === MODES.SINGLE && singleScanActiveRef.current) {
      singleScanActiveRef.current = false;
      setStatus('Single scan complete');
    }
  }, [mode]);

  const handleState = useCallback((event) => {
    const state = event?.state ?? 'UNKNOWN';
    setConnected(state === 'CONNECTED');
    setStatus(`State: ${state}`);
    if (state !== 'CONNECTED') {
      setScanning(false);
    }
  }, []);


  const startScan = useCallback(() => {
    console.log('startScan called, mode:', mode, 'connected:', connected);
    if (!UHFBridge) {
      setStatus('UHF bridge unavailable');
      return;
    }
    if (!connected) {
      setStatus('Connect reader before scanning');
      return;
    }

    UHFBridge.setPower?.(Math.round(power));

    if (mode === MODES.SINGLE) {
      setStatus('Single scan…');
      setScanning(false); // Don't set scanning to true for single mode
      singleScanActiveRef.current = true; // Mark that single scan is active
      console.log('Starting single scan...');
      UHFBridge.inventorySingle();
    } else {
      console.log('Starting continuous scan...');
      setScanning(true);
      UHFBridge.startInventoryLoop();
      setStatus('Continuous scanning…');
    }
  }, [connected, mode, power]);

  const stopScan = useCallback(() => {
    if (!UHFBridge) {
      return;
    }
    UHFBridge.stopInventory?.();
    setScanning(false);
    singleScanActiveRef.current = false; // Reset single scan flag
    setStatus('Stopped');
  }, []);

  const handleModeChange = useCallback((nextMode) => {
    if (nextMode === mode) {
      return;
    }
    stopScan(); // Stop any ongoing scan when switching modes
    singleScanActiveRef.current = false; // Reset single scan flag
    setMode(nextMode);
  }, [mode, stopScan]);

  const handleScanPress = useCallback(() => {
    if (mode === MODES.SINGLE) {
      startScan();
      return;
    }
    if (scanning) {
      stopScan();
      return;
    }
    startScan();
  }, [mode, scanning, startScan, stopScan]);

  // Recreate handleTrigger with memoized deps
  const triggerHandler = useCallback((event) => {
    const pressed = event?.pressed;
    setStatus(`Trigger ${pressed ? 'pressed' : 'released'}`);
    if (mode === MODES.SINGLE) {
      if (pressed) {
        startScan();
      }
      return;
    }

    if (!pressed) {
      if (scanning) {
        stopScan();
      }
      return;
    }

    if (scanning) {
      stopScan();
      return;
    }
    startScan();
  }, [mode, scanning, startScan, stopScan]);

  useEffect(() => {
    if (!UHFBridge) {
      setStatus('UHF bridge unavailable');
      return;
    }

    UHFBridge.init();
    const emitter = new NativeEventEmitter(UHFBridge);
    const subscriptions = [
      emitter.addListener('uhf_onTag', handleTag),
      emitter.addListener('uhf_onState', handleState),
    ];
    const triggerSub = DeviceEventEmitter.addListener('hardware_trigger', triggerHandler);

    return () => {
      subscriptions.forEach(sub => sub.remove());
      triggerSub.remove();
      UHFBridge?.stopInventory?.();
      UHFBridge?.free?.();
    };
  }, [handleTag, handleState, triggerHandler]);

  useEffect(() => {
    const connectionListener = DeviceEventEmitter.addListener('onConnectionStateChanged', (event) => {
      const nextConnected = !!event?.isConnected;
      setConnected(nextConnected);
      setStatus(nextConnected ? 'Connected' : 'Disconnected');
      if (!nextConnected) {
        setScanning(false);
      }
    });
    return () => connectionListener.remove();
  }, []);

  const connect = () => {
    if (RFIDNavigation?.openBluetoothConnection) {
      RFIDNavigation.openBluetoothConnection();
      setStatus('Select a Bluetooth device…');
    } else if (UHFBridge?.connect) {
    UHFBridge.connect();
    setStatus('Connecting…');
    } else {
      Alert.alert('Connection', 'No connection method available on this device.');
    }
  };

  const disconnect = () => {
    if (!UHFBridge) return;
    UHFBridge.disconnect();
    UHFBridge.stopInventory?.();
    setStatus('Disconnected');
    setConnected(false);
    setScanning(false);
  };

  const clearTags = () => {
    tagMapRef.current.clear();
    setTags([]);
  };

  const renderItem = ({ item }) => (
    <View style={styles.item}>
      <Text style={styles.epc}>{item.epc}</Text>
      <Text style={styles.meta}>Count: {item.count}   RSSI: {item.rssi ?? '-'}</Text>
    </View>
  );

  const renderSeparator = useCallback(() => <View style={styles.separator} />, []);

  const scanLabel = mode === MODES.SINGLE
    ? 'Single Scan'
    : scanning ? 'Stop Continuous Scan' : 'Start Continuous Scan';

  const scanHint = mode === MODES.SINGLE
    ? 'Reads one tag per tap'
    : scanning ? 'Tap to stop continuous mode' : 'Keeps scanning until stopped';

  const canScan = connected && !!UHFBridge;

  return (
    <View style={styles.container}>
      <Text style={styles.title}>RFID Control Center</Text>
      <Text style={styles.status}>{status}</Text>
      <Text style={styles.subStatus}>Connection: {connected ? 'Connected' : 'Disconnected'}</Text>

      <View style={styles.row}>
        <TouchableOpacity style={[styles.btn, styles.primary]} onPress={connect}>
          <Text style={styles.btnText}>Connect</Text>
        </TouchableOpacity>
        <TouchableOpacity style={[styles.btn, styles.danger]} onPress={disconnect}>
          <Text style={styles.btnText}>Disconnect</Text>
        </TouchableOpacity>
      </View>

      <View style={styles.modeRow}>
        <TouchableOpacity
          style={[styles.modeButton, mode === MODES.SINGLE && styles.modeActive]}
          onPress={() => handleModeChange(MODES.SINGLE)}
        >
          <Text style={[styles.modeLabel, mode === MODES.SINGLE && styles.modeLabelActive]}>Single Scan</Text>
          <Text style={styles.modeSubtext}>One scan per tap</Text>
        </TouchableOpacity>
        <TouchableOpacity
          style={[styles.modeButton, mode === MODES.CONTINUOUS && styles.modeActive]}
          onPress={() => handleModeChange(MODES.CONTINUOUS)}
        >
          <Text style={[styles.modeLabel, mode === MODES.CONTINUOUS && styles.modeLabelActive]}>Continuous</Text>
          <Text style={styles.modeSubtext}>Runs until stopped</Text>
        </TouchableOpacity>
      </View>

      <View style={styles.powerSection}>
        <Text style={styles.sectionLabel}>Power: {power} dBm</Text>
        <View style={styles.powerControls}>
          <TouchableOpacity
            style={styles.powerBtn}
            onPress={() => setPower((prev) => Math.max(5, prev - 1))}
          >
            <Text style={styles.powerBtnText}>-</Text>
          </TouchableOpacity>
          <Slider
            style={styles.slider}
            minimumValue={5}
            maximumValue={30}
            step={1}
            minimumTrackTintColor="#1976d2"
            thumbTintColor="#1976d2"
            value={power}
            onValueChange={setPower}
          />
          <TouchableOpacity
            style={styles.powerBtn}
            onPress={() => setPower((prev) => Math.min(30, prev + 1))}
          >
            <Text style={styles.powerBtnText}>+</Text>
          </TouchableOpacity>
        </View>
      </View>

      <TouchableOpacity
        style={[
          styles.scanButton,
          mode === MODES.CONTINUOUS && scanning && styles.scanButtonStop,
          (!canScan) && styles.disabledButton
        ]}
        onPress={handleScanPress}
        disabled={!canScan}
      >
        <Text style={styles.scanButtonText}>{scanLabel}</Text>
        <Text style={styles.scanButtonHint}>{scanHint}</Text>
      </TouchableOpacity>

      <View style={styles.row}>
        <TouchableOpacity style={[styles.btn, styles.secondary]} onPress={clearTags}>
          <Text style={styles.btnText}>Clear Tags</Text>
        </TouchableOpacity>
      </View>

      <Text style={styles.tagsTitle}>Tags ({tags.length})</Text>
      <FlatList
        data={tags}
        keyExtractor={(item) => item.epc}
        renderItem={renderItem}
        ItemSeparatorComponent={renderSeparator}
        contentContainerStyle={styles.listContent}
      />
    </View>
  );
};

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: '#fff', padding: 16 },
  title: { fontSize: 22, fontWeight: '600', marginBottom: 8, textAlign: 'center' },
  status: { textAlign: 'center', color: '#333', marginBottom: 4 },
  subStatus: { textAlign: 'center', color: '#555', marginBottom: 16 },
  row: { flexDirection: 'row', justifyContent: 'space-between', marginBottom: 12 },
  btn: { flex: 1, paddingVertical: 12, borderRadius: 8, marginHorizontal: 4, alignItems: 'center' },
  btnText: { color: '#fff', fontWeight: '600' },
  primary: { backgroundColor: '#1976d2' },
  secondary: { backgroundColor: '#607d8b' },
  danger: { backgroundColor: '#c62828' },
  modeRow: { flexDirection: 'row', marginBottom: 16 },
  modeButton: {
    flex: 1,
    borderWidth: 1,
    borderColor: '#cfd8dc',
    borderRadius: 12,
    paddingVertical: 14,
    paddingHorizontal: 12,
    backgroundColor: '#fafafa',
    marginHorizontal: 6,
  },
  modeActive: {
    borderColor: '#1976d2',
    backgroundColor: '#E3F2FD',
  },
  modeLabel: {
    fontSize: 16,
    fontWeight: '600',
    color: '#37474f',
    textAlign: 'center',
  },
  modeLabelActive: {
    color: '#0d47a1',
  },
  modeSubtext: {
    fontSize: 12,
    color: '#607d8b',
    marginTop: 6,
    textAlign: 'center',
  },
  powerSection: {
    marginBottom: 16,
    padding: 12,
    borderRadius: 12,
    backgroundColor: '#f7f9fc',
  },
  sectionLabel: {
    fontSize: 15,
    fontWeight: '600',
    color: '#263238',
    marginBottom: 8,
  },
  powerControls: {
    flexDirection: 'row',
    alignItems: 'center',
  },
  powerBtn: {
    width: 44,
    height: 44,
    borderRadius: 22,
    backgroundColor: '#1976d2',
    alignItems: 'center',
    justifyContent: 'center',
  },
  powerBtnText: {
    color: '#fff',
    fontSize: 24,
    fontWeight: '700',
  },
  slider: {
    flex: 1,
    marginHorizontal: 16,
  },
  scanButton: {
    paddingVertical: 18,
    borderRadius: 14,
    backgroundColor: '#2e7d32',
    alignItems: 'center',
    marginBottom: 16,
  },
  scanButtonStop: {
    backgroundColor: '#c62828',
  },
  scanButtonText: {
    color: '#fff',
    fontSize: 18,
    fontWeight: '700',
  },
  scanButtonHint: {
    color: '#f1f8e9',
    fontSize: 13,
    marginTop: 4,
  },
  disabledButton: {
    opacity: 0.5,
  },
  tagsTitle: { fontSize: 18, fontWeight: '600', marginTop: 16, marginBottom: 8 },
  listContent: { paddingBottom: 32 },
  item: { paddingVertical: 10 },
  epc: { fontFamily: 'monospace', fontSize: 16 },
  meta: { color: '#666', marginTop: 4 },
  separator: { height: StyleSheet.hairlineWidth, backgroundColor: '#ddd' },
});

export default RfidScan;
