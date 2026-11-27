# Modelo 12 · Gestor de tareas Kanban

**Nivel:** avanzado (`@IdClass`, `@OrderColumn`, colección de `@Embeddable`, `Map` persistente)
**Diagrama:** [kanban.puml](kanban.puml)

## Contexto

Una herramienta colaborativa de gestión de tareas al estilo Kanban. Los usuarios crean tableros e invitan a otros con un rol. Cada tablero tiene columnas ordenadas ("Por hacer", "En curso", "Hecho") y cada columna tiene tarjetas ordenadas que se arrastran de una columna a otra. Una tarjeta tiene responsables, etiquetas, comentarios, una lista de comprobación (checklist) y campos personalizados de tipo clave-valor.

## Entidades y atributos

### Usuario → tabla `usuarios`

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| username | String | Nombre de usuario. Es único. |
| email | String | Correo. Es único. |
| nombreCompleto | String | Nombre que se muestra en las tarjetas. |

### Tablero → tabla `tableros`

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| nombre | String | "Proyecto final DAM", "Sprint 14"… |
| descripcion | String | Objetivo del tablero. |
| fechaCreacion | LocalDateTime | Cuándo se creó. |
| archivado | boolean | Los tableros archivados no se muestran, pero no se borran. |

### MiembroTablero → tabla `miembros_tablero`
Indica qué usuarios tienen acceso a un tablero y con qué rol. **Su clave primaria es compuesta**: (usuario_id, tablero_id).

| Atributo | Tipo | Significado |
|---|---|---|
| usuario | Usuario | Parte de la PK y a la vez FK a `usuarios`. |
| tablero | Tablero | Parte de la PK y a la vez FK a `tableros`. |
| rol | RolTablero (enum) | `PROPIETARIO` (lo gestiona todo), `EDITOR` (edita tarjetas) o `LECTOR` (solo ve). |
| fechaUnion | LocalDate | Cuándo se unió al tablero. |

### MiembroTableroId → **no es entidad** (clase de `@IdClass`)
Clase con los **mismos nombres** de atributo que los `@Id` de la entidad, pero con el tipo de su clave (`Long`). Tiene que ser `Serializable` y tener `equals`/`hashCode`.

### Columna → tabla `columnas`

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| nombre | String | "Por hacer", "En curso", "Revisión", "Hecho"… |
| limiteWip | Integer | Máximo de tarjetas permitidas a la vez (*Work In Progress*). Es null si no hay límite. |
| *(posicion)* | int | **Columna que gestiona JPA** con `@OrderColumn`. No es un atributo Java: es el índice en la `List<Columna>` del tablero. |

### Tarjeta → tabla `tarjetas`

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| titulo | String | Resumen de la tarea. |
| descripcion | String | Detalle (puede ser largo, `@Lob`). |
| prioridad | Prioridad (enum) | `BAJA`, `NORMAL`, `ALTA` o `URGENTE`. |
| fechaCreacion | LocalDateTime | Cuándo se creó. |
| fechaVencimiento | LocalDate | Fecha límite (opcional). |
| checklist | List&lt;ItemChecklist&gt; | Subtareas ordenadas. Van en la tabla `tarjeta_checklist`. |
| camposPersonalizados | Map&lt;String,String&gt; | Pares clave-valor libres, por ejemplo `{"Estimación": "3h", "Cliente": "ACME"}`. Van en la tabla `tarjeta_campos`. |
| *(posicion)* | int | Orden dentro de su columna (`@OrderColumn`). |

### ItemChecklist → **sin tabla propia** (`@Embeddable` dentro de una `@ElementCollection`)

| Atributo | Tipo | Significado |
|---|---|---|
| texto | String | Descripción de la subtarea. |
| completado | boolean | Si está marcada. |

### Etiqueta → tabla `etiquetas`
Cada tablero define sus propias etiquetas.

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| nombre | String | "Bug", "Frontend", "Documentación"… |
| colorHex | String | Color en formato `#RRGGBB`. |

### Comentario → tabla `comentarios`

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| texto | String | Contenido. |
| fecha | LocalDateTime | Cuándo se escribió. |

## Relaciones

