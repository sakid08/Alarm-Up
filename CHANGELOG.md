# CHANGELOG

Formato basado en [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/).
Se actualiza **al cerrar cada fase** y ante cualquier cambio relevante. Las entradas más recientes van arriba.

Categorías: `Añadido` · `Cambiado` · `Corregido` · `Eliminado` · `Decisiones` (cambios en decisiones `D-xx`) · `Pruebas`.

---

## [Sin publicar]

### Fase 2 — Motor de alarmas · Validada el 2026-12-19

- Se conectó Inicio a Room con creación, edición, activación, desactivación, duplicación apagada y eliminación. El editor permite elegir hora, nombre, días o fecha y confirma el descarte. Se ocultan los controles futuros.
- Se añadió un calculador independiente de Android, con Clock UTC y zona vigente, ancla de ONCE, repetición semanal, omisión interna y tratamiento de huecos y solapamientos horarios.
- El programador usa setAlarmClock, URI por identidad, revisión e instante de entrega. Recupera la programación tras el primer desbloqueo, actualizaciones, cambios horarios y recuperación del permiso. La gracia de 60 segundos se limita a la reconciliación ordinaria.
- Se distinguen alarmas bloqueadas de las desactivadas voluntariamente. Se pide acceso en contexto y se permite reproducir aunque se denieguen las notificaciones.
- Se incorporó Media3 con un WAV original generado localmente de 3 segundos, mono, PCM de 16 bits a 22 050 Hz. El volumen del sistema no se modifica.
- Ampliación aprobada de alcance desde Fase 3: prioridad por menor ID sin espera fija, reemplazo exclusivo, presentación mínima sobre el bloqueo si está disponible, Detener por sesión desde la app y notificación y expiración monotónica de 300 segundos. Se registran TRIGGERED, STOPPED, INTERRUPTED y MISSED en el historial existente. Sin cambios al esquema Room v1.
- La Fase 3 conserva posposición, diseño definitivo, coincidencias visibles, vibración, control avanzado de audio y notificaciones ampliadas.

#### Pruebas de Fase 2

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
