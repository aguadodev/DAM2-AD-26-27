# UD3 · Modelos para practicar relaciones JPA

Colección de modelos de dominio de dificultad creciente. Cada carpeta contiene:

- `*.puml`: el diagrama de clases en PlantUML.
- `README.md`: el contexto, el significado de cada tabla y atributo, las relaciones con la anotación JPA sugerida y los ejercicios propuestos.

## Índice

| # | Modelo | Nivel | Qué se practica |
|---|---|---|---|
| 01 | [Biblioteca municipal](01-biblioteca/README.md) | Básico | `@OneToOne`, `@OneToMany`/`@ManyToOne`, `@ManyToMany` sencillo, entidad intermedia `Prestamo` |
| 02 | [Instituto de FP](02-instituto/README.md) | Intermedio | Dos relaciones entre las mismas entidades, enum, entidad intermedia `Matricula`, restricción única compuesta |
| 03 | [Tienda online](03-tienda-online/README.md) | Intermedio | `@Embeddable` + `@AttributeOverrides`, composición con `orphanRemoval`, categorías reflexivas, `BigDecimal` |
| 04 | [Clínica veterinaria](04-clinica-veterinaria/README.md) | Intermedio | `@OneToOne` con `@MapsId`, `@ManyToMany` de catálogo, `LAZY` y `JOIN FETCH` |
| 05 | [Liga de fútbol](05-liga-futbol/README.md) | Avanzado | Varias `@ManyToOne` hacia la misma entidad (local/visitante, goleador/asistente), agregaciones complejas |
| 06 | [Empresa de software](06-empresa/README.md) | Avanzado | Herencia (`SINGLE_TABLE`/`JOINED`/`TABLE_PER_CLASS`), jerarquía reflexiva, `@EmbeddedId`, `@ElementCollection` |
| 07 | [Red social](07-red-social/README.md) | Avanzado | `@ManyToMany` reflexiva, comentarios anidados, problema N+1, paginación |
| 08 | [Cadena hotelera](08-hotel/README.md) | Intermedio | La misma entidad como `@ManyToOne` (titular) y `@ManyToMany` (acompañantes), unicidad compuesta con FK, solapamiento de fechas |
| 09 | [Gimnasio](09-gimnasio/README.md) | Intermedio | `@Version` (bloqueo optimista), `@OrderBy`, historial con periodo vigente, relación unidireccional a propósito |
| 10 | [Aerolínea](10-aerolinea/README.md) | Avanzado | Relación ternaria (Billete), origen/destino hacia la misma tabla, varias `@UniqueConstraint`, composiciones encadenadas |
| 11 | [Plataforma de streaming](11-streaming/README.md) | Avanzado | `@MappedSuperclass` + `@PrePersist`/`@PreUpdate`, herencia `JOINED`, composición en 3 niveles, asociación polimórfica |
| 12 | [Gestor Kanban](12-kanban/README.md) | Avanzado | `@IdClass`, `@OrderColumn`, `@ElementCollection` de `@Embeddable`, `Map` con `@MapKeyColumn` |

## Convenciones de los diagramas

| Notación | Significado |
|---|---|
| `<<Entity>>` | Clase persistente: se convierte en tabla. |
| `<<Embeddable>>` | Objeto incrustado: no tiene tabla propia y sus campos van en la tabla de la entidad que lo contiene. |
| `<<MappedSuperclass>>` | Superclase sin tabla: sus campos se heredan en la tabla de cada entidad hija. |
| `<<IdClass>>` | Clase auxiliar que representa una clave primaria compuesta. |
| `[@Version]` | Columna de control de versión para el bloqueo optimista. |
| `[PK]` | Clave primaria (por defecto `@Id @GeneratedValue(strategy = IDENTITY)`). |
| `[UQ]` | Valor único → `@Column(unique = true)`. |
| `[NN]` | Obligatorio → `@Column(nullable = false)` / `optional = false`. |
| Sin marca | Atributo opcional (admite `null`). |
| `A "1" -- "0..*" B` | Asociación con multiplicidades: un A tiene de 0 a N B. |
| `A *-- B` (rombo negro) | Composición: B no existe sin A → `cascade = ALL`, `orphanRemoval = true`. |
| `A <|-- B` | Herencia: B extiende A. |

> Las **claves foráneas no aparecen como atributos** en los diagramas: en JPA se representan como referencias a objetos (`private Editorial editorial;`), no como `Long editorialId`. En cada README se indica en qué tabla queda la FK.

## Cómo visualizar los diagramas

- **VS Code:** instala la extensión *PlantUML* (jebbs.plantuml), abre un `.puml` y pulsa `Alt + D`. Necesita Java y Graphviz, o configurar un servidor de renderizado.
- **IntelliJ IDEA:** plugin *PlantUML Integration*.
- **Online:** pega el código en <https://www.plantuml.com/plantuml>.

## Recomendaciones generales para los ejercicios

1. Empieza por las entidades sin relaciones, comprueba que se crean las tablas y después añade las relaciones de una en una.
2. Decide en cada relación cuál es el **lado propietario**: el que tiene la FK y no lleva `mappedBy`.
3. En las relaciones bidireccionales, escribe métodos `addX` / `removeX` que actualicen los dos lados.
4. Usa `FetchType.LAZY` en las `@ManyToOne` y `@OneToOne` (por defecto son `EAGER`).
5. No incluyas colecciones en `toString()`, `equals()` ni `hashCode()`.
6. Activa el log de SQL (`hibernate.show_sql=true`, `format_sql=true`) para ver qué consultas se ejecutan.
