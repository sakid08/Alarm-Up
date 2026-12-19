# KNOWN_ISSUES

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
| L-09 | En un teléfono nuevo las alarmas se recuperan solo importando el ZIP. La exportación e importación estarán disponibles en la Fase 7. Los datos quedan excluidos de copias y transferencias automáticas. | D-23 |

---

## 2. Riesgos de diseño a verificar

**Cierre de Fase 2 · 2026-12-19.** El usuario validó el motor. Pasaron 16 pruebas unitarias y 11 instrumentadas. Se comprobó la entrega de una alarma real en el emulador API 36.1, incluida la liberación del reproductor al detenerla. La validación general no aporta mediciones por dispositivo para cerrar P-04.

**Cierre de Fase 0 · 2026-12-18.** Se validaron el esquema y los flujos y se aceptó la limitación L-02. La revisión documental de R-01 y R-02 queda completa. Siguen pendientes la prueba en teléfono y la revisión de Google Play, respectivamente. Se añadieron R-08 a R-14 para comprobar el diseño durante la implementación.

| ID | Riesgo | Se verifica en | Estado |
|---|---|---|---|
| R-01 | Que un servicio en primer plano `mediaPlayback` iniciado desde una alarma sea bloqueado en alguna versión de Android | Fase 2 (dispositivo) | Arranque comprobado en emulador API 36.1 con actividad abierta. Pendiente teléfono en segundo plano. |
| R-02 | Que `USE_EXACT_ALARM` no sea aceptado por la política de distribución elegida | Antes de publicar | Uso admitido, pendiente revisión de Play |
| R-08 | Caída entre Room y programación Android | F2, simular fallo y reconciliar | Abierto |
| R-09 | Posposición de ONCE perdida tras reinicio | F3, F0-03 | Abierto |
| R-10 | Entrega antigua o duplicada | F2–3, F0-04 y F0-05 | Comprobados en pruebas unitarias el orden inverso, la duplicación y la edición. Pendiente ensayo en dispositivo. |
| R-11 | Sin aviso visible al denegar notificaciones y pantalla completa | F2–4, F0-06 | Abierto |
| R-12 | Foco transitorio indistinguible de llamada | F3, teléfono real | Abierto |
| R-13 | Restauración parcial entre Room, archivos y DataStore | F7, F0-09 | En F1 se probaron las exclusiones automáticas de D-23. Queda verificar la recuperación al importar el ZIP. |
| R-14 | Reconciliación durante disparo en tránsito | F2 | Gracia ordinaria de 60 s con reevaluación y reclamación transaccional. Pruebas unitarias superadas. Verificar en teléfono. |
| R-03 | Que el *full-screen intent* sea revocado por el usuario o el sistema (Android 14+) | Fase 4 | Abierto |
| R-04 | Condiciones de carrera entre dos disparos casi simultáneos | Fases 2–3 | Serialización y selección por ID probadas en F2. Falta comprobar en dispositivo y con posposiciones en F3. |
| R-05 | Fuga de `ExoPlayer`, vibración o `WakeLock` tras interrupciones | Fase 3 | Abierto |
| R-06 | R8 elimina clases necesarias para Room, Hilt o Media3 en la compilación release | Fase 8 | Abierto |
| R-07 | Cambio de horario de verano que haga sonar una alarma una hora antes o después | Fase 2 | Pruebas de hora inexistente, doble y cambio dinámico de zona superadas. Pendiente comprobar cambios en Android. |

---

## 3. Problemas abiertos

| ID | Gravedad | Fase | Descripción | Cómo reproducir | Dispositivo / Android | Estado |
|---|---|---|---|---|---|---|
| P-01 | S4 | 0–2 | Tras añadir Media3, Lint indica 11 GradleDependency y 3 NewerVersionAvailable. Sin errores ni NewApi. | Ejecutar `.\gradlew.bat lintDebug` | Gradle | Revisados en F2. Evaluar actualizaciones compatibles con SDK 37.1 por separado. |
| P-02 | S3 | 1 | ANR de inicio durante la compilación y aviso de System UI en el emulador. | Ejecutar la instrumentación mientras compila Gradle. | Emulador API 36.1 | En observación. Las 7 pruebas pasaron tras compilar. El arranque en frío en teléfono real completó en 1123 ms. |
| P-04 | S1 | 2 | En una ejecución, ExoPlayer se inicializó 5,183 s después de la hora programada. El registro no mide el inicio audible. | Repetir AlarmDeliveryTest con alarmSmoke=true en emulador aislado y cronometrar disparos reales con aplicación abierta, cerrada y dispositivo bloqueado. | Emulador API 36.1 bajo carga, sin salida de audio | Abierta al cierre de F2. Pendiente de contraste con tiempos de inicio del sonido en teléfono. |
| P-03 | S3 | 1 | Android Studio intentó iniciar `com.example.alarmup/com.alarmup.app.MainActivity` tras cambiar el identificador. | Ejecutar `app` desde Android Studio tras la migración de paquete. | Android Studio y teléfono real | Arranque por ADB verificado con `com.alarmup.app/.MainActivity`. Sin confirmación de la repetición desde el IDE. Si reaparece, sincronizar Gradle y revisar la configuración de ejecución. |

---

## 4. Resueltos

| ID | Descripción | Resuelto en | Cómo |
|---|---|---|---|
| DOC-01 | La hoja de edición indicaba que cualquier guardado cancelaba omisión y posposición. | Fase 0 | Se corrigió DESIGN §3.2 según D-08. Solo cambiar hora, días o fecha limpia ambos estados. |
| DOC-02 | La ventana de coincidencias podía retrasar todas las alarmas. | Fase 0 | D-10 agrupa por instante programado sin espera fija. La verificación de concurrencia sigue abierta en R-04. |
