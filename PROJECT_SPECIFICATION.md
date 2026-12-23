# PROJECT_SPECIFICATION — App Android de alarmas personalizables

> **Versión 2.1** · 2026-12-18 · Fases 0 y 1 validadas · Fase 2 en desarrollo
> Prompt maestro del proyecto. Define **qué** se construye. El **cómo** está en `ARCHITECTURE.md` y el **cuándo** en `DEVELOPMENT_PLAN.md`.
> Identificador aprobado para APK y Google Play `com.alarmup.app`. Aplicar también al namespace en Fase 1.

---

## 0. Cómo usar este documento

**Para la IA (obligatorio al iniciar cada sesión):**

1. Lee en este orden: `AGENTS.md` → este documento → `ARCHITECTURE.md` → `DESIGN.md` → `DEVELOPMENT_PLAN.md` → `KNOWN_ISSUES.md` → últimas entradas de `CHANGELOG.md`.
2. Si dos documentos se contradicen, o algo es ambiguo, **detente y pregunta**. No resuelvas conflictos por tu cuenta.
3. No cambies una decisión `D-xx` sin justificarla por escrito y recibir aprobación.
4. Prioridad absoluta, en este orden: **(1)** la alarma se programa y suena a la hora correcta, **(2)** los permisos se gestionan bien, **(3)** el audio es fiable, **(4)** todo lo demás.
5. Nunca generes toda la aplicación de una vez. Trabaja solo en la fase que el humano autorice.

**Para el humano:** no avances de fase hasta que la anterior compile, sus pruebas pasen y hayas probado en un dispositivo real. Haz un commit y una etiqueta Git al cerrar cada fase.

---

## 1. Visión y alcance

Aplicación **nativa de Android** para crear, administrar y personalizar alarmas: múltiples alarmas independientes, sonidos propios, patrones de vibración, volumen individual, modo claro/oscuro y respaldo de datos.

No es un prototipo visual: **toda funcionalidad implementada debe funcionar de verdad**. La alarma debe activarse con la app cerrada, en segundo plano y con la pantalla bloqueada, dentro de las capacidades y restricciones de Android.

**Fuera de alcance (no implementar):**
- Administradores de temas, temas ilimitados, selector de color libre o personalización visual avanzada.
- Etiquetas, categorías o clasificación de sonidos.
- Sincronización en la nube, cuentas de usuario, acceso a Internet.
- Garantías con el dispositivo apagado, tras detención forzada de la app o ante restricciones agresivas del fabricante.
- Cualquier característica no contemplada aquí sin justificar antes su necesidad y recibir aprobación.

---

## 2. Glosario (definiciones normativas)

| Término | Significado |
|---|---|
| **Alarma** | Configuración persistente (hora, repetición, sonido, volumen, vibración, posposición). |
| **Ocurrencia** | Un instante concreto en el que una alarma debe sonar (una fecha y hora). Una alarma recurrente genera muchas ocurrencias. |
| **Activación / disparo** | El momento en que una ocurrencia llega y la alarma empieza a sonar. |
| **Desactivar** | Deshabilita la alarma hasta que el usuario la vuelva a activar. |
| **Omitir próxima** | Cancela **solo** la siguiente ocurrencia regular; la alarma sigue activada. |
| **Detener** | Finaliza una alarma que ya está sonando. |
| **Posponer** | Silencia la alarma que suena y programa un nuevo disparo tras el tiempo configurado. |
| **Interrumpir** | Una alarma deja de sonar porque otra toma su lugar (coincidencia). |
| **Perdida (missed)** | La alarma sonó y expiró sin acción del usuario, o su ocurrencia pasó sin poder sonar. |

---

## 3. Stack tecnológico (obligatorio)

Kotlin · Jetpack Compose · Material Design 3 · MVVM con principios de Clean Architecture · Room · DataStore · Hilt · `AlarmManager` · AndroidX Media3 ExoPlayer · Navigation Compose · Coroutines y Flow · Storage Access Framework · Gradle Kotlin DSL (con version catalog `libs.versions.toml`).

Usar solo APIs oficiales de Android. Un único módulo Gradle `:app` con límites estrictos entre paquetes.

---

## 4. Decisiones de diseño

Estas decisiones afectan al motor aunque su interfaz llegue en fases posteriores. Se cierran en la Fase 0 y se respetan desde la Fase 1.

### 4.1 Plataforma y tiempo

