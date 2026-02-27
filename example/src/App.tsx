import { useEffect } from 'react';
import { Text, View, StyleSheet } from 'react-native';
import {  } from 'react-native-geofence-manager';

export default function App() {

  const geofences = [
    {
      id: '1',
      name: 'Posto trevo',
      latitude: -10.996016,
      longitude: -44.508953,
      radius: 500,
    },
    {
      id: '1',
      name: 'Posto São Marcos',
      latitude: -11.010147,
      longitude: -44.509482,
      radius: 500,
    }
  ]

  useEffect(() => {

  }, []);

  return (
    <View style={styles.container}>
      <Text style={styles.text}>react-native-geofence-manager</Text>
      <Text style={styles.subtext}>Example app</Text>
    </View>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
    justifyContent: 'center',
    alignItems: 'center',
    backgroundColor: '#0f0f0f',
  },
  text: {
    fontSize: 20,
    color: '#fff',
    marginBottom: 8,
  },
  subtext: {
    fontSize: 14,
    color: '#888',
  },
});
