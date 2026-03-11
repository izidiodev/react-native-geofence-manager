import { useEffect, useState } from 'react';
import {
  Text,
  View,
  StyleSheet,
  Platform,
  PermissionsAndroid,
  TouchableOpacity,
  Alert,
} from 'react-native';
import {
  addGeofences,
  addGeofenceEventListener,
} from 'react-native-geofence-manager';
import {
  notifyGeofenceEvent,
  ensureGeofenceChannel,
} from './notifications';
import { log, warn } from './logger';

const POST_NOTIFICATIONS = 'android.permission.POST_NOTIFICATIONS';

async function requestGeofencePermissions(): Promise<boolean> {
  if (Platform.OS !== 'android') return true;
  const apiLevel = Number(Platform.Version) || 0;
  try {
    const granted = await PermissionsAndroid.requestMultiple([
      PermissionsAndroid.PERMISSIONS.ACCESS_FINE_LOCATION,
      PermissionsAndroid.PERMISSIONS.ACCESS_COARSE_LOCATION,
    ]);
    const fine =
      granted[PermissionsAndroid.PERMISSIONS.ACCESS_FINE_LOCATION] ===
      PermissionsAndroid.RESULTS.GRANTED;
    const coarse =
      granted[PermissionsAndroid.PERMISSIONS.ACCESS_COARSE_LOCATION] ===
      PermissionsAndroid.RESULTS.GRANTED;
    if (!fine && !coarse) {
      Alert.alert(
        'Permissão necessária',
        'A localização é necessária para o monitoramento de geofences.'
      );
      return false;
    }
    if (apiLevel >= 33) {
      await PermissionsAndroid.request(POST_NOTIFICATIONS);
    }
    if (apiLevel >= 29) {
      const bg = await PermissionsAndroid.request(
        PermissionsAndroid.PERMISSIONS.ACCESS_BACKGROUND_LOCATION
      );
      if (bg !== PermissionsAndroid.RESULTS.GRANTED) {
        Alert.alert(
          'Permissão em segundo plano',
          'Para geofences com o app fechado, conceda "Permitir o tempo todo" quando solicitado.'
        );
      }
    }
    return true;
  } catch (e) {
    console.warn('Permissões:', e);
    return false;
  }
}

export default function App() {
  const [permissionsOk, setPermissionsOk] = useState<boolean | null>(null);

  const geofences = [
    {
      id: '1',
      name: 'Posto trevo',
      latitude: -10.996016,
      longitude: -44.508953,
      radius: 100,
    },
    {
      id: '2',
      name: 'Posto São Marcos',
      latitude: -11.010147,
      longitude: -44.509482,
      radius: 100,
    },
  ];

  const requestPermissions = async () => {
    const ok = await requestGeofencePermissions();
    setPermissionsOk(ok);
  };

  useEffect(() => {
    if (permissionsOk !== true) return;
    let cancelled = false;
    (async () => {
      try {
        await ensureGeofenceChannel();
        if (cancelled) return;
        addGeofences(geofences);
      } catch (e) {
        console.warn('Setup geofences:', e);
      }
    })();
    const subscription = addGeofenceEventListener((event) => {
      log('App listener: evento recebido da lib', event?.geofenceId, event?.event);
      notifyGeofenceEvent(event).catch((err) => {
        warn('App listener: falha ao exibir notificação', err);
      });
    });
    return () => {
      cancelled = true;
      subscription();
    };
  }, [permissionsOk]);

  useEffect(() => {
    requestPermissions();
  }, []);

  if (permissionsOk === false) {
    return (
      <View style={styles.container}>
        <Text style={styles.text}>Permissões necessárias</Text>
        <Text style={styles.subtext}>
          Localização (e em segundo plano no Android 10+) para geofences.
        </Text>
        <TouchableOpacity style={styles.button} onPress={requestPermissions}>
          <Text style={styles.buttonText}>Solicitar novamente</Text>
        </TouchableOpacity>
      </View>
    );
  }

  return (
    <View style={styles.container}>
      <Text style={styles.text}>react-native-geofence-manager</Text>
      <Text style={styles.subtext}>
        {permissionsOk === true
          ? 'Example app – geofences ativas'
          : 'Solicitando permissões...'}
      </Text>
    </View>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
    justifyContent: 'center',
    alignItems: 'center',
    backgroundColor: '#0f0f0f',
    padding: 24,
  },
  text: {
    fontSize: 20,
    color: '#fff',
    marginBottom: 8,
    textAlign: 'center',
  },
  subtext: {
    fontSize: 14,
    color: '#888',
    textAlign: 'center',
    marginBottom: 24,
  },
  button: {
    backgroundColor: '#333',
    paddingHorizontal: 24,
    paddingVertical: 12,
    borderRadius: 8,
  },
  buttonText: {
    color: '#fff',
    fontSize: 16,
  },
});
