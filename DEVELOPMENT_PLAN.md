# DEVELOPMENT_PLAN — Fases de desarrollo

> **v2.0** · 2026-12-13 · Qué se hace en cada fase, cómo se sabe que terminó y qué prompt usar.
> Requisitos en `PROJECT_SPECIFICATION.md`; arquitectura en `ARCHITECTURE.md`.

---

## 1. Reglas de avance

1. **Una fase a la vez.** No se empieza la siguiente hasta cumplir la *Definición de terminado* de la actual.
2. Cada fase pasa por el mismo ciclo: **plan sin código → aprobación → implementación → validación → cierre**.
3. **Cierre desde la Fase 1:** compila, pruebas automáticas pasan, lista de pruebas manuales hecha en un teléfono real, `CHANGELOG.md` y `KNOWN_ISSUES.md` actualizados, commit y etiqueta Git.
4. **Git:** rama `fase-N` por fase, merge a `main` al cerrar, etiqueta `fase-N-ok`. Commits con prefijo (`feat(f2): ...`, `fix(f3): ...`, `docs: ...`).
5. Si una fase revela que una decisión `D-xx` estaba mal, se **detiene el trabajo**, se documenta el problema, se corrige la decisión en `PROJECT_SPECIFICATION.md` y solo entonces se continúa.
6. Las pruebas se escriben **en la fase donde nace la funcionalidad**, no al final.

### Dispositivos de prueba
- Emuladores: API 26 (mínima) y la más reciente, para pruebas rápidas y unitarias/instrumentadas.
- **Al menos un teléfono real** para todas las pruebas manuales. Idealmente uno con Android 12–13 y otro con 14 o superior, y uno de un fabricante con gestión agresiva de batería.

---

## 2. Plantilla de prompt por fase

Copia, completa `N` y el nombre de la fase, y pégala al inicio de la sesión.

```
Lee AGENTS.md y, en el orden que indica, los documentos del proyecto.

Estamos en la FASE N — <nombre>. Objetivo, alcance y definición de terminado
están en DEVELOPMENT_PLAN.md.

PASO 1 (ahora, sin escribir código):
- Revisa la estructura y el código existente.
- Lista los archivos que vas a crear o modificar y por qué.
- Señala conflictos con la arquitectura o con alguna decisión D-xx.
- Señala cualquier ambigüedad y hazme las preguntas necesarias.
- Propón el orden de implementación en pasos pequeños.
Espera mi aprobación antes de continuar.

PASO 2 (solo cuando yo apruebe):
- Implementa únicamente esta fase.
- Mantén el proyecto compilable en cada paso.
- Escribe las pruebas de la fase.
- Al terminar: resume qué se hizo, qué no, cómo ejecutar las pruebas, la lista
  de pruebas manuales que debo hacer, y actualiza CHANGELOG.md y
  KNOWN_ISSUES.md.

No avances a otra fase. No cambies decisiones D-xx sin justificarlo y esperar
mi aprobación.
```

---

## 3. Fases

### Fase 0 — Arquitectura y decisiones *(sin funcionalidades)*

**Objetivo:** validar y cerrar el diseño antes de escribir código.

**Entregables**
- `ARCHITECTURE.md` revisado y corregido (el borrador v0 es el punto de partida).
- Todas las decisiones **[CONFIRMAR]** resueltas y actualizadas en `PROJECT_SPECIFICATION.md`.
- Tabla de permisos verificada contra la documentación vigente.
- Esquema de Room v1 aprobado.
- `applicationId` y valores de `minSdk`/`targetSdk` decididos.

**Definición de terminado**
- [x] No quedan decisiones `[CONFIRMAR]` sin resolver.
- [x] El humano aprobó el esquema de datos y los flujos.
- [x] La lista de riesgos está volcada en `KNOWN_ISSUES.md`.
- [ ] Repositorio Git inicializado con los siete documentos y etiqueta `fase-0-ok`. Diferido por el usuario.

#### Prompt de la Fase 0

