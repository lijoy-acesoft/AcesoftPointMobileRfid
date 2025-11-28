// ProtectedStack.jsx - For authenticated users (with header)
import { createNativeStackNavigator } from '@react-navigation/native-stack';
import React from 'react';
import { View } from 'react-native';
import RfidScan from '../../screens/RfidScan.jsx';


const Stack = createNativeStackNavigator();

function ProtectedStack() {
  return (
    <View style={styles.root}>

      <Stack.Navigator screenOptions={{ headerShown: false }}>
        <Stack.Screen name="RFID_SCAN" component={RfidScan} />
        {/* <Stack.Screen name="HARDWARE_BUTTON_TEST" component={HardwareButtonTest} /> */}
      </Stack.Navigator>
    </View>
  );
}

const styles = { root: { flex: 1 } };

export default ProtectedStack;