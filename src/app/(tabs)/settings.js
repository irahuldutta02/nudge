import { useState } from 'react';
import { Alert, Image, Linking, ScrollView, StyleSheet, Text, View } from 'react-native';
import Constants from 'expo-constants';
import MaterialCommunityIcons from '@expo/vector-icons/MaterialCommunityIcons';
import { Card } from '../../components/m3/Card';
import { TabScreen } from '../../components/m3/TabScreen';
import { Chip } from '../../components/ui/Chip';
import { SettingsGroup, SettingsItem } from '../../components/ui/SettingsGroup';
import {
  getDeviceInfo,
  getIntSetting,
  scheduleTestAlarm,
  setIntSetting,
} from '../../../modules/nudge-native';
import { reportError } from '../../features/alarms/actions';
import { SNOOZE_OPTIONS } from '../../features/alarms/model';
import { runExport, runImport } from '../../features/backup/actions';
import { PERMISSIONS, grantedCount } from '../../features/permissions/definitions';
import { usePermissions } from '../../features/permissions/usePermissions';
import { tipsFor } from '../../features/settings/oemTips';
import { UpdateSection } from '../../features/updates/UpdateSection';
import { useTheme, useThemeSettings } from '../../theme/ThemeProvider';
import { MODES, THEMES } from '../../theme/themes';
import { Touchable } from '../../components/ui/Touchable';
import { space, type } from '../../theme/tokens';

const SILENCE_OPTIONS = [1, 5, 10, 15, 30];
const REPO_URL = 'https://github.com/irahuldutta02/nudge';
const AUTHOR_URL = 'https://rahuldutta.in';

const openLink = (url) => Linking.openURL(url).catch((e) => reportError(e, 'Could not open the link'));
const PERMISSION_ICONS = {
  notifications: 'bell-outline',
  exactAlarms: 'alarm-check',
  fullScreenIntent: 'cellphone-lock',
  batteryOptimization: 'battery-heart-variant',
};

function readDevice() {
  try {
    return getDeviceInfo();
  } catch {
    return { manufacturer: '', model: '' };
  }
}