```
Lee AGENTS.md y PROJECT_SPECIFICATION.md completo, luego ARCHITECTURE.md
(borrador v0) y DEVELOPMENT_PLAN.md.

Estamos en la FASE 0. No escribas código de funcionalidades ni crees el
proyecto Android todavía.

Tu tarea es REVISAR críticamente el diseño existente:

1. Busca errores, contradicciones y huecos en la especificación y en el
   borrador de arquitectura. Prioriza todo lo que pueda hacer que una alarma
   no suene o suene tarde.
2. Verifica contra la documentación oficial de Android vigente: permisos y
   accesos especiales por versión (alarmas exactas, notificaciones, pantalla
   completa), servicios en primer plano de tipo mediaPlayback iniciados desde
   una alarma, y comportamiento tras reinicio. Dime qué de la tabla de
   permisos está desactualizado o incorrecto.
3. Para cada decisión marcada [CONFIRMAR], dame tu recomendación con
   justificación y las alternativas. Yo decidiré.
4. Revisa el esquema de Room: ¿falta algo para omitir próxima, posponer,
   historial, sonidos aleatorios o respaldo? Propón cambios concretos.
5. Revisa los flujos (disparo, coincidencias, recuperación tras reinicio) y
   dime qué casos límite faltan.
6. Propón el applicationId y confirma minSdk/targetSdk.
7. Revisa DEVELOPMENT_PLAN.md: ¿el orden de fases es correcto?

Entrega:
- Una lista numerada de hallazgos, ordenados por gravedad.
- Las preguntas que necesitas que yo responda.
- Una vez yo responda, las versiones actualizadas de los documentos.

No cambies decisiones sin justificarlas. Si algo es ambiguo, pregunta.
```

---

### Pruebas de escritorio de Fase 0

Recorrer cada caso con ARCHITECTURE §§4–9. Comparar el estado final, historial y efecto externo. Automatizar al implementar la función.

| ID | Preparación y acción | Resultado esperado | Fase |
|---|---|---|---|
| F0-01 | ONCE sin fecha para hoy 07:00, reinicio y desbloqueo 08:00, reconciliar dos veces | Un MISSED, deshabilitada, sin disparo mañana | 2 |
| F0-02 | WEEKLY lunes y martes, omitir lunes y cambiar nombre | Se conserva omisión y suena martes. Editar hora limpia omisión y posposición | 2 y 7 |
| F0-03 | ONCE suena 07:00, posponer diez minutos, reiniciar y desbloquear 07:05 | Regular deshabilitada, una SNOOZE 07:10 con contador 1 | 3 |
| F0-04 | IDs 9 y 3 con igual instante, llega 9 primero y se repite | Solo suena 3, una interrupción para 9, ambas recurrencias avanzan | 3 |
| F0-05 | Cambiar 07:00 a 08:00 y entregar revisión anterior | Descartar sin audio ni cambios a la programación nueva | 2 |
| F0-06 | Denegar notificaciones y pantalla completa, conservar exactas | Servicio con notificación obligatoria, audio y Detener desde la app, sin prometer aviso visible | 2 y 3 |
| F0-07 | Perder acceso exacto en API 32 y recuperarlo dos veces | Informar, revalidar y restaurar una vez por tipo | 2 |
| F0-08 | Omitir ONCE y deshacer antes del vencimiento | Conservar ancla, reactivar una vez y conservar SKIPPED como registro | 7 |
| F0-09 | Importar con IDs ocupados y cortar tras confirmar Room | Completar archivos y preferencias al recuperar, relaciones por UUID, sin sobrescritura implícita | 7 |
| F0-10 | Revisar §§3 y 6 de DESIGN con texto grande | Hora legible, Deshacer coherente y Detener accesible. Comprobar al 200 % en dispositivo cuando exista UI | 1–3 y 8 |

Conservar el orden de fases. Adaptar la plantilla existente en Fase 1, incluidos paquetes y respaldo automático. Desde Fase 2 usar PermissionManager mínimo y acceso a Detener al abrir la app. Fase 4 amplía el mismo gestor. Los componentes de vista previa no exponen acciones pendientes en producción.

### Fase 1 — Estructura y arquitectura

**Objetivo:** proyecto organizado y compilable, con la base técnica lista.

