import { useEffect, useState } from 'react';
import { getFlag, setFlag } from '../../../modules/nudge-native';
import { ErrorState, LoadingState } from '../../components/m3/ScreenStates';
import { WelcomeScreen } from '../welcome/WelcomeScreen';
import { firstMissing } from './definitions';
import { PermissionStep } from './PermissionStep';
import { usePermissions } from './usePermissions';

const WELCOMED = 'welcomed';
const SETUP_DONE = 'permissionsSetupDone';
// Some phones (Xiaomi, others) keep their own battery setting that Android's check cannot see.
const BATTERY_ACK = 'batteryAcknowledged';

function readWelcomed() {
  try {
    return { welcomed: getFlag(WELCOMED), error: null };
  } catch (e) {
    return { welcomed: false, error: e instanceof Error ? e.message : String(e) };
  }
}

/**
 * Renders the app only when everything is granted. Never falls through: if the status check
 * fails it shows an error, and any missing permission shows a blocking screen.
 */
export function PermissionGate({ children }) {
  const { status, error, refresh, grant } = usePermissions();
  const [welcome, setWelcome] = useState(readWelcomed);

  const [batteryAck, setBatteryAck] = useState(() => {
    try {
      return getFlag(BATTERY_ACK);
    } catch {
      return false;
    }
  });
  const effective = status
    ? { ...status, batteryOptimization: status.batteryOptimization || batteryAck }
    : null;

  const missing = firstMissing(effective);
  const allGranted = effective != null && missing == null;

  // Remember that setup finished once, so later losses show the stronger "blocked" wording.
  useEffect(() => {
    if (allGranted) setFlag(SETUP_DONE, true);
  }, [allGranted]);

  const failure = error ?? welcome.error;
  if (failure || !status) {
    if (!failure) return <LoadingState label="Checking permissions" />;
    return (
      <ErrorState
        title="Nudge can't check permissions"
        message={failure}
        onRetry={() => {
          setWelcome(readWelcomed());
          refresh();
        }}
      />
    );
  }

  if (!welcome.welcomed) {
    return (
      <WelcomeScreen
        onStart={() => {
          setFlag(WELCOMED, true);
          setWelcome({ welcomed: true, error: null });
        }}
      />
    );
  }

  if (missing)
    return (
      <PermissionStep
        permission={missing}
        status={effective}
        onAcknowledge={
          missing.key === 'batteryOptimization'
            ? () => {
                setFlag(BATTERY_ACK, true);
                setBatteryAck(true);
              }
            : undefined
        }
        variant={getFlag(SETUP_DONE) ? 'blocked' : 'setup'}
        onGrant={() => grant(missing.key)}
      />
    );
  return children;
}
