# CHANGELOG

Formato basado en [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/).
Se actualiza **al cerrar cada fase** y ante cualquier cambio relevante. Las entradas más recientes van arriba.

Categorías: `Añadido` · `Cambiado` · `Corregido` · `Eliminado` · `Decisiones` (cambios en decisiones `D-xx`) · `Pruebas`.

## 2026-12-23 · Aprobación provisional de 5.2 B y control reducido

El usuario aprobó provisionalmente la funcionalidad y los resultados automatizados. Se revisaron la integración de importación, biblioteca y vista previa, las reservas del motor, D-09, las acciones y la liberación de recursos con la evidencia existente. Se conservaron los APK y registros fuera del repositorio. P-04 sigue abierta en S1. El control queda pendiente de aprobación antes de planificar 5.3.

## 2026-12-22 · Fase 5.2 B · Vista previa y prioridad lógica

- **Implementado.** Reproducción multimedia independiente sin bucle, pausa con posición, reanudación manual y detención. Sesión de Media3 en hilo dedicado con foco propio. Se detiene al perder foco, cambiar de pestaña, pasar a segundo plano, ocultar la copia o importar. Integración con favoritos y búsqueda de 5.2 A.
- **Motor.** Alternativa C aprobada. AlarmReceiver reserva cada entrega, AlarmService mantiene la reserva durante el procesamiento y AlarmPlaybackManager protege la sesión hasta su liberación. La alarma no espera al reproductor de biblioteca ni al inspector. Sin cambios en D-09, otras D-xx, Room v1, permisos ni dependencias.
- **Verificación.** assembleDebug, assembleDebugAndroidTest y lintDebug correctos. Lint con 0 errores y 4 avisos de versiones. Pasaron 47 unitarias y 25 casos instrumentados distintos en API 36.1 mediante AndroidJUnitRunner y ADB en ejecuciones parciales. Incluyen reserva durante bloqueo del reproductor, reemplazo, duplicados, cancelación, pausa rápida, filtro, pérdida de foco, rotación, navegación, segundo plano, liberación del hilo y alarma durante vista previa con acciones de notificación. El ensayo de navegación requirió esperar a que avanzara la animación de Compose. El control de alarma exige ahora la marca playing de su entrega antes de detener.
- **Pendiente.** P-04 S1, P-02 en observación y control de integración anterior a 5.3. Ver las muestras y límites en KNOWN_ISSUES.md. Se mantiene la campaña física en Fase 8.

## 2026-12-22 · Cambio autorizado de validación en Fase 5

- El usuario suspende la campaña y las herramientas adicionales de automatización física. Se conservan APK, registros, mediciones y evidencias. Las pruebas físicas pendientes pasan a Fase 8 sin darse por superadas y dejan de condicionar el avance a 5.2 B y 5.3.
- Siguen vigentes la aprobación específica del diseño y de cualquier cambio del motor, el control de integración previo a 5.3 y las validaciones no físicas. Sin implementación de B ni cambios en D-xx o Room v1.

## 2026-12-21 · Fase 5.2 A · Biblioteca


- **Aprobación provisional del usuario.** B1–B4 implementadas, compilación correcta, 58 pruebas satisfactorias (37 unitarias y 21 mediante AndroidJUnitRunner), lint con 0 errores y 17 advertencias. Validación física pendiente. Fase 5.2 abierta y tramo B sin iniciar.

- **Implementado.** Estrella persistente por copia mediante inversión atómica del campo isFavorite, búsqueda Unicode por nombre, filtros Todos/Favoritos, información contextual y estados vacíos. Consulta y filtro sobreviven a la recreación de actividad. Se conserva 5.1 aprobada provisionalmente en 11eb773, con pruebas físicas pendientes.
- **Pruebas.** Compilaron assembleDebug y assembleDebugAndroidTest. Pasaron 37 unitarias. Lint sin errores, 14 avisos de dependencias y 3 recursos de reproducción todavía sin uso. connectedDebugAndroidTest bloqueada por caché offline. Con ADB y AndroidJUnitRunner en emulador API 36.1 sin audio se observó un ANR de arranque antes de los casos, también en servicios del sistema. Tras estabilizarse pasaron 20 de 21. Se corrigió el selector de prueba de renombrado para distinguir Nombre de Buscar sonidos. Repetición completa con alarmSmoke=true satisfactoria, 21/21 en 183,747 s. Incluye 21 cambios concurrentes de favorito con renombrado, copia ausente, recuperación, información, recreación de actividad, entrega y detención de alarma.
- **Filtrado local en JVM.** Para 0, 10, 100, 1000 y 10000 filas sintéticas la preparación única por lista tardó respectivamente 0,003 / 1,229 / 3,635 / 41,837 / 566,075 ms. Medianas por consulta combinada de nombre y favoritos (5 calentamientos y 21 muestras) de 0,012 / 0,018 / 0,104 / 0,377 / 0,696 ms. Son valores orientativos, sin E/S ni UI. No establecen límites.
- **Continuación.** Pendientes validaciones físicas y control intermedio de seguridad antes de B. Sin cambios de motor, permisos, dependencias, Room v1 ni decisiones D-xx. La Fase 5.2 sigue abierta.

