import { Pressable, StyleSheet, Text, View } from 'react-native';
import MaterialCommunityIcons from '@expo/vector-icons/MaterialCommunityIcons';
import { router } from 'expo-router';
import { StateCard } from '../../components/m3/StateCard';
import { Toggle } from '../../components/ui/Toggle';
import { Touchable } from '../../components/ui/Touchable';
import { dateKey, formatNext, formatTime } from '../alarms/model';
import { earliestNext } from '../alarms/store';
import { useTheme } from '../../theme/ThemeProvider';
import { space, type } from '../../theme/tokens';
import { skipGroupToday, toggleGroup, undoGroupSkip } from './actions';
import { formatGap, summarizeGroup } from './entries';

/**
 * A group on the Alarms page: its name, how many alarms and the gap between them, a time line that
 * shows when they ring, and the next ring. Folded, a small stack peeks out under the card;
 * unfolded, the member alarms appear below it as individual cards. "Skip next" skips every alarm
 * still due today and turns into "Skipping next" until tapped again; the cog opens the group screen.
 *
 * @param {{ group: { id: number, name: string, enabled: boolean }, members: object[],
 *   expanded: boolean, onToggleExpanded: () => void, children?: import('react').ReactNode }} props
 */
export function GroupStack({ group, members, expanded, onToggleExpanded, children }) {
  const theme = useTheme();
  const count = members.length;
  const summary = summarizeGroup(members);
  const today = dateKey(new Date());
  // A one-time alarm skipped for today is switched off, but the group is still on.
  const on = count ? members.some((a) => a.enabled || a.skipDate === today) : group.enabled;
  const next = earliestNext(members);
  const countText = `${count} ${count === 1 ? 'alarm' : 'alarms'}`;
  const skippedCount = members.filter((a) => a.skipDate === today).length;
  const stillDue = members.filter((a) => a.enabled && a.next != null && dateKey(new Date(a.next)) === today);
  // The group counts as skipped only once nothing is left to ring today, however that came about.
  const skipping = on && skippedCount > 0 && stillDue.length === 0;
  const dueToday = on && stillDue.length > 0;
  const nextText = !on ? 'Off' : next == null ? 'No upcoming rings' : formatNext(next);
  const meta = !summary
    ? 'No alarms yet'
    : summary.gapMinutes != null
      ? `${countText}  ·  every ${formatGap(summary.gapMinutes)}`
      : countText;
  const peeks = expanded ? 0 : count === 0 ? 0 : count === 1 ? 1 : 2;
  const strong = on ? theme.text : theme.textSecondary;
  const range = summary
    ? summary.first.hour * 60 + summary.first.minute === summary.last.hour * 60 + summary.last.minute
      ? formatTime(summary.first.hour, summary.first.minute)
      : `${formatTime(summary.first.hour, summary.first.minute)} – ${formatTime(summary.last.hour, summary.last.minute)}`
    : null;

  return (
    <View>
      <View style={styles.cardLayer}>
        <StateCard enabled={on}>
          <Pressable
            accessibilityRole="button"
            accessibilityLabel={`${group.name}, ${meta}, ${!on ? 'off' : `next ${nextText}`}`}
            accessibilityState={{ expanded }}
            accessibilityHint={expanded ? 'Folds the group' : 'Unfolds the group to show its alarms'}
            onPress={onToggleExpanded}
            android_ripple={{ color: `${theme.text}1F` }}
            style={styles.main}
          >
            <View style={styles.head}>
              <View
                style={[styles.badge, { backgroundColor: on ? theme.primary : theme.surfaceContainerHigh }]}
              >
                <MaterialCommunityIcons
                  name="layers-triple"
                  size={22}
                  color={on ? theme.onPrimary : theme.textSecondary}
                />
              </View>
              <View style={styles.flex}>
                <Text numberOfLines={1} style={[type.title, { color: strong }]}>
                  {group.name}
                </Text>
                {range ? (
                  <Text numberOfLines={1} style={[type.headline, { color: strong }]}>
                    {range}
                  </Text>
                ) : null}
              </View>
              <Toggle
                label={`${group.name} on or off`}
                value={on}
                onValueChange={(v) => toggleGroup(group.id, v)}
              />
            </View>

            <Text numberOfLines={1} style={[type.callout, { color: theme.textSecondary }]}>
              {meta}
            </Text>
            <View style={styles.nextRow}>
              <MaterialCommunityIcons
                name={on ? 'clock-outline' : 'bell-off-outline'}
                size={16}
                color={theme.textSecondary}
              />
              <Text style={[type.callout, styles.flex, { color: theme.textSecondary }]}>
                {next == null || !on ? nextText : `Next: ${nextText}`}
              </Text>
            </View>
          </Pressable>

          <View style={[styles.footer, { borderTopColor: theme.outlineVariant }]}>
            <View style={styles.skipSlot}>
              {skipping || dueToday ? (
                <Touchable
                  radius={18}
                  rippleColor={`${theme.primary}33`}
                  accessibilityRole="button"
                  accessibilityLabel={
                    skipping ? `Skipping next for ${group.name}. Tap to undo` : `Skip next for ${group.name}`
                  }
                  accessibilityState={{ selected: skipping }}
                  accessibilityHint={
                    skipping
                      ? 'Brings back the alarms skipped for today'
                      : 'Skips every alarm still due today'
                  }
                  onPress={() => (skipping ? undoGroupSkip(group) : skipGroupToday(group))}
                  style={[styles.skip, skipping && { backgroundColor: theme.secondaryContainer }]}
                >
                  <Text
                    style={[type.label, { color: skipping ? theme.onSecondaryContainer : theme.primary }]}
                  >
                    {skipping ? 'Skipping next' : 'Skip next'}
                  </Text>
                </Touchable>
              ) : null}
            </View>
            <Touchable
              radius={22}
              rippleColor={`${theme.primary}33`}
              accessibilityRole="button"
              accessibilityLabel={`Manage ${group.name}`}
              onPress={() => router.push(`/group/${group.id}`)}
              style={styles.icon}
            >
              <MaterialCommunityIcons name="cog-outline" size={22} color={theme.primary} />
            </Touchable>
            <Touchable
              radius={22}
              rippleColor={`${theme.onSecondaryContainer}33`}
              accessibilityRole="button"
              accessibilityLabel={expanded ? 'Fold group' : `Show ${countText}`}
              accessibilityState={{ expanded }}
              onPress={onToggleExpanded}
              style={[styles.icon, { backgroundColor: theme.secondaryContainer }]}
            >
              <MaterialCommunityIcons
                name={expanded ? 'chevron-up' : 'chevron-down'}
                size={26}
                color={theme.onSecondaryContainer}
              />
            </Touchable>
          </View>
        </StateCard>
      </View>

      {Array.from({ length: peeks }, (_, i) => (
        <View
          key={i}
          style={[
            styles.peek,
            {
              marginHorizontal: 28 + 16 * i,
              zIndex: 2 - i,
              backgroundColor: on
                ? i === 0
                  ? theme.surfaceContainerHigh
                  : theme.outlineVariant
                : theme.background,
              borderColor: on ? 'transparent' : theme.outlineVariant,
            },
          ]}
        />
      ))}

      {expanded ? (
        <View style={styles.members}>
          <View style={[styles.rail, { backgroundColor: theme.outlineVariant }]} />
          <View style={styles.memberList}>
            {children}
            {count === 0 ? (
              <Text style={[type.callout, { color: theme.textSecondary }]}>
                No alarms in this group yet. Tap the cog to add some.
              </Text>
            ) : null}
          </View>
        </View>
      ) : null}
    </View>
  );
}

