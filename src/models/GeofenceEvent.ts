import type { GeofenceEventType } from "./GeofenceEventType";

export type GeofenceEvent = {
  geofenceId: string;
  event: GeofenceEventType;
  timestamp?: number;
  name?: string;
  latitude?: number;
  longitude?: number;
  radius?: number;
};
