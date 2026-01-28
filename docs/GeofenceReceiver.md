# GeofenceReceiver

BroadcastReceiver responsável por receber eventos de geofencing do sistema Android e encaminhá-los para o JavaScript.

## Responsabilidade

- Receber broadcasts de transição de geofence do Google Play Services
- Identificar o tipo de transição (entrada, saída, permanência)
- Enviar eventos para o JavaScript via EventEmitter (foreground) ou HeadlessTask (background)
- Buscar dados completos da região no `RegionManager`

## Herança

```
BroadcastReceiver (Android)
    └── GeofenceReceiver
```

## Constantes e Variáveis Estáticas

| Nome | Tipo | Valor | Descrição |
|------|------|-------|-----------|
| `TAG` | String | `"GeofenceReceiver"` | Tag para logs |
| `HEADLESS_TASK_NAME` | String | `"GeofenceHeadlessTask"` | Nome da task registrada no JS |
| `reactContext` | ReactContext? | `null` | Referência ao contexto React (volátil) |

### Anotação `@Volatile`

A variável `reactContext` é marcada como `@Volatile` para garantir visibilidade entre threads. Como o BroadcastReceiver pode ser chamado em uma thread diferente da main thread, essa anotação garante que todas as threads vejam o valor mais atualizado.

## Método Principal

### `onReceive(context: Context, intent: Intent)`

Ponto de entrada quando um evento de geofence é disparado.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `context` | Context | Contexto do Android |
| `intent` | Intent | Intent contendo dados do evento |

**Fluxo de Execução:**

```
onReceive()
    │
    ├─ GeofencingEvent.fromIntent(intent)
    │   └─ null? → Log erro e retorna
    │
    ├─ hasError()?
    │   └─ Sim → Log erro e retorna
    │
    ├─ triggeringGeofences vazio?
    │   └─ Sim → Log warning e retorna
    │
    ├─ Identifica tipo de transição
    │   ├─ ENTER → "onEnter"
    │   ├─ EXIT → "onExit"
    │   ├─ DWELL → "onDwell"
    │   └─ Outro → Log warning e retorna
    │
    └─ Para cada geofence disparada
        └─ sendEvent(context, eventName, requestId)
```

## Validações

| Validação | Ação | Log |
|-----------|------|-----|
| `GeofencingEvent` é null | Retorna sem processar | `E: ⛔ GeofencingEvent é null` |
| Evento tem erro | Retorna sem processar | `E: ⛔ Erro no geofencing: {código}` |
| Lista de geofences vazia | Retorna sem processar | `W: ⚠️ Nenhuma geofence disparada` |
| Transição desconhecida | Retorna sem processar | `W: ⚠️ Transição desconhecida: {código}` |

## Métodos Privados

### `sendEvent(context: Context, eventName: String, regionId: String)`

Envia o evento para o JavaScript usando a estratégia apropriada.

**Estratégia de Envio:**

```
sendEvent()
    │
    ├─ Busca dados da região via RegionManager.getRegionById()
    │
    ├─ ReactContext ativo?
    │   │
    │   ├─ Sim (Foreground)
    │   │   └─ Emite evento via RCTDeviceEventEmitter
    │   │
    │   └─ Não (Background)
    │       └─ Inicia GeofenceHeadlessTaskService
```

---

### `buildRegionMap(region: Region?, regionId: String): WritableMap`

Constrói o mapa de dados da região para envio ao JavaScript.

**Campos do Mapa:**

| Campo | Tipo | Valor Padrão |
|-------|------|--------------|
| `id` | String | `regionId` |
| `name` | String | `""` |
| `data` | String | `""` |
| `latitude` | Double | `0.0` |
| `longitude` | Double | `0.0` |
| `radius` | Double | `100.0` |

---

### `startHeadlessTask(context: Context, eventName: String, region: Region?, regionId: String)`

Inicia o serviço HeadlessTask para processar o evento em background.

**Extras do Intent:**

| Extra | Tipo | Descrição |
|-------|------|-----------|
| `eventName` | String | Tipo do evento (`onEnter`, `onExit`, `onDwell`) |
| `regionId` | String | ID da região |
| `regionName` | String | Nome da região |
| `regionData` | String | Dados extras da região |
| `regionLatitude` | Double | Latitude |
| `regionLongitude` | Double | Longitude |
| `regionRadius` | Double | Raio em metros |

## Tipos de Transição

| Constante | Valor | Evento JS |
|-----------|-------|-----------|
| `GEOFENCE_TRANSITION_ENTER` | 1 | `onEnter` |
| `GEOFENCE_TRANSITION_EXIT` | 2 | `onExit` |
| `GEOFENCE_TRANSITION_DWELL` | 4 | `onDwell` |

## Fluxo Foreground vs Background

### Foreground (App Aberto)

```
GeofenceReceiver
    │
    ├─ reactContext != null && hasActiveReactInstance()
    │
    └─ RCTDeviceEventEmitter.emit(eventName, params)
            │
            └─ JavaScript recebe via NativeEventEmitter
```

### Background (App Fechado/Minimizado)

```
GeofenceReceiver
    │
    ├─ reactContext == null || !hasActiveReactInstance()
    │
    └─ startService(GeofenceHeadlessTaskService)
            │
            └─ HeadlessJsTaskService executa JS em background
```

## Dependências

| Classe | Uso |
|--------|-----|
| `RegionManager` | Busca dados completos da região |
| `GeofenceHeadlessTaskService` | Executa JS em background |
| `GeofencingEvent` | Parse do evento do Google Play Services |

## Registro no AndroidManifest

```xml
<receiver
    android:name=".GeofenceReceiver"
    android:exported="false" />
```

- `exported="false"`: O receiver não pode ser acessado por outras aplicações

## Logs

| Nível | Mensagem | Contexto |
|-------|----------|----------|
| `E` | "⛔ GeofencingEvent é null" | Intent inválido |
| `E` | "⛔ Erro no geofencing: {código}" | Erro do Play Services |
| `E` | "❌ Erro ao enviar evento: {mensagem}" | Falha no EventEmitter |
| `E` | "❌ Erro ao iniciar HeadlessTask: {mensagem}" | Falha ao iniciar serviço |
| `W` | "⚠️ Nenhuma geofence disparada" | Lista vazia |
| `W` | "⚠️ Transição desconhecida: {código}" | Tipo não mapeado |

## Códigos de Erro do Geofencing

| Código | Constante | Descrição |
|--------|-----------|-----------|
| 0 | `GEOFENCE_NOT_AVAILABLE` | Geofencing não disponível |
| 1 | `GEOFENCE_TOO_MANY_GEOFENCES` | Limite de geofences excedido |
| 2 | `GEOFENCE_TOO_MANY_PENDING_INTENTS` | Limite de PendingIntents excedido |