- **D-01 Versiones de Android [FIJADA].** `minSdk 26` (canales de notificación, `VibrationEffect` con amplitud, `java.time` sin desugaring). `targetSdk 37` y `compileSdk 37.1`. Ajuste aprobado en Fase 1 por el requisito de compilación de [Compose UI 1.13.1 estable](https://developer.android.com/jetpack/androidx/releases/compose-ui). Proteger las APIs posteriores al mínimo según su disponibilidad, incluidas las de revisiones menores. Lint `NewApi` sin supresiones.
- **D-02 Mecanismo de programación [FIJADA].** `AlarmManager.setAlarmClock()` como mecanismo primario (exento de Doze; el sistema lo reconoce como "próxima alarma"). Un `PendingIntent` por alarma y por tipo (`REGULAR`, `SNOOZE`), identificados con URI de datos `alarmapp://alarm/{id}/{kind}` y `FLAG_IMMUTABLE`. Usar otro mecanismo exige justificación.
- **D-03 Tiempo [FIJADA].** `java.time` con `Clock` UTC inyectable y `TimeZoneProvider` consultado en cada cálculo. La alarma guarda hora y minuto de pared local; la zona es la del sistema. Un `NextOccurrenceCalculator` puro (sin Android) calcula ocurrencias, resolviendo horas inexistentes o repetidas por cambio de horario. Los cambios de hora, zona o horario de verano provocan recálculo.
- **D-04 Fuente de verdad [FIJADA].** Room guarda la configuración y el estado mínimo (`skippedTriggerAt`, `snoozeUntil`, `snoozesUsed`). La próxima activación **siempre se calcula** a partir de eso. `nextTriggerAt` es solo una caché derivada, nunca fuente de verdad.
- **D-05 Tipos de repetición [FIJADA].** Solo dos: `ONCE` (sin fecha: próxima vez que llegue esa hora; con fecha: ese día) y `WEEKLY` (máscara de días de la semana). "Alarma recurrente" y "días de repetición" son lo mismo. Son mutuamente excluyentes.

### 4.2 Omitir, posponer, desactivar, detener

- **D-06 Semántica de omitir [FIJADA].**
  - Omitir guarda en `skippedTriggerAt` el instante de la próxima ocurrencia **regular** (las posposiciones no cuentan).
  - El calculador devuelve la primera ocurrencia futura distinta de `skippedTriggerAt`.
  - Alarma `WEEKLY`: sigue activada y las siguientes repeticiones quedan intactas. Pasado el instante omitido, el valor se limpia.
  - Alarma `ONCE`: su única ocurrencia se cancela, la alarma queda deshabilitada y se registra `SKIPPED`.
  - Se puede **deshacer** la omisión mientras su instante no haya pasado.
  - La tarjeta de la alarma muestra visualmente que la próxima activación fue omitida y cuándo sonará la siguiente.
- **D-07 Posponer [FIJADA].** Estado `snoozeUntil` y `snoozesUsed`. Al posponer se reserva la ocurrencia, se programa `SNOOZE` para `ahora + snoozeMinutes` y se confirman juntos el pendiente, el incremento del contador y `SNOOZED`. Solo entonces cesan audio y vibración. Ante un fallo se compensa la reserva, se conserva la reproducción y se muestra el error. La recuperación incluye posposiciones de `ONCE` ya deshabilitadas por consumo. Si se alcanzó `maxSnoozes`, el botón no se ofrece. `maxSnoozes = 0` desactiva la posposición en esa alarma. Al detener o cancelar, `snoozesUsed` vuelve a 0. Una posposición no altera la ocurrencia regular ni la omisión.
- **D-08 Matriz de acciones [FIJADA].**

| Acción | Ocurrencia regular | Posposición pendiente | Omisión | Historial |
|---|---|---|---|---|
| **Desactivar** | Cancelada | Cancelada | Se limpia | — |
| **Reactivar** | Se recalcula desde cero | — | — | — |
| **Omitir próxima** | Se salta solo la siguiente | Se mantiene | Se fija | `SKIPPED` |
| **Posponer** | Sin cambios | Se crea/actualiza | Sin cambios | `SNOOZED` |
| **Detener** (sonando) | `WEEKLY`: ya programada la siguiente · `ONCE`: queda deshabilitada | Se cancela | Sin cambios | `STOPPED` |
| **Editar hora/días/fecha** | Se recalcula y reprograma | Se cancela | Se limpia | — |
| **Editar otros ajustes** | Sin cambios | Sin cambios | Sin cambios | — |
| **Eliminar** | Cancelada | Cancelada | — | Se conserva con nombre guardado |

- **D-09 Reprogramar antes de sonar [FIJADA].** Al recibir un disparo, **antes** de reproducir nada, se programa la siguiente ocurrencia (`WEEKLY`) o se deshabilita la alarma (`ONCE`). Así un fallo durante la reproducción no deja la alarma sin futuro.

### 4.3 Coincidencias

- **D-10 Reglas de prioridad [FIJADA].**
  - Se permite crear alarmas con la misma hora.
  - `AlarmPlaybackManager` es el **único dueño** del estado "sonando".
  - Disparos válidos con el mismo instante UTC programado se resuelven juntos, sin espera fija: gana la alarma de menor `id` (la creada antes). Las demás no suenan; se registra `INTERRUPTED` con motivo `COINCIDENCE` y se mencionan en la pantalla de alarma activa.
  - Un disparo con instante programado posterior mientras otra suena **interrumpe** a la actual: se detienen su audio y vibración, se liberan sus recursos, se registra `INTERRUPTED` con motivo `REPLACED_BY_NEWER` y **no se reanuda**.
  - Una posposición que dispara compite igual que cualquier otro disparo.

### 4.4 Fiabilidad, audio y vibración

- **D-11 La alarma nunca queda muda [FIJADA].** Si el sonido falta, está dañado, es incompatible, o falla durante la reproducción, se intenta el WAV incluido en `res/raw` y después el tono de alarma predeterminado del sistema. Cada fuente se intenta una vez por sesión. Se mantiene la vibración si está activa y se conserva el plazo original. Se registra el error y se avisa al usuario después.
- **D-12 Volumen [FIJADA].** Ganancia con `ExoPlayer.volume` (0.0–1.0) y `AudioAttributes` con uso `ALARM`. No se modifica el volumen del sistema. Si el volumen del flujo de alarmas del sistema está en 0, no se toca: se advierte al usuario en el editor y en Permisos. Foco de audio: la alarma lo solicita de forma exclusiva y continúa ante pérdidas transitorias, salvo una llamada entrante (pausar y reanudar si el sistema permite identificarla y se recupera el foco con la misma sesión activa. El foco por sí solo no identifica una llamada. Sin añadir permisos telefónicos, respetar las restricciones del sistema y documentar los casos indistinguibles).
- **D-13 Incremento progresivo [FIJADA].** La especificación original pedía "duración" y "velocidad" del incremento; son redundantes. Se unifican en un único parámetro `rampDurationSec` con curva lineal. `volumen inicial` solo aplica con incremento activado. Con incremento desactivado, suena a `volumen máximo` constante.
- **D-14 Vibración [FIJADA].** Un patrón es una lista de pares (vibrar ms, pausa ms) más `repeatCount` (N, o infinito hasta detener). La intensidad global solo ajusta la **amplitud**, nunca tiempos, pausas ni repeticiones: Débil ≈ 85, Normal ≈ 170, Fuerte ≈ 255 (valores iniciales, afinar en dispositivo real). Sin `hasAmplitudeControl()`, se vibra al único nivel del dispositivo y la interfaz lo explica. Desactivada anula toda vibración de alarmas. Usar atributos de uso `ALARM`.
- **D-15 Sonidos aleatorios [FIJADA].** `lastPlayedSoundId` se persiste por alarma. El sorteo excluye el último si hay más de un candidato. El modo favoritos sortea entre los sonidos marcados como favoritos **en el momento del disparo**; si no hay ninguno, se usa el sonido por defecto.
- **D-16 Archivos de sonido [FIJADA].** Importación con SAF; copia a `filesDir/sounds/{uuid}.{ext}`; se valida abriéndolo con Media3 y leyendo su duración **antes** de aceptarlo. Máximo por archivo de 30 MB (30 000 000 bytes). Si un sonido se elimina, se quita de todas las selecciones; una alarma que queda sin sonidos usa el sonido por defecto global.

### 4.5 Recuperación, historial y respaldo

- **D-17 Recuperación [FIJADA].** Un receptor atiende `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `TIME_SET`, `TIMEZONE_CHANGED` y, donde aplique, el cambio de estado del permiso de alarmas exactas. Todos llaman a `AlarmScheduler.rescheduleAll()`, que es idempotente. Además se ejecuta una reconciliación (`reconcile()`) al iniciar la app y al volver de Ajustes. Las ocurrencias que pasaron con el dispositivo apagado **no suenan**: se registra `MISSED` y se programa la siguiente.
- **D-18 Historial [FIJADA].** Tabla `alarm_history` desde el motor (Fase 2). Eventos: `TRIGGERED`, `STOPPED`, `SNOOZED`, `SKIPPED`, `INTERRUPTED` (con motivo) y `MISSED` (este último se añade a la lista original porque hay que representar alarmas que expiran sin acción). El fin natural sin interacción produce `MISSED / PLAYBACK_COMPLETED` y el plazo máximo produce `MISSED / AUTO_EXPIRED`. Retención de los últimos 500 registros. La pantalla de historial llega en la Fase 7, pero el registro empieza antes.
- **D-19 Respaldo [FIJADA].** ZIP con `manifest.json` (`formatVersion`, `appVersion`, `schemaVersion`, `createdAt`, contadores, SHA-256 de cada audio), `alarms.json`, `sounds.json`, `vibration_patterns.json`, `settings.json` (preferencias y apariencia) y `audio/{uuid}.{ext}`. Alarmas, sonidos y patrones tienen `uuid` estable. Al importar: validar manifiesto, versión (rechazar una `formatVersion` mayor que la soportada) y checksums; resolver conflictos por `uuid` preguntando al usuario (omitir / reemplazar / importar como copia); por defecto **nunca sobrescribir**; importar en una transacción de Room y mover los archivos desde una carpeta temporal al final. El historial no se exporta.
- **D-20 Esquema y migraciones [FIJADA].** El esquema completo de Room v1 se define en la Fase 1 según `ARCHITECTURE.md`. `exportSchema = true` con los JSON en el repositorio. Desde el primer cambio de esquema se escriben migraciones con pruebas (`MigrationTestHelper`); sin migración destructiva en debug para no ocultar errores.

### Precisiones de implementación aprobadas en Fase 2

- **D-02 y permisos.** Si falta acceso exacto al crear, guardar la nueva alarma desactivada y explicarlo. Una revocación posterior conserva `enabled` y bloquea la programación hasta recuperar acceso. Reconciliar al volver y al recibir la concesión. Denegar notificaciones no cancela el audio.
- **D-08.** Duplicar crea una copia apagada con ID y UUID nuevos, sin historial ni estado de ejecución. Editar la hora o desactivar invalida las entregas previas. Eliminar cancela ambas identidades de PendingIntent y conserva el historial.
- **D-09 y D-10.** En Fase 2 se consume el grupo completo por instante UTC sin espera fija, se actualizan todas sus recurrencias y se registra INTERRUPTED por coincidencia o reemplazo. Una entrega antigua no desplaza una sesión posterior.
- **D-11 a D-13 y D-18.** Tono WAV original incluido, en bucle, ganancia 1, sin rampa ni cambios al volumen del sistema. Al alcanzar 300 segundos de tiempo monotónico se libera la sesión y se registra MISSED con AUTO_EXPIRED.
- **D-17.** En reconciliación ordinaria conservar los pendientes en tránsito hasta 60 segundos después de su hora y reevaluar entonces. La entrega válida no espera. Tras reinicio no se aplica esa tolerancia.
- La presentación mínima sobre el bloqueo y Detener desde la notificación se adelantan a Fase 2. La reproducción es independiente de la apertura de la actividad. El diseño final, Posponer, foco de audio avanzado, vibración y comunicación visual de coincidencias siguen en Fase 3.

### 4.6 Otras

- **D-21 Sin permisos innecesarios [FIJADA].** Sin `INTERNET`, sin permisos de almacenamiento, sin `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`. Sobre la batería solo se informa y se ofrece un atajo a los ajustes de la app.
- **D-22 Paleta de acentos [FIJADA].** Paleta fija de ocho colores (azul, morado, verde lima, turquesa, naranja, rosa, rojo e índigo) por modo, no selector libre, para garantizar contraste.
- **D-23 Respaldo automático excluido [FIJADA].** Excluir los datos de copias automáticas y transferencias de dispositivo. Usar `allowBackup=false`, `fullBackupContent` en API 26–30 y `dataExtractionRules` desde Android 12 para nube y transferencia. En un teléfono nuevo solo se recuperan alarmas importando el ZIP de D-19 (Fase 7).

---

## 5. Requisitos funcionales

### 5.1 Administración de alarmas
Crear, editar, eliminar, activar/desactivar individualmente, duplicar; nombre personalizado; hora y minutos; días de repetición; fecha específica (D-05); consultar próxima activación y tiempo restante. Cada alarma tiene configuración independiente que sobrevive al cierre y reinicio de la app.

### 5.2 Omitir próxima activación
Ver D-06 a D-08. Disponible desde la pantalla principal, para WEEKLY y ONCE con o sin fecha. Debe cancelar la ocurrencia en `AlarmManager`, mantener intactas las demás, mostrarse visualmente y registrarse en el historial. Distinguir claramente **Desactivar / Omitir próxima / Detener**.

### 5.3 Coincidencias entre alarmas
Ver D-10. Reproducción exclusiva, regla determinista de prioridad, interrupción limpia de recursos, registro en historial, sin reanudar. La gestión está **centralizada** en `AlarmPlaybackManager`.

### 5.4 Biblioteca de sonidos

**5.2 A (B1–B4).** Favoritos persistentes por copia incluso si falta el archivo. Búsqueda parcial por nombre, sin distinguir mayúsculas ni acentos habituales, conservando ñ y n distintas y símbolos literales. Todos y Favoritos combinables con la consulta. Información contextual a partir de metadatos existentes y disponibilidad.

**5.2 B (B5–B13 aprobadas el 2026-12-22).** Reproducir una vez sin bucle con volumen multimedia, pausa manual con posición. Detener al perder foco, salir de Sonidos, pasar a segundo plano o si el filtro oculta el sonido. Conservar en rotación solo con sesión válida y segura. Excluir durante importaciones. B13 requiere un hilo dedicado por sesión de biblioteca y comprobar su liberación. La alarma real tiene prioridad desde la recepción y nunca espera a la biblioteca. Sin reanudación automática.

**Precisiones aprobadas para 5.1 (A1–A10).** SAF individual y múltiple, procesado secuencial, sin tope adicional de cantidad. Deciden los bytes leídos, hasta 30 000 000 inclusive. Duración positiva conocida y audio compatible sin vídeo. La inspección inicial no certifica integridad completa. Se permiten copias independientes con UUID nuevos y nombres repetidos. Nombre Unicode sin extensión de audio, hasta 100 caracteres visibles, truncado al importar. Cancelar conserva lo confirmado. Tras muerte del proceso se recuperan residuos al visitar la biblioteca, sin reanudar el lote. Los registros sin archivo se conservan como no disponibles. La interpretación de D-15 para copias idénticas se evaluará en 5.3.
Sección independiente: importar (MP3, WAV, OGG, FLAC, M4A según compatibilidad del dispositivo), guardar, vista previa, renombrar, eliminar, favoritos, buscar, ver duración y formato, seleccionar para cada alarma. Ver D-16. Gestionar archivos eliminados, dañados o incompatibles.

### 5.5 Sonidos aleatorios
Cada alarma puede usar un conjunto de sonidos, con sorteo en cada activación, opción de solo favoritos y sin repeticiones consecutivas cuando haya alternativas. Independiente por alarma. Ver D-15.

### 5.6 Vibraciones personalizadas
Crear, guardar, previsualizar y reutilizar patrones (duración, pausas, repeticiones). Patrón propio por alarma; vibración activable por alarma. Incluir uno o dos patrones predefinidos.

### 5.7 Intensidad global de vibración
Cuatro niveles (Desactivada, Débil, Normal, Fuerte) en DataStore; probar el nivel, aplicar al instante, no alterar los patrones. Ver D-14. La vibración debe poder cancelarse de inmediato al detener la alarma.

### 5.8 Volumen
Por alarma: volumen inicial, volumen máximo, incremento progresivo (sí/no), duración del incremento, o volumen constante. Ver D-12 y D-13. Gestionar audio focus e interrupciones del sistema.

### 5.9 Reproducción de alarmas
Por alarma: sonido, volumen, vibración, bucle, duración máxima, incremento progresivo. Pantalla de alarma activa con **Posponer** (ver D-07) y **Detener**. La reproducción continúa en segundo plano mediante servicio en primer plano. Si la duración máxima expira sin acción: se detiene, se registra `MISSED` y la recurrencia continúa.

### 5.10 Preferencias globales
Valores iniciales para alarmas nuevas: volumen, sonido, vibración, intensidad global, tiempo y cantidad de posposiciones, incremento progresivo. Las alarmas existentes **no** cambian al modificar una preferencia global, salvo que el usuario pida expresamente aplicar un cambio a todas.

---

## 6. Apariencia

Solo modo claro y modo oscuro, con selección manual o automática (sistema). Un color de acento **independiente por modo** (por ejemplo azul en claro, morado en oscuro), que se aplica solo al cambiar de modo. Se usa en botones principales, interruptores, elementos seleccionados, indicadores y controles deslizantes. Paleta coherente con Material 3 y contraste adecuado (D-22).

---

## 7. Permisos y accesos

Un `PermissionManager` centralizado. **No** pedir todo al iniciar: pedir cada permiso cuando una funcionalidad lo necesite, con una explicación breve antes. Debe comprobar, detectar faltantes y denegados, guiar a Ajustes, reevaluar al volver, evitar solicitudes repetitivas y **nunca asumir que un permiso está concedido solo porque se pidió**.

| Permiso / acceso | Versiones | Tipo | Cuándo |
|---|---|---|---|
| `USE_EXACT_ALARM` | 33+ | Normal (apps de alarma/calendario) | Declarado, sin solicitud |
| `SCHEDULE_EXACT_ALARM` (`maxSdkVersion=32`) | 31–32 | Acceso especial, revocable | Si `canScheduleExactAlarms()` es falso al crear/activar. Revalidar antes de programar y al volver de Ajustes |
| `POST_NOTIFICATIONS` | 33+ | Runtime | Al crear la primera alarma, con explicación |
| `USE_FULL_SCREEN_INTENT` | 29+ (revocable en 34+) | Acceso especial | Comprobar `canUseFullScreenIntent()` |
| `FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | 28+ / 34+ | Normal | Declarado |
| `RECEIVE_BOOT_COMPLETED`, `VIBRATE`, `WAKE_LOCK` | todas | Normal | Declarado |

> Verificar esta tabla contra la documentación oficial vigente durante la Fase 0; las políticas cambian entre versiones.

### Precisiones aprobadas en Fase 4

Se conserva la estrategia de D-02. El estado efectivo se vuelve a consultar a Android, incluido el canal de alarmas desde API 26. Al crear o activar, se presenta como máximo una explicación contextual. Con notificaciones y pantalla completa denegadas, se advierte que los controles pueden no aparecer y se permite continuar o cancelar. Abrir AlarmUp recupera la sesión activa y las acciones permitidas. La expiración permanece vigente.

Los servicios distinguen declaración en el manifiesto, disponibilidad y ejecución. La información de batería se limita a las restricciones consultables y un acceso a la ficha de la aplicación (D-21). El volumen de alarmas a cero genera un aviso (D-12).

Fuentes de Android verificadas para la matriz de compatibilidad — [canales](https://developer.android.com/develop/ui/compose/notifications/channels), [acceso exacto](https://developer.android.com/develop/background-work/services/alarms), [notificaciones desde API 33](https://developer.android.com/develop/ui/views/notifications/notification-permission), [pantalla completa desde API 34](https://developer.android.com/about/versions/14/behavior-changes-14), [servicios](https://developer.android.com/develop/background-work/services/fgs/declare), [restricciones de actividad](https://developer.android.com/reference/android/app/ActivityManager#isBackgroundRestricted()) y [target 37](https://developer.android.com/about/versions/17/behavior-changes-17).

**Pantalla "Permisos"** (dentro de Configuración): estado de alarmas exactas, notificaciones, pantalla completa y servicios, con cuatro estados (Concedido / No concedido / Requiere configuración manual / No disponible), acceso a Ajustes y actualización automática al volver. Sin pantalla completa disponible, usar una notificación alternativa con acceso a la alarma.

**Verificación documental del 18 de diciembre de 2026 para APK y Google Play

- [Alarmas exactas](https://developer.android.com/develop/background-work/services/alarms). En API 26–30 no hay acceso especial. Desde 31 consultar `canScheduleExactAlarms()` y manejar revocaciones concurrentes. El límite 32 de la tabla corresponde a nuestra combinación de permisos. Desde 33 usamos únicamente `USE_EXACT_ALARM`. Al recibir `ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED` comprobar de nuevo y reconciliar. La revocación puede cancelar alarmas y detener el proceso sin aviso equivalente.
- [Política de Google Play](https://support.google.com/googleplay/android-developer/answer/9888170?hl=en). La función principal de alarma encaja en los usos admitidos de ambos accesos restringidos. Declarar usos de pantalla completa y servicio en Play Console y revalidar antes de publicar. La aprobación de la tienda sigue pendiente.
- [Notificaciones](https://developer.android.com/develop/ui/views/notifications/notification-permission) y [pantalla completa](https://developer.android.com/about/versions/14/behavior-changes-14). Denegar notificaciones permite iniciar el servicio y sigue siendo obligatorio adjuntar su notificación. Comprobar también el canal. En API 34+ ofrecer Ajustes si falta pantalla completa. Si tampoco se puede mostrar el aviso, mantener audio cuando sea posible y ofrecer Detener al abrir la aplicación. Avisar de la limitación antes de programar.
- [Inicio en segundo plano](https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start) y [tipo de servicio](https://developer.android.com/develop/background-work/services/fgs/service-types). El disparo exacto solicitado por el usuario permite iniciar el servicio desde segundo plano. Declarar tipo mediaPlayback y ambos permisos según la tabla. Para target 35+ está prohibido iniciar ese servicio desde BOOT_COMPLETED. El receptor solo reconcilia tras el [primer desbloqueo](https://developer.android.com/privacy-and-security/direct-boot). En segundo plano solicitar [foco de audio](https://developer.android.com/media/optimize/audio-focus) después de entrar en primer plano.

**Si un permiso es denegado:** sin cierres inesperados, sin bloquear lo que no dependa de él, informar qué queda limitado y cómo solucionarlo. No prometer que la app puede ignorar restricciones de Android.

---

## 8. Notificaciones y acciones rápidas

Notificación mientras una alarma está activa, con acceso directo a la pantalla de alarma y acciones **Posponer**, **Detener** y **Abrir**, que funcionan con la app en segundo plano. Respetar permisos y restricciones de notificaciones.

---

## 9. Pantallas

1. **Inicio:** lista de alarmas, próxima alarma, tiempo restante, activar/desactivar, omitir próxima, crear.
2. **Crear/Editar alarma:** una única hoja modal que se abre sobre la lista (ver `DESIGN.md`), con hora, nombre, días, fecha, sonido, vibración y posposición, y **opciones avanzadas desplegables** al final (volumen, incremento progresivo, bucle, duración, patrón, máximo de posposiciones, modo de sonido).
3. **Navegación:** cinco pestañas en una barra horizontal superior (Alarmas, Sonidos, Vibraciones, Historial, Ajustes) con cambio por toque o deslizado lateral. Apariencia, Permisos y respaldo son subpantallas de Ajustes.
4. **Biblioteca de sonidos.**
5. **Editor de vibraciones.**
6. **Configuración:** preferencias generales, valores predeterminados, intensidad de vibración.
7. **Apariencia.**
8. **Permisos.**
9. **Alarma activa:** información, Detener, Posponer.
10. **Historial:** activadas, detenidas, pospuestas, omitidas, interrumpidas, perdidas.

Interfaz moderna, minimalista, intuitiva y adaptable a distintos tamaños. Sin pantallas innecesarias ni configuraciones duplicadas.

---

## 10. Arquitectura interna (resumen)

Componentes centralizados, cada uno con responsabilidades únicas (detalle en `ARCHITECTURE.md`):

- **AlarmScheduler:** programar, cancelar, actualizar, recurrentes, fechas, omitir, recuperar tras reinicio, acceso a alarmas exactas.
- **AlarmPlaybackManager:** audio, reproducción exclusiva, volumen, incremento, interrupciones, audio focus, estado "sonando".
- **VibrationManager:** reproducir, patrones, intensidad global, capacidades del hardware, cancelar.
- **PermissionManager:** comprobar, solicitar, detectar denegados, accesos especiales, reevaluar.
- **SoundLibraryManager:** importar, almacenar, vistas previas, favoritos, eliminar, errores.
- **NotificationManager (de la app):** canales, notificación de alarma activa, acciones rápidas.
- **BackupManager:** exportar, importar, validar, versionar.

Room es la fuente principal de persistencia; DataStore guarda preferencias. Evitar duplicar responsabilidades entre ViewModels, pantallas, servicios y managers.

---

## 11. Segundo plano y recuperación

La alarma debe activarse con la app cerrada, en segundo plano y con la pantalla bloqueada, usando `AlarmManager`, `BroadcastReceiver`, servicio en primer plano, notificaciones y gestión de alarmas exactas. Recuperación tras reinicio según D-17. Considerar las diferencias entre versiones de Android.

**No se garantiza** funcionamiento con el dispositivo apagado, tras detención forzada, ni ante restricciones incompatibles del fabricante.

---

## 12. Persistencia

- **Room:** alarmas, sonidos, relaciones alarma↔sonidos, patrones de vibración, historial.
- **DataStore:** preferencias globales, intensidad de vibración, valores predeterminados, apariencia y acentos.
- **Archivos de audio** en almacenamiento privado de la app.
- Migraciones según D-20. Las configuraciones sobreviven al cierre y reinicio.

---

## 13. Importación y exportación

Ver D-19. Exporta alarmas, biblioteca de sonidos, archivos de audio, patrones, preferencias y apariencia. Detecta duplicados, valida el archivo, gestiona audios faltantes o incompatibles y no sobrescribe sin autorización.

---

## 14. Calidad y pruebas

Pruebas para: creación/edición/eliminación, recurrentes, fechas específicas, coincidencias, omisión, recuperación, programación exacta, reproducción exclusiva, interrupción de audio, cancelación de vibración, intensidad global, patrones, volumen individual, sonidos aleatorios, importación de archivos, persistencia, permisos, respaldo y recuperación tras reinicio.

- Lógica de tiempo y reglas de negocio: **pruebas unitarias** (con `Clock` falso).
- Room y migraciones: pruebas instrumentadas.
- **Cada fase se valida en al menos un teléfono real**, no solo en emulador (el emulador no reproduce Doze ni las restricciones de fabricantes).
- Gestionar errores de permisos, archivos dañados, fallos de reproducción y restricciones del sistema.

---

## 15. Reglas de desarrollo

- No generar toda la app de una vez; desarrollar por fases y no avanzar sin validar la anterior.
- Antes de cada fase: revisar estructura y código existente, **proponer un plan sin escribir código** y esperar aprobación.
- Si una funcionalidad entra en conflicto con la arquitectura actual, explicar el problema y proponer solución **antes** de modificar código.
- No modificar funcionalidades existentes innecesariamente; no duplicar código; no usar implementaciones simuladas para funciones reales; no dejar botones sin funcionalidad.
- Mantener el proyecto compilable al final de cada fase y la lógica de negocio separada de la interfaz.
- Usar componentes reutilizables; evitar complejidad innecesaria; documentar decisiones técnicas importantes.
- Al terminar cada fase, actualizar `CHANGELOG.md` y `KNOWN_ISSUES.md`.

---

## 16. Fases (resumen; detalle en `DEVELOPMENT_PLAN.md`)

| Fase | Contenido | Resultado |
|---|---|---|
| **0** | Arquitectura, decisiones abiertas, esquema de datos (sin funciones) | Documentos validados |
| **1** | Proyecto base, Hilt, Room (esquema completo), DataStore, navegación, pantallas vacías | Proyecto organizado y compilable |
| **2** | CRUD de alarmas, repetición, fechas, scheduler, permiso de alarmas exactas, recuperación tras reinicio y **una alarma mínima que suena y se detiene** | Alarmas programadas que suenan |
| **3** | Motor de reproducción completo, coincidencias, posponer/detener, notificaciones, historial | Reproducción fiable |
| **4** | Gestión centralizada de permisos y pantalla de estado | Permisos gestionados |
| **5** | Biblioteca de sonidos, aleatorios, vibraciones, intensidad global | Alarmas personalizables |
| **6** | Preferencias, valores predeterminados, apariencia y acentos | Configuración terminada |
| **7** | Omitir próxima (interfaz), historial (interfaz), acciones rápidas, cuenta regresiva, respaldo | Experiencia completa |
| **8** | Pruebas, optimización, compilación de release | Estable y distribuible |

Tras la Fase 3 existe una app de alarmas utilizable; lo demás se construye sobre algo que ya funciona.

---

## 17. Resultado esperado

Un proyecto Android funcional, organizado, mantenible y completamente implementado, con: administración completa de alarmas, programación fiable, biblioteca de sonidos, vibraciones personalizadas, intensidad global, volumen individual, configuraciones globales, omisión de próximas activaciones, permisos centralizados, notificaciones con acciones rápidas, modo claro y oscuro con acentos independientes, historial y copias de seguridad.

La prioridad absoluta es la estabilidad del motor de alarmas, la correcta gestión de permisos y la reproducción de audio. Sin añadir complejidad innecesaria ni convertir la app en un sistema de personalización excesivo.

---

## 18. Ambigüedades de la especificación original y cómo se resolvieron

| Ambigüedad | Resolución |
|---|---|
| "Alarmas recurrentes" y "días de repetición" parecían funciones distintas | Son la misma: `WEEKLY` (D-05) |
| "Duración" y "velocidad" del incremento de volumen | Un único parámetro `rampDurationSec` (D-13) |
| Regla de prioridad "determinista" sin definir | Definida en D-10 |
| Versiones de Android "a definir" | Propuesta en D-01 |
| Interacción entre posponer y omitir | D-07 y D-08 |
| Historial sin evento para alarmas que expiran | Se añade `MISSED` (D-18) |
| "Acciones rápidas" en Fase 7 vs. acciones de notificación en Fase 4 | Detener desde notificación en Fase 2 y acciones avanzadas en Fase 3. Inicio ofrece omitir y activar en tarjeta y duplicar desde el menú de edición. |
| Datos de omisión e historial llegaban tarde pero condicionan el motor | El modelo y la tabla existen desde las Fases 1–2 |