const styles = StyleSheet.create({
  flex: { flex: 1 },
  cardLayer: { zIndex: 3 },
  peek: {
    height: 22,
    marginTop: -14,
    borderBottomLeftRadius: 18,
    borderBottomRightRadius: 18,
    borderWidth: 1,
    borderTopWidth: 0,
  },
  main: { paddingHorizontal: space.xl, paddingTop: space.md, paddingBottom: space.sm, gap: space.xs },
  head: { flexDirection: 'row', alignItems: 'center', gap: space.md },
  badge: { width: 44, height: 44, borderRadius: 22, alignItems: 'center', justifyContent: 'center' },
  nextRow: { flexDirection: 'row', alignItems: 'center', gap: 6 },
  footer: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: space.sm,
    marginHorizontal: space.lg,
    paddingVertical: 4,
    minHeight: 52,
    borderTopWidth: StyleSheet.hairlineWidth,
  },
  skipSlot: { flex: 1, alignItems: 'flex-start' },
  skip: {
    height: 36,
    paddingHorizontal: 10,
    borderRadius: 18,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 4,
  },
  icon: { width: 44, height: 44, borderRadius: 22, alignItems: 'center', justifyContent: 'center' },
  members: { flexDirection: 'row', marginTop: space.md, paddingLeft: space.md, gap: space.md },
  rail: { width: 3, borderRadius: 2 },
  memberList: { flex: 1, gap: space.md },
});
