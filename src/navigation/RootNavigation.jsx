// RootNavigation.jsx
import * as React from 'react';
import { NavigationContainer } from '@react-navigation/native';
import { ActivityIndicator, View } from 'react-native';
import ProtectedStack from './routes/Protected.jsx';

// Main App Navigator - handles auth routing
const AppNavigator = () => {



  // Return appropriate stack based on authentication status
  return <ProtectedStack /> ;
};

const RootNavigation = () => {
  return (
    <NavigationContainer>
        <AppNavigator />
    </NavigationContainer>
  );
};

export default RootNavigation;