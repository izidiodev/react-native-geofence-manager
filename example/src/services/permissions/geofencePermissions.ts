import { Platform, PermissionsAndroid, Alert } from 'react-native';
import { ANDROID_POST_NOTIFICATIONS, PERMISSION_MESSAGES } from './constants';
import { logger } from '../../shared/logger';

/**
 * Requests all permissions needed for geofence monitoring on Android.
 * No-op on iOS (returns true); on Android requests location, optional background, and notifications (API 33+).
 */
export async function requestGeofencePermissions(): Promise<boolean> {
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
        PERMISSION_MESSAGES.locationRequired.title,
        PERMISSION_MESSAGES.locationRequired.message
      );
      return false;
    }
    if (apiLevel >= 33) {
      await PermissionsAndroid.request(ANDROID_POST_NOTIFICATIONS);
    }
    if (apiLevel >= 29) {
      const bg = await PermissionsAndroid.request(
        PermissionsAndroid.PERMISSIONS.ACCESS_BACKGROUND_LOCATION
      );
      if (bg !== PermissionsAndroid.RESULTS.GRANTED) {
        Alert.alert(
          PERMISSION_MESSAGES.backgroundLocation.title,
          PERMISSION_MESSAGES.backgroundLocation.message
        );
      }
    }
    return true;
  } catch (e) {
    logger.warn('Permissions request failed', e);
    return false;
  }
}
