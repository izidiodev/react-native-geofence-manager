# GeofenceManagerPackage

Classe responsável por registrar o módulo nativo no sistema de pacotes do React Native. Permite que o React Native descubra e instancie o `GeofenceManagerModule`.

## Responsabilidade

- Registrar o `GeofenceManagerModule` como um Turbo Module
- Fornecer metadados do módulo para o React Native
- Instanciar o módulo quando solicitado pelo framework

## Herança

```
BaseReactPackage (React Native)
    └── GeofenceManagerPackage
```

## Métodos

### `getModule(name: String, reactContext: ReactApplicationContext): NativeModule?`

Retorna uma instância do módulo nativo solicitado.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `name` | String | Nome do módulo solicitado |
| `reactContext` | ReactApplicationContext | Contexto da aplicação React Native |

**Retorno:**

| Condição | Retorno |
|----------|---------|
| `name == "GeofenceManager"` | Nova instância de `GeofenceManagerModule` |
| Qualquer outro nome | `null` |

**Fluxo:**

```
React Native                    GeofenceManagerPackage
    │                                   │
    ├─ getModule("GeofenceManager") ───►│
    │                                   ├─ name == GeofenceManagerModule.NAME?
    │                                   │   └─ Sim: new GeofenceManagerModule(reactContext)
    │◄─── GeofenceManagerModule ────────│
```

---

### `getReactModuleInfoProvider(): ReactModuleInfoProvider`

Fornece informações sobre os módulos disponíveis neste pacote.

**Retorno:** `ReactModuleInfoProvider` contendo metadados do módulo.

**Configuração do ReactModuleInfo:**

| Parâmetro | Valor | Descrição |
|-----------|-------|-----------|
| `name` | `"GeofenceManager"` | Nome do módulo |
| `className` | `"GeofenceManager"` | Nome da classe |
| `canOverrideExistingModule` | `false` | Não pode sobrescrever módulos existentes |
| `needsEagerInit` | `false` | Não requer inicialização antecipada |
| `isCxxModule` | `false` | Não é um módulo C++ |
| `isTurboModule` | `true` | É um Turbo Module |

## Flags do ReactModuleInfo

### `canOverrideExistingModule: false`

Indica que este módulo não pode sobrescrever outro módulo com o mesmo nome. Se outro pacote registrar um módulo "GeofenceManager", haverá conflito.

### `needsEagerInit: false`

O módulo será inicializado apenas quando for acessado pela primeira vez (lazy initialization). Isso melhora o tempo de startup da aplicação.

### `isCxxModule: false`

O módulo é implementado em Kotlin/Java, não em C++.

### `isTurboModule: true`

Indica que este módulo usa a arquitetura Turbo Modules do React Native, permitindo:

- Comunicação síncrona entre JS e nativo
- Geração de código via Codegen
- Melhor performance comparado à Bridge antiga

## Dependências

| Classe | Uso |
|--------|-----|
| `GeofenceManagerModule` | Módulo instanciado por este pacote |
| `BaseReactPackage` | Classe base do React Native |

## Registro no App

Este pacote é automaticamente registrado pelo React Native através do mecanismo de autolink. O arquivo `react-native.config.js` na raiz do projeto configura o autolink.

## Fluxo de Inicialização

```
App Start
    │
    ├─ React Native inicializa
    │
    ├─ Autolink descobre GeofenceManagerPackage
    │
    ├─ getReactModuleInfoProvider() chamado
    │   └─ Registra metadados do "GeofenceManager"
    │
    ├─ JavaScript importa GeofenceManager
    │
    ├─ getModule("GeofenceManager", context) chamado
    │   └─ Retorna nova instância de GeofenceManagerModule
    │
    └─ Módulo pronto para uso
```
