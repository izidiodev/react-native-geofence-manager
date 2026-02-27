import type { GeofenceEventType } from "./GeofenceEventType";

export type GeofenceEvent = {
  geofenceId: string;
  event: GeofenceEventType;
  timestamp?: number;
  name?: string;
};