## 2026-12-21 · Fase 5.1 · Implementación pendiente de revisión física

- **Añadido.** Biblioteca en Sonidos, SAF individual y múltiple secuencial, progreso, cancelación, errores por archivo, copias privadas por UUID, verificación de bytes, inspección inicial silenciosa de pistas y duración, renombrado, eliminación y recuperación diferida. Hilo propio de inspección y liberación de Media3 para evitar esperas de códecs en el hilo principal.
- **Decisiones.** A1–A11 y excepción B modificada registradas en especificación y plan. Sin cambios de D-xx, motor, Room v1, permisos ni dependencias. Se conserva el control obligatorio antes de 5.3.
- **Pruebas.** Compilaron assembleDebug y assembleDebugAndroidTest. Pasaron 34 unitarias, sin omisiones. Lint con 0 errores y 18 avisos (14 de versiones y 4 recursos reservados para 5.2). connectedDebugAndroidTest no pudo resolver gradle-work-action 32.5.3 en caché offline. Se instalaron ambos APK y se ejecutó AndroidJUnitRunner con ADB en emulador API 36.1 aislado sin audio. Tras un ANR de arranque durante compilación se separaron las ejecuciones. Pasaron las 19 pruebas finales con alarmSmoke=true, incluidas entrega y detención, cinco formatos, vídeo, daños, URI de contenido, recuperación, Room y menú de biblioteca.
- **Pendiente.** Teléfono real, matriz de coexistencia y revisión del usuario. No se inició 5.2. Esperar autorización para planificarla.

---

## [Sin publicar]

### Fase 4 — Gestión de permisos · Validada el 2026-12-20

- **Añadido.** Pantalla de Permisos accesible desde Ajustes e Inicio. Cuatro estados, acceso al canal de alarmas, información sobre batería, declaración y ejecución del servicio, y aviso de volumen a cero.
- **Cambiado.** Las explicaciones y los intentos se recuerdan en DataStore. Se consulta el estado de Android al volver. La acción voluntaria sigue disponible. Si faltan notificaciones y pantalla completa, se puede cancelar o continuar con la advertencia sobre los controles al abrir AlarmUp.
- **Recuperación.** Se conserva la intención de activación ante una revocación. El receptor de concesión y el regreso al primer plano coordinan la recuperación de alarmas regulares y posposiciones por tipo e identidad.
- **Decisiones.** Se mantienen D-02, D-09, D-12, D-17 y D-21, las seis tablas de Room y los permisos del manifiesto. Sin dependencias adicionales.
- **Pruebas.** Compilación debug y androidTest correctas. Pasaron las 29 pruebas unitarias. Lint terminó con 0 errores y 14 avisos de versiones tras hacer explícitas las comprobaciones de API sin supresiones. En los emuladores API 26, 31, 32, 33 y 37 pasaron las 16 ejecuciones de las dos pruebas de Permisos en ocho configuraciones. Pasó además una alarma real con notificaciones y pantalla completa denegadas en API 37.
- **Suite completa y P-04.** En API 36.1 pasaron las 14 pruebas al repetir tras un ANR de arranque. Hasta isPlaying se midieron 1,040 s con proceso abierto y 2,493 s en frío. El SDK actualizó Android Emulator a 37.3.10 al preparar API 37. P-04 sigue abierta con gravedad S1. Queda por identificar la causa del retraso y medir el inicio audible en teléfono real.

### Fase 3 — Motor de reproducción · Validada el 2026-12-20