**Alcance**
- Proyecto Android con Gradle Kotlin DSL y `libs.versions.toml`.
- Hilt, Room con el **esquema v1 completo** (todas las entidades y DAOs necesarios), DataStore.
- Interfaces `Clock`, `AlarmClockGateway`, `AudioPlayer`, `VibratorGateway`, `PermissionChecker` con implementaciones reales cuando se usen y dobles solo en pruebas.
- Navegación según `DESIGN.md`: cinco pestañas superiores con deslizado lateral (Alarmas, Sonidos, Vibraciones, Historial, Ajustes) y las subpantallas de Ajustes como **estructura** (marcadas visiblemente como "pendiente de Fase N", sin botones falsos).
- Tokens de diseño (`ui/theme`) y el inventario de componentes reutilizables de `DESIGN.md` §9, cada uno con sus `@Preview` (claro, oscuro, texto grande, varios acentos).
- Tema Material 3 básico claro/oscuro del sistema.
- Infraestructura de pruebas (JUnit, Turbine o equivalente, Room en memoria).

**Fuera de alcance:** lógica de alarmas, audio, permisos, vibración.

**Definición de terminado**
- [x] `assembleDebug`, lint y pruebas unitarias pasan.
- [x] La app arranca y se navega entre todas las pantallas.
- [x] La base de datos se abre y los DAOs se prueban con una prueba instrumentada.
- [x] DataStore lee y escribe una preferencia de prueba.
- [x] Esquema exportado a `app/schemas/`.
- [x] Estructura de paquetes igual a `ARCHITECTURE.md` (o con las diferencias justificadas y documentadas).

**Pruebas manuales:** instalar en el teléfono real, abrir, navegar, rotar, cerrar y reabrir.

---

### Fase 2 — Motor de alarmas *(incluye una alarma mínima que suena)*

**Objetivo:** alarmas que se crean, se programan correctamente y **suenan de verdad**.

**Alcance**
- `NextOccurrenceCalculator` completo, con `skippedTriggerAt` ya soportado (sin interfaz de omitir todavía).
- Crear, editar, eliminar, activar/desactivar y duplicar alarmas; hora, nombre, días, fecha específica.
- Pantalla de inicio con lista, próxima alarma y tiempo restante (se refresca cada minuto).
- `AlarmScheduler` con `setAlarmClock()`, `PendingIntent`s por URI, `rescheduleAll()`, `reconcile()`.
- `BootReceiver` (reinicio, actualización, cambio de hora y zona).
- Gestión **mínima** del permiso de alarmas exactas y de notificaciones (comprobar y llevar a Ajustes). La pantalla completa de permisos llega en la Fase 4.
- **Alarma mínima:** `AlarmReceiver` → `AlarmService` (primer plano) → sonido por defecto en `res/raw` con ExoPlayer → `AlarmActivity` con botón **Detener**.
- Historial: tabla activa registrando `TRIGGERED`, `STOPPED`, `MISSED` e `INTERRUPTED` por coincidencia y reemplazo.
- Ampliación aprobada el 19 de diciembre de 2026. Adelantar desde Fase 3 la pantalla completa mínima con aviso alternativo, Detener desde notificación, exclusión de reproducción simultánea, prioridad por instante e ID, reemplazo y expiración a 300 segundos.
- Regla D-09 (reprogramar antes de sonar).

**Fuera de alcance:** volumen configurable, rampa, presentación avanzada de coincidencias, posponer, vibración, sonidos propios, interfaz de omitir.

**Definición de terminado**
- [x] Pruebas unitarias del calculador: horario de verano, cambio de zona, medianoche, `ONCE`, `WEEKLY`, omisión, caso límite en `now`.
- [x] Pruebas del scheduler con `AlarmClockGateway` falso: programar, cancelar, reprogramar, idempotencia.
- [ ] CRUD persiste tras cerrar y reabrir la app.
- [x] El código de la alarma mínima está en las clases definitivas (`AlarmPlaybackManager`, `AlarmService`), no en un prototipo aparte.

**Pruebas manuales en teléfono real**
- [ ] Alarma a 2 minutos con la app **abierta**, **en segundo plano**, **cerrada desde recientes** y **pantalla bloqueada**: suena y se detiene.
- [ ] Alarma `WEEKLY`: tras sonar queda programada la siguiente.
- [ ] Alarma `ONCE`: tras sonar queda deshabilitada.
- [ ] Reiniciar el teléfono, **desbloquearlo** y comprobar que las alarmas siguen programadas.
- [ ] Cambiar la hora del sistema y la zona horaria: las alarmas se recalculan.
- [ ] Revocar el permiso de alarmas exactas: la app lo detecta y lo explica sin cerrarse.
- [ ] Dejar el teléfono inactivo y enchufado/desenchufado 30+ minutos antes de una alarma (Doze).

