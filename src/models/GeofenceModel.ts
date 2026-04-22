/** Metadados por tipo de transição (sem raio — o círculo usa `radius` da geofence). */
export interface GeofenceTransitionConfig {
  id: string;
  title: string;
  description: string;
}

export interface GeofenceModel {
  id: string;
  latitude: number;
  longitude: number;
  /** Raio em metros do círculo registrado no SO. */
  radius: number;
  /** Pelo menos uma das três deve ser informada ao registrar. */
  enter?: GeofenceTransitionConfig;
  dwell?: GeofenceTransitionConfig;
  exit?: GeofenceTransitionConfig;
}
