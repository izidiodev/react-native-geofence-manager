# RegionManager

Singleton responsável por gerenciar o registro, remoção e persistência de geofences no Android. Atua como camada intermediária entre o `GeofenceManagerModule` e as APIs do Google Play Services.

## Responsabilidade

- Registrar geofences no Google Play Services
- Remover geofences registradas
- Persistir regiões e configurações via SharedPreferences
- Gerenciar o estado ativo/inativo do monitoramento
- Verificar permissões de localização

## Estrutura

```kotlin
object RegionManager  // Singleton
```

## Data Class: Region

```kotlin
data class Region(
    val id: String,
    val name: String,
    val data: String,
    val latitude: Double,
    val longitude: Double,
    val radius: Float = 100f
)
```

| Campo | Tipo | Padrão | Descrição |
|-------|------|--------|-----------|
| `id` | String | - | Identificador único da região |
| `name` | String | - | Nome da região |
| `data` | String | - | Dados extras (flexível) |
| `latitude` | Double | - | Latitude do centro |
| `longitude` | Double | - | Longitude do centro |
| `radius` | Float | `100f` | Raio em metros |

## Constantes

| Constante | Valor | Descrição |
|-----------|-------|-----------|
| `TAG` | `"RegionManager"` | Tag para logs |
| `PREFS_NAME` | `"GeofenceManagerPrefs"` | Nome do SharedPreferences |
| `REGIONS_KEY` | `"registered_regions"` | Chave para lista de regiões |
| `HEADLESS_TIMEOUT_KEY` | `"headless_task_timeout"` | Chave para timeout do HeadlessTask |
| `ACTIVE_KEY` | `"geofence_active"` | Chave para status ativo |

## Variáveis de Instância

| Variável | Tipo | Descrição |
|----------|------|-----------|
| `geofencingClient` | GeofencingClient? | Cliente do Play Services |
| `pendingIntent` | PendingIntent? | Intent para o GeofenceReceiver |

## Métodos Públicos

### `registerGeofences(context, regions, dwellDelay, headlessTaskTimeout)`

Registra uma lista de geofences no Google Play Services.

**Parâmetros:**

| Parâmetro | Tipo | Padrão | Descrição |
|-----------|------|--------|-----------|
| `context` | Context | - | Contexto do Android |
| `regions` | List\<Region\> | - | Lista de regiões |
| `dwellDelay` | Int | 5000 | Tempo para trigger de DWELL (ms) |
| `headlessTaskTimeout` | Int | 30000 | Timeout do HeadlessTask (ms) |

**Validações:**

| Validação | Ação | Log |
|-----------|------|-----|
| Lista vazia | Retorna sem registrar | `W: 🙂 Nenhuma região para registrar` |
| Sem permissão | Retorna sem registrar | `W: ⚠️ Permissão de localização não concedida` |

**Comportamento Anti-Duplicação:**

Este método **remove automaticamente todas as geofences existentes** antes de registrar as novas. Isso garante que chamadas múltiplas ou consecutivas a `start()` não causem duplicação de geofences.

| Cenário | Comportamento |
|---------|---------------|
| Primeira chamada | Remove (nada existente) → Registra novas |
| Chamadas subsequentes | Remove existentes → Registra novas |
| Hot reload / Refresh | Remove existentes → Registra novas |

**Gap de Monitoramento:**

Durante a troca de geofences, existe um breve período (~100ms a 2s) onde nenhuma geofence está ativa. Na prática, isso raramente causa problemas porque:

1. O intervalo é muito curto
2. Geofences monitoram áreas físicas - atravessar a borda leva tempo
3. `INITIAL_TRIGGER_ENTER` dispara se o usuário já estiver dentro após o registro

**Fluxo:**

```
registerGeofences()
    │
    ├─ Validações (lista vazia, permissão)
    │
    ├─ saveRegions() → Persiste no SharedPreferences
    │
    ├─ saveHeadlessTimeout() → Persiste timeout
    │
    ├─ Obtém GeofencingClient
    │
    ├─ removeGeofences(pendingIntent) → Remove existentes
    │   │
    │   └─ onComplete → addNewGeofences()
    │
    └─ (continua em addNewGeofences)
```

**Configuração das Geofences:**

| Configuração | Valor | Descrição |
|--------------|-------|-----------|
| `expirationDuration` | `NEVER_EXPIRE` | Não expira automaticamente |
| `transitionTypes` | ENTER \| EXIT \| DWELL | Monitora entrada, saída e permanência |
| `initialTrigger` | `INITIAL_TRIGGER_ENTER` | Dispara se já estiver dentro |

---

### `removeAllGeofences(context: Context)`

Remove todas as geofences registradas.

**Fluxo:**

```
removeAllGeofences()
    │
    ├─ Obtém GeofencingClient
    │
    └─ removeGeofences(pendingIntent)
        ├─ onSuccess
        │   ├─ clearRegions()
        │   └─ setActive(false)
        └─ onFailure → Log erro
```

---

### `isActive(context: Context): Boolean`

Verifica se o monitoramento está ativo.

**Retorno:** `true` se ativo, `false` caso contrário.

---

### `getRegionById(context: Context, id: String): Region?`

Busca uma região pelo ID.

**Retorno:** `Region` ou `null` se não encontrada.

---

### `getHeadlessTimeout(context: Context): Int`

Retorna o timeout configurado para HeadlessTask.

