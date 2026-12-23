# ARCHITECTURE — App Android de alarmas

## Biblioteca de sonidos de 5.2 A

Cada toque invierte únicamente isFavorite en SQLite. Room v1 mantiene el estado confirmado de cada copia. El ViewModel de actividad conserva consulta y filtro al recrear la interfaz. FilterSounds prepara las claves Unicode por emisión de biblioteca y aplica la consulta sobre ellas en DefaultDispatcher. Las pulsaciones del teclado no provocan lecturas del sistema de archivos. El diálogo usa los datos observados y distingue presencia de integridad.

## Biblioteca de sonidos de 5.1

SoundsViewModel usa ImportSounds y SoundRepository. SoundLibraryManager implementa el repositorio en data y serializa cambios y recuperación con un Mutex propio. SoundModule enlaza SoundDocumentSource (SAF), SoundFileStore (almacenamiento privado) y AudioInspector (Media3 independiente, silencioso, sin foco ni marcas de AlarmTiming). Solo una inspección por vez. Una sesión activa interrumpe la inspección y permite reintentar la copia ya preparada al terminar.

## Prioridad y biblioteca de sonidos de 5.2 B

AlarmPriority es único por proceso. AlarmReceiver reserva cada entrega válida y transfiere su identidad por Intent. AlarmService la reclama una sola vez y la libera al completarse el trabajo, incluso ante cancelación. Si el arranque falla, la ruta de fallo conserva la reserva hasta terminar. AlarmPlaybackManager adquiere una reserva independiente antes de publicar cada sesión y la libera al cerrar. El solapamiento mantiene la prioridad durante reemplazos y entregas simultáneas. D-09 y las marcas P-04 siguen en el motor.

La admisión y la revocación usan el mismo estado atómico. Las reservas invalidan el permiso de reproducción y cambian la generación que observa el inspector junto con active. La biblioteca serializa la liberación del reproductor con el inicio de la importación mediante un Mutex que el motor nunca adquiere. ImportSounds protege el lote y SoundLibraryManager protege también la importación directa.

SoundPreviewController identifica cada solicitud y descarta eventos obsoletos. Media3SoundPreviewPlayer abre un HandlerThread al primer uso de la visita, limita la preparación y libera el reproductor en finally. PreviewAudioFocus usa USAGE_MEDIA y una solicitud propia por inicio o reanudación manual. La gestión automática de foco de Media3 está desactivada. Una denegación impide reproducir y una pérdida termina la vista previa. Se conserva la sesión de la actividad durante rotación y se cancela al salir o pasar a segundo plano. La prioridad lógica no mide el tiempo de cese acústico.

Copiar a `filesDir/sounds/.staging/{uuid}.part`, inspeccionar, mover sin sobrescribir y después insertar en Room v1. Ninguna transacción abarca E/S de audio. Si la confirmación es incierta comprobar UUID y conservar el archivo ante duda. Al eliminar, Room retira referencias, DataStore limpia condicionalmente el ID coincidente y después se elimina el archivo privado. Recuperar temporales y huérfanos reconocidos al entrar en Sonidos, fuera del arranque del motor. No eliminar registros de archivos ausentes.

> **v1** · 2026-12-18 · Esquema y flujos validados en la Fase 0.
> Las decisiones `D-xx` están definidas en `PROJECT_SPECIFICATION.md`. Aquí se detalla su implementación.

---

## Gestión de permisos de Fase 4

- PermissionManager implementa PermissionChecker para las comprobaciones puntuales del motor y PermissionInspector para la pantalla de estado. Solo la inspección de interfaz consulta batería, servicio y volumen. ServiceStatus observa la vida de AlarmService desde onCreate hasta onDestroy.
- GetPermissionStatus interpreta el estado de Android. ResolvePermissionAction elige una explicación por interacción. PermissionsViewModel comparte el informe entre Inicio y Permisos. MainActivity registra los lanzadores antes de iniciarse y delega las solicitudes en PermissionRequestCoordinator. PermissionIntentFactory ofrece la ficha de la aplicación como alternativa si Android no puede abrir el destino específico.
- Las claves de DataStore `permission_explanations` y `permission_attempts` contienen nombres de acciones. El usuario puede repetir una solicitud desde Permisos. La denegación simultánea vuelve a mostrar la advertencia de seguridad, sin repetir el diálogo del sistema automáticamente.
- Al volver a primer plano se consulta Android. El resultado de una solicitud provoca una lectura nueva incluso si el sistema no abre una actividad. La recuperación ACCESS comparte el mutex del programador con el receptor de concesión, recuerda el último acceso exacto reconciliado y mantiene la gracia ordinaria. BOOT, CLOCK y RESTORE conservan su tratamiento independiente. El reintento explícito permite volver a programar tras un fallo.

