import { useEffect, useState, useCallback } from 'react';
import {
  Text,
  View,
  StyleSheet,
  PermissionsAndroid,
  Platform,
  Alert,
  TextInput,
  TouchableOpacity,
  FlatList,
  Modal,
  SafeAreaView,
  StatusBar,
} from 'react-native';
import AsyncStorage from '@react-native-async-storage/async-storage';
import { GeofenceManager, type Region } from 'react-native-geofence-manager';

const STORAGE_KEY = '@geofences';

type StoredGeofence = Region & { selected: boolean };
type FormState = {
  id: string;
  name: string;
  city: string;
  latitude: string;
  longitude: string;
  radius: string;
};

export default function App() {
  const [geofences, setGeofences] = useState<StoredGeofence[]>([]);
  const [isMonitoring, setIsMonitoring] = useState(false);
  const [modalVisible, setModalVisible] = useState(false);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [form, setForm] = useState<FormState>({
    id: '',
    name: '',
    city: '',
    latitude: '',
    longitude: '',
    radius: '100',
  });

  const loadGeofences = useCallback(async () => {
    try {
      const data = await AsyncStorage.getItem(STORAGE_KEY);
      if (data) {
        setGeofences(JSON.parse(data));
      }
    } catch (e) {
      console.warn('Erro ao carregar geofences:', e);
    }
  }, []);

  const saveGeofences = useCallback(async (data: StoredGeofence[]) => {
    try {
      await AsyncStorage.setItem(STORAGE_KEY, JSON.stringify(data));
      setGeofences(data);
    } catch (e) {
      console.warn('Erro ao salvar geofences:', e);
    }
  }, []);

  const requestPermissions = async () => {
    if (Platform.OS !== 'android') return true;

    try {
      const fine = await PermissionsAndroid.request(
        PermissionsAndroid.PERMISSIONS.ACCESS_FINE_LOCATION
      );
      if (fine !== PermissionsAndroid.RESULTS.GRANTED) {
        Alert.alert('Erro', 'Permissão de localização necessária');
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

  useEffect(() => {
    requestPermissions();
    loadGeofences();
  }, [loadGeofences]);

  const toggleSelect = (id: string) => {
    const updated = geofences.map((g) =>
      g.id === id ? { ...g, selected: !g.selected } : g
    );
    saveGeofences(updated);
  };

  const openAddModal = () => {
    setEditingId(null);
    setForm({
      id: '',
      name: '',
      city: '',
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
      city: geofence.city,
      latitude: String(geofence.latitude),
      longitude: String(geofence.longitude),
      radius: String(geofence.radius || 100),
    });
    setModalVisible(true);
  };

  const saveGeofence = () => {
    if (
      !form.id ||
      !form.name ||
      !form.city ||
      !form.latitude ||
      !form.longitude
    ) {
      Alert.alert('Erro', 'Preencha todos os campos obrigatórios');
      return;
    }

    const newGeofence: StoredGeofence = {
      id: form.id,
      name: form.name,
      city: form.city,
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

  const deleteGeofence = (id: string) => {
    Alert.alert('Remover', `Deseja remover "${id}"?`, [
      { text: 'Cancelar', style: 'cancel' },
      {
        text: 'Remover',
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
      Alert.alert('Aviso', 'Selecione pelo menos uma geofence');
      return;
    }

    const hasPermission = await requestPermissions();
    if (!hasPermission) return;

    const regions: Region[] = selected.map(
      ({ id, name, city, latitude, longitude, radius }) => ({
        id,
        name,
        city,
        latitude,
        longitude,
        radius,
      })
    );

    GeofenceManager.start(regions, { headlessTaskTimeout: 3000 });
    setIsMonitoring(true);
    Alert.alert('Sucesso', `Monitorando ${selected.length} geofence(s)`);
  };

  const stopMonitoring = () => {
    GeofenceManager.stop();
    setIsMonitoring(false);
    Alert.alert('Parado', 'Monitoramento encerrado');
  };

  const selectedCount = geofences.filter((g) => g.selected).length;

  const renderItem = ({ item }: { item: StoredGeofence }) => (
    <TouchableOpacity
      style={[styles.card, item.selected && styles.cardSelected]}
      onPress={() => toggleSelect(item.id)}
      onLongPress={() => openEditModal(item)}
    >
      <View style={styles.cardContent}>
        <View style={styles.checkbox}>
          {item.selected && <View style={styles.checkboxInner} />}
        </View>
        <View style={styles.cardInfo}>
          <Text style={styles.cardTitle}>{item?.name}</Text>
          <Text style={styles.cardSubtitle}>
            {item?.city} • {item?.latitude?.toFixed(6)},{' '}
            {item?.longitude?.toFixed(6)} • {item?.radius}m
          </Text>
        </View>
        <TouchableOpacity
          style={styles.deleteBtn}
          onPress={() => deleteGeofence(item.id)}
        >
          <Text style={styles.deleteBtnText}>✕</Text>
        </TouchableOpacity>
      </View>
    </TouchableOpacity>
  );

  return (
    <SafeAreaView style={styles.container}>
      <StatusBar barStyle="light-content" backgroundColor="#0f0f0f" />

      <View style={styles.header}>
        <Text style={styles.title}>Geofences</Text>
        <View style={[styles.statusBadge, isMonitoring && styles.statusActive]}>
          <Text style={styles.statusText}>
            {isMonitoring ? 'ATIVO' : 'INATIVO'}
          </Text>
        </View>
      </View>

      {geofences.length === 0 ? (
        <View style={styles.empty}>
          <Text style={styles.emptyText}>Nenhuma geofence cadastrada</Text>
          <Text style={styles.emptySubtext}>
            Toque no botão + para adicionar
          </Text>
        </View>
      ) : (
        <FlatList
          data={geofences}
          keyExtractor={(item) => item.id}
          renderItem={renderItem}
          contentContainerStyle={styles.list}
        />
      )}

      <View style={styles.footer}>
        <TouchableOpacity
          style={[styles.btn, styles.btnSecondary]}
          onPress={openAddModal}
        >
          <Text style={styles.btnText}>+ Adicionar</Text>
        </TouchableOpacity>

        {isMonitoring ? (
          <TouchableOpacity
            style={[styles.btn, styles.btnDanger]}
            onPress={stopMonitoring}
          >
            <Text style={styles.btnText}>Parar</Text>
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
              {editingId ? 'Editar Geofence' : 'Nova Geofence'}
            </Text>

            <TextInput
              style={styles.input}
              placeholder="ID (identificador único)"
              placeholderTextColor="#666"
              value={form.id}
              onChangeText={(text) => setForm({ ...form, id: text })}
              editable={!editingId}
            />

            <TextInput
              style={styles.input}
              placeholder="Nome (ex: Shopping Center)"
              placeholderTextColor="#666"
              value={form.name}
              onChangeText={(text) => setForm({ ...form, name: text })}
            />

            <TextInput
              style={styles.input}
              placeholder="Cidade (ex: São Paulo)"
              placeholderTextColor="#666"
              value={form.city}
              onChangeText={(text) => setForm({ ...form, city: text })}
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
              placeholder="Raio (metros)"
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
                <Text style={styles.btnText}>Cancelar</Text>
              </TouchableOpacity>
              <TouchableOpacity
                style={[styles.btn, styles.btnPrimary]}
                onPress={saveGeofence}
              >
                <Text style={styles.btnText}>Salvar</Text>
              </TouchableOpacity>
            </View>
          </View>
        </View>
      </Modal>
    </SafeAreaView>
  );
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