**Prueba de entrega con AndroidJUnitRunner.** Solo en un emulador aislado sin alarmas guardadas, con acceso exacto, ejecutar desde PowerShell `.\gradlew.bat connectedDebugAndroidTest "-Pandroid.testInstrumentationRunnerArguments.alarmSmoke=true"`. La prueba programa una alarma real entre uno y dos minutos en el futuro, comprueba la sesión, la detiene y borra la alarma. Puede sonar. Sin ese argumento se omite esta prueba. La validación del sonido y de la pantalla bloqueada en teléfono sigue siendo manual.

**Riesgos:** comportamiento tras reinicio con la pantalla aún bloqueada, latencia del primer disparo y fabricantes con gestión agresiva de batería.

---

### Fase 3 — Motor de reproducción

**Objetivo:** reproducción estable, exclusiva y completa.

**Alcance**
- `AlarmPlaybackManager` completo: volumen inicial y máximo, rampa lineal (D-13), bucle, duración máxima, audio focus, liberación de recursos.
- Coincidencias (D-10): ampliar la protección de Fase 2 con comunicación visual e integración con posposiciones.
- Fallback de sonido (D-11).
- Posponer y detener (D-07, D-08), con límite de posposiciones.
- Notificación de alarma activa con acciones **Posponer**, **Detener** y **Abrir**; *full-screen intent* si está disponible, notificación alternativa si no.
- `VibrationManager` básico con un patrón predefinido y amplitud normal (el editor llega en la Fase 5), cancelación inmediata.
- Aviso cuando el volumen del flujo de alarmas del sistema está en 0.
- Historial completo del motor: `TRIGGERED`, `STOPPED`, `SNOOZED`, `INTERRUPTED`, `MISSED`.

**Definición de terminado**
- [x] Pruebas unitarias con `AudioPlayer` falso: coincidencia simultánea, reemplazo, no reanudar, rampa, fallback, liberación de recursos.
- [ ] Ningún recurso queda abierto tras detener (ExoPlayer, vibración, WakeLock, servicio).
- [ ] Las acciones de la notificación funcionan con la app cerrada. Comprobado Detener con arranque en frío en emulador y Posponer con proceso abierto. Falta Abrir y repetir en teléfono.

**Pruebas manuales**
- [ ] Dos alarmas a la misma hora: suena una sola, la otra queda en historial.
- [ ] Una alarma suena y otra llega un minuto después: la segunda reemplaza y la primera no se reanuda.
- [ ] Posponer N veces: al llegar al límite el botón desaparece.
- [ ] Archivo de sonido borrado o dañado: suena el sonido de respaldo.
- [ ] Llamada entrante durante la alarma.
- [ ] Repetir P-04 con proceso abierto, cerrado y pantalla bloqueada en teléfono. Comparar el sonido real con isPlaying.
- [ ] Posponer una ONCE y reiniciar antes del vencimiento. Repetir tras cancelarla y con el teléfono apagado durante el vencimiento.
- [ ] Otra app reproduciendo música cuando suena la alarma.
- [ ] Dejar que expire sin tocar: queda `MISSED` y la recurrencia continúa.
- [ ] Detener desde la notificación con la pantalla bloqueada.

---

**Reproducir P-04 en un emulador aislado sin alarmas guardadas**

Usar los APK de debug y androidTest instalados, con alarmas exactas y notificaciones habilitadas. Los comandos siguientes suponen un solo dispositivo conectado. El primero programa una alarma real, espera su entrega, pulsa Posponer desde la notificación y cancela el pendiente. El segundo deja una alarma programada al salir de instrumentación para comprobar un arranque en frío.

```powershell
adb shell am instrument -w -e class com.alarmup.app.system.AlarmDeliveryTest -e alarmSmoke true -e notificationSmoke true com.alarmup.app.test/androidx.test.runner.AndroidJUnitRunner
adb shell am instrument -w -e class com.alarmup.app.system.AlarmDeliveryTest -e coldSchedule true com.alarmup.app.test/androidx.test.runner.AndroidJUnitRunner
adb shell pidof com.alarmup.app
adb logcat -s AlarmTiming:D
```