| Relación | Cardinalidad | Anotación JPA sugerida | Lado propietario (FK) |
|---|---|---|---|
| Usuario – MiembroTablero | 1 : N | `@Id @ManyToOne` en MiembroTablero | MiembroTablero (`usuario_id`, parte de la PK) |
| Tablero – MiembroTablero | 1 : N | `@Id @ManyToOne` / `@OneToMany(mappedBy)` en Tablero | MiembroTablero (`tablero_id`, parte de la PK) |
| Tablero – Columna | 1 : N ordenada | `@OneToMany(cascade=ALL, orphanRemoval=true) @JoinColumn(name="tablero_id") @OrderColumn(name="posicion")` | Columna |
| Columna – Tarjeta | 1 : N ordenada | ídem en Columna | Tarjeta (`columna_id`, `posicion`) |
| Tablero – Etiqueta | 1 : N | `@OneToMany(mappedBy, cascade=ALL)` | Etiqueta (`tablero_id`) |
| Tarjeta – Etiqueta | N : M | `@ManyToMany @JoinTable(name="tarjeta_etiquetas")` | Tarjeta |
| Tarjeta – Usuario (**creador**) | N : 1 | `@ManyToOne @JoinColumn(name="creador_id")` | Tarjeta |
| Tarjeta – Usuario (**asignados**) | N : M | `@ManyToMany @JoinTable(name="tarjeta_asignados")` | Tarjeta |
| Tarjeta – Comentario | 1 : N composición | `@OneToMany(mappedBy, cascade=ALL, orphanRemoval=true) @OrderBy("fecha")` | Comentario (`tarjeta_id`) |
| Comentario – Usuario | N : 1 | `@ManyToOne` | Comentario (`autor_id`) |
| Tarjeta – ItemChecklist | colección de embebibles | `@ElementCollection @CollectionTable(name="tarjeta_checklist") @OrderColumn` | tabla `tarjeta_checklist` |
| Tarjeta – camposPersonalizados | mapa de valores | `@ElementCollection @CollectionTable(name="tarjeta_campos") @MapKeyColumn(name="clave") @Column(name="valor")` | tabla `tarjeta_campos` |

> **Fíjate:**
> - **`@IdClass` frente a `@EmbeddedId`** (este último se usó en el modelo 06): las dos sirven para claves compuestas. Con `@IdClass` los campos de la clave se declaran directamente en la entidad (aquí son las propias relaciones `@ManyToOne` marcadas con `@Id`). Con `@EmbeddedId` se agrupan en un objeto.
> - **`@OrderColumn` frente a `@OrderBy`:**
>   - `@OrderBy` ordena por un atributo que ya existe (fecha, número…).
>   - `@OrderColumn` crea una columna extra para recordar la **posición manual** en la lista. Es justo lo que hace falta cuando el usuario arrastra tarjetas.
> - `@OrderColumn` **no es compatible con `mappedBy`** en muchas versiones de JPA. Por eso en Tablero–Columna y Columna–Tarjeta se propone el lado `@OneToMany` con `@JoinColumn`, sin `mappedBy`.
> - **Mover una tarjeta de columna** = quitarla de la lista de una columna y añadirla en la posición deseada de otra. Si hay `orphanRemoval`, ¡cuidado!: puede borrarla. Piensa cómo evitarlo.

## Conceptos JPA que se practican

- Clave compuesta con `@IdClass` y `@Id` sobre relaciones
- `@OrderColumn` en asociaciones y en colecciones de elementos
- `@ElementCollection` de objetos `@Embeddable`
- `Map` persistente con `@MapKeyColumn`
- Varias relaciones Tarjeta–Usuario con papeles distintos

## Ejercicios propuestos

1. Implementa el modelo y observa las columnas `posicion` que genera Hibernate.
2. Crea un tablero con 3 columnas y 5 tarjetas. Intercambia dos columnas y comprueba en la BD que `posicion` cambia.
3. Método `moverTarjeta(tarjeta, columnaDestino, posicion)`. Comprueba que respeta el `limiteWip` y que no se borra la tarjeta.
4. Método `invitar(tablero, usuario, rol)` que cree el `MiembroTablero`. Busca un miembro con `em.find(MiembroTablero.class, new MiembroTableroId(uId, tId))`.
5. Consulta JPQL: tarjetas asignadas a un usuario en todos sus tableros, ordenadas por fecha de vencimiento.
6. Consulta JPQL: porcentaje de checklist completado de cada tarjeta de un tablero (*pista: `JOIN t.checklist i`*).
7. Consulta JPQL: tarjetas que tienen el campo personalizado `"Cliente"` con valor `"ACME"` (`KEY()` y `VALUE()`).
8. Rehaz la clave compuesta de `MiembroTablero` con `@EmbeddedId` + `@MapsId` y compara las dos versiones.
