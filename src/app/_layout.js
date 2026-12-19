import { useEffect } from 'react';
import { Stack } from 'expo-router';
import { StatusBar } from 'expo-status-bar';
import { useFonts } from 'expo-font';
import { View } from 'react-native';
import MaterialCommunityIcons from '@expo/vector-icons/MaterialCommunityIcons';
import { GestureHandlerRootView } from 'react-native-gesture-handler';
import { SafeAreaProvider } from 'react-native-safe-area-context';
import { LoadingState } from '../components/m3/ScreenStates';
import { rescheduleAll } from '../../modules/nudge-native';
import { refresh } from '../features/alarms/store';
import { PermissionGate } from '../features/permissions/PermissionGate';
import { ThemeProvider, useTheme } from '../theme/ThemeProvider';

/** Runs once the permission gate has passed: re-registers every alarm, in case permissions just changed. */
function Bootstrap() {
  useEffect(() => {
    (async () => {
      try {
        await rescheduleAll();
      } catch (e) {
        console.warn('Could not reschedule alarms', e);
      }
      refresh();
    })();
  }, []);
  return null;
}

function Shell() {
  const theme = useTheme();
  const [fontsLoaded] = useFonts(MaterialCommunityIcons.font);
  return (
    <View style={{ flex: 1, backgroundColor: theme.background }}>
      <StatusBar style={theme.scheme === 'dark' ? 'light' : 'dark'} />
      {fontsLoaded ? (
        <PermissionGate>
          <Bootstrap />
          <Stack
            screenOptions={{
              headerShown: false,
              contentStyle: { backgroundColor: theme.background },
              animation: 'slide_from_right',
            }}
          >
            <Stack.Screen name="alarm/[id]" options={{ animation: 'slide_from_bottom' }} />
          </Stack>
        </PermissionGate>
      ) : (
        <LoadingState />
      )}
    </View>
  );
}

export default function RootLayout() {
  return (
    <GestureHandlerRootView style={{ flex: 1 }}>
      <SafeAreaProvider>
        <ThemeProvider>
          <Shell />
        </ThemeProvider>
      </SafeAreaProvider>
    </GestureHandlerRootView>
  );
}
