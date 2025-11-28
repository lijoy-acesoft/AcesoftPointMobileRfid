import 'react-native-gesture-handler';
import React, {useEffect} from 'react';
import {SafeAreaView} from 'react-native';
import RootNavigation from './src/navigation/RootNavigation';
import { GestureHandlerRootView } from 'react-native-gesture-handler';
// import Components from './Components';

const App = () => {

  return (
    <GestureHandlerRootView style={{flex: 1}}>
      <SafeAreaView style={{flex: 1}}>
        {/* <Header /> */}
        <RootNavigation />
      </SafeAreaView>
     </GestureHandlerRootView>
  );
};

export default App;