export default function SettingsScreen() {
  const theme = useTheme();
  const { themeId, mode, setThemeId, setMode } = useThemeSettings();
  const { status, grant } = usePermissions();
  const [snooze, setSnooze] = useState(() => getIntSetting('default_snooze', 10));
  const [silence, setSilence] = useState(() => getIntSetting('auto_silence', 5));
  const [tipsOpen, setTipsOpen] = useState(false);
  const [device] = useState(readDevice);
  const tips = tipsFor(device.manufacturer);

  const granted = grantedCount(status);
  const allOn = status != null && granted === PERMISSIONS.length;
  const off = PERMISSIONS.length - granted;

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
        <Card
          borderRadius={28}
          style={{ backgroundColor: allOn ? theme.primaryContainer : theme.surfaceContainerHigh }}
          contentStyle={styles.hero}
        >
          <View
            style={[
              styles.heroIcon,
              { backgroundColor: allOn ? `${theme.onPrimaryContainer}1F` : theme.surfaceContainer },
            ]}
          >
            <MaterialCommunityIcons
              name={allOn ? 'shield-check' : 'shield-alert'}
              size={28}
              color={allOn ? theme.onPrimaryContainer : theme.error}
            />
          </View>
          <View style={styles.flex}>
            <Text style={[type.title, { color: allOn ? theme.onPrimaryContainer : theme.text }]}>
              {status == null ? 'Checking…' : allOn ? 'Alarms are ready' : 'Alarms may not ring'}
            </Text>
            <Text style={[type.callout, { color: allOn ? theme.onPrimaryContainer : theme.textSecondary }]}>
              {status == null
                ? 'Looking at permissions'
                : allOn
                  ? `All ${PERMISSIONS.length} permissions are on`
                  : `${off} of ${PERMISSIONS.length} permissions ${off === 1 ? 'is' : 'are'} off. Tap one below to fix it.`}
            </Text>
          </View>
        </Card>

        <SettingsGroup title="Permissions">
          {PERMISSIONS.map((p) => {
            const ok = status?.[p.key] === true;
            return (
              <SettingsItem
                key={p.key}
                icon={PERMISSION_ICONS[p.key] ?? 'check'}
                title={p.title}
                subtitle={ok ? 'On' : p.action}
                tone={ok ? 'default' : 'danger'}
                onPress={ok || status == null ? undefined : () => grant(p.key)}
                trailing={
                  status == null ? null : (
                    <MaterialCommunityIcons
                      name={ok ? 'check-circle' : 'alert-circle-outline'}
                      size={24}
                      color={ok ? theme.success : theme.error}
                    />
                  )
                }
              />
            );
          })}
        </SettingsGroup>

        <SettingsGroup title="Appearance">
          <SettingsItem
            icon="palette-outline"
            title="Theme"
            subtitle={THEMES.find((t) => t.id === themeId)?.name}
          >
            <View style={styles.swatches}>
              {THEMES.map((t) => {
                const picked = t.id === themeId;
                return (
                  <Touchable
                    key={t.id}
                    radius={22}
                    rippleColor={`${theme.text}1F`}
                    accessibilityRole="button"
                    accessibilityLabel={`${t.name} theme`}
                    accessibilityState={{ selected: picked }}
                    onPress={() => setThemeId(t.id)}
                    style={[styles.swatch, { borderColor: picked ? theme.primary : theme.outlineVariant }]}
                  >
                    <View style={[styles.swatchDot, { backgroundColor: t.swatch }]}>
                      {picked ? <MaterialCommunityIcons name="check" size={18} color="#000000" /> : null}
                    </View>
                  </Touchable>
                );
              })}
            </View>
          </SettingsItem>
          <SettingsItem icon="theme-light-dark" title="Mode" subtitle="Light, dark or follow the system">
            <View style={styles.chips}>
              {MODES.map((m) => (
                <Chip key={m.id} label={m.name} selected={mode === m.id} onPress={() => setMode(m.id)} />
              ))}
            </View>
          </SettingsItem>
        </SettingsGroup>

        <SettingsGroup
          title="Alarm defaults"
          footer="An alarm nobody answers stops by itself and leaves a “Missed alarm” notification."
        >
          <SettingsItem icon="alarm-snooze" title="Snooze for new alarms" subtitle="How long a snooze lasts">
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
          </SettingsItem>
          <SettingsItem icon="timer-off-outline" title="Stop ringing after" subtitle="When nobody answers">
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
          </SettingsItem>
        </SettingsGroup>

        <SettingsGroup
          title="Backup"
          footer="Backups are plain JSON files you save and open with the system file picker. Nothing leaves your phone unless you move the file."
        >
          <SettingsItem
            icon="export-variant"
            title="Export backup"
            subtitle="Save all alarms and groups to a file"
            onPress={runExport}
          />
          <SettingsItem
            icon="import"
            title="Import backup"
            subtitle="Replace or merge from a file"
            onPress={runImport}
          />
        </SettingsGroup>

        <SettingsGroup title="Help">
          <SettingsItem
            icon="play-circle-outline"
            title="Ring a test alarm"
            subtitle="Rings in 10 seconds"
            onPress={test}
          />
          <SettingsItem
            icon="lifebuoy"
            title={tips.title}
            subtitle={tipsOpen ? 'Steps to keep alarms on time' : 'Tap to see steps'}
            onPress={() => setTipsOpen((o) => !o)}
            trailing={
              <MaterialCommunityIcons
                name={tipsOpen ? 'chevron-up' : 'chevron-down'}
                size={24}
                color={theme.textSecondary}
              />
            }
          >
            {tipsOpen
              ? tips.steps.map((s, i) => (
                  <Text key={i} style={[type.callout, { color: theme.text }]}>
                    {`${i + 1}.  ${s}`}
                  </Text>
                ))
              : null}
          </SettingsItem>
          {tipsOpen
            ? PERMISSIONS.filter((p) => p.key === 'batteryOptimization').map((p) => (
                <SettingsItem
                  key={p.key}
                  icon="battery-heart-variant"
                  title="Open battery settings"
                  onPress={() => grant(p.key)}
                  hint="Opens the system battery page for Nudge"
                />
              ))
            : null}
        </SettingsGroup>

        <UpdateSection />

        <SettingsGroup title="About">
          <View style={styles.about}>
            <Image source={require('../../../assets/icon.png')} style={styles.appIcon} />
            <Text style={[type.title, { color: theme.text }]}>Nudge</Text>
            <Text style={[type.callout, { color: theme.textSecondary }]}>
              Version {Constants.expoConfig?.version ?? ''}
            </Text>
          </View>
          <SettingsItem
            icon="account-outline"
            title="Made by"
            subtitle="Rahul Dutta · rahuldutta.in"
            hint="Opens the author's website in your browser"
            onPress={() => openLink(AUTHOR_URL)}
            trailing={<MaterialCommunityIcons name="open-in-new" size={22} color={theme.textSecondary} />}
          />
          <SettingsItem
            icon="github"
            title="View on GitHub"
            subtitle="irahuldutta02/nudge"
            hint="Opens the project page in your browser"
            onPress={() => openLink(REPO_URL)}
            trailing={<MaterialCommunityIcons name="open-in-new" size={22} color={theme.textSecondary} />}
          />
        </SettingsGroup>
      </ScrollView>
    </TabScreen>
  );
}

const styles = StyleSheet.create({
  flex: { flex: 1 },
  content: { paddingHorizontal: space.lg, gap: space.xl, paddingBottom: 32 },
  hero: { minHeight: 112, padding: space.xl, flexDirection: 'row', alignItems: 'center', gap: space.lg },
  heroIcon: { width: 52, height: 52, borderRadius: 26, alignItems: 'center', justifyContent: 'center' },
  chips: { flexDirection: 'row', flexWrap: 'wrap', gap: space.sm },
  swatches: { flexDirection: 'row', flexWrap: 'wrap', gap: space.sm },
  swatch: {
    width: 44,
    height: 44,
    borderRadius: 22,
    borderWidth: 2,
    alignItems: 'center',
    justifyContent: 'center',
  },
  swatchDot: { width: 30, height: 30, borderRadius: 15, alignItems: 'center', justifyContent: 'center' },
  about: { alignItems: 'center', gap: 4, paddingVertical: space.xl },
  appIcon: { width: 72, height: 72, borderRadius: 18, marginBottom: space.sm },
});