Para la segunda prueba, verificar que no haya PID antes del disparo. Evitar la detención forzada, que cancela alarmas. Al terminar, detener la alarma y eliminar la fila de prueba. Anotar lateMs, restar elapsedMs de received a playing y registrar por separado el primer sonido audible en el teléfono. Los datos de depuración son locales.

### Fase 4 — Gestión de permisos

**Objetivo:** que la app detecte y guíe todos los accesos que necesita.

**Alcance:** `PermissionManager` centralizado; pantalla de estado con los cuatro estados; alarmas exactas, notificaciones, pantalla completa, información de batería; solicitud contextual con explicación previa; reevaluación al volver de Ajustes (observador de ciclo de vida); comportamiento ante denegación sin cierres ni bloqueos innecesarios.

**Definición de terminado**
- [x] Pruebas unitarias con `PermissionChecker` falso para las combinaciones de acceso exacto, notificaciones y pantalla completa de API 26 a 37.

**Pruebas de recuperación y compatibilidad**

- Ejecutar `PermissionPolicyTest` y `AlarmSchedulerTest` para cubrir los cambios de autorización, la concurrencia de la concesión con el regreso a la app, las posposiciones de ONCE y las cancelaciones voluntarias.
- En una instalación aislada, ejecutar `PermissionsScreenTest` con acceso exacto concedido y denegado en API 31 y 32, notificaciones concedidas y denegadas en API 33 y pantalla completa revocada en API 34 o superior. Verificar también API 26 y 37.
- Para R-11, en un emulador vacío con acceso exacto y sin ambos accesos visuales, ejecutar `AlarmDeliveryTest` con `alarmSmoke=true` y `limitedSmoke=true`. La prueba crea una alarma real y verifica que, al regresar, la misma sesión siga disponible para detener o posponer.
- [x] La interfaz de Inicio delega las comprobaciones de acceso en `PermissionManager` y usa el coordinador compartido de solicitudes.

**Pruebas manuales:** denegar, conceder desde Ajustes, revocar con la app abierta, denegar notificaciones y comprobar que la alarma sigue funcionando y la limitación se explica; probar en al menos dos versiones de Android.

---

### Fase 5 — Personalización de alarmas

**Excepción B modificada aprobada el 2026-12-21.** Una rama `fase-5` desde `1a09f0f` (implementación funcional de F4 en `aa62721`). Cada subfase requiere planificación y autorización individual. La excepción permite avanzar hasta 5.2 con validaciones heredadas pendientes. La aprobación de 5.1 no autoriza 5.2.

1. **5.1 Biblioteca e importación.** Modelos y contratos, SAF y archivos privados, inspección Media3, persistencia e inyección, lote secuencial, gestión y recuperación, interfaz, pruebas y documentación.
2. **5.2 Vista previa, favoritos y búsqueda.** Reproductor independiente. Demostrar prioridad de la alarma desde el inicio del procesamiento, bloqueo de nuevas vistas previas, ausencia de esperas prolongadas, aislamiento de callbacks y de marcas P-04, sin reanudación automática. Observar solo `AlarmEngine.active` es insuficiente. Si hace falta cambiar coordinación interna, detener esa parte y obtener validaciones no físicas y aprobación específica antes del cambio.
3. **5.3 Selección y aleatoriedad.** Integrar D-15 y evaluar copias idénticas tras el control obligatorio.
4. **5.4 Patrones de vibración.** Edición, prueba y selección.
5. **5.5 Intensidad global y opciones avanzadas.** Conservar el resto de preferencias para F6.
6. **5.6 Integración, regresión y cierre.** Integración en main y etiqueta fase-5-ok solo después de validar y con autorización.

**5.1 aprobada provisionalmente** en `11eb773`. Implementación funcional y compilación satisfactorias, 34 unitarias y 19 instrumentadas por AndroidJUnitRunner, lint sin errores. connectedDebugAndroidTest quedó bloqueada en modo offline. Cierre definitivo pendiente de pruebas físicas.

**5.2 tramo A (bloques 1 a 4).** Favoritos, búsqueda y filtros, información, interfaz y regresión.

