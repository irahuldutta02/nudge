import { Pressable, StyleSheet, Text, View } from 'react-native';
import { router } from 'expo-router';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import MaterialCommunityIcons from '@expo/vector-icons/MaterialCommunityIcons';
import { useTheme } from '../../theme/ThemeProvider';
import { type } from '../../theme/tokens';

const ICONS = {
  index: ['alarm', 'alarm'],
  groups: ['layers-outline', 'layers'],
  settings: ['cog-outline', 'cog'],
};

/** Material 3 navigation bar: tonal container, 64x32 active indicator, icon over label. */
export function NavigationBar({ state, descriptors }) {
  const theme = useTheme();
  const insets = useSafeAreaInsets();
  return (
    <View
      style={[
        styles.bar,
        { backgroundColor: theme.surfaceContainer, paddingBottom: insets.bottom, height: 80 + insets.bottom },
      ]}
    >
      {state.routes.map((route, index) => {
        const focused = state.index === index;
        const label = descriptors[route.key].options.title ?? route.name;
        const [off, on] = ICONS[route.name] ?? ['circle-outline', 'circle'];
        return (
          <Pressable
            key={route.key}
            accessibilityRole="tab"
            accessibilityLabel={label}
            accessibilityState={{ selected: focused }}
            onPress={() => {
              if (!focused) router.navigate(route.name === 'index' ? '/' : `/${route.name}`);
            }}
            style={styles.item}
          >
            {({ pressed }) => (
              <>
                <View
                  style={[
                    styles.indicator,
                    focused && { backgroundColor: theme.secondaryContainer },
                    pressed && !focused && { backgroundColor: `${theme.text}1F` },
                  ]}
                >
                  <MaterialCommunityIcons
                    name={focused ? on : off}
                    size={24}
                    color={focused ? theme.onSecondaryContainer : theme.textSecondary}
                  />
                </View>
                <Text
                  numberOfLines={1}
                  style={[type.caption, { color: focused ? theme.text : theme.textSecondary }]}
                >
                  {label}
                </Text>
              </>
            )}
          </Pressable>
        );
      })}
    </View>
  );
}

const styles = StyleSheet.create({
  bar: { position: 'absolute', left: 0, right: 0, bottom: 0, flexDirection: 'row', paddingTop: 12 },
  item: { flex: 1, alignItems: 'center', gap: 4 },
  indicator: {
    width: 64,
    height: 32,
    borderRadius: 16,
    overflow: 'hidden',
    alignItems: 'center',
    justifyContent: 'center',
  },
});
