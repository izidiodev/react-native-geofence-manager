# react-native-geofence-manager

> **⚠️ Status: POC (proof of concept)**  
> Esta biblioteca é um **protótipo experimental**. A API, o comportamento e a estabilidade podem mudar sem aviso prévio. **Não use em produção** sem avaliar riscos e fazer testes próprios.

> **📱 Plataforma: apenas Android**  
> A implementação nativa existe **somente para Android** (Google Play Services / Geofencing API). No **iOS** não há suporte funcional — não espere geofences nesta lib em dispositivos Apple.

---

## O que faz

Permite registrar **geofences circulares** e receber eventos de **entrada**, **saída** e **permanência (dwell)** no JavaScript, inclusive quando o app está em **segundo plano** ou **fechado**, desde que a headless task esteja registrada no `index` do app.

---

## Instalação

```sh
npm install react-native-geofence-manager
# ou
yarn add react-native-geofence-manager
```

Siga o fluxo normal de autolinking do React Native. **Use apenas em projetos Android** para obter o comportamento descrito abaixo.

---

## Uso

### 1. Registrar a headless task (obrigatório para eventos com app em background/fechado)

No arquivo de entrada do app (`index.js` / `index.tsx`), **antes** de `AppRegistry.registerComponent`:

```tsx
import { AppRegistry } from 'react-native';
import {
  registerGeofenceHeadlessTask,
  type GeofenceEvent,
} from 'react-native-geofence-manager';
import App from './App';
import { name as appName } from './app.json';

registerGeofenceHeadlessTask((event: GeofenceEvent) => {
  // Ex.: notificação local, log, envio para API
  console.log('Geofence (headless):', event.geofenceId, event.event);
});

AppRegistry.registerComponent(appName, () => App);
```

### 2. Adicionar geofences

```tsx
import { addGeofences } from 'react-native-geofence-manager';

const ok = await addGeofences([
  {
    id: 'loja-1',
    name: 'Loja centro',
    latitude: -23.5505,
    longitude: -46.6333,
    radius: 150,
    // opcional: string livre (ex. JSON) — volta em GeofenceEvent.data
    data: JSON.stringify({ lojaId: '123', promo: true }),
  },
]);
// ok === true se o registro foi aceito pelo sistema
```

### 3. Listener com o app em primeiro plano

```tsx
import { addGeofenceEventListener } from 'react-native-geofence-manager';

const unsubscribe = addGeofenceEventListener((event) => {
  console.log(event.geofenceId, event.event); // 'enter' | 'exit' | 'dwell'
});

// ao desmontar:
unsubscribe();
```

### 4. Remover todas as geofences

```tsx
import { removeAllGeofences } from 'react-native-geofence-manager';

await removeAllGeofences();
```

---

## Modelo de geofence (`GeofenceModel`)

| Campo         | Tipo     | Obrigatório | Descrição                          |
|---------------|----------|-------------|------------------------------------|
| `id`          | `string` | Sim         | ID único da geofence               |
| `latitude`    | `number` | Sim         | Latitude do centro                 |
| `longitude`   | `number` | Sim         | Longitude do centro                |
| `name`        | `string` | Não         | Nome exibido nos eventos           |
| `radius`      | `number` | Não         | Raio em metros                     |
| `data`        | `string` | Não         | Payload opaco; repassado no evento para você dar `JSON.parse` etc. |

---

## Evento (`GeofenceEvent`)

- `geofenceId` — ID da geofence  
- `event` — `'enter' | 'exit' | 'dwell'`  
- `timestamp`, `name`, `latitude`, `longitude`, `radius` — quando disponíveis  
- `data` — mesma string definida em `GeofenceModel.data` (vazio se não houver)  

---

## Permissões (Android)

Para geofences confiáveis é necessário **localização** (fina ou aproximada) e, em geral, **localização em segundo plano** (Android 10+) se quiser eventos com o app fechado. Notificações (API 33+) dependem do seu fluxo. Consulte a documentação oficial do Android e o app de exemplo.

---

## App de exemplo

Na raiz do repositório:

```sh
yarn example start
yarn example android
```

O diretório `example/` demonstra permissões, registro de geofences, listener e notificações locais (Notifee).

---

## API exportada (resumo)

| Export                         | Descrição                                      |
|--------------------------------|------------------------------------------------|
| `addGeofences`                 | Registra uma lista de geofences                |
| `removeAllGeofences`           | Remove todas as geofences registradas          |
| `addGeofenceEventListener`     | Inscreve callback para eventos (foreground)    |
| `onGeofenceEvent`              | Alias de `addGeofenceEventListener`            |
| `registerGeofenceHeadlessTask` | Registra handler para background/app fechado   |
| `GEOFENCE_HEADLESS_TASK_NAME`  | Nome interno da headless task                  |
| Tipos `GeofenceModel`, `GeofenceEvent`, etc. | TypeScript                         |

---

## Contributing

- [Development workflow](CONTRIBUTING.md#development-workflow)
- [Sending a pull request](CONTRIBUTING.md#sending-a-pull-request)
- [Code of conduct](CODE_OF_CONDUCT.md)

## License

MIT

---

Made with [create-react-native-library](https://github.com/callstack/react-native-builder-bob)
