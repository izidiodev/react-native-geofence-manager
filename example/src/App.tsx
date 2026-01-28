import { useEffect, useState } from "react";
import { Alert, FlatList, Modal, PermissionsAndroid, Platform, SafeAreaView, StatusBar, StyleSheet, Text, TextInput, TouchableOpacity, View } from "react-native";
import { GeofenceManager, type Region } from 'react-native-geofence-manager';
import AsyncStorage from '@react-native-async-storage/async-storage';
import { GeofenceItem } from "./components/geofenceItem";

const STORAGE_KEY = '@geofences';
export type StoredGeofence = Region & { selected: boolean };

type FormState = {
  id: string;
  name: string;
  data: string;
  latitude: string;
  longitude: string;
  radius: string;
};

const App = () => {
  const [geofences, setGeofences] = useState<StoredGeofence[]>([]);
  const [isMonitoring, setIsMonitoring] = useState(false);
  const [modalVisible, setModalVisible] = useState(false);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [form, setForm] = useState<FormState>({
    id: '',
    name: '',
    data: '',
    latitude: '',
    longitude: '',
    radius: '100',
  });

  const checkMonitoringStatus = async () => {
    const isActive = await GeofenceManager.isActive();
    setIsMonitoring(isActive);
  }

  const requestPermissions = async () => {
    // In the future, we will implement a permission request feature on iOS.
    if (Platform.OS !== 'android') return true;

    try {
      const fine = await PermissionsAndroid.request(
        PermissionsAndroid.PERMISSIONS.ACCESS_FINE_LOCATION
      );
      if (fine !== PermissionsAndroid.RESULTS.GRANTED) {
        Alert.alert('Erro', 'Location permission required. 😒');
        return false;
      }

      if (Platform.Version >= 29) {
        await PermissionsAndroid.request(
          PermissionsAndroid.PERMISSIONS.ACCESS_BACKGROUND_LOCATION
        );
      }
      return true;
    } catch {
      return false;
    }
  };

  const loadGeofences = async () => {
    try {
      const data = await AsyncStorage.getItem(STORAGE_KEY);
      if (data) {
        setGeofences(JSON.parse(data));
      }
    } catch (e) {
      console.warn('Error loading geofences:', e);
    }
  };

  const saveGeofences = async (data: StoredGeofence[]) => {
    try {
      await AsyncStorage.setItem(STORAGE_KEY, JSON.stringify(data));
      setGeofences(data);
    } catch (e) {
      console.warn('Error saving geofences:', e);
    }
  };

  const toggleSelect = (id: string) => {
    const updated = geofences.map((g) =>
      g.id === id ? { ...g, selected: !g.selected } : g
    );
    saveGeofences(updated);
  };

  const saveGeofence = () => {
    if (
      !form.id ||
      !form.name ||
      !form.data ||
      !form.latitude ||
      !form.longitude
    ) {
      Alert.alert('Erro', 'Please fill in all required fields.');
      return;
    }

    const newGeofence: StoredGeofence = {
      id: form.id,
      name: form.name,
      data: form.data,
      latitude: parseFloat(form.latitude),
      longitude: parseFloat(form.longitude),
      radius: parseFloat(form.radius) || 100,
      selected: false,
    };

    let updated: StoredGeofence[];
    if (editingId) {
      updated = geofences.map((g) => (g.id === editingId ? newGeofence : g));
    } else {
      if (geofences.some((g) => g.id === form.id)) {
        Alert.alert('Erro', 'Já existe uma geofence com este ID');
        return;
      }
      updated = [...geofences, newGeofence];
    }

    saveGeofences(updated);
    setModalVisible(false);
  };

  const openAddModal = () => {
    setEditingId(null);
    setForm({
      id: '',
      name: '',
      data: '',
      latitude: '',
      longitude: '',
      radius: '100',
    });
    setModalVisible(true);
  };

  const openEditModal = (geofence: StoredGeofence) => {
    setEditingId(geofence.id);
    setForm({
      id: geofence.id,
      name: geofence.name,
      data: geofence.data,
      latitude: String(geofence.latitude),
      longitude: String(geofence.longitude),
      radius: String(geofence.radius || 100),
    });
    setModalVisible(true);
  };

  const deleteGeofence = (id: string) => {
    Alert.alert('Remove', `Are you sure you want to remove "${id}"?`, [
      { text: 'Cancel', style: 'cancel' },
      {
        text: 'Remove',
        style: 'destructive',
        onPress: () => {
          const updated = geofences.filter((g) => g.id !== id);
          saveGeofences(updated);
        },
      },
    ]);
  };

  const startMonitoring = async () => {
    const selected = geofences.filter((g) => g.selected);
    if (selected.length === 0) {
      Alert.alert('Warning', 'Select at least one geofence');
      return;
    }

    const hasPermission = await requestPermissions();
    if (!hasPermission) return;

    const regions: Region[] = selected.map(
      ({ id, name, data, latitude, longitude, radius }) => ({
        id,
        name,
        data,
        latitude,
        longitude,
        radius,
      })
    );

    GeofenceManager.start(regions, { headlessTaskTimeout: 3000 }).then(() => {
      setIsMonitoring(true);
      Alert.alert('Success', `Monitoring ${selected.length} geofence(s)`);
    });

  };

  const stopMonitoring = () => {
    GeofenceManager.stop().then(() => {
      setIsMonitoring(false);
      Alert.alert('Stopped', 'Monitoring stopped');
    });
  };

  useEffect(() => {
    requestPermissions();
    checkMonitoringStatus()
    loadGeofences()
  }, [])

  const selectedCount = geofences.filter((g) => g.selected).length;

  return (
    <SafeAreaView style={styles.container}>
      <StatusBar barStyle="light-content" backgroundColor="#0f0f0f" />
      <View style={styles.header}>
        <Text style={styles.title}>Geofences</Text>
        <View style={[styles.statusBadge, isMonitoring && styles.statusActive]}>
          <Text style={styles.statusText}>
            {isMonitoring ? 'ACTIVE' : 'INACTIVE'}
          </Text>
        </View>
      </View>

      {geofences.length === 0 ? (
        <View style={styles.empty}>
          <Text style={styles.emptyText}>No geofences registered. 😔</Text>
          <Text style={styles.emptySubtext}>
            Tap the + button to add
          </Text>
        </View>
      ) : (
        <FlatList
          data={geofences}
          keyExtractor={(item) => item.id}
          renderItem={({ item }) => <GeofenceItem item={item} deleteGeofence={deleteGeofence} toggleSelect={toggleSelect} openEditModal={openEditModal} />}
          contentContainerStyle={styles.list}
        />
      )}

      <View style={styles.footer}>
        <TouchableOpacity
          style={[styles.btn, styles.btnSecondary]}
          onPress={openAddModal}
        >
          <Text style={styles.btnText}>+ Add</Text>
        </TouchableOpacity>

        {isMonitoring ? (
          <TouchableOpacity
            style={[styles.btn, styles.btnDanger]}
            onPress={stopMonitoring}
          >
            <Text style={styles.btnText}>Stop</Text>
          </TouchableOpacity>
        ) : (
          <TouchableOpacity
            style={[
              styles.btn,
              styles.btnPrimary,
              selectedCount === 0 && styles.btnDisabled,
            ]}
            onPress={startMonitoring}
            disabled={selectedCount === 0}
          >
            <Text style={styles.btnText}>
              Iniciar {selectedCount > 0 ? `(${selectedCount})` : ''}
            </Text>
          </TouchableOpacity>
        )}
      </View>

      <Modal visible={modalVisible} animationType="slide" transparent>
        <View style={styles.modalOverlay}>
          <View style={styles.modal}>
            <Text style={styles.modalTitle}>
              {editingId ? 'Edit Geofence' : 'New Geofence'}
            </Text>

            <TextInput
              style={styles.input}
              placeholder="ID (unique identifier)"
              placeholderTextColor="#666"
              value={form.id}
              onChangeText={(text) => setForm({ ...form, id: text })}
              editable={!editingId}
            />

            <TextInput
              style={styles.input}
              placeholder="Name (ex: Shopping Center)"
              placeholderTextColor="#666"
              value={form.name}
              onChangeText={(text) => setForm({ ...form, name: text })}
            />

            <TextInput
              style={styles.input}
              placeholder="City (ex: São Paulo)"
              placeholderTextColor="#666"
              value={form.data}
              onChangeText={(text) => setForm({ ...form, data: text })}
            />

            <TextInput
              style={styles.input}
              placeholder="Latitude"
              placeholderTextColor="#666"
              keyboardType="numeric"
              value={form.latitude}
              onChangeText={(text) => setForm({ ...form, latitude: text })}
            />

            <TextInput
              style={styles.input}
              placeholder="Longitude"
              placeholderTextColor="#666"
              keyboardType="numeric"
              value={form.longitude}
              onChangeText={(text) => setForm({ ...form, longitude: text })}
            />

            <TextInput
              style={styles.input}
              placeholder="Radius (meters)"
              placeholderTextColor="#666"
              keyboardType="numeric"
              value={form.radius}
              onChangeText={(text) => setForm({ ...form, radius: text })}
            />

            <View style={styles.modalButtons}>
              <TouchableOpacity
                style={[styles.btn, styles.btnSecondary]}
                onPress={() => setModalVisible(false)}
              >
                <Text style={styles.btnText}>Cancel</Text>
              </TouchableOpacity>
              <TouchableOpacity
                style={[styles.btn, styles.btnPrimary]}
                onPress={saveGeofence}
              >
                <Text style={styles.btnText}>Save</Text>
              </TouchableOpacity>
            </View>
          </View>
        </View>
      </Modal>
    </SafeAreaView>
  )
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: '#0f0f0f',
  },
  header: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    padding: 20,
    paddingTop: 10,
  },
  title: {
    fontSize: 28,
    fontWeight: 'bold',
    color: '#fff',
  },
  statusBadge: {
    paddingHorizontal: 12,
    paddingVertical: 6,
    borderRadius: 20,
    backgroundColor: '#333',
  },
  statusActive: {
    backgroundColor: '#00c853',
  },
  statusText: {
    fontSize: 12,
    fontWeight: 'bold',
    color: '#fff',
  },
  list: {
    padding: 20,
    paddingTop: 0,
  },
  card: {
    backgroundColor: '#1a1a1a',
    borderRadius: 12,
    marginBottom: 12,
    borderWidth: 2,
    borderColor: '#333',
  },
  cardSelected: {
    borderColor: '#00c853',
  },
  cardContent: {
    flexDirection: 'row',
    alignItems: 'center',
    padding: 16,
  },
  checkbox: {
    width: 24,
    height: 24,
    borderRadius: 12,
    borderWidth: 2,
    borderColor: '#555',
    marginRight: 16,
    justifyContent: 'center',
    alignItems: 'center',
  },
  checkboxInner: {
    width: 12,
    height: 12,
    borderRadius: 6,
    backgroundColor: '#00c853',
  },
  cardInfo: {
    flex: 1,
  },
  cardTitle: {
    fontSize: 18,
    fontWeight: '600',
    color: '#fff',
    marginBottom: 4,
  },
  cardSubtitle: {
    fontSize: 13,
    color: '#888',
  },
  deleteBtn: {
    width: 32,
    height: 32,
    borderRadius: 16,
    backgroundColor: '#333',
    justifyContent: 'center',
    alignItems: 'center',
  },
  deleteBtnText: {
    color: '#ff5252',
    fontSize: 16,
    fontWeight: 'bold',
  },
  empty: {
    flex: 1,
    justifyContent: 'center',
    alignItems: 'center',
  },
  emptyText: {
    fontSize: 18,
    color: '#666',
    marginBottom: 8,
  },
  emptySubtext: {
    fontSize: 14,
    color: '#444',
  },
  footer: {
    flexDirection: 'row',
    padding: 20,
    gap: 12,
  },
  btn: {
    flex: 1,
    paddingVertical: 16,
    borderRadius: 12,
    alignItems: 'center',
  },
  btnPrimary: {
    backgroundColor: '#00c853',
  },
  btnSecondary: {
    backgroundColor: '#333',
  },
  btnDanger: {
    backgroundColor: '#ff5252',
  },
  btnDisabled: {
    backgroundColor: '#1a1a1a',
    opacity: 0.5,
  },
  btnText: {
    fontSize: 16,
    fontWeight: 'bold',
    color: '#fff',
  },
  modalOverlay: {
    flex: 1,
    backgroundColor: 'rgba(0,0,0,0.8)',
    justifyContent: 'flex-end',
  },
  modal: {
    backgroundColor: '#1a1a1a',
    borderTopLeftRadius: 24,
    borderTopRightRadius: 24,
    padding: 24,
  },
  modalTitle: {
    fontSize: 22,
    fontWeight: 'bold',
    color: '#fff',
    marginBottom: 20,
    textAlign: 'center',
  },
  input: {
    backgroundColor: '#0f0f0f',
    borderRadius: 12,
    padding: 16,
    fontSize: 16,
    color: '#fff',
    marginBottom: 12,
    borderWidth: 1,
    borderColor: '#333',
  },
  modalButtons: {
    flexDirection: 'row',
    gap: 12,
    marginTop: 8,
  },
});

export default App;
