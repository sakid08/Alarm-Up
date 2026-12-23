# KNOWN_ISSUES

## 2026-12-22 · Fase 5.2 B · Validación en emulador

**P-04 S1 abierta.** API 36.1 sin salida de audio, proceso abierto. Milisegundos desde la hora objetivo, sumando lateMs a los intervalos monotónicos desde received. Cada fila representa una entrega individual. Las dos versiones respetaron D-09 en las trazas.

| APK y condición | Entrega | scheduled | buildPlayer | prepare | playing |
|---|---:|---:|---:|---:|---:|
| 5.2 B con vista previa, 13:12 | 108 | 512 | 562 | 570 | 897 |
| 5.2 B sin vista previa, 13:16 | 87 | 695 | 887 | 2376 | Sin marca |
| 5.2 B sin vista previa, 13:21 | 80 | 441 | 635 | 2005 | 3765 |
| 5.2 A fa2dfff sin vista previa, 13:26 | 103 | 528 | 641 | 1585 | 2844 |

El control de las 13:16 pasó en el runner, pero el test detenía tras tres segundos de sesión activa y Media3 registró release 1951 ms después de prepare sin playing. Hubo fotogramas omitidos y un aviso de Handler tras la liberación. Se excluye la muestra de inicio. El test reforzado exige playing del mismo proceso y entrega antes de detener, con un límite de observación de 15 s exclusivo del test. Ambos controles posteriores pasaron.

En los controles completos sin previsualización, el tiempo hasta buildPlayer se mantuvo prácticamente estable (641 ms en A y 635 ms en B). De buildPlayer a playing transcurrieron 2203 ms en A y 3130 ms en B. La diferencia total fue de 921 ms. El posible efecto del calentamiento de Media3 es una hipótesis sin confirmar. Estas muestras aisladas no permiten confirmar ni descartar una regresión. P-04 sigue abierta con severidad S1. El emulador no mide el inicio ni el cese acústicos.

**Control reducido del 2026-12-23.** La prueba reforzada verifica la clave recibida, el PID y una marca playing posterior en el escenario aislado. La marca playing no incluye la clave, por lo que no individualiza entregas solapadas. La cobertura de concurrencia procede de las pruebas deterministas. Quedan sin demostración directa la liberación si Android acepta el arranque y nunca entrega el Intent al servicio y la latencia bajo carga comparable. Evidencias externas en AlarmUp-PhysicalValidation/P04-52B-20261223, con SHA256SUMS.txt.

**P-02 en observación.** Primer arranque de instrumentación interrumpido antes del caso por BIND APPLICATION ANR en AlarmUp y ANR de servicios de Google durante el arranque del emulador. El caso pasó al repetirlo. La causa sigue sin aislar.

## 2026-12-22 · Validación física aplazada por decisión del usuario

P-04 sigue abierta con severidad S1. P-02 continúa en observación, P-03 pendiente de confirmación y P-01 pendiente. Se conservan los estados individuales de R-01 a R-14. La campaña de latencia, la calibración acústica y las demás comprobaciones físicas pendientes se recuperarán en Fase 8.

El usuario confirmó manualmente que Detener y Posponer funcionaron con la app abierta y cerrada y con la pantalla encendida y apagada en el HONOR DNY-NX9. Se conservan seis registros confirmados y los intentos de D02 con captura incompleta por el fallo de comprobación de actividad visible. Esta observación no cuantifica la latencia audible ni acredita la coexistencia con futuras vistas previas.

## Fase 5.2 A · 2026-12-21

- P-02 sigue en observación. No se ha aislado la causa de los ANR. Medir en hardware el coste de reconstruir claves al cambiar la colección de Room, incluidos los cambios de favoritos. Evaluar posibles optimizaciones en Fase 8 si la evidencia lo justifica. Los tiempos de la JVM local excluyen Room, almacenamiento y renderizado y no son límites funcionales.

- 5.1 aprobada provisionalmente. Siguen pendientes su validación física, las lecturas SAF bloqueantes y comprobar el plazo provisional de 15 s. P-01 a P-04 conservan su estado, incluida P-04 S1 abierta. Los 1802 ms hasta isPlaying del emulador no demuestran un cambio de rendimiento ni sustituyen la línea base física.
- 5.2 A requiere comprobar en teléfono persistencia tras reiniciar, pulsaciones rápidas, copias con nombres iguales, favoritos ausentes, búsqueda con teclado real, accesibilidad, rotación física, claro/oscuro y biblioteca extensa. En cada emisión de biblioteca se preparan de nuevo las claves fuera del hilo principal. El ensayo sintético no incluye Room, presencia de archivos ni renderizado.
- Continúa el bloqueo offline de connectedDebugAndroidTest por gradle-work-action 32.5.3. Quedan tres recursos de reproducción pendientes del tramo B (ic_pause, play, pause). El control intermedio y el control previo a 5.3 siguen abiertos.

