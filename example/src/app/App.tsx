import { Text, View, StyleSheet, TouchableOpacity } from 'react-native';
import { useGeofencePermissions, useGeofenceSetup } from '../useCases';
import { exampleGeofences } from '../data/exampleGeofences';

export default function App() {
  const { granted, request } = useGeofencePermissions();
  useGeofenceSetup(exampleGeofences, granted === true);

  if (granted === false) {
    return (
      <View style={styles.container}>
        <Text style={styles.text}>Permissions required</Text>
        <Text style={styles.subtext}>
          Location (and background on Android 10+) is needed for geofences.
        </Text>
        <TouchableOpacity style={styles.button} onPress={request}>
          <Text style={styles.buttonText}>Request again</Text>
        </TouchableOpacity>
      </View>
    );
  }

  return (
    <View style={styles.container}>
      <Text style={styles.text}>react-native-geofence-manager</Text>
      <Text style={styles.subtext}>
        {granted === true
          ? 'Example app – geofences active'
          : 'Requesting permissions...'}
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
