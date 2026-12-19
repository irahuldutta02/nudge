import { useState } from 'react';
import { StyleSheet, Text, TextInput, View } from 'react-native';
import { useTheme } from '../../theme/ThemeProvider';
import { type } from '../../theme/tokens';

/** Material 3 filled text field: tonal container, small label, and an indicator that turns primary on focus. */
export function TextField({ accessibilityLabel, style, ...props }) {
  const theme = useTheme();
  const [focused, setFocused] = useState(false);
  return (
    <View
      style={[
        styles.field,
        {
          backgroundColor: theme.surfaceContainerHigh,
          borderBottomColor: focused ? theme.primary : theme.outline,
        },
        focused && styles.focused,
      ]}
    >
      <Text style={[type.footnote, { color: focused ? theme.primary : theme.textSecondary }]}>
        {accessibilityLabel}
      </Text>
      <TextInput
        accessibilityLabel={accessibilityLabel}
        placeholderTextColor={theme.textSecondary}
        selectionColor={theme.primary}
        cursorColor={theme.primary}
        onFocus={() => setFocused(true)}
        onBlur={() => setFocused(false)}
        style={[type.body, styles.input, { color: theme.text }, style]}
        {...props}
      />
    </View>
  );
}

const styles = StyleSheet.create({
  field: {
    borderTopLeftRadius: 8,
    borderTopRightRadius: 8,
    borderBottomWidth: 1,
    paddingHorizontal: 16,
    paddingTop: 8,
  },
  focused: { borderBottomWidth: 2 },
  input: { minHeight: 36, paddingVertical: 4, paddingHorizontal: 0 },
});
