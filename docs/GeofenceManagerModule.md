# GeofenceManagerModule

Módulo nativo que serve como ponte entre o JavaScript e as APIs de geofencing do Android. Implementa a especificação do Turbo Module definida em `NativeGeofenceManagerSpec`.

## Responsabilidade

- Expor métodos nativos para o JavaScript via Turbo Module
- Gerenciar o ciclo de vida do `ReactContext` para o `GeofenceReceiver`
- Validar e converter dados recebidos do JavaScript para tipos nativos
- Delegar operações de geofencing para o `RegionManager`

## Herança e Interfaces

```
NativeGeofenceManagerSpec (Turbo Module Spec gerado pelo Codegen)
    └── GeofenceManagerModule
            └── implements LifecycleEventListener
```

## Constantes

| Constante | Valor | Descrição |
|-----------|-------|-----------|
| `NAME` | `"GeofenceManager"` | Nome do módulo exposto ao JavaScript |
| `TAG` | `"GeofenceManagerModule"` | Tag para logs |
| `MAX_REGIONS` | `100` | Limite máximo de regiões por requisição |

## Inicialização

```kotlin
init {
    GeofenceReceiver.reactContext = reactContext
    reactContext.addLifecycleEventListener(this)
}
```

- Define a referência do `ReactContext` no `GeofenceReceiver`
- Registra o módulo como listener do ciclo de vida da Activity

## Métodos Expostos ao JavaScript

### `start(regions, options): Promise<void>`

Inicia o monitoramento de geofences.

**Parâmetros:**

| Parâmetro | Tipo | Obrigatório | Descrição |
|-----------|------|-------------|-----------|
| `regions` | `ReadableArray` | Sim | Lista de regiões para monitorar |
| `options` | `ReadableMap` | Não | Opções de configuração |

**Opções disponíveis:**

| Opção | Tipo | Padrão | Descrição |
|-------|------|--------|-----------|
| `dwellDelay` | Int | 5000 | Tempo em ms para disparar evento `onDwell` |
| `headlessTaskTimeout` | Int | 30000 | Timeout em ms para HeadlessTask |

**Validações:**

| Validação | Código de Erro | Mensagem |
|-----------|----------------|----------|
| `regions.size() > 100` | `GEOFENCE_LIMIT_EXCEEDED` | "Limite máximo de 100 regiões excedido" |
| Exceção genérica | `GEOFENCE_ERROR` | Mensagem da exceção |

---

### `stop(): Promise<void>`

Para o monitoramento de todas as geofences.

**Validações:**

| Validação | Código de Erro | Mensagem |
|-----------|----------------|----------|
| Exceção genérica | `GEOFENCE_ERROR` | Mensagem da exceção |

---

### `isActive(): Promise<boolean>`

Verifica se o monitoramento de geofences está ativo.

**Retorno:** `true` se ativo, `false` caso contrário.

**Validações:**

| Validação | Código de Erro | Mensagem |
|-----------|----------------|----------|
| Exceção genérica | `GEOFENCE_ERROR` | Mensagem da exceção |

---

### `getActiveRegions(): Promise<Region[]>`

Retorna a lista de regiões atualmente monitoradas.

**Retorno:** Array de objetos `Region`:

```typescript
{
  id: string;
  name: string;
  data: string;
  latitude: number;
  longitude: number;
  radius: number;
}
```

**Validações:**

| Validação | Código de Erro | Mensagem |
|-----------|----------------|----------|
| Exceção genérica | `GEOFENCE_ERROR` | Mensagem da exceção |

## Métodos de Ciclo de Vida

### `onHostResume()`

Chamado quando a Activity volta ao foreground.

- Atualiza a referência do `ReactContext` no `GeofenceReceiver`

### `onHostPause()`

Chamado quando a Activity vai para background.

- Não executa ação (implementação vazia)

### `onHostDestroy()`

Chamado quando a Activity é destruída.

- Não executa ação (implementação vazia)

## Métodos Privados

### `parseRegions(regions: ReadableArray): List<Region>`

Converte o array do JavaScript para lista de objetos `Region` nativos.

**Mapeamento de campos:**

| Campo JS | Campo Kotlin | Tipo | Valor Padrão |
|----------|--------------|------|--------------|
| `id` | `id` | String | `"region_$index"` |
| `name` | `name` | String | `""` |
| `data` | `data` | String | `""` |
| `latitude` | `latitude` | Double | - |
| `longitude` | `longitude` | Double | - |
| `radius` | `radius` | Float | `100f` |

## Códigos de Erro

| Código | Descrição |
|--------|-----------|
| `GEOFENCE_LIMIT_EXCEEDED` | Número de regiões excede o limite de 100 |
| `GEOFENCE_ERROR` | Erro genérico durante operação |

## Dependências

| Classe | Uso |
|--------|-----|
| `GeofenceReceiver` | Recebe referência do `ReactContext` |
| `RegionManager` | Executa operações de geofencing |

## Fluxo de Dados

```
JavaScript                    GeofenceManagerModule                RegionManager
    │                                  │                                 │
    ├─ start(regions, options) ───────►│                                 │
    │                                  ├─ parseRegions() ─────────────►  │
    │                                  ├─ registerGeofences() ──────────►│
    │                                  │◄─────────────────────────────── │
    │◄───────── Promise.resolve() ─────│                                 │
    │                                  │                                 │
    ├─ stop() ────────────────────────►│                                 │
    │                                  ├─ removeAllGeofences() ─────────►│
    │◄───────── Promise.resolve() ─────│                                 │
    │                                  │                                 │
    ├─ isActive() ────────────────────►│                                 │
    │                                  ├─ isActive() ───────────────────►│
    │◄───────── Promise.resolve(bool) ─│◄─────────────────────────────── │
    │                                  │                                 │
    ├─ getActiveRegions() ────────────►│                                 │
    │                                  ├─ getRegions() ─────────────────►│
    │◄───────── Promise.resolve([]) ───│◄─────────────────────────────── │
```

## Logs

| Nível | Mensagem | Contexto |
|-------|----------|----------|
| `D` | "🔍 Iniciando geofencing com X região(ões)" | `start()` |
| `D` | "🚫 Parando geofencing" | `stop()` |
| `E` | "❌ Erro ao iniciar: {mensagem}" | Exceção em `start()` |
| `E` | "❌ Erro ao parar: {mensagem}" | Exceção em `stop()` |
| `E` | "❌ Erro ao verificar status: {mensagem}" | Exceção em `isActive()` |
| `E` | "❌ Erro ao obter regiões: {mensagem}" | Exceção em `getActiveRegions()` |
