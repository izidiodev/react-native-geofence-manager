/**
 * Android permission and user-facing message constants for geofence.
 */

export const ANDROID_POST_NOTIFICATIONS =
  'android.permission.POST_NOTIFICATIONS';

export const PERMISSION_MESSAGES = {
  locationRequired: {
    title: 'Permission required',
    message: 'Location is required for geofence monitoring.',
  },
  backgroundLocation: {
    title: 'Background location',
    message:
      'For geofences when the app is closed, grant "Allow all the time" when prompted.',
  },
} as const;
