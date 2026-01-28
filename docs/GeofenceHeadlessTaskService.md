# GeofenceHeadlessTaskService

Serviço Android responsável por executar tarefas JavaScript em background quando eventos de geofence ocorrem com o app fechado ou em background.

## Responsabilidade

- Receber dados de eventos de geofence via Intent
- Configurar e iniciar uma HeadlessJsTask do React Native
- Permitir que código JavaScript seja executado mesmo com o app fechado

## Herança

```
HeadlessJsTaskService (React Native)
    └── GeofenceHeadlessTaskService
```

## Método Principal

### `getTaskConfig(intent: Intent?): HeadlessJsTaskConfig?`

Configura a tarefa JavaScript a ser executada em background.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `intent` | Intent? | Intent contendo dados do evento |

**Retorno:** `HeadlessJsTaskConfig` ou `null` se dados inválidos.

**Parâmetros recebidos via Intent:**

| Parâmetro | Tipo | Obrigatório | Descrição |
|-----------|------|-------------|-----------|
| `eventName` | String | Sim | Tipo do evento (`onEnter`, `onExit`, `onDwell`) |
| `regionId` | String | Sim | Identificador único da região |
| `regionName` | String | Não | Nome da região |
| `regionData` | String | Não | Dados extras da região |
| `regionLatitude` | Double | Não | Latitude (padrão: 0.0) |
| `regionLongitude` | Double | Não | Longitude (padrão: 0.0) |
| `regionRadius` | Double | Não | Raio em metros (padrão: 100.0) |

## Validações

| Validação | Ação |
|-----------|------|
| `intent` é null | Retorna `null` |
| `intent.extras` é null | Retorna `null` |
| `eventName` é null | Retorna `null` |
| `regionId` é null | Retorna `null` |

## Payload enviado ao JavaScript

```typescript
{
  event: 'onEnter' | 'onExit' | 'onDwell',
  region: {
    id: string,
    name: string,
    data: string,
    latitude: number,
    longitude: number,
    radius: number
  },
  timestamp: number
}
```

## Configuração do HeadlessJsTaskConfig

| Parâmetro | Valor | Descrição |
|-----------|-------|-----------|
| `taskKey` | `"GeofenceHeadlessTask"` | Nome da task registrada no JS |
| `data` | WritableMap | Payload com dados do evento |
| `timeout` | Configurável | Timeout em ms (padrão: 30000) |
| `allowedInForeground` | `true` | Permite execução em foreground |

## Timeout

O timeout é obtido via `RegionManager.getHeadlessTimeout(context)`:
- Valor padrão: 30000ms (30 segundos)
- Configurável via `options.headlessTaskTimeout` no método `start()`

## Fluxo de Execução

```
GeofenceReceiver                GeofenceHeadlessTaskService                JavaScript
       │                                   │                                    │
       ├─ startService(intent) ───────────►│                                    │
       │                                   ├─ getTaskConfig(intent)             │
       │                                   │   ├─ Valida extras                 │
       │                                   │   ├─ Constrói regionMap            │
       │                                   │   ├─ Constrói data                 │
       │                                   │   └─ Obtém timeout                 │
       │                                   │                                    │
       │                                   ├─ HeadlessJsTaskConfig ────────────►│
       │                                   │                                    ├─ handler(event)
       │                                   │                                    │   └─ Processa evento
       │                                   │◄───────────────────────────────────│
       │                                   │                                    │
```

## Dependências

| Classe | Uso |
|--------|-----|
| `HeadlessJsTaskService` | Classe base do React Native |
| `RegionManager` | Obtém timeout configurado |
| `GeofenceReceiver` | Fornece nome da task (`HEADLESS_TASK_NAME`) |

## Registro no AndroidManifest

```xml
<service
    android:name=".GeofenceHeadlessTaskService"
    android:exported="false" />
```

- `exported="false"`: O serviço não pode ser acessado por outras aplicações

## Registro no JavaScript

Para que a task funcione, deve ser registrada no JavaScript:

```javascript
import { AppRegistry } from 'react-native';
import { GeofenceManager } from '@izidio/geofence-manager';

GeofenceManager.registerBackgroundHandler(async (event) => {
  console.log('Evento em background:', event);
  // Processar evento (ex: chamar API)
});
```

## Permissões Necessárias

```xml
<uses-permission android:name="android.permission.WAKE_LOCK" />
```

O `WAKE_LOCK` é necessário para manter o dispositivo acordado durante a execução da task.
