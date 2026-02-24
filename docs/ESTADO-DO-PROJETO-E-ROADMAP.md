# Estado do Projeto e Roadmap (MVP vs v2)

Documento de referência do **react-native-geofence-manager**: o que existe hoje, como está organizado e como dividir o trabalho em MVP e v2 para implementar uma funcionalidade de cada vez.

---

## 1. Visão geral do projeto

- **O que é:** biblioteca React Native (Turbo Module) para **geofencing**: registrar regiões geográficas (círculos lat/lng/raio) e receber eventos quando o usuário **entra**, **sai** ou **permanece (dwell)** nelas.
- **Versão atual:** `0.1.0-beta.11`
- **Plataformas:** Android implementado; **iOS ainda é stub** (só template, sem geofencing real).

---

## 2. Estrutura do repositório

```
geofence-manager/
├── src/                          # Código JS/TS da biblioteca
│   ├── index.tsx                 # API pública (GeofenceManager + eventos)
│   ├── NativeGeofenceManager.ts  # Spec do Turbo Module + tipos
│   └── __tests__/
├── android/                      # Implementação nativa Android
│   └── src/main/
│       ├── AndroidManifest.xml
│       └── java/com/geofencemanager/
│           ├── GeofenceManagerModule.kt   # Ponte JS → nativo
│           ├── GeofenceManagerPackage.kt  # Registro do pacote
│           ├── RegionManager.kt           # Lógica de geofences (Google APIs)
│           ├── GeofenceReceiver.kt        # BroadcastReceiver (eventos)
│           ├── BootReceiver.kt             # Re-registro após reboot
│           └── GeofenceHeadlessTaskService.kt  # JS em background
├── ios/                          # Stub apenas (multiply de template)
│   ├── GeofenceManager.h
│   └── GeofenceManager.mm
├── example/                      # App de exemplo
│   └── src/
│       ├── App.tsx
│       └── components/geofenceItem/
└── docs/
    ├── GeofenceManagerModule.md
    └── ESTADO-DO-PROJETO-E-ROADMAP.md  # este arquivo
```

---

## 3. O que existe hoje (por camada)

### 3.1 API JavaScript (src/)

| Item | Arquivo | Estado |
|------|---------|--------|
| **Tipos** | `NativeGeofenceManager.ts` | `Region`, `GeofenceOptions` definidos e usados |
| **Spec Turbo Module** | `NativeGeofenceManager.ts` | `start`, `stop`, `isActive`, `getActiveRegions` declarados |
| **API pública** | `index.tsx` | `GeofenceManager.start/stop`, `onEnter`/`onExit`/`onDwell`, `registerBackgroundHandler`, `isActive`, `getActiveRegions` |
| **Limite de regiões** | `index.tsx` | Máximo 100 regiões (validação no JS e no nativo) |
| **Eventos** | `index.tsx` | `NativeEventEmitter` para `onEnter`, `onExit`, `onDwell` |
| **Background (Android)** | `index.tsx` | `registerBackgroundHandler` via `AppRegistry.registerHeadlessTask('GeofenceHeadlessTask', …)` |

Ou seja: a **interface JS está definida e usável no Android**. No iOS, o módulo existe (codegen) mas a implementação nativa não faz geofencing.

### 3.2 Android nativo

| Componente | Responsabilidade | Estado |
|------------|------------------|--------|
| **GeofenceManagerModule** | Recebe chamadas do JS, parseia regiões/options, chama RegionManager, atualiza `GeofenceReceiver.reactContext` no lifecycle | ✅ Implementado |
| **RegionManager** | Registra/remove geofences (Google Play Services), persiste regiões/options em SharedPreferences, verifica permissões (FINE + BACKGROUND), monta PendingIntent | ✅ Implementado |
| **GeofenceReceiver** | BroadcastReceiver: recebe ENTER/EXIT/DWELL; em foreground envia evento ao JS; em background inicia GeofenceHeadlessTaskService | ✅ Implementado |
| **GeofenceHeadlessTaskService** | HeadlessJsTaskService: lê extras (evento + região), monta payload e executa a Headless Task JS com timeout configurável | ✅ Implementado |
| **BootReceiver** | BOOT_COMPLETED: se havia geofences ativas, re-registra usando RegionManager com dados salvos | ✅ Implementado |
| **AndroidManifest** | Permissões (location, background, wake lock, boot, foreground service), receivers, service | ✅ Configurado |

Opções já suportadas no Android: `dwellDelay`, `headlessTaskTimeout`, `notificationResponsiveness`.

### 3.3 iOS

| Item | Estado |
|------|--------|
| Turbo Module (codegen) | ✅ Spec gerado (nome do módulo, assinaturas) |
| Implementação dos métodos | ❌ Não implementado – ainda existe `multiply` do template |
| CLCircularRegion / Core Location | ❌ Não usado |
| Eventos (enter/exit) para JS | ❌ Não implementado |
| Persistência / re-registro após reboot | ❌ Não aplicável ainda |

Conclusão: **iOS hoje só “liga” o módulo; não há geofencing real.**

### 3.4 App de exemplo (example/)