- **Añadido.** Sesiones con configuración individual, foco exclusivo, rampa lineal sobre tiempo reproducido, bucle, límite monotónico y vibración de alarma con intensidad global. El permiso normal VIBRATE permite el patrón aprobado.
- **Cambiado.** Las acciones de pantalla y notificación se validan por sesión. Inicio indica y permite cancelar posposiciones, incluso después de consumir una alarma ONCE. Se muestran coincidencias, volumen de alarmas a cero y fallos de reproducción.
- **Decisiones.** D-07 reserva, programa y confirma la posposición antes de silenciar. Si falla la programación, la alarma sigue sonando sin consumir un intento. Las reservas incompletas se recuperan al reconciliar. D-10 incluye ambos tipos. D-11 encadena archivo privado, WAV y tono de sistema. D-18 distingue fin natural y expiración. D-09 y D-12 se mantienen. Room conserva las seis tablas de la versión 1.
- **Diagnóstico.** Marcas locales de depuración para P-04. Sin acceso a Internet, acceso telefónico ni cambios al volumen del sistema.
- **Pruebas.** Compilación debug y androidTest correctas, 23 unitarias y 12 instrumentadas aprobadas en la repetición completa en API 36.1. Lint terminó con 0 errores y 14 avisos de versión. La primera compilación falló en KSP y se recuperó al repetir. Hubo ANR durante el arranque del emulador y un timeout inicial en historial. Pasaron la repetición aislada y la suite posterior sin ampliar tiempos.
- **P-04.** Hasta el primer isPlaying se midieron 4,789 s y 3,567 s con proceso abierto y 21,398 s en frío. Se comprobó Posponer desde la notificación y, en frío, Detener con liberación de ExoPlayer y WakeLock.
- **Pendiente.** P-04 sigue abierta hasta contrastar los tiempos con el inicio audible en teléfono real. La edición individual de posposición sigue en Fase 5.

### Fase 2 — Motor de alarmas · Validada el 2026-12-19

- Se conectó Inicio a Room con creación, edición, activación, desactivación, duplicación apagada y eliminación. El editor permite elegir hora, nombre, días o fecha y confirma el descarte. Se ocultan los controles futuros.
- Se añadió un calculador independiente de Android, con Clock UTC y zona vigente, ancla de ONCE, repetición semanal, omisión interna y tratamiento de huecos y solapamientos horarios.
- El programador usa setAlarmClock, URI por identidad, revisión e instante de entrega. Recupera la programación tras el primer desbloqueo, actualizaciones, cambios horarios y recuperación del permiso. La gracia de 60 segundos se limita a la reconciliación ordinaria.
- Se distinguen alarmas bloqueadas de las desactivadas voluntariamente. Se pide acceso en contexto y se permite reproducir aunque se denieguen las notificaciones.
- Se incorporó Media3 con un WAV original generado localmente de 3 segundos, mono, PCM de 16 bits a 22 050 Hz. El volumen del sistema no se modifica.
- Ampliación aprobada de alcance desde Fase 3: prioridad por menor ID sin espera fija, reemplazo exclusivo, presentación mínima sobre el bloqueo si está disponible, Detener por sesión desde la app y notificación y expiración monotónica de 300 segundos. Se registran TRIGGERED, STOPPED, INTERRUPTED y MISSED en el historial existente. Sin cambios al esquema Room v1.
- La Fase 3 conserva posposición, diseño definitivo, coincidencias visibles, vibración, control avanzado de audio y notificaciones ampliadas.

#### Pruebas de Fase 2

- Se verificó que el manifiesto combinado excluye `ACCESS_NETWORK_STATE`, aportado por Media3, y no solicita permisos de Internet ni almacenamiento. El reproductor utiliza el WAV incluido en la aplicación.
- Gradle generó ambos APK de depuración. Las 16 pruebas unitarias pasaron, incluidas las de horario, cambios de zona, identidad, revocación de acceso exacto, expiración, reemplazos y coincidencias. Lint terminó sin errores ni incidencias NewApi. Quedan 14 avisos de versiones.
- AndroidJUnitRunner en emulador temporal API 36.1 con `alarmSmoke=true` completó 11 pruebas sin fallos. Se verificaron persistencia tras reapertura, unicidad de PendingIntent, descarte de edición, navegación y entrega real de una ONCE. AlarmManager registró un despertar. ExoPlayer se inicializó a las 17:10:05.183 para un disparo previsto a las 17:10:00 y se liberó a las 17:10:10.200 tras Detener.
- El usuario confirmó la validación de la Fase 2. Se superaron las 27 pruebas automatizadas. El emulador no tenía salida de audio y no se comunicaron tiempos de inicio del sonido en teléfono. Se mantiene abierta P-04 para contrastar la latencia observada.

### Fase 1 — Estructura y arquitectura · Validada el 2026-12-18

