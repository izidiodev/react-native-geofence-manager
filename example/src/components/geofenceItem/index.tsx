import { StyleSheet, Text, TouchableOpacity, View } from "react-native"
import type { StoredGeofence } from "../../App"

interface GeofenceItemProps {
  item: StoredGeofence;
  deleteGeofence: (id: string) => void;
  toggleSelect: (id: string) => void;
  openEditModal: (item: StoredGeofence) => void;
}

export const GeofenceItem = ({ item, deleteGeofence, toggleSelect, openEditModal }: GeofenceItemProps) => {
  return (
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
            {item?.data} • {item?.latitude?.toFixed(6)},{' '}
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
  )
}

const styles = StyleSheet.create({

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
  }
});