**5.2 tramo B (autorización independiente del 2026-12-22).** El usuario aprueba la alternativa C, B5–B13 y los bloques B.1–B.6. Autoriza exclusivamente la coordinación de prioridad en AlarmReceiver, AlarmService y AlarmPlaybackManager. Implementación y validación automatizada registradas en CHANGELOG.md. Mantener abierto el control previo a 5.3, incluida la revisión de la variabilidad de P-04. El cese acústico se comprobará en Fase 8.

**Condiciones vigentes desde el 2026-12-22 por decisión del usuario.** Se suspenden la campaña y el desarrollo de herramientas físicas adicionales. Solo las validaciones físicas pasan a Fase 8 y dejan de bloquear 5.2 B y 5.3. Conservar la evidencia sin repetir pruebas satisfactorias. Cada subfase mantiene compilación, lint, pruebas unitarias, instrumentadas, funcionales en emulador, regresión y concurrencia determinista según corresponda. Ante alarma perdida, regresión grave, fallo de reproducción o incidencia crítica, detener el avance, presentar evidencias y evaluar la corrección de inmediato.

**Control intermedio obligatorio antes del tramo B.** Conservar los APK, SHA-256 y evidencias existentes, completar las validaciones no físicas pertinentes y presentar el diseño definitivo para autorización específica antes de modificar la coordinación. Evaluar identidades pendientes, exclusión atómica, invalidación de generaciones, transferencia sin huecos entre entregas y sesiones, simultáneas, duplicadas, obsoletas, fallos y excepciones. Evitar bloqueos residuales y esperas del motor. Evaluar señal temprana para el inspector, foco separado, pruebas deterministas y reservar para Fase 8 la comparación física de latencia antes y después. Distinguir exclusión lógica de cese acústico. Se mantiene el control adicional previo a 5.3.

**Control obligatorio antes de 5.3.** Revisar R-01 a R-14, conservar abiertos los riesgos futuros pertinentes, verificar recursos, acciones de notificación con app cerrada, permisos por versión, Git y regresión de biblioteca. Cubrir los casos aplicables en emulador. En Fase 8 verificar en teléfono R-03 (sin pantalla completa, notificación, sonido, vibración y acciones) y R-11 (ambos accesos visuales denegados, aviso, sonido, recuperación al abrir, Detener, Posponer y expiración). Investigar silencios sin atribuirlos automáticamente al sistema.

**Protocolo histórico de P-04, trasladado a Fase 8.** Preparar cuanto antes el APK de referencia de `1a09f0f`, conservar SHA-256 y condiciones de compilación. Antes de medir presentar protocolo acústico con sincronización e incertidumbre. Hacer cinco repeticiones por estado (abierta, segundo plano, PID ausente sin detención forzada y pantalla bloqueada). Registrar permisos, proceso, pantalla, dispositivo, energía, ruta de audio y configuración constante con WAV integrado. Separar reloj civil y tiempos monotónicos, entrega, Room, reprogramación, construcción, preparación cuando sea observable, isPlaying y sonido real. No equiparar muestras distintas. La línea base no cierra P-04. Detenerse ante evidencia insuficiente, alarmas perdidas o defectos graves y solicitar decisión. Superar el control tampoco autoriza 5.3.

**Matriz de coexistencia de 5.1.** Disparar por separado durante copia SAF, preparación Media3, persistencia Room, recuperación, eliminación y lote. En cada caso comprobar inicio audible, Detener y Posponer en ensayos separados, recuperación de la biblioteca y liberación de recursos. Probar además los cinco formatos, daños, límites, espacio insuficiente, cancelación, rotación, cambio de pestaña, reinicio, pérdida de proceso, eliminación del original, nombres repetidos, claro/oscuro y accesibilidad.

**Objetivo:** alarmas completamente personalizables.

**Alcance:** `SoundLibraryManager` (importar con SAF, validar con Media3, copiar a almacenamiento privado, renombrar, eliminar, favoritos, búsqueda, duración y formato, vista previa); selección de sonido por alarma; sonidos aleatorios (D-15); editor de vibraciones y patrones reutilizables; intensidad global (D-14) con prueba y aviso de variación por dispositivo; controles de volumen, rampa y posposición en el editor de alarmas.

