import { StyleSheet, Text, View } from 'react-native';
import { Button } from '../../components/m3/Button';
import { Row } from '../../components/ui/Row';
import { Section } from '../../components/ui/Section';
import { useTheme } from '../../theme/ThemeProvider';
import { space, type } from '../../theme/tokens';
import { CURRENT_VERSION, useUpdater } from './useUpdater';

const mb = (bytes) => `${(bytes / 1048576).toFixed(1)} MB`;

/** Settings section: check GitHub for a newer release and install it. Runs only when tapped. */
export function UpdateSection() {
  const theme = useTheme();
  const { status, release, progress, error, check, download, install } = useUpdater();
  const [done, total] = progress;
  const muted = { color: theme.textSecondary };

  const subtitle = {
    idle: `Version ${CURRENT_VERSION} is installed. Checks GitHub only when you tap.`,
    checking: 'Checking…',
    uptodate: `You are on the latest version (${CURRENT_VERSION}).`,
    none: 'No release has been published yet.',
    error: error,
  }[status];

  const busy = status === 'checking' || status === 'downloading';

  return (
    <Section title="Updates">
      {status === 'available' || status === 'downloading' || status === 'ready' ? (
        <View style={styles.block}>
          <Text style={[type.headline, { color: theme.text }]}>Version {release.version} is available</Text>
          <Text style={[type.callout, muted]}>
            You have {CURRENT_VERSION}. {release.sizeBytes ? `Download size ${mb(release.sizeBytes)}.` : ''}
          </Text>
          {release.notes ? (
            <Text style={[type.callout, { color: theme.text }]} numberOfLines={8}>
              {release.notes}
            </Text>
          ) : null}
          {status === 'downloading' ? (
            <Text style={[type.callout, muted]} accessibilityLiveRegion="polite">
              Downloading… {total ? `${mb(done)} of ${mb(total)}` : mb(done)}
            </Text>
          ) : null}
          <Button
            label={
              status === 'available'
                ? 'Download and install'
                : status === 'ready'
                  ? 'Install'
                  : 'Downloading…'
            }
            disabled={status === 'downloading'}
            onPress={status === 'ready' ? install : download}
            hint="Downloads the update, checks it, then asks Android to install it"
          />
        </View>
      ) : (
        <Row
          label="Check for updates"
          subtitle={subtitle}
          onPress={busy ? undefined : check}
          accessibilityHint="Looks for a newer version on GitHub"
        />
      )}
      {status === 'error' && release ? <Button label="Try again" variant="tonal" onPress={download} /> : null}
    </Section>
  );
}

const styles = StyleSheet.create({
  block: { gap: space.md },
});
