# AGENTS.md — Instrucciones para agentes de IA

Proyecto: **app Android de alarmas personalizables** (Kotlin, Jetpack Compose, Room, Hilt, AlarmManager, Media3).
Este archivo es corto a propósito. Los detalles están en los documentos que enlaza.

## 1. Al iniciar cada sesión

Lee, en este orden:

1. `PROJECT_SPECIFICATION.md` — qué se construye y las decisiones `D-xx`.
2. `ARCHITECTURE.md` — cómo se construye.
3. `DESIGN.md` — cómo se ve y se comporta la interfaz (tokens, componentes, navegación).
4. `DEVELOPMENT_PLAN.md` — en qué fase estamos y qué cuenta como terminado.
5. `KNOWN_ISSUES.md` — límites y problemas abiertos.
6. Las últimas entradas de `CHANGELOG.md`.

Si el humano no dijo en qué fase estamos, **pregúntalo**. No lo deduzcas.

## 2. Prioridades

1. La alarma se programa y suena a la hora correcta.
2. Los permisos se gestionan bien.
3. El audio es fiable.
4. Todo lo demás.

## 3. Reglas

- **Trabaja solo en la fase autorizada.** No adelantes funcionalidades de fases posteriores.
- **Plan antes que código.** Al empezar una fase, revisa el código existente, lista qué tocarás y espera aprobación.
- **No cambies decisiones `D-xx`** ni la arquitectura sin justificarlo por escrito y recibir aprobación.
- **Si algo es ambiguo o dos documentos se contradicen, detente y pregunta.**
- Mantén el proyecto **compilable** en cada paso.
- Sin implementaciones simuladas de funciones reales. Sin botones sin funcionalidad. Sin código duplicado.
- No añadas dependencias, permisos ni pantallas que no estén en la especificación sin justificarlo.
- Lógica de negocio fuera de la interfaz. `ui` y `domain` no importan `system` ni `data` directamente.
- Todo acceso a `AlarmManager`, reproductor, vibrador, permisos y reloj pasa por sus interfaces (ver `ARCHITECTURE.md`, sección 10).
- Escribe las pruebas de la fase en la misma fase.
- Toda interfaz usa los tokens y componentes de `DESIGN.md`: nada de colores, tamaños o textos sueltos en las pantallas. Cada pantalla incluye `@Preview` y sus estados (cargando, vacía, error).
- Nunca solicites permisos de almacenamiento ni `INTERNET`.

## 4. Al terminar una tarea o fase

1. Compila y ejecuta las pruebas; informa el resultado real, no el esperado.
2. Resume qué se hizo y qué **no** se hizo.
3. Entrega la lista de pruebas manuales que debe hacer el humano en un teléfono real.
4. Actualiza `CHANGELOG.md` y `KNOWN_ISSUES.md`.
5. Propón el mensaje de commit (`feat(f2): ...`, `fix(f3): ...`, `docs: ...`). No hagas commit sin que se te pida.

## 5. Comandos

> Se completan en la Fase 1, cuando exista el proyecto.

```
Compilar:        ./gradlew assembleDebug
Pruebas unit.:   ./gradlew testDebugUnitTest
Instrumentadas:  ./gradlew connectedDebugAndroidTest
Lint:            ./gradlew lintDebug
```

## 6. Convenciones

- Kotlin idiomático; `StateFlow` para estado de UI; corrutinas con dispatchers inyectados.
- Una clase, una responsabilidad. Nombres en inglés en el código; textos de interfaz en recursos `strings.xml` (español por defecto).
- Comentarios solo donde expliquen un *porqué* no obvio (por ejemplo, una restricción de Android).
- Los cambios de esquema de Room requieren migración y prueba.
