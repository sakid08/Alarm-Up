# DESIGN — Diseño visual y de interacción

> **v1.0** · 2026-12-13 · Define **cómo se ve y cómo se siente** la app.
> Las funciones están en `PROJECT_SPECIFICATION.md`; la estructura de código en `ARCHITECTURE.md`.
> Decisiones visuales registradas el 18 de diciembre de 2026. Maquetas de §§3.1, 3.2 y 6 aprobadas en Fase 0.

---

## 1. Dirección visual

**Colorida y expresiva, pero legible a las 3 a. m.**

- Formas grandes y redondeadas, color con intención, tipografía de hora muy grande y movimiento con resortes suaves.
- El color de acento (independiente por modo, ver `D-22`) tiñe toda la interfaz mediante una paleta tonal completa, no solo los botones.
- La app debe sentirse viva en las pestañas y hojas, y **sobria y de contraste máximo** en la pantalla de alarma activa.
- Material Design 3 es la base. Evaluar **M3 Expressive** en la Fase 1: usarlo solo si la versión estable de Compose Material3 lo incluye; si no, emular con formas y animaciones propias definidas en los tokens.
- Sin color dinámico del sistema (Material You): el usuario elige su propio acento.

---

## 2. Estructura de navegación

```
┌─────────────────────────────────────────────┐
│ Alarmas  Sonidos  Vibraciones  Historial  Aj│  ← pestañas (desplazables)
├─────────────────────────────────────────────┤
│                                             │
│        página de la pestaña activa          │  ← deslizar izquierda/derecha
│                                             │
└─────────────────────────────────────────────┘
```

- **Barra de pestañas superior, horizontal y desplazable**, con icono y texto. Cinco pestañas: **Alarmas · Sonidos · Vibraciones · Historial · Ajustes**.
- Las páginas se cambian **tocando una pestaña o deslizando** a izquierda/derecha (`HorizontalPager` sincronizado con la barra). El indicador de pestaña se anima siguiendo el dedo.
- La app abre siempre en **Alarmas**.
- **Ajustes** contiene subpantallas a pantalla completa con botón de volver: *Predeterminados de alarmas*, *Intensidad de vibración*, *Apariencia*, *Permisos*, *Copia de seguridad*.
- **Pantalla de alarma activa:** fuera de las pestañas, a pantalla completa (ver §6).

**Reglas para que el deslizado no estorbe**
- Las tarjetas **no** usan "deslizar para borrar" (chocaría con el pager); eliminar y duplicar van en el menú de la hoja.
- Los controles que se arrastran (deslizadores de volumen, editor de patrones) viven dentro de hojas o subpantallas, nunca directamente en una página del pager.
- Dejar margen en los bordes laterales para que el gesto "atrás" del sistema no se confunda con el deslizado.

---

## 3. Pestaña Alarmas

### 3.1 Lista

```
┌─────────────────────────────────────────────┐
│  Próxima: mañana 06:30 · suena en 7 h 12 min│  ← resumen superior
├─────────────────────────────────────────────┤
│ ┌─────────────────────────────────────────┐ │
│ │ 06:30                         [ ●━━ ]   │ │  ← interruptor
│ │ Trabajo · L M X J V                     │ │
│ │ Suena en 7 h 12 min        [Omitir ⤼]   │ │
│ └─────────────────────────────────────────┘ │
│ ┌─────────────────────────────────────────┐ │
│ │ 08:00                         [ ━━○ ]   │ │  ← apagada: tono apagado
│ │ Gimnasio · S D                          │ │
│ └─────────────────────────────────────────┘ │
│                                      ( + )  │  ← botón de crear
└─────────────────────────────────────────────┘
```

**Tarjeta de alarma (`AlarmCard`)**
- Hora en tamaño de pantalla (la jerarquía visual la domina), nombre, días o fecha, interruptor.
- Estado y tiempo restante en una línea ("Suena en 7 h 12 min").
- **Encendida:** fondo en el contenedor primario del acento. **Apagada:** superficie neutra con texto atenuado (sin depender solo del color: el interruptor y el texto también cambian).
- **Omitida (D-06):** la tarjeta muestra una insignia "Omitida" con el icono correspondiente y el texto "Sonará el <siguiente día>", con una acción **Deshacer**. Para ONCE mostrar «Omitida · sin próxima activación» mientras sea reversible.
- **Posposición pendiente:** insignia "Pospuesta hasta HH:MM" y acción para cancelarla.
- **Aviso de problema:** si el sonido falta o el volumen de alarmas del sistema está en 0, una línea de advertencia con icono.
- Acción **Omitir próxima** visible solo en cada alarma con próxima ocurrencia regular (se implementa en la Fase 7).
- Ordenadas por la próxima activación; las apagadas al final.