**Definición de terminado**
- [ ] Pruebas: sorteo sin repetición consecutiva, modo favoritos, sonido eliminado, cálculo de amplitud por nivel, patrón sin control de amplitud.
- [ ] Importar MP3, WAV, OGG, FLAC y M4A; archivo corrupto rechazado con mensaje claro.

**Pruebas manuales:** importar sonidos reales, crear un patrón y sentirlo en cada nivel de intensidad, eliminar un sonido usado por una alarma y comprobar el comportamiento.

---

### Fase 6 — Configuración y apariencia

**Alcance:** preferencias globales y valores predeterminados para alarmas nuevas; acción explícita "aplicar a todas" con confirmación; modo claro, oscuro y automático; acento independiente por modo con paleta fija (D-22); comprobación de contraste.

**Definición de terminado**
- [ ] Cambiar una preferencia global **no** modifica alarmas existentes.
- [ ] Cada modo conserva su propio acento y lo aplica al cambiar.
- [ ] Contraste revisado en ambos modos.

---

### Fase 7 — Funciones complementarias

**Alcance:** interfaz de **omitir próxima** (D-06) con indicación visual y deshacer; pantalla de **historial** con filtros por tipo; **acciones rápidas** en las tarjetas de Inicio (omitir, activar/desactivar y duplicar desde el menú de la hoja); **cuenta regresiva** en vivo para la próxima alarma; **respaldo** completo (D-19).

**Definición de terminado**
- [ ] Pruebas de omisión: `WEEKLY` mantiene las repeticiones, `ONCE` se deshabilita, deshacer funciona, editar hora, días o fecha limpia la omisión.
- [ ] Pruebas de respaldo: ida y vuelta, `formatVersion` mayor rechazada, checksum inválido, audio faltante, conflicto por `uuid`.
- [ ] Importar nunca sobrescribe sin confirmación.

**Pruebas manuales:** omitir la alarma de mañana y comprobar que **no suena** y que la del día siguiente **sí**; exportar, desinstalar, reinstalar e importar.

---

### Fase 8 — Pruebas y optimización

- [ ] Recuperar la campaña física aplazada por decisión del usuario el 2026-12-22. Inventariar APK, hashes, registros y muestras conservadas. Completar las 40 mediciones de latencia aprovechando las comparables válidas, la calibración acústica y las validaciones físicas pendientes de las fases anteriores, incluidas coexistencia, biblioteca, R-03 y R-11. Evitar repetir pruebas satisfactorias. Documentar resultados y reevaluar incidencias.

**Alcance:** regresión completa; pruebas de permisos, segundo plano, reinicio y reproducción en la matriz de dispositivos; revisión de consumo de batería y rendimiento; compilación **release** con R8 (reglas para Room, Hilt y Media3) probada en teléfono real; accesibilidad básica; corrección de errores acumulados en `KNOWN_ISSUES.md`.

**Definición de terminado**
- [ ] Ningún problema de gravedad S1 o S2 abierto.
- [ ] La compilación release firmada se instala y supera la lista de pruebas manuales de las Fases 2, 3 y 7.
- [ ] `KNOWN_ISSUES.md` refleja las limitaciones restantes.

---

## 4. Trazabilidad de requisitos

| Requisito | Fase |
|---|---|
| Modelo de omisión, historial, estado de posposición | Esquema en 1, uso en 2–3, interfaz en 7 |
| CRUD, repetición, fechas, próxima activación | 2 |
| Programación exacta y recuperación tras reinicio | 2 |
| Alarma que suena y se detiene | 2 (mínima) → 3 (completa) |
| Coincidencias y reproducción exclusiva | 2 (protección básica) y 3 (integración completa) |
| Volumen, rampa, audio focus | 3 |
| Notificaciones con acciones | 2 (Detener y apertura) y 3 (Posponer y presentación final) |
| Pantalla y gestión de permisos | 2 (mínima) → 4 |
| Biblioteca de sonidos, aleatorios, favoritos | 5 |
| Vibraciones e intensidad global | 3 (básica) → 5 |
| Preferencias, apariencia, acentos | 6 |
| Omitir próxima (interfaz), historial (interfaz) | 7 |
| Respaldo | 7 |
| Pruebas finales y release | 8 |
