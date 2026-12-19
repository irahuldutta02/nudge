import { useState } from 'react';
import { Alert, Image, ScrollView, StyleSheet, Text, View } from 'react-native';
import Constants from 'expo-constants';
import MaterialCommunityIcons from '@expo/vector-icons/MaterialCommunityIcons';
import { Button } from '../../components/m3/Button';
import { TabScreen } from '../../components/m3/TabScreen';
import { Chip } from '../../components/ui/Chip';
import { Row } from '../../components/ui/Row';
import { Section } from '../../components/ui/Section';
import {
  getDeviceInfo,
  getIntSetting,
  scheduleTestAlarm,
  setIntSetting,
} from '../../../modules/nudge-native';
import { reportError } from '../../features/alarms/actions';
import { SNOOZE_OPTIONS } from '../../features/alarms/model';
import { runExport, runImport } from '../../features/backup/actions';
import { PERMISSIONS } from '../../features/permissions/definitions';
import { UpdateSection } from '../../features/updates/UpdateSection';
import { usePermissions } from '../../features/permissions/usePermissions';
import { tipsFor } from '../../features/settings/oemTips';
import { useTheme } from '../../theme/ThemeProvider';
import { space, type } from '../../theme/tokens';

const SILENCE_OPTIONS = [1, 5, 10, 15, 30];

function readDevice() {
  try {
    return getDeviceInfo();
  } catch {
    return { manufacturer: '', model: '' };
  }
}

export default function SettingsScreen() {
  const theme = useTheme();
  const { status, grant } = usePermissions();
  const [snooze, setSnooze] = useState(() => getIntSetting('default_snooze', 10));
  const [silence, setSilence] = useState(() => getIntSetting('auto_silence', 5));
  const [device] = useState(readDevice);
  const tips = tipsFor(device.manufacturer);

  const test = async () => {
    try {
      await scheduleTestAlarm(10);
      Alert.alert(
        'Test alarm set',
        'It rings in 10 seconds. Lock the phone or close the app to see how a real alarm behaves.',
      );
    } catch (e) {
      reportError(e);
    }
  };

  return (
    <TabScreen title="Settings">
      <ScrollView contentContainerStyle={styles.content}>
        <Section title="Permissions">
          {PERMISSIONS.map((p) => {
            const ok = status?.[p.key] === true;
            return (
              <View
                key={p.key}
                style={styles.row}
                accessible
                accessibilityLabel={`${p.title}: ${ok ? 'on' : 'off'}`}
              >
                <Text style={[type.body, { color: theme.text }]}>{p.title}</Text>
                <Text style={[type.callout, { color: ok ? theme.success : theme.error }]}>
                  {ok ? 'On' : 'Off'}
                </Text>
              </View>
            );
          })}
          {status && PERMISSIONS.some((p) => !status[p.key]) ? (
            <Text style={[type.footnote, { color: theme.error }]}>
              A permission is off, so alarms may not ring. Reopen the app to fix it.
            </Text>
          ) : null}
        </Section>

        <Section title="New alarm default snooze">
          <View style={styles.chips}>
            {SNOOZE_OPTIONS.map((m) => (
              <Chip
                key={m}
                label={m === 0 ? 'Off' : `${m} min`}
                selected={snooze === m}
                onPress={() => {
                  setSnooze(m);
                  setIntSetting('default_snooze', m);
                }}
              />
            ))}
          </View>
        </Section>

        <Section
          title="Stop ringing after"
          footer="An alarm nobody answers stops by itself and leaves a “Missed alarm” notification."
        >
          <View style={styles.chips}>
            {SILENCE_OPTIONS.map((m) => (
              <Chip
                key={m}
                label={`${m} min`}
                selected={silence === m}
                onPress={() => {
                  setSilence(m);
                  setIntSetting('auto_silence', m);
                }}
              />
            ))}
          </View>
        </Section>

        <Section
          title="Backup"
          footer="Backups are plain JSON files you save and open with the system file picker. Nothing leaves your phone unless you move the file."
        >
          <Row label="Export backup" subtitle="Save all alarms and groups to a file" onPress={runExport} />
          <Row label="Import backup" subtitle="Replace or merge from a file" onPress={runImport} />
        </Section>

        <Section title="Try it">
          <Button label="Ring a test alarm in 10 seconds" variant="tonal" onPress={test} />
        </Section>

        <Section title={tips.title}>
          {tips.steps.map((s, i) => (
            <Text key={i} style={[type.callout, { color: theme.text }]}>
              {`${i + 1}.  ${s}`}
            </Text>
          ))}
          {PERMISSIONS.filter((p) => p.key === 'batteryOptimization').map((p) => (
            <Row
              key={p.key}
              label="Open battery settings"
              onPress={() => grant(p.key)}
              accessibilityHint="Opens the system battery page for Nudge"
            />
          ))}
        </Section>

        <UpdateSection />

        <Section title="About">
          <View style={styles.appRow}>
            <Image source={require('../../../assets/icon.png')} style={styles.appIcon} />
            <View style={styles.flex}>
              <Text style={[type.headline, { color: theme.text }]}>Nudge</Text>
              <Text style={[type.callout, { color: theme.textSecondary }]}>
                Version {Constants.expoConfig?.version ?? ''}
              </Text>
            </View>
          </View>
          <View style={[styles.divider, { backgroundColor: theme.outlineVariant }]} />
          {PRIVACY.map((item) => (
            <View key={item.icon} style={styles.factRow}>
              <MaterialCommunityIcons name={item.icon} size={24} color={theme.primary} />
              <View style={styles.flex}>
                <Text style={[type.body, { color: theme.text }]}>{item.title}</Text>
                <Text style={[type.callout, { color: theme.textSecondary }]}>{item.detail}</Text>
              </View>
            </View>
          ))}
        </Section>
      </ScrollView>
    </TabScreen>
  );
}

const PRIVACY = [
  {
    icon: 'wifi-off',
    title: 'Offline by default',
    detail: 'Nudge only goes online when you tap Check for updates.',
  },
  { icon: 'account-off-outline', title: 'No account', detail: 'Nothing to sign up for or sign in to.' },
  { icon: 'chart-line-variant', title: 'No analytics', detail: 'No tracking or usage data is collected.' },
];

const styles = StyleSheet.create({
  flex: { flex: 1 },
  appRow: { flexDirection: 'row', alignItems: 'center', gap: space.lg },
  appIcon: { width: 56, height: 56, borderRadius: 14 },
  divider: { height: StyleSheet.hairlineWidth, marginVertical: space.xs },
  factRow: { flexDirection: 'row', alignItems: 'center', gap: space.lg },
  content: { paddingHorizontal: space.lg, gap: space.xl, paddingBottom: 32 },
  row: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    gap: space.md,
    minHeight: 36,
  },
  chips: { flexDirection: 'row', flexWrap: 'wrap', gap: space.sm },
});
