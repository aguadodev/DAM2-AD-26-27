# Modelo 11 · Plataforma de streaming

**Nivel:** avanzado (`@MappedSuperclass`, herencia `JOINED`, composición de varios niveles, callbacks)
**Diagrama:** [streaming.puml](streaming.puml)

## Contexto

Una plataforma de vídeo bajo demanda ofrece películas y series. Las series se organizan en temporadas y las temporadas en episodios. Cada cuenta de cliente puede tener hasta 5 perfiles (uno puede ser infantil). Cada perfil tiene su propia "Mi lista" y su historial de visualización, que guarda por dónde se quedó viendo para poder continuar. Todas las tablas principales registran cuándo se crearon y cuándo se modificaron por última vez.

## Entidades y atributos

### EntidadAuditable → **sin tabla** (`@MappedSuperclass`)
Superclase técnica que reúne campos comunes a varias entidades. No se puede consultar ni relacionar con ella.

| Atributo | Tipo | Significado |
|---|---|---|
| fechaCreacion | LocalDateTime | Momento del primer INSERT. Se rellena en un método `@PrePersist`. |
| fechaModificacion | LocalDateTime | Momento del último UPDATE. Se rellena en un método `@PreUpdate`. |

### Contenido (abstracta) → tabla `contenidos`
Datos comunes a películas y series.

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador, compartido con las tablas hijas. |
| titulo | String | Título comercial. |
| sinopsis | String | Resumen del argumento. |
| anioEstreno | Integer | Año de estreno. |
| clasificacion | Clasificacion (enum) | Calificación por edades. Los perfiles infantiles solo ven `TODOS_PUBLICOS` y `MAYORES_7`. |
| idiomasAudio | Set&lt;String&gt; | Idiomas disponibles (`"es"`, `"en"`, `"gl"`…). Va en la tabla `contenido_idiomas` (`@ElementCollection`). |

### Pelicula → tabla `peliculas` (subclase)

| Atributo | Tipo | Significado |
|---|---|---|
| duracionMinutos | Integer | Duración total. |
| director | String | Nombre del director o directora. |

### Serie → tabla `series` (subclase)

| Atributo | Tipo | Significado |
|---|---|---|
| finalizada | boolean | `false` si todavía se están estrenando temporadas. |

### TemporadaSerie → tabla `temporadas_serie`

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| numero | Integer | 1, 2, 3… Único dentro de su serie. |
| anio | Integer | Año de emisión. |

### Episodio → tabla `episodios`

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| numero | Integer | Posición dentro de la temporada. |
| titulo | String | Título del episodio. |
| duracionMinutos | Integer | Duración. |

### Genero → tabla `generos`

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| nombre | String | "Comedia", "Ciencia ficción", "Documental"… Es único. |

### Cuenta → tabla `cuentas`
Contrato de pago. Hereda los campos de auditoría.

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| email | String | Correo de acceso. Es único. |
| passwordHash | String | Contraseña cifrada. |
| plan | PlanSuscripcion (enum) | `BASICO`, `ESTANDAR` o `PREMIUM`. Determina la calidad y las pantallas simultáneas. |
| fechaRenovacion | LocalDate | Próximo cobro. |

### PerfilUsuario → tabla `perfiles`

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| nombre | String | "Papá", "Lucía", "Peques"… |
| infantil | boolean | Si es `true`, se filtra el catálogo por clasificación. |
| idiomaPreferido | String | Idioma de audio que se selecciona por defecto. |

### Visualizacion → tabla `visualizaciones`
Progreso de un perfil en un contenido.

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| ultimaVez | LocalDateTime | Última vez que lo reprodujo. Sirve para la fila "Seguir viendo". |
| segundoActual | Integer | Segundo en el que se paró. |
| completado | boolean | Si llegó al final. |

## Relaciones

| Relación | Cardinalidad | Anotación JPA sugerida | Lado propietario (FK) |
|---|---|---|---|
| EntidadAuditable ◁ Contenido, Cuenta | Herencia "técnica" | `@MappedSuperclass` | — (sin tabla) |
| Contenido ◁ Pelicula, Serie | Herencia de entidades | `@Inheritance(strategy=JOINED)` | PK compartida |
| Serie – TemporadaSerie | 1 : N composición | `@OneToMany(mappedBy, cascade=ALL, orphanRemoval=true) @OrderBy("numero")` | TemporadaSerie (`serie_id`) |
| TemporadaSerie – Episodio | 1 : N composición | ídem, `@OrderBy("numero")` | Episodio (`temporada_id`) |
| Contenido – Genero | N : M | `@ManyToMany @JoinTable(name="contenido_generos")` | Contenido |
| Cuenta – PerfilUsuario | 1 : N composición | `@OneToMany(mappedBy, cascade=ALL, orphanRemoval=true)` | PerfilUsuario (`cuenta_id`) |
| PerfilUsuario – Contenido (Mi lista) | N : M | `@ManyToMany @JoinTable(name="mi_lista")` unidireccional | PerfilUsuario |
| PerfilUsuario – Visualizacion | 1 : N | `@OneToMany(mappedBy)` / `@ManyToOne` | Visualizacion (`perfil_id`) |
| Visualizacion – Contenido | N : 1 | `@ManyToOne(optional=false)` **polimórfico** | Visualizacion (`contenido_id`) |
| Visualizacion – Episodio | N : 1 opcional | `@ManyToOne` | Visualizacion (`episodio_id`) |

> **Fíjate:**
> - **`@MappedSuperclass` frente a `@Inheritance`:**
>   - `EntidadAuditable` solo sirve para **no repetir código**: no tiene tabla y no se puede escribir `SELECT e FROM EntidadAuditable e`.
>   - `Contenido` es una entidad de verdad: una visualización puede apuntar a "un contenido" sin saber si es película o serie (asociación polimórfica).
> - **Cascada en tres niveles:** al persistir una Serie con `cascade=ALL` se guardan también sus temporadas y los episodios de cada temporada.
> - **Callbacks del ciclo de vida:** `@PrePersist` y `@PreUpdate` se pueden poner en la superclase y funcionan en todas las hijas.
> - Hay que validar que, si `contenido` es una `Serie`, el `episodio` pertenezca a esa serie.

## Conceptos JPA que se practican

- `@MappedSuperclass` y callbacks `@PrePersist` / `@PreUpdate`
- `@Inheritance(JOINED)`, consultas polimórficas, `TYPE()` y `TREAT()`
- Composición de tres niveles con cascada
- `@OrderBy` y `@ElementCollection`
- Asociaciones `@ManyToMany` unidireccionales

## Ejercicios propuestos

1. Implementa el modelo. Crea una serie con 2 temporadas de 3 episodios **con un único `persist`**.
2. Comprueba que `fechaCreacion` y `fechaModificacion` se rellenan solas al insertar y al actualizar.
3. Consulta JPQL: catálogo para un perfil infantil, filtrando por clasificación.
4. Consulta JPQL: solo las series de un género (`WHERE TYPE(c) = Serie`).
5. Consulta JPQL: fila "Seguir viendo" de un perfil (no completados, ordenados por `ultimaVez` descendente).
6. Consulta JPQL: duración total de una serie (suma de la duración de todos sus episodios).
7. Método `siguienteEpisodio(perfil, serie)`: devuelve el episodio que toca ver según el historial.
8. Cambia la estrategia a `SINGLE_TABLE` y compara las tablas y las consultas que genera Hibernate.