**Estados**
- *Vacía:* ilustración sencilla + "Crea tu primera alarma" + botón.
- *Banner de permisos:* si falta el permiso de alarmas exactas o notificaciones, una franja fija arriba con explicación y botón que lleva a Permisos.

### 3.2 Hoja de alarma (crear y editar)

Al **tocar una tarjeta** o el botón (+), se abre una **hoja modal por delante**, sin salir de la lista. Es la misma hoja para crear y editar.

```
┌─────────────────────────────────────────────┐
│ ▔▔▔▔ (asa)                    [⋮ menú]      │
│                                             │
│                 06 : 30                     │  ← hora grande; tocar abre selector
│                                             │
│  Nombre  [ Trabajo                    ]     │
│                                             │
│  ( L )( M )( X )( J )( V )( S )( D )        │  ← chips de días
│  o   📅 Fecha específica                    │
│                                             │
│  🔔 Sonido            Aurora ›              │
│  📳 Vibración         [ ●━━ ]               │
│  💤 Posponer          [ ●━━ ]  10 min       │
│                                             │
│  Opciones avanzadas                    ⌄    │  ← se despliega con la flecha
│  ─────────────────────────────────────────  │
│                                             │
│        [ Cancelar ]      [ Guardar ]        │
└─────────────────────────────────────────────┘
```

**Comportamiento**
- Se abre a ~70 % de la altura, **se arrastra hasta pantalla completa** y se cierra arrastrando hacia abajo.
- **Cambios con botón Guardar** (no autoguardado): solo cambiar hora, días o fecha reprograma y limpia omisión y posposición (D-08). Nombre y sonido conservan ambas. Si se cierra con cambios sin guardar, pedir confirmación.
- Menú ⋮: **Duplicar**, **Eliminar** (con confirmación). Solo al editar.
- Al crear, los campos arrancan con los **valores predeterminados** de Ajustes.
- La hora se muestra enorme; **tocarla abre el selector de hora de Material 3** (esfera con alternativa de teclado).
- Elegir días y fecha específica son excluyentes (D-05): al elegir uno, el otro se limpia visualmente con una breve animación.

**Contenido básico (siempre visible):** hora, nombre, días o fecha, sonido (una fila que abre el selector), vibración (sí/no), posposición (sí/no y minutos).

**Opciones avanzadas (plegadas por defecto, flecha ⌄/⌃ con animación):**
- Modo de sonido: uno / aleatorio entre seleccionados / aleatorio entre favoritos.
- Volumen inicial y volumen máximo.
- Incremento progresivo (sí/no) y su duración.
- Repetir el sonido en bucle.
- Duración máxima de la alarma.
- Patrón de vibración.
- Máximo de posposiciones.

El estado desplegado/plegado **no se recuerda**: siempre abre plegado, para mantener la hoja limpia.

---

## 4. Otras pestañas

### Sonidos

En 5.2 A, campo Buscar sonidos con limpieza y filtros Todos y Favoritos. La estrella indica selección y se puede cambiar incluso sin archivo. Diferenciar biblioteca vacía, ausencia de favoritos y búsqueda sin coincidencias. Menú Información con nombre, formato, duración, tamaño decimal, fecha de importación, favorito y disponibilidad. Sin identificadores técnicos en el diálogo.

En 5.2 B, Reproducir y Pausar comparten posición al inicio de la fila. Detener aparece en la fila activa, incluso durante la preparación. Cada acción accesible incorpora el nombre. Desactivar la reproducción durante una alarma o importación y ante archivo ausente. El filtrado que oculta la fila detiene la sesión.

En 5.1 se muestra Importar, lista con nombre, duración, formato y menú Renombrar/Eliminar. Si falta el archivo se indica su indisponibilidad. Confirmar eliminación con identidad de la copia. Durante el lote mostrar progreso y Cancelar, al terminar resumir importados, errores individuales y pendientes. Incluir carga, vacío y error recuperable. Reproducción, favoritos y búsqueda se incorporan en 5.2.
- Barra de búsqueda arriba, lista debajo. Cada fila: icono de reproducir/pausar, nombre, duración y formato, estrella de favorito, menú (renombrar, eliminar).
- Botón de acción principal **Importar** (abre el selector de archivos del sistema).
- Una sola vista previa a la vez: al iniciar otra, la anterior se detiene.
- Sonido dañado o no reproducible: fila con advertencia y mensaje claro.
- Vacía: "Importa tu primer sonido".

