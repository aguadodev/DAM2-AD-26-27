# Modelo 06 · Empresa de desarrollo de software

**Nivel:** avanzado (herencia, autorreferencia, clave compuesta, colecciones de valores)
**Diagrama:** [empresa.puml](empresa.puml)

## Contexto

Una consultora de software organiza a su personal en departamentos. Hay tres tipos de empleado con condiciones económicas distintas: fijos, temporales y becarios en prácticas. Todos tienen datos comunes y pueden tener un jefe directo. Los departamentos gestionan proyectos. Los empleados se asignan a proyectos con un rol y una dedicación semanal. Algunos empleados fijos tienen un coche de empresa.

## Entidades y atributos

### Departamento → tabla `departamentos`

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| nombre | String | Nombre del departamento ("Desarrollo Web", "Sistemas"…). Es único. |
| ubicacion | String | Planta u oficina. |
| presupuesto | BigDecimal | Presupuesto anual asignado. |

### Empleado (abstracta) → depende de la estrategia de herencia
Clase padre con los datos comunes a todo el personal. **No se instancia directamente.**

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno, compartido por toda la jerarquía. |
| dni | String | Documento de identidad. Es único. |
| nombre, apellidos | String | Nombre completo. |
| email | String | Correo corporativo. Es único. |
| fechaContratacion | LocalDate | Fecha de incorporación. |
| telefonos | Set&lt;String&gt; | Teléfonos de contacto (fijo, móvil…). Es una **colección de valores**, no de entidades: va en la tabla `empleado_telefonos`. |
| *(jefe)* | Empleado | Superior directo. Es null para la dirección general. |

### EmpleadoFijo (subclase)

| Atributo | Tipo | Significado |
|---|---|---|
| salarioAnual | BigDecimal | Salario bruto anual. |
| numPagas | Integer | Número de pagas (12 o 14). |

### EmpleadoTemporal (subclase)

| Atributo | Tipo | Significado |
|---|---|---|
| precioHora | BigDecimal | Lo que se le paga por hora trabajada. |
| fechaFinContrato | LocalDate | Día en que termina el contrato. |

### Becario (subclase)

| Atributo | Tipo | Significado |
|---|---|---|
| centroEstudios | String | Instituto o universidad de origen (prácticas de FCT/FP Dual). |
| tutorAcademico | String | Nombre del tutor o tutora en el centro educativo. |
| horasPracticas | Integer | Horas totales de prácticas en el convenio. |

### Proyecto → tabla `proyectos`

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| codigo | String | Código interno, por ejemplo `PRJ-2026-07`. Es único. |
| nombre | String | Nombre del proyecto. |
| cliente | String | Empresa cliente que lo encarga. |
| fechaInicio | LocalDate | Comienzo del proyecto. |
| fechaFin | LocalDate | Fecha de cierre. Es null si sigue en curso. |
| presupuesto | BigDecimal | Importe contratado. |

### Asignacion → tabla `asignaciones`
Guarda que un empleado trabaja en un proyecto. **Su clave primaria es compuesta**: (empleado, proyecto).

| Atributo | Tipo | Significado |
|---|---|---|
| id | AsignacionId (`@EmbeddedId`) | Pareja `(empleadoId, proyectoId)`. Por eso un empleado no puede estar dos veces en el mismo proyecto. |
| rol | RolProyecto (enum) | Papel que tiene en el proyecto. |
| horasSemanales | Integer | Dedicación semanal al proyecto. |
| fechaAsignacion | LocalDate | Desde cuándo está asignado. |

### AsignacionId → **sin tabla** (`@Embeddable`)
Clase que representa la clave compuesta. Tiene que implementar `Serializable`, `equals()` y `hashCode()`.

### VehiculoEmpresa → tabla `vehiculos`

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| matricula | String | Matrícula. Es única. |
| marca, modelo | String | Datos del vehículo. |

## Relaciones

| Relación | Cardinalidad | Anotación JPA sugerida | Lado propietario (FK) |
|---|---|---|---|
| Empleado ◁ Fijo / Temporal / Becario | Herencia | `@Inheritance(strategy = ...)` en Empleado | — |
| Departamento – Empleado | 1 : N | `@OneToMany(mappedBy)` / `@ManyToOne` | Empleado (`departamento_id`) |
| Empleado – Empleado (jefe) | 1 : N **reflexiva** | `@ManyToOne jefe` + `@OneToMany(mappedBy="jefe") subordinados` | Empleado (`jefe_id`) |
| Empleado – telefonos | 1 : N de valores | `@ElementCollection` + `@CollectionTable` | tabla `empleado_telefonos` |
| Departamento – Proyecto | 1 : N | `@OneToMany` / `@ManyToOne` | Proyecto (`departamento_id`) |
| Empleado – Asignacion | 1 : N | `@ManyToOne` + `@MapsId("empleadoId")` | Asignacion |
| Proyecto – Asignacion | 1 : N | `@ManyToOne` + `@MapsId("proyectoId")` | Asignacion |
| EmpleadoFijo – VehiculoEmpresa | 1 : 1 opcional | `@OneToOne` | EmpleadoFijo (`vehiculo_id`, único) |

> **Fíjate:**
> - **Herencia.** Prueba las tres estrategias y mira las tablas que se generan:
>   - `SINGLE_TABLE`: una sola tabla `empleados` con una columna discriminadora (`tipo`). Es la más rápida, pero las columnas de las subclases tienen que admitir null.
>   - `JOINED`: una tabla `empleados` con los campos comunes y una tabla por subclase unida por la PK. Está normalizada, pero hace falta un JOIN para leer.
>   - `TABLE_PER_CLASS`: una tabla completa por cada subclase concreta. Las consultas polimórficas usan `UNION`.
> - La relación con el vehículo sale de **una subclase** (`EmpleadoFijo`), no de la clase padre. ¿Qué implica esto con `SINGLE_TABLE`?
> - **@ElementCollection frente a @OneToMany:** un teléfono no tiene identidad propia ni ciclo de vida independiente, así que no hace falta convertirlo en entidad.

## Conceptos JPA que se practican

- `@Inheritance`, `@DiscriminatorColumn`, `@DiscriminatorValue`, clases abstractas
- Relación reflexiva jerárquica (árbol de jefes)
- Clave compuesta con `@EmbeddedId` + `@MapsId`
- `@ElementCollection`
- Consultas polimórficas (`SELECT e FROM Empleado e` devuelve objetos de las tres subclases)

## Ejercicios propuestos

1. Implementa el modelo con `SINGLE_TABLE`, genera el esquema y anota cómo es. Repite con `JOINED` y compara.
2. Añade a `Empleado` un método abstracto `BigDecimal costeMensual()` y prográmalo en cada subclase (fijo: salario/pagas; temporal: precioHora × 160; becario: 0). Calcula el coste mensual total de un departamento.
3. Consulta JPQL: solo los empleados temporales cuyo contrato vence en los próximos 30 días (`TYPE(e) = EmpleadoTemporal` o consultando directamente la subclase).
4. Muestra el organigrama completo empezando por los empleados sin jefe (recorrido recursivo).
5. Consulta JPQL: empleados que pasan de 40 horas semanales sumando todas sus asignaciones.
6. Implementa `AsignacionId` con `equals`/`hashCode` y explica qué fallaría si no los tuviera.
7. Consulta JPQL: proyectos en los que hay al menos un becario asignado.