- D-01. Se aprobó `compileSdk 37.1` por el mínimo exigido por Compose UI 1.13.1 estable. Se mantienen `targetSdk 37` y `minSdk 26`.
- D-22. Verde lima sustituye a verde en la paleta de ocho acentos.
- D-23. Se excluyen las copias automáticas y la transferencia de datos en ambas generaciones de reglas de Android.
- Se adaptó la plantilla a `com.alarmup.app` con Hilt, Compose, Material 3, Navigation, Room, KSP y Preferences DataStore. Los contratos de plataforma, el reloj y los dispatchers se separaron de la interfaz.
- Se exportó el esquema v1 de Room con las seis tablas aprobadas. La marca de importación de D-19 queda para una migración en Fase 7. Las preferencias comprueban que el volumen inicial no supere al máximo.
- Se añadieron cinco pestañas con deslizado, cinco subpantallas de Ajustes, los componentes de DESIGN §9 y sus vistas previas. La interfaz indica en qué fase llegará cada función.
- Las pruebas de ejemplo se sustituyeron por pruebas de conversión, preferencias, contraste, rutas, respaldo, persistencia y navegación.
- Se generaron los APK de depuración y pruebas. Pasaron las 6 pruebas unitarias y las 7 instrumentadas en el emulador API 36.1 mediante AndroidJUnitRunner. El primer intento terminó por ANR al arrancar durante la compilación. La repetición con el APK final y Gradle inactivo pasó completa.
- Lint terminó sin errores ni incidencias `NewApi`. Quedan 13 avisos sobre versiones de dependencias (P-01).
- Android Studio intentó iniciar la actividad con el identificador anterior `com.example.alarmup` (P-03). Se comprobó que Gradle, el APK y la instalación usan `com.alarmup.app`. El arranque en frío por ADB en el teléfono real completó en 1123 ms.
- El usuario validó la Fase 1. Git, el commit y la etiqueta `fase-1-ok` siguen aplazados.

### Fase 0 — Arquitectura y decisiones · Validada el 2026-12-18

Se aprobaron la arquitectura, el esquema de Room v1, los flujos de alarmas y las maquetas de Inicio, edición y alarma activa. La fase fue documental. La plantilla Android quedó intacta.

#### Decisiones y correcciones

- Se documentaron el módulo único, com.alarmup.app para APK y Google Play, SDK mínimo 26 y objetivo 37 y decisiones visuales.
- D-10 agrupa por instante programado sin espera fija para evitar retrasar todas las alarmas. D-17 recupera tras el primer desbloqueo.
- Se alineó Guardar con D-08 y se aprobó el diseño del registro de ocurrencias, la recuperación de posposiciones y el respaldo por UUID.
- Se revisaron permisos y servicios con fuentes oficiales y se añadieron diez casos de escritorio en DEVELOPMENT_PLAN.md.

#### Pruebas

- Se verificaron las 22 decisiones y la presencia de los diez casos de escritorio. Su automatización corresponde a las fases funcionales.
- Gradle completó `assembleDebug`, `testDebugUnitTest` (una prueba de ejemplo superada) y `lintDebug` (cinco avisos `GradleDependency`). No se ejecutaron pruebas del motor ni de dispositivo.

La inicialización de Git, el commit y la etiqueta `fase-0-ok` quedan aplazados por decisión del usuario.

---

## [2026-12-13] — Documentación inicial

### Añadido
- `PROJECT_SPECIFICATION.md` v2.0: prompt maestro con glosario, decisiones de diseño `D-01` a `D-22`, tabla de permisos por versión de Android y resolución de ambigüedades.
- `ARCHITECTURE.md` borrador v0: estructura de paquetes, componentes, flujo de disparo, máquina de estados, esquema de Room v1, claves de DataStore y estrategia de pruebas.
- `DEVELOPMENT_PLAN.md` v2.0: fases 0 a 8 con alcance, definición de terminado y pruebas manuales, más plantilla de prompt por fase y prompt de la Fase 0.
- `KNOWN_ISSUES.md`: limitaciones por diseño y riesgos iniciales.
- `AGENTS.md`: reglas de trabajo para agentes de IA.

### Decisiones
- Se reordenan las fases respecto a la especificación original: el motor incluye una alarma mínima que suena desde la Fase 2; el modelo de omisión y el historial se diseñan desde las Fases 1–2 aunque su interfaz llegue en la 7.
- Se unifican "duración" y "velocidad" del incremento de volumen en un único parámetro (`D-13`).
- Se añade el evento `MISSED` al historial (`D-18`).

---

<!--
Plantilla de entrada de fase:

## [AAAA-MM-DD] — Fase N: <nombre>

### Añadido
- ...
### Cambiado
- ...
### Corregido
- ...
### Decisiones
- D-xx: <qué cambió y por qué>
### Pruebas
- Automáticas: <qué se añadió>
- Manuales: <dispositivo, versión de Android, resultado>
-->