### Vibraciones
- Lista de patrones con una **mini línea de tiempo visual** (barras de vibración y espacios de pausa) y botón de probar.
- Botón **Crear patrón**. El editor se abre en una hoja a pantalla completa: línea de tiempo editable, duración, pausas, repeticiones y botón de prueba.
- Los patrones predefinidos se pueden duplicar pero no borrar.

### Historial
- Agrupado por día. Cada fila: icono y color por tipo de evento (activada, detenida, pospuesta, omitida, interrumpida, perdida), nombre de la alarma, hora y motivo si lo hay.
- Chips de filtro por tipo en la parte superior.
- La información **nunca se comunica solo con color**: siempre icono y texto.
- Vacía: mensaje simple.

### Ajustes
- Lista de secciones como filas grandes con icono, título y resumen del valor actual. Cada una abre su subpantalla.
- **Apariencia:** selector claro / oscuro / automático y, para cada modo, la paleta de acentos fija (8 colores) con vista previa inmediata. El contraste de cada combinación debe cumplir AA.
- **Permisos:** lista con los cuatro estados de la especificación, cada uno con icono, texto y acción.
- **Intensidad de vibración:** cuatro opciones y botón de probar, con la nota sobre variación por dispositivo.

---

## 5. Sistema de diseño (tokens)

Todo valor visual vive en `ui/theme`. **Nunca** se escriben colores, tamaños o espacios sueltos en las pantallas.

| Token | Valores |
|---|---|
| **Espaciado** | 4 · 8 · 12 · 16 · 24 · 32 dp |
| **Esquinas** | pequeña 12 · media 20 · grande 28 · extra 40 · pastilla 50 % |
| **Tarjetas de alarma** | esquina grande, relleno 20 |
| **Hoja modal** | esquinas superiores extra |
| **Tamaño táctil mínimo** | 48 dp (botones de alarma activa: ≥ 72 dp) |
| **Iconos** | 24 dp estándar · 32 dp en acciones principales |
| **Movimiento** | resortes suaves para hojas, interruptores e indicador de pestañas; duraciones cortas (150–300 ms) para fundidos |
| **Tipografía** | escala M3 completa; la **hora** usa un estilo propio "display" muy grande, escalable con el tamaño de fuente del sistema |

**Color**
- Cada acento genera un esquema tonal completo (primario, secundario, terciario y sus contenedores) para claro y oscuro. Se definen como esquemas precalculados, exportados de Material Theme Builder, uno por acento.
- Colores semánticos fijos y legibles en ambos modos: error, advertencia, éxito.
- Tipografía: usar la fuente del sistema; si se quiere una fuente de marca para la hora, **empaquetarla en `res/font`** (sin descargas, porque la app no usa Internet).

---

## 6. Pantalla de alarma activa

La pantalla más importante de la app. Se diseña para alguien medio dormido.

Durante la Fase 3 la acción Posponer muestra los minutos efectivos y desaparece al agotar el límite. Si falla, la sesión sigue activa y muestra un aviso. La notificación ofrece Posponer cuando corresponde, Detener y Abrir. En Inicio la posposición se puede cancelar aunque el interruptor de una alarma única esté apagado. El aviso de volumen a cero se muestra en Inicio y en el editor.

```
┌─────────────────────────────────────────────┐
│                                             │
│                 06:30                       │  ← enorme
│              Trabajo                        │
│           martes, 13 de diciembre           │
│                                             │
│   También coincidió: Gimnasio               │  ← solo si hubo coincidencia
│                                             │
│                                             │
│  ┌─────────────────────────────────────┐    │
│  │            POSPONER · 10 min        │    │  ← oculto si no quedan
│  └─────────────────────────────────────┘    │
│  ┌─────────────────────────────────────┐    │
│  │               DETENER               │    │  ← el más grande
│  └─────────────────────────────────────┘    │
└─────────────────────────────────────────────┘
```

- Fondo con el **color de acento a pantalla completa** y contraste máximo para el texto; es el momento "expresivo" de la app.
- Botones **enormes**, en la mitad inferior (zona del pulgar), mínimo 72 dp de alto. **Detener** es el más grande y el de mayor contraste.
- Sin gestos ocultos ni "deslizar para…". Solo toques.
- Debe verse sobre la pantalla de bloqueo y encender la pantalla; mantenerla encendida mientras suena.
- Respeta el texto grande del sistema sin que los botones salgan de pantalla.