## Fase 5.1 · 2026-12-21

- **P-04 S1 abierta.** En la regresión de API 36.1 sin salida de audio, proceso abierto, entrega a 77 ms y 1725 ms internos hasta isPlaying (1802 ms en total). Fue una muestra de la compilación 5.1 sin importación concurrente. No acredita inicio audible, línea base de F4 ni cambio de rendimiento. Faltan teléfono, APK de referencia, SHA-256, protocolo y veinte mediciones.
- **P-02 S3 en observación.** Al intentar lanzar alarmSmoke durante Gradle hubo BIND APPLICATION ANR antes del inicio del caso y ANR de servicios de Google. Pasó después de terminar la compilación. P-01 y P-03 mantienen su estado.
- **Inspección.** El límite centralizado de 15 s permite margen sobre una primera apertura MP3 de 9999 ms bajo carga. En la suite final las inspecciones completas de muestras de un segundo tardaron entre 850 y 6203 ms. Estas observaciones del emulador no establecen tiempos de alarma ni garantizan archivos largos, dispositivos lentos o integridad completa. Cuatro avisos UnusedResources corresponden a ic_pause, play, pause y favorite, conservados para 5.2.
- **Pendientes físicos.** Sin teléfono conectado. Ejecutar la matriz de DEVELOPMENT_PLAN.md, incluido el selector SAF real, coexistencia en seis etapas, Posponer y Detener. La prueba de URI ejercita ContentResolver y copia, sin manejar el selector del sistema. La cancelación de copia se comprueba entre lecturas y puede tardar si el proveedor bloquea. La simulación de cambios de active comprueba cancelación y reintento de inspección, sin excluir carreras al comenzar una alarma. Verificar falta de espacio, muerte del proceso, confirmación incierta de Room y reproducción audible. No cerrar riesgos heredados por resultados de emulador.

Errores, limitaciones y riesgos del proyecto. Se revisa **al cerrar cada fase**. Un problema resuelto se mueve a la sección "Resueltos", no se borra.

## Gravedad

| Nivel | Significado | Ejemplo |
|---|---|---|
| **S1** | La alarma no se programa, no suena o suena a la hora equivocada | Alarma `WEEKLY` que no se reprograma |
| **S2** | Una función principal falla o se pierden datos | Importar respaldo sobrescribe sin avisar |
| **S3** | Falla secundaria con alternativa | Vista previa de sonido no se detiene |
| **S4** | Cosmético o mejora | Alineación en una pantalla |

> Regla: no se cierra la Fase 8 con ningún S1 ni S2 abierto.

---

## 1. Limitaciones por diseño (no son errores)