## Motor de reproducción de Fase 3

- El mutex de AlarmScheduler serializa entregas, acciones, reconciliación y expiración. La clave contiene ID, tipo, revisión e instante. AlarmActionReceiver valida el URI y el motor comprueba de nuevo la sesión dentro del mutex.
- En Room v1, RESERVED es un valor textual. Mientras se programa la posposición sigue existiendo la fila CLAIMED original. La confirmación transaccional crea PENDING y termina la original. Al recuperar una reserva se vuelve a programar con la misma identidad antes de confirmarla. Si ya venció, se procesa según el modo de recuperación D-17. Un fallo de permisos conserva la reserva recuperable y la marca como bloqueada.
- Una sesión captura PlaybackConfig y un plazo de elapsedRealtime. La rampa suma solo intervalos isPlaying. Cada intento invalida los callbacks anteriores. El servicio adquiere un WakeLock inicial de 30 s y lo renueva por la duración de la sesión más 30 s. El patrón continuo es 500/250/500/750 ms con amplitud 85, 170 o 255 si existe control.
- Android exige primer plano o servicio en primer plano para [solicitar foco](https://developer.android.com/media/optimize/audio-focus) con target 35 o superior. El servicio se inicia antes de pedirlo. Una denegación genera aviso y reintento cada dos segundos dentro del plazo. Una pérdida transitoria por sí sola mantiene la reproducción. MODE_RINGTONE y MODE_IN_CALL son señales limitadas del [modo de audio](https://developer.android.com/reference/android/media/AudioManager). La reanudación exige recuperar foco en una sesión vigente.
- En debug, AlarmTiming registra demora de entrega con reloj civil y marcas monotónicas de servicio, Room, reprogramación, preparación e inicio de reproducción. Ninguna marca mide la salida acústica.

## 1. Principios

1. **El motor de alarmas es lo primero.** Cualquier decisión se juzga por si hace la alarma más o menos fiable.
2. **La próxima activación se calcula, no se almacena como verdad** (D-04).
3. **Una sola autoridad por responsabilidad.** Solo `AlarmPlaybackManager` sabe qué alarma suena; solo `AlarmScheduler` programa mediante `AlarmClockGateway`.
4. **Todo lo que toca Android se envuelve en una interfaz** para poder probar la lógica sin dispositivo (ver §10).
5. **El "vertical slice" de la Fase 2 se amplía en la Fase 3, no se reemplaza.** La alarma mínima que suena es la semilla de `AlarmPlaybackManager`.

---

## 2. Estructura del proyecto

Un módulo Gradle `:app`. Los límites se respetan por paquete: **`ui` y `domain` no importan clases de `system` ni de `data`**; `domain` no importa Android salvo anotaciones triviales.

```
app/src/main/java/com/alarmup/app/
├─ domain/
│  ├─ model/          Alarm, Sound, VibrationPattern, HistoryEvent, RepeatType...
│  ├─ time/           NextOccurrenceCalculator (puro, sin Android)
│  ├─ repository/     interfaces (AlarmRepository, SoundRepository, ...)
│  ├─ gateway/        interfaces: AlarmClockGateway, AudioPlayer, VibratorGateway
│  └─ usecase/        CreateAlarm, SkipNextOccurrence, SnoozeAlarm, ...
├─ data/
│  ├─ local/db/       Room: entities, DAOs, converters, migraciones
│  ├─ local/prefs/    DataStore
│  ├─ files/          almacenamiento privado de audio
│  ├─ backup/         BackupManager (ZIP + JSON)
│  └─ repository/     implementaciones
├─ system/
│  ├─ scheduler/      AlarmScheduler, AlarmClockGatewayImpl
│  ├─ playback/       AlarmPlaybackManager, ExoPlayer wrapper
│  ├─ vibration/      VibrationManager
│  ├─ notification/   canales y notificaciones
│  ├─ permission/     PermissionManager
│  ├─ receiver/       AlarmReceiver, AlarmActionReceiver, BootReceiver
│  └─ service/        AlarmService (foreground, mediaPlayback)
├─ ui/
│  ├─ navigation/     NavHost, rutas
│  ├─ theme/          Material 3, acentos
│  ├─ components/     reutilizables
│  └─ screens/        home, alarmedit, sounds, vibration, settings,
│                     appearance, permissions, activealarm, history
└─ di/                módulos Hilt
```

---

### Alcance físico en Fase 1

La raíz contiene `AlarmUpApplication` y `MainActivity`. Los contratos de plataforma están en `domain/gateway`, las preferencias pasan por `domain/repository` y la inyección está en `di`. El módulo PlatformModule agrupa el reloj y los dispatchers. La implementación de cada adaptador en `system` se crea cuando se use. También se difieren los paquetes de casos de uso, cálculo de ocurrencias, archivos y respaldo hasta que tengan funcionalidad real.

La navegación registra las pestañas y las cinco subpantallas en AppDestination. La subpantalla de intensidad pertenece a `ui/screens/vibration` y la de respaldo a `ui/screens/backup`. El editor y la alarma activa permanecen como componentes en vistas previas. Las pruebas instrumentadas agrupan los seis DAO en una base en memoria para verificar también las relaciones.

## 3. Componentes

```mermaid
flowchart LR
  UI["ui: Compose + ViewModels"] --> UC["domain: casos de uso"]
  UC --> REPO["repositorios (interfaces)"]
  REPO <-- DATA["data: Room, DataStore, archivos"]
  UC --> PORT["domain: contrato de programación"]
  SCH["system: AlarmScheduler"] -. implementa .-> PORT
  SCH --> GW["AlarmClockGateway"]
  GW --> AM["AlarmManager"]
  AM --> RCV["AlarmReceiver"]
  RCV --> SVC["AlarmService (foreground)"]
  SVC --> PM["AlarmPlaybackManager"]
  SVC --> VM["VibrationManager"]
  SVC --> NM["Notificaciones"]
  NM --> ACT["AlarmActivity"]
```

Las flechas de ejecución hacia adaptadores representan llamadas mediante contratos de domain. Hilt enlaza repositorios de data y adaptadores de system en di. El servicio delega en casos de uso. SoundLibraryManager pertenece a data y usa contratos de archivos y audio. La UI delega permisos mediante contratos de domain y recibe resultados del sistema en la actividad. Solo AlarmClockGatewayImpl, invocado por AlarmScheduler, toca AlarmManager.

### Responsabilidades

| Componente | Hace | No hace |
|---|---|---|
| **AlarmScheduler** | Programa/cancela `PendingIntent`s (regular y posposición), `rescheduleAll()`, `reconcile()`, aplica omisión | Reproducir audio; decidir coincidencias |
| **NextOccurrenceCalculator** | Calcula la siguiente ocurrencia dado alarma, `Clock`, `skippedTriggerAt` | Tocar Room o `AlarmManager` |
| **AlarmPlaybackManager** | Estado "sonando" (`StateFlow`), coincidencias (D-10), volumen/rampa, audio focus, fallback (D-11), detener/posponer, registrar historial | Programar alarmas |
| **VibrationManager** | Reproducir/cancelar patrones, aplicar amplitud global, detectar capacidades | Decidir cuándo vibrar |
| **PermissionManager** | Estado y solicitud de permisos y accesos especiales | Reproducir o programar |
| **SoundLibraryManager** | Importar (SAF), validar, copiar, renombrar, favoritos, eliminar, vista previa | Elegir el sonido de una alarma al disparar (lo hace un caso de uso) |
| **BackupManager** | Exportar/importar/validar ZIP | Lógica de alarmas |
| **AlarmService** | Alojar el foreground, enlazar receiver ↔ managers | Contener reglas de negocio |

---

## 4. Flujo de un disparo

```mermaid
sequenceDiagram
  participant AM as AlarmManager
  participant R as AlarmReceiver
  participant S as AlarmService
  participant SCH as AlarmScheduler
  participant P as AlarmPlaybackManager
  participant DB as Room
  AM->>R: PendingIntent (alarmId, kind, revision, scheduledFor)
  R->>S: startForegroundService
  S->>S: startForeground (notificación)
  S->>DB: validar y reclamar grupo en transacción mediante caso de uso
  S->>SCH: aplicar siguiente regular o consumir posposición (D-09)
  S->>P: onTrigger(alarmId, kind)
  P->>P: aplicar ganador y reemplazo serializados (D-10)
  P->>DB: historial TRIGGERED / INTERRUPTED
  P->>P: elegir sonido, reproducir, vibrar
  Note over P: usuario detiene/pospone, o expira (MISSED)
```

**Reglas del flujo**
- El receiver hace lo mínimo y delega en el servicio; no ejecuta trabajo largo.
- Se reprograma **antes** de reproducir (D-09).
- Si el servicio no puede iniciarse en primer plano, el receptor delega una recuperación breve e idempotente, registra MISSED con motivo SERVICE_START_FAILED para la ocurrencia válida, preserva la recurrencia y publica un aviso si está permitido.
- Al terminar (detener, posponer o expirar) se liberan `ExoPlayer`, vibración y `WakeLock`, y el servicio se detiene.

---

## 5. Estados de una ocurrencia

```mermaid
stateDiagram-v2
  [*] --> Scheduled
  Scheduled --> Ringing: gana el grupo
  Scheduled --> Interrupted: coincidencia
  Scheduled --> Missed: vencida sin entrega
  Scheduled --> Skipped: omitir próxima
  Scheduled --> Disabled: desactivar
  Ringing --> Stopped: detener
  Ringing --> Snoozed: posponer
  Ringing --> Missed: expira sin acción
  Ringing --> Interrupted: otra alarma toma su lugar
  Snoozed --> Ringing: dispara la posposición
  Snoozed --> Stopped: cancelar posposición
  Skipped --> Scheduled: deshacer omisión
  Stopped --> [*]
  Missed --> [*]
  Interrupted --> [*]
```

---

## 6. Modelo de datos (Room, versión 1)

Convenciones: `id` Long autogenerado (también sirve como identificador de `PendingIntent`); `uuid` String estable para respaldo; instantes en milisegundos UTC; `LocalDate` como `epochDay`.

### `alarms`
| Columna | Tipo | Notas |
|---|---|---|
| id, uuid | Long, String | PK / único |
| label | String | |
| hour, minute | Int | hora de pared local |
| repeatType | enum | `ONCE`, `WEEKLY` |
| daysMask | Int | bits 0=lun … 6=dom (solo `WEEKLY`) |
| oneTimeDate | Long? | epochDay; solo `ONCE` con fecha |
| enabled | Boolean | |
| skippedTriggerAt | Long? | D-06 |
| snoozeUntil | Long? | D-07 |
| snoozesUsed | Int | |
| regularRevision, snoozeRevision | Long | generaciones independientes para invalidar entregas anteriores |
| onceAnchorDay | Long? | epochDay local al activar ONCE sin fecha, se conserva hasta consumirla o reactivar |
| nextTriggerAt | Long? | **caché** derivada (D-04) |
| soundMode | enum | `SINGLE`, `RANDOM_SELECTED`, `RANDOM_FAVORITES` |
| singleSoundId | Long? | FK `sounds`, `SET NULL` |
| lastPlayedSoundId | Long? | FK sounds SET NULL, D-15 |
| loop | Boolean | |
| maxPlaySeconds | Int | duración máxima |
| initialVolume, maxVolume | Int (0–100) | |
| rampEnabled | Boolean | |
| rampDurationSec | Int | D-13 |
| vibrationEnabled | Boolean | |
| vibrationPatternId | Long? | FK `vibration_patterns`, `SET NULL` |
| snoozeMinutes | Int | |
| maxSnoozes | Int | 0 = sin posposición |
| createdAt, updatedAt | Long | |

### `sounds`
`id`, `uuid`, `displayName`, `fileName` (relativo a `filesDir/sounds/`), `format`, `durationMs`, `sizeBytes`, `isFavorite`, `createdAt`. Índice por `displayName` para búsqueda.

### `alarm_sounds` (relación N:M)
`alarmId` (FK `CASCADE`), `soundId` (FK `CASCADE`), PK compuesta.

### `vibration_patterns`
`id`, `uuid`, `name`, `segmentsJson` (lista de `{vibrateMs, pauseMs}`), `repeatCount` (`-1` = hasta detener), `isBuiltIn`, `createdAt`.

### `alarm_history`
`id`, `alarmId` (Long?, FK `SET NULL`), `alarmLabelSnapshot`, `eventType` (`TRIGGERED`, `STOPPED`, `SNOOZED`, `SKIPPED`, `INTERRUPTED`, `MISSED`), `reason` (String?: `COINCIDENCE`, `REPLACED_BY_NEWER`, `AUTO_EXPIRED`, `DEVICE_OFF`, `PLAYBACK_ERROR`…), `scheduledFor` (Long?), `occurredAt`. Índice por `occurredAt`. Purga a 500 filas al insertar.

### Registro operativo de ocurrencias

Tabla `alarm_occurrences` con alarmId (FK CASCADE), kind, revision, scheduledFor (UTC), state (RESERVED, PENDING, CLAIMED, FINISHED) y zoneId. PK (alarmId, kind, revision, scheduledFor), índice (state, scheduledFor). Un pendiente por tipo y alarma, garantizado en transacción. Conservar una marca de última regular procesada por revisión mientras siga vigente. Purgar el resto de finalizadas después de reconciliar. Este registro acredita entregas y trabajo pendiente. La programación futura siempre se deriva de D-04.

Historial añade kind y revision para correlación. En TRIGGERED guardar reason PLAYBACK_ERROR si se recurrió al respaldo, incluso si el error llegó después. Si tampoco se reproduce, cerrar con MISSED y motivo de error. La purga de historial nunca invalida la deduplicación. UUID únicos en alarmas, sonidos y patrones. Indexar FK y validar horas, máscara 1–127 para WEEKLY, exclusión de fecha y días, volúmenes ordenados y límites de posposición.

**Respaldo D-19.** Exportar referencias y sonido predeterminado por UUID, resolver primero sonidos y patrones y después alarmas y preferencias. Copiar asigna UUID nuevo. Excluir entregas y sesiones locales. Validar rutas y hashes en staging privado, preparar un diario durable con destino y preferencias, confirmar Room con marca de importación y finalizar movimientos idempotentes y DataStore antes de reprogramar. Tras caída, descartar staging sin marca o completar una importación confirmada antes de exponer los cambios. Usar nombres nuevos para conservar audios previos hasta finalizar. D-23 excluye datos del respaldo automático y de la transferencia entre dispositivos. Room v1 conserva seis tablas. La marca de importación se añadirá en Fase 7 mediante migración probada según D-20.

**Migraciones:** `exportSchema = true`, JSON en `app/schemas/`. Pruebas con `MigrationTestHelper` desde el primer cambio de esquema.

---

## 7. Preferencias (DataStore)

| Clave | Valores |
|---|---|
| `theme_mode` | `LIGHT`, `DARK`, `SYSTEM` |
| `accent_light`, `accent_dark` | id de color de la paleta fija (D-22) |
| `vibration_intensity` | `OFF`, `LOW`, `NORMAL`, `HIGH` |
| `default_initial_volume`, `default_max_volume` | 0–100 |
| `default_sound_id` | Long? (si es nulo: sonido incluido en `res/raw`) |
| `default_vibration_enabled` | Boolean |
| `default_snooze_minutes`, `default_max_snoozes` | Int |
| `default_ramp_enabled`, `default_ramp_duration_sec` | Boolean, Int |

Valores iniciales aprobados en Fase 1: modo sistema, azul en claro y morado en oscuro, intensidad normal, volumen 20–100 %, sonido incluido (ID nulo), vibración activa, posposición de 10 minutos hasta 3 veces e incremento desactivado con duración de 30 segundos. Se exige 0 ≤ inicial ≤ máximo ≤ 100. Edición desde Ajustes en Fase 6.

**Aplicar a todas las alarmas:** caso de uso explícito, disparado solo por una acción del usuario con confirmación.

---

## 8. Cálculo de la próxima ocurrencia

```
nextOccurrence(alarm, now, skippedTriggerAt):
  candidatos = ocurrencias ordenadas con instante > now
      ONCE sin fecha → hoy a hh:mm si aún no pasó, si no mañana
      ONCE con fecha → esa fecha a hh:mm
      WEEKLY         → siguiente día marcado en daysMask a hh:mm
  construir cada instante con ZonedDateTime.ofLocal(...) en la zona del sistema
  devolver el primero cuyo instante != skippedTriggerAt
  si no hay (ONCE ya pasada u omitida) → null
```

En ONCE sin fecha fijar onceAnchorDay solo al activar o cambiar horario. Tras reiniciar nunca desplazar una vencida a mañana. En huecos horarios avanzar por la duración del salto y en horas dobles elegir el primer instante una sola vez. En igualdad con now distinguir alta nueva (estrictamente futura) de entrega ya programada (válida). Al omitir ONCE conservar ancla e instante aunque quede deshabilitada. Deshacer antes del vencimiento la reactiva y limpia la omisión. Una desactivación explícita cancela ambos tipos.

Casos a probar: cambio de horario de verano (hora inexistente y repetida), cambio de zona, medianoche, 29 de febrero, alarma que cae exactamente en `now`, omisión de `ONCE` y `WEEKLY`, todos los días marcados, ningún día marcado (inválido).

---

## 9. Programación y `PendingIntent`s

| Tipo | URI de datos | Acción |
|---|---|---|
| Regular | `alarmapp://alarm/{id}/REGULAR` | Dispara la alarma |
| Posposición | `alarmapp://alarm/{id}/SNOOZE` | Dispara tras posponer |
| `showIntent` | — | Abre la app desde el icono de "próxima alarma" del sistema |

Todos con `FLAG_IMMUTABLE`. `AlarmScheduler` es idempotente: programar dos veces la misma alarma reemplaza, nunca duplica. Usar extras actualizables por el creador con FLAG_UPDATE_CURRENT y conservar FLAG_IMMUTABLE y las URI de D-02. Descartar entregas sin coincidencia de identidad, revisión, instante y estado. Las acciones incluyen la identidad de sesión para evitar detener una alarma posterior.

### Entrega y recuperación

1. Serializar ediciones, reconciliación y entregas. Persistir intención de programación antes de llamar al sistema. Reintentar pendientes al reconciliar. Comprobar acceso y capturar fallos de programación sin silenciar la entrega actual válida.
2. Al primer disparo válido reunir los pendientes válidos del mismo instante UTC, incluso si sus receptores aún no llegaron. AlarmPlaybackManager aplica menor id sin espera. Para empate del mismo id preferir REGULAR. Reclamar atómicamente el grupo, consumir cada tipo y registrar perdedoras una vez. Reprogramar todas las regulares antes del audio. SNOOZE consume solo snoozeUntil y conserva el contador. Ignorar duplicados. Una entrega anterior tardía nunca sustituye a una posterior ya activa.
3. Un instante posterior interrumpe la sesión previa y libera sus recursos antes de reproducir. Detener, expirar o interrumpir cierra la sesión y reinicia su contador. Ante muerte del proceso reconciliar reclamaciones huérfanas como MISSED si no tienen cierre y no hay sesión viva.
4. Tras primer desbloqueo, actualización, ajuste horario, cambio de zona, concesión de acceso y apertura, revisar el registro antes de recalcular. En reinicio registrar cada vencida no omitida una vez, reconstruyendo repeticiones desde el pendiente con la zona registrada. No reproducir atrasadas. Conservar posposiciones futuras aunque enabled sea falso. En cambio de zona recalcular hora local, conservar instantes absolutos de posposición y comparar omisión por instante. En apertura ordinaria evitar consumir un disparo en tránsito como perdido. Reconciliar el estado deseado con el sistema sin cancelar indiscriminadamente.
5. Persistir el siguiente pendiente en la misma transacción que consume el anterior. Ante fallo entre Room y AlarmManager reintentar al siguiente evento de recuperación y mostrar la limitación. El registro no garantiza ejecución si el proceso muere antes de programar.

---

### Fase 2 · Coordinación y protección de entregas

AlarmScheduler implementa AlarmEngine y serializa mutaciones, disparos, cierre y reconciliación mediante un mutex de proceso. AlarmRepository agrupa las operaciones de las tres tablas relacionadas en transacciones Room. Los comandos de edición comparan la versión observada con la persistida. DeleteAlarm elimina los datos y cancela las dos identidades. El grupo se obtiene por instante persistido, se reclama una sola vez y se avanza antes de abrir el reproductor. El registro operativo conserva la identidad. nextTriggerAt solo facilita la presentación.

La comparación de alarmId, kind, revisión e instante descarta duplicados. Detener y Posponer exigen la clave de sesión. AlarmPlaybackManager controla el reproductor y el temporizador monotónico. El servicio mantiene el primer plano y un WakeLock acotado. Los fallos de inicio se delegan al mismo flujo de entrega, sin audio. Los avisos y la actividad pueden no estar disponibles sin cancelar la reproducción.

En la apertura ordinaria se programa una reevaluación en el proceso al vencer DELIVERY_GRACE_MS (60 000 ms desde la hora prevista). Si el proceso desaparece, la próxima reconciliación retoma los pendientes. El reinicio usa el instante y la zona registrados sin gracia. Separar Clock UTC de TimeZoneProvider evita retener una zona antigua.

## 10. Pruebas y capas de abstracción

| Abstracción | Envuelve | Permite probar |
|---|---|---|
| `Clock` (`java.time`) | Hora actual | Cálculo de ocurrencias, cambios de horario |
| `AlarmClockGateway` | `AlarmManager` | Programación, cancelación, omisión sin dispositivo |
| `AudioPlayer` / factoría | `ExoPlayer` | Coincidencias, rampa, fallback, liberación de recursos |
| `VibratorGateway` | `Vibrator` | Amplitud, cancelación |
| `PermissionChecker` | APIs de permisos | Flujos de permiso denegado |

- **Unitarias:** calculador, casos de uso, reglas de coincidencia, rampa de volumen, sorteo de sonidos, validación de respaldo.
- **Instrumentadas:** Room (DAOs, relaciones, migraciones), DataStore, importación de archivos.
- **Manuales en dispositivo real (obligatorias por fase):** alarma con app cerrada, pantalla bloqueada, tras reinicio, en Doze, con otra app de audio sonando, con llamada entrante.

---

## 11. Manifiesto (componentes)

- `MainActivity`.
- `AlarmActivity`: `showWhenLocked`, `turnScreenOn`, excluida de recientes; recibe el *full-screen intent*.
- `AlarmReceiver` y `AlarmActionReceiver` (acciones de la notificación): no exportados.
- `BootReceiver`: `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `TIME_SET`, `TIMEZONE_CHANGED`, `ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED`.
- `AlarmService`: `foregroundServiceType="mediaPlayback"`, no exportado.
- Permisos según la tabla de la sección 7 de `PROJECT_SPECIFICATION.md`.
- Canales de notificación: alarma activa (importancia alta) y avisos informativos (baja).

---

## 12. Audio y vibración

**Audio:** `AudioAttributes` con uso `ALARM`; foco `GAIN_TRANSIENT_EXCLUSIVE`; una instancia de `ExoPlayer` por reproducción, liberada siempre al terminar. Rampa lineal por temporizador de corrutina sobre `player.volume`. Ante error de reproducción, cambio inmediato al sonido de respaldo (D-11).

**Vibración:** `VibrationEffect.createWaveform(timings, amplitudes, repeat)` con amplitud según D-14. Sin control de amplitud, `createWaveform(timings, repeat)`. Cancelación inmediata con `cancel()`.

---

## 13. Concurrencia e inyección

- Hilt: `@HiltAndroidApp`, y `@AndroidEntryPoint` en `Activity`, `Service` y `BroadcastReceiver`.
- Dispatchers inyectables (`IO`, `Default`, `Main`) para pruebas.
- `AlarmPlaybackManager` y `AlarmScheduler` son `@Singleton`.
- Los `BroadcastReceiver` usan `goAsync()` solo si necesitan acceso breve a Room; el trabajo largo vive en el servicio.
- Flujos de UI con `StateFlow` y `collectAsStateWithLifecycle`.

---

## 14. Validación de Fase 0

Decisiones y fuentes oficiales en `PROJECT_SPECIFICATION.md` §§4 y 7. El identificador es `com.alarmup.app`.

Escenarios aprobados en `DEVELOPMENT_PLAN.md`. Implementar Room y exportar JSON únicamente en Fase 1.
