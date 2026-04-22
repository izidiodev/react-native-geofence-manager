import type { GeofenceEventType } from './GeofenceEventType';
import type { GeofenceTransitionConfig } from './GeofenceModel';

type GeofenceEventBase = {
  geofenceId: string;
  /** Tipo de transição disparada pelo SO. */
  event: GeofenceEventType;
  timestamp: number;
  latitude: number;
  longitude: number;
  /** Mesmo `radius` usado no registro da geofence. */
  radius: number;
};

/**
 * Só a chave que corresponde a `event` vem preenchida.
 * Se não houver config para aquela transição, o nativo não emite o evento.
 */
export type GeofenceEvent =
  | (GeofenceEventBase & { event: 'enter'; enter: GeofenceTransitionConfig })
  | (GeofenceEventBase & { event: 'dwell'; dwell: GeofenceTransitionConfig })
  | (GeofenceEventBase & { event: 'exit'; exit: GeofenceTransitionConfig });