**Retorno:** Timeout em milissegundos (padrão: 30000).

---

### `getRegions(context: Context): List<Region>`

Retorna todas as regiões registradas.

**Retorno:** Lista de `Region` ou lista vazia.

**Formato de Persistência (JSON):**

```json
[
  {
    "id": "region_1",
    "name": "Loja Centro",
    "data": "{\"campaignId\": 123}",
    "latitude": -23.5505,
    "longitude": -46.6333,
    "radius": 100.0
  }
]
```

## Métodos Privados

### `addNewGeofences(context: Context, regions: List<Region>, dwellDelay: Int)`

Método interno que efetivamente registra as geofences no Play Services. Chamado após a remoção das geofences existentes.

**Fluxo:**

```
addNewGeofences()
    │
    ├─ Cria lista de Geofence.Builder
    │   ├─ setRequestId(region.id)
    │   ├─ setCircularRegion(lat, lng, radius)
    │   ├─ setExpirationDuration(NEVER_EXPIRE)
    │   ├─ setTransitionTypes(ENTER | EXIT | DWELL)
    │   └─ setLoiteringDelay(dwellDelay)
    │
    ├─ Cria GeofencingRequest
    │   ├─ setInitialTrigger(INITIAL_TRIGGER_ENTER)
    │   └─ addGeofences(geofenceList)
    │
    └─ addGeofences(request, pendingIntent)
        ├─ onSuccess → Log sucesso + setActive(true)
        └─ onFailure → Log erro
```

---

### `setActive(context: Context, active: Boolean)`

Define o estado ativo/inativo do monitoramento.

---

### `saveHeadlessTimeout(context: Context, timeout: Int)`

Persiste o timeout do HeadlessTask.

---

### `saveRegions(context: Context, regions: List<Region>)`

Serializa e persiste a lista de regiões em JSON.

---

### `clearRegions(context: Context)`

Remove a lista de regiões do SharedPreferences.

---

### `getPrefs(context: Context): SharedPreferences`

Retorna a instância do SharedPreferences.

---

### `getGeofencePendingIntent(context: Context): PendingIntent`

Cria ou retorna o PendingIntent para o GeofenceReceiver.

**Flags do PendingIntent:**

| Flag | Descrição |
|------|-----------|
| `FLAG_UPDATE_CURRENT` | Atualiza extras se já existir |
| `FLAG_MUTABLE` | Permite modificação (requerido para geofencing) |

---

### `hasLocationPermission(context: Context): Boolean`

Verifica se a permissão `ACCESS_FINE_LOCATION` foi concedida.

## SharedPreferences

| Chave | Tipo | Descrição |
|-------|------|-----------|
| `registered_regions` | String (JSON) | Lista de regiões serializadas |
| `headless_task_timeout` | Int | Timeout em ms |
| `geofence_active` | Boolean | Status do monitoramento |

## Dependências

| Classe/API | Uso |
|------------|-----|
| `GeofencingClient` | API do Play Services para geofencing |
| `Geofence.Builder` | Construção de geofences |
| `GeofencingRequest` | Requisição de registro |
| `PendingIntent` | Token para o BroadcastReceiver |
| `SharedPreferences` | Persistência local |
| `GeofenceReceiver` | Receptor de eventos |

## Logs

| Nível | Mensagem | Contexto |
|-------|----------|----------|
| `D` | "✅ X geofence(s) registrada(s) com sucesso" | Sucesso no registro |
| `D` | "🚫 Todas as geofences removidas" | Sucesso na remoção |
| `D` | "💾 Salvas X região(ões)" | Persistência |
| `W` | "🙂 Nenhuma região para registrar" | Lista vazia |
| `W` | "⚠️ Permissão de localização não concedida" | Sem permissão |
| `E` | "❌ Erro ao registrar: {mensagem}" | Falha no Play Services |
| `E` | "❌ Erro ao remover: {mensagem}" | Falha na remoção |
| `E` | "❌ Erro ao ler regiões: {mensagem}" | Falha no parse JSON |
| `E` | "❌ SecurityException: {mensagem}" | Exceção de segurança |

## Fluxo Completo

```
JavaScript                GeofenceManagerModule                RegionManager                    Play Services
    │                            │                                  │                                │
    ├─ start(regions) ──────────►│                                  │                                │
    │                            ├─ registerGeofences() ───────────►│                                │
    │                            │                                  ├─ saveRegions()                 │
    │                            │                                  ├─ saveHeadlessTimeout()         │
    │                            │                                  ├─ removeGeofences() ───────────►│
    │                            │                                  │◄────────── onComplete ─────────│
    │                            │                                  ├─ addNewGeofences()             │
    │                            │                                  ├─ addGeofences() ──────────────►│
    │                            │                                  │◄────────── onSuccess ──────────│
    │                            │                                  ├─ setActive(true)               │
    │◄───────── resolve() ───────│◄─────────────────────────────────│                                │
    │                            │                                  │                                │
    │                            │                                  │◄─── GeofenceEvent ─────────────│
    │                            │                                  │     (via GeofenceReceiver)     │
```

> **Nota:** O `removeGeofences()` é executado antes de `addGeofences()` para evitar duplicação de geofences em chamadas consecutivas.

## Permissões Necessárias

```xml
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
<uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
<uses-permission android:name="android.permission.ACCESS_BACKGROUND_LOCATION" />
```