| ID | Limitación | Origen |
|---|---|---|
| L-01 | No suena con el dispositivo apagado ni tras una detención forzada de la app | Android |
| L-02 | Tras reiniciar, las alarmas se restauran cuando el usuario **desbloquea el teléfono por primera vez**, porque Room vive en almacenamiento protegido por credenciales. | Android / D-17 |
| L-03 | Algunos fabricantes aplican restricciones de batería que pueden retrasar o impedir alarmas | Fabricantes |
| L-04 | La intensidad de vibración (Débil/Normal/Fuerte) varía según el hardware; sin control de amplitud solo hay un nivel | D-14 |
| L-05 | Si el volumen de alarmas del sistema está en 0, la alarma no se oirá; la app solo avisa, no lo modifica | D-12 |
| L-06 | Las ocurrencias que pasan con el dispositivo apagado no suenan; se registran como `MISSED` | D-17 |
| L-07 | Los emuladores no reproducen Doze ni las políticas de fabricantes; no sustituyen las pruebas en teléfono real | Pruebas |
| L-08 | Formatos de audio admitidos dependen del dispositivo y de Media3 | D-16 |
| L-10 | Android puede ocultar llamadas o no emitir un cambio de foco coincidente con el modo telefónico. No se identifica con certeza una llamada por una pérdida transitoria. El [callback telefónico](https://developer.android.com/reference/android/telephony/TelephonyCallback.CallStateListener) requiere READ_PHONE_STATE, excluido del proyecto. | D-12 |
| L-11 | Si Android deniega el foco o fallan todas las fuentes, puede quedar solo la vibración si está habilitada. El plazo sigue corriendo. | D-11, D-12 |
| L-09 | En un teléfono nuevo las alarmas se recuperan solo importando el ZIP. La exportación e importación estarán disponibles en la Fase 7. Los datos quedan excluidos de copias y transferencias automáticas. | D-23 |

---

## 2. Riesgos de diseño a verificar

**P-04 · Mediciones de Fase 4.** En API 36.1 sin audio, el primer arranque produjo ANR de servicios de Google y de AlarmUp. Tras estabilizar el emulador pasaron las 14 pruebas. Con el proceso abierto se midieron 125 ms hasta el receptor y 915 ms internos (1040 ms hasta isPlaying). En frío se comprobó ausencia de PID antes del disparo y se midieron 1457 ms más 1036 ms (2493 ms). En API 37 con ambos accesos visuales denegados fueron 81 ms más 587 ms (668 ms). Las muestras de API 36.1 son menores que en Fase 3, con distinta carga y versión de Android Emulator (37.3.10 frente a 36.3.10). No permiten atribuir una mejora al código ni descartar regresiones. D-09 se mantiene. Repetir con sonido real, pantalla bloqueada y varias muestras por estado.

**Cierre de Fase 4 · 2026-12-20.** El usuario validó la gestión de permisos. Pasaron las 29 pruebas unitarias y las 16 ejecuciones específicas de Permisos en emuladores API 26, 31, 32, 33 y 37. Se alternó el acceso exacto en 31 y 32 y el permiso de notificaciones en 33. Con ambos accesos visuales denegados en 37, la sesión siguió disponible al volver y se pudo detener. R-03 y R-11 conservan las comprobaciones específicas en teléfono. P-04 sigue abierta con gravedad S1.

**Cierre de Fase 3 · 2026-12-20.** El usuario validó el motor de reproducción. Pasaron 23 pruebas unitarias y 12 instrumentadas. P-04 sigue abierta con gravedad S1. En el emulador temporal API 36.1 sin audio, la primera muestra con proceso abierto dio 883 ms hasta el receptor y 3906 ms internos. La repetición dio 484 ms y 3083 ms. Con PID ausente antes del disparo fueron 14909 ms y 6489 ms respectivamente. El primer intervalo incluye el arranque del proceso y la inyección hasta la marca del receptor. La transacción y preparación de la entrega hasta reprogramar ocuparon 178 ms en caliente y 1195 ms en frío desde roomStart. El emulador presentó varios ANR al arrancar. Las muestras no aíslan una causa ni determinan cuándo se oyó la alarma. Conservar D-09 y repetir en hardware.

**Cierre de Fase 2 · 2026-12-19.** El usuario validó el motor. Pasaron 16 pruebas unitarias y 11 instrumentadas. Se comprobó la entrega de una alarma real en el emulador API 36.1, incluida la liberación del reproductor al detenerla. La validación general no aporta mediciones por dispositivo para cerrar P-04.

**Cierre de Fase 0 · 2026-12-18.** Se validaron el esquema y los flujos y se aceptó la limitación L-02. La revisión documental de R-01 y R-02 queda completa. Siguen pendientes la prueba en teléfono y la revisión de Google Play, respectivamente. Se añadieron R-08 a R-14 para comprobar el diseño durante la implementación.

| ID | Riesgo | Se verifica en | Estado |
|---|---|---|---|
| R-01 | Que un servicio en primer plano `mediaPlayback` iniciado desde una alarma sea bloqueado en alguna versión de Android | Fase 2 (dispositivo) | Arranque comprobado en emulador API 36.1 con proceso abierto y en frío. Pendiente teléfono en segundo plano. |
| R-02 | Que `USE_EXACT_ALARM` no sea aceptado por la política de distribución elegida | Antes de publicar | Uso admitido, pendiente revisión de Play |
| R-08 | Caída entre Room y programación Android | F2–3 | En F3 se probaron la recuperación de reservas y la reapertura de Room. Falta interrumpir el proceso real durante la programación. |
| R-09 | Posposición de ONCE perdida tras reinicio | F3, F0-03 | Pruebas unitarias superadas para restauración, cancelación y vencimiento. Pendiente reinicio físico. |
| R-10 | Entrega antigua o duplicada | F2–3, F0-04 y F0-05 | Comprobados en pruebas unitarias el orden inverso, la duplicación y la edición. Pendiente ensayo en dispositivo. |
| R-11 | Sin aviso visible al denegar notificaciones y pantalla completa | F2–4, F0-06 | API 37 con ambos accesos denegados superó la prueba de alarma, regreso a la misma sesión con posposiciones disponibles y detención. Verificar en teléfono ambos botones con pantalla bloqueada. |
| R-12 | Foco transitorio indistinguible de llamada | F3, teléfono real | Se probó la distinción con foco simulado. Falta contrastar llamadas reales según el dispositivo (L-10). |
| R-13 | Restauración parcial entre Room, archivos y DataStore | F7, F0-09 | En F1 se probaron las exclusiones automáticas de D-23. Queda verificar la recuperación al importar el ZIP. |
| R-14 | Reconciliación durante disparo en tránsito | F2 | Gracia ordinaria de 60 s con reevaluación y reclamación transaccional. Pruebas unitarias superadas. Verificar en teléfono. |
| R-03 | Que el *full-screen intent* sea revocado por el usuario o el sistema (Android 14+) | Fase 4 | Revocación simulada en API 37. Comprobar en teléfono la alternativa con notificaciones autorizadas y pantalla completa denegada. |
| R-04 | Condiciones de carrera entre dos disparos casi simultáneos | Fases 2–3 | Pruebas unitarias superadas para coincidencias REGULAR/SNOOZE, reemplazo y acciones simultáneas. Pendiente contraste en teléfono. |
| R-05 | Fuga de `ExoPlayer`, vibración o `WakeLock` tras interrupciones | Fase 3 | En el emulador se comprobó la liberación de ExoPlayer y WakeLock al detener desde la notificación. Falta verificar vibración e interrupciones en teléfono. |
| R-06 | R8 elimina clases necesarias para Room, Hilt o Media3 en la compilación release | Fase 8 | Abierto |
| R-07 | Cambio de horario de verano que haga sonar una alarma una hora antes o después | Fase 2 | Pruebas de hora inexistente, doble y cambio dinámico de zona superadas. Pendiente comprobar cambios en Android. |

---

## 3. Problemas abiertos

| ID | Gravedad | Fase | Descripción | Cómo reproducir | Dispositivo / Android | Estado |
|---|---|---|---|---|---|---|
| P-01 | S4 | 0–2 | Tras añadir Media3, Lint indica 11 GradleDependency y 3 NewerVersionAvailable. Sin errores ni NewApi. | Ejecutar `.\gradlew.bat lintDebug` | Gradle | Revisados en F2. Evaluar actualizaciones compatibles con SDK 37.1 por separado. |
| P-02 | S3 | 1 | ANR de inicio durante la compilación y aviso de System UI en el emulador. | Ejecutar la instrumentación mientras compila Gradle. | Emulador API 36.1 | En observación. Las 7 pruebas pasaron tras compilar. El arranque en frío en teléfono real completó en 1123 ms. |
| P-04 | S1 | 2 | En una ejecución, ExoPlayer se inicializó 5,183 s después de la hora programada. El registro no mide el inicio audible. | Repetir AlarmDeliveryTest con alarmSmoke=true en emulador aislado y cronometrar disparos reales con aplicación abierta, cerrada y dispositivo bloqueado. | Emulador API 36.1 bajo carga, sin salida de audio | Abierta al cierre de F4. En API 36.1 se midieron 1,040 s con proceso abierto y 2,493 s en frío hasta isPlaying. Falta aislar y resolver la causa y contrastar con sonido real en teléfono. |
| P-03 | S3 | 1 | Android Studio intentó iniciar `com.example.alarmup/com.alarmup.app.MainActivity` tras cambiar el identificador. | Ejecutar `app` desde Android Studio tras la migración de paquete. | Android Studio y teléfono real | Arranque por ADB verificado con `com.alarmup.app/.MainActivity`. Sin confirmación de la repetición desde el IDE. Si reaparece, sincronizar Gradle y revisar la configuración de ejecución. |

---

## 4. Resueltos

| ID | Descripción | Resuelto en | Cómo |
|---|---|---|---|
| DOC-01 | La hoja de edición indicaba que cualquier guardado cancelaba omisión y posposición. | Fase 0 | Se corrigió DESIGN §3.2 según D-08. Solo cambiar hora, días o fecha limpia ambos estados. |
| DOC-02 | La ventana de coincidencias podía retrasar todas las alarmas. | Fase 0 | D-10 agrupa por instante programado sin espera fija. La verificación de concurrencia sigue abierta en R-04. |