| Funcionalidade | Estado |
|----------------|--------|
| Listar geofences (AsyncStorage) | ✅ |
| Adicionar / editar / excluir geofence | ✅ |
| Selecionar várias para monitorar | ✅ |
| Pedir permissão de local (e background no Android) | ✅ |
| Start / stop monitoramento | ✅ |
| **Escutar onEnter / onExit / onDwell** | ❌ Não usado no exemplo |
| **Registrar background handler** | ❌ Não usado no exemplo |
| Ver “regiões ativas” (getActiveRegions) | ❌ Não usado |

O exemplo demonstra **registro e start/stop**, mas não os **eventos** nem **background**.

---

## 4. Divisão sugerida: MVP vs v2

Objetivo: você conseguir **entregar valor incremental** e **implementar uma funcionalidade de cada vez**.

### 4.1 MVP (valor mínimo utilizável)

Foco: **uma plataforma estável, bem documentada e testável**, com o fluxo principal funcionando de ponta a ponta.

| # | Funcionalidade | O que já existe | O que falta |
|---|----------------|------------------|-------------|
| 1 | **Android: start/stop + eventos em foreground** | Tudo no Android; API JS pronta | Só garantir que o exemplo use `onEnter`/`onExit`/`onDwell` e documentar |
| 2 | **Documentação clara de uso (README + exemplo mínimo)** | README genérico (multiply); exemplo completo mas sem eventos | Reescrever README com instalação, permissões, `start`/`stop`/`onEnter`/`onExit`/`onDwell`; exemplo mínimo que mostre um evento |
| 3 | **Limpar “caos” do Android (opcional mas recomendado)** | Muitos logs; BootReceiver/Headless já ok | Reduzir logs em produção; eventualmente separar “debug” de “release”; manter comportamento atual |
| 4 | **Garantir que “sem módulo” não quebre** | `notLinkedError` e fallbacks no JS | Revisar mensagens e comportamento quando o módulo não está linkado (ex.: iOS até ter impl) |

Escopo MVP: **apenas Android**. Não incluir iOS no MVP evita misturar “estabilizar Android” com “implementar iOS”.

### 4.2 v2 (próximas entregas)

Cada linha abaixo pode ser **uma etapa separada** (uma funcionalidade de cada vez).

| # | Funcionalidade | O que já existe | O que fazer |
|---|----------------|------------------|-------------|
| 1 | **Android: eventos em background (Headless)** | HeadlessTaskService + registerBackgroundHandler no JS | Validar em dispositivo real (app morto/background); documentar uso de `registerBackgroundHandler` e limites do Android |
| 2 | **Android: re-registro após reboot** | BootReceiver + RegionManager com persistência | Testar reboot; documentar; eventualmente opção “não re-registrar após boot” se fizer sentido |
| 3 | **iOS: implementação completa** | Stub com codegen | Implementar com CLCircularRegion/CLLocationManager; eventos (enter/exit); persistência e “re-registro” se desejado; mesma API JS |
| 4 | **Opções avançadas (ex.: notificationResponsiveness)** | Já existem no Android | Documentar impacto (bateria vs responsividade); expor defaults na doc |
| 5 | **Exemplo: background + getActiveRegions** | API existe | No example: registrar handler em background; tela ou log com `getActiveRegions()` |
| 6 | **Testes** | `it.todo('write a test')` | Testes unitários para `GeofenceManager` (mocks do native module); testes E2E opcionais |

---

## 5. Ordem sugerida de implementação

- **Fase 1 – MVP (só Android, sem novas features nativas)**  
  1. Atualizar README e exemplo para usar `onEnter`/`onExit`/`onDwell`.  
  2. Documentar instalação, permissões e fluxo mínimo no README.  
  3. (Opcional) Reduzir logs no Android e deixar comportamento estável.  
  4. Tratar “módulo não linkado” de forma clara (especialmente para iOS até haver impl).

- **Fase 2 – v2, uma coisa de cada vez**  
  1. Validar e documentar **background (Headless)** no Android.  
  2. Validar e documentar **BootReceiver** (reboot).  
  3. Implementar **geofencing no iOS** (uma etapa grande; pode ser quebrada em: registro de regiões → eventos → persistência).  
  4. Depois: opções avançadas, exemplo com getActiveRegions/background, testes.

---

## 6. Resumo por “uma funcionalidade de cada vez”

- **MVP:**  
  - Funcionalidade 1: “Eventos em foreground no exemplo + README”  
  - Funcionalidade 2: “README de instalação e uso”  
  - Funcionalidade 3 (opcional): “Limpeza de logs / tratamento de módulo não linkado”

- **v2:**  
  - Funcionalidade 1: “Background (Headless) documentado e testado”  
  - Funcionalidade 2: “Re-registro após reboot documentado e testado”  
  - Funcionalidade 3: “iOS: start/stop + eventos”  
  - Funcionalidade 4: “iOS: persistência / re-registro” (se fizer sentido)  
  - Funcionalidade 5: “Exemplo com getActiveRegions e background”  
  - Funcionalidade 6: “Testes unitários (e opcionalmente E2E)”

Com isso você tem um mapa do que existe hoje e uma divisão clara entre MVP (estabilizar e documentar Android) e v2 (background, reboot, iOS, exemplos e testes), implementando uma funcionalidade de cada vez.