---

## 7. Accesibilidad

- Contraste mínimo **WCAG AA** (4,5:1 para texto, 3:1 para componentes) en cada acento y en ambos modos.
- Objetivos táctiles ≥ 48 dp.
- Soporte de **tamaño de fuente hasta 200 %** sin cortar contenido: la hora y las tarjetas se adaptan.
- Etiquetas de contenido (TalkBack) en iconos, interruptores, chips de día ("lunes, seleccionado") y acciones.
- Estados nunca solo por color: siempre icono + texto.
- Respetar el ajuste del sistema "quitar animaciones": sustituir resortes por cambios instantáneos o fundidos.
- Orden de foco lógico: hora → nombre → días → ajustes → botones.

---

## 8. Pantallas grandes y orientación

- **Teléfono vertical:** diseño base de este documento.
- **Horizontal o ancho ≥ 600 dp:** las tarjetas pasan a **dos columnas**; la hoja de alarma se limita a **640 dp de ancho**, centrada; la barra de pestañas se mantiene arriba.
- Ningún texto o control depende de un ancho fijo.

---

## 9. Inventario de componentes reutilizables

Se crean en la **Fase 1**, con `@Preview` en claro, oscuro, texto grande y varios acentos. Las fases siguientes **solo usan estos** o añaden otros al inventario.

| Componente | Uso |
|---|---|
| `AppTabBar` + `AppPager` | Pestañas superiores con deslizado |
| `AlarmCard` | Tarjeta de la lista (estados: encendida, apagada, omitida, pospuesta, con aviso) |
| `AlarmEditSheet` | Hoja de crear/editar |
| `ExpandableSection` | Sección con flecha (opciones avanzadas) |
| `DayChipRow` | Selector de días |
| `SettingRow` / `SettingSwitchRow` / `SettingSliderRow` | Filas de ajustes |
| `SoundRow` | Fila de la biblioteca |
| `PatternRow` + `PatternTimeline` | Patrón de vibración y su línea de tiempo |
| `HistoryRow` | Fila de historial |
| `StatusBanner` | Franja de aviso (permisos, errores) |
| `EmptyState` | Estados vacíos |
| `PrimaryActionButton` | Botón principal |
| `ActiveAlarmButton` | Botones grandes de la alarma activa |
| `AccentPalettePicker` | Selector de acento |

---

## 10. Plan visual por fase

| Fase | Trabajo de diseño |
|---|---|
| **0** | Confirmar M3 Expressive, esquemas de color y las decisiones de interacción. Maquetas de **Inicio**, **Hoja de alarma** y **Alarma activa** aprobadas. |
| **1** | Tokens, tema, `AppTabBar`/`AppPager`, y el inventario de componentes con sus `@Preview`. Las cinco pestañas existen, vacías y marcadas "pendiente de Fase N". |
| **2** | Tarjetas, hoja con hora, nombre, días y fecha, avisos de acceso y pantalla mínima con Detener. Ocultar funciones futuras y sección avanzada. Mostrar el bloqueo por permisos separado de la desactivación. |
| **3** | Pantalla de alarma activa definitiva (§6) y notificaciones. |
| **4** | Subpantalla Permisos desde Ajustes y el aviso fijo de Inicio. Explicación contextual única con opción de continuar y cancelación explícita. Los servicios declarativos son informativos. El canal bloqueado dispone de acceso específico. |
| **5** | Pestañas Sonidos y Vibraciones; opciones avanzadas de la hoja. |
| **6** | Apariencia y acentos; verificación de contraste de cada combinación. |
| **7** | Pestaña Historial; omitir/deshacer en la tarjeta. |
| **8** | Pulido visual, accesibilidad, pruebas con texto al 200 %, tablet y modo horizontal. |

**Revisión visual desde la Fase 1:** capturas en el teléfono real (claro y oscuro) pasadas a la IA para ajustar antes de etiquetar la fase.

---

## 11. Reglas para la IA

- No inventes estilos: usa los tokens y componentes de este documento. Si falta uno, propónlo antes de crearlo.
- Primero que funcione y use los componentes; el pulido fino se pide aparte y no bloquea el cierre de fase, salvo accesibilidad y contraste.
- Nunca dejes texto, colores o medidas sueltas en una pantalla.
- Toda pantalla nueva incluye sus `@Preview` (claro, oscuro, texto grande) y sus estados: cargando, vacía y con error.
- Si una decisión de diseño choca con la especificación o la arquitectura, detente y pregunta.
