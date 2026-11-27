# Modelo 09 · Gimnasio y clases dirigidas

**Nivel:** intermedio (control de concurrencia, historiales, colecciones ordenadas)
**Diagrama:** [gimnasio.puml](gimnasio.puml)

## Contexto

Un gimnasio ofrece varios planes de cuota. Los socios cambian de plan con el tiempo y hay que conservar el historial. El gimnasio programa sesiones de clases dirigidas (spinning, yoga, pilates…) en sus salas, cada una con un monitor y un número limitado de plazas que los socios reservan desde una app. El torno de la entrada registra cada acceso al centro.

## Entidades y atributos

### Socio → tabla `socios`

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| dni | String | Documento de identidad. Es único. |
| nombre, apellidos | String | Nombre completo. |
| email | String | Correo para la app. Es único. |
| fechaNacimiento | LocalDate | Algunos planes tienen descuento por edad. |
| fechaAlta | LocalDate | Primera vez que se dio de alta. |

### Plan → tabla `planes`

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| nombre | String | "Básico", "Premium", "Joven"… |
| cuotaMensual | BigDecimal | Precio actual del plan. |
| incluyeClases | boolean | Si permite reservar clases dirigidas. |
| maxReservasSemana | Integer | Límite de reservas semanales. Es null si no hay límite. |

### Suscripcion → tabla `suscripciones`
Periodo durante el que un socio tiene contratado un plan. Sirve como **historial**.

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| fechaInicio | LocalDate | Comienzo del periodo. |
| fechaFin | LocalDate | Final del periodo. **Es null en la suscripción vigente.** |
| precioAplicado | BigDecimal | Cuota que se cobró en ese periodo. Se guarda porque la cuota del plan puede cambiar. |

### Actividad → tabla `actividades`

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| nombre | String | "Spinning", "Yoga", "Body pump"… |
| descripcion | String | Explicación para la app. |
| duracionMinutos | Integer | Duración estándar de la clase. |
| intensidad | Intensidad (enum) | `BAJA`, `MEDIA` o `ALTA`. |

### Monitor → tabla `monitores`

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| dni | String | Documento de identidad. Es único. |
| nombre, apellidos | String | Nombre completo. |

### Sala → tabla `salas`

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| nombre | String | "Sala 1", "Sala ciclo indoor"… |
| aforo | Integer | Número máximo de personas permitido en la sala. |

### Sesion → tabla `sesiones`
Una clase concreta en un día y una hora.

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| fechaHora | LocalDateTime | Inicio de la clase. |
| plazasMaximas | Integer | Plazas que se ofrecen (≤ aforo de la sala). |
| plazasOcupadas | Integer | Contador de reservas activas. |
| cancelada | boolean | Si la clase se ha suspendido. |
| version | Long | **Columna de control de JPA (`@Version`)**. Hibernate la incrementa en cada UPDATE y detecta modificaciones concurrentes. |

### ReservaClase → tabla `reservas_clase`

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| fechaReserva | LocalDateTime | Momento en que se hizo la reserva. |
| asistio | Boolean | `true` si acudió, `false` si no se presentó, `null` si la clase aún no se ha celebrado. Es `Boolean` (objeto) para poder guardar null. |

### Acceso → tabla `accesos`
Registro del torno: una fila por cada entrada al gimnasio.

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| entrada | LocalDateTime | Momento en que entró. |
| salida | LocalDateTime | Momento en que salió. Es null si sigue dentro. |

## Relaciones

| Relación | Cardinalidad | Anotación JPA sugerida | Lado propietario (FK) |
|---|---|---|---|
| Socio – Suscripcion | 1 : N | `@OneToMany(mappedBy) @OrderBy("fechaInicio DESC")` / `@ManyToOne` | Suscripcion (`socio_id`) |
| Plan – Suscripcion | 1 : N | `@ManyToOne` en Suscripcion | Suscripcion (`plan_id`) |
| Actividad – Sesion | 1 : N | `@ManyToOne` en Sesion | Sesion (`actividad_id`) |
| Sala – Sesion | 1 : N | `@ManyToOne` en Sesion | Sesion (`sala_id`) |
| Monitor – Sesion | 1 : N | `@ManyToOne` en Sesion | Sesion (`monitor_id`) |
| Monitor – Actividad | N : M | `@ManyToMany @JoinTable(name="monitor_actividades")` | Monitor |
| Socio – ReservaClase | 1 : N | `@OneToMany(mappedBy)` / `@ManyToOne` | ReservaClase (`socio_id`) |
| Sesion – ReservaClase | 1 : N | `@OneToMany(mappedBy)` / `@ManyToOne` | ReservaClase (`sesion_id`) |
| Acceso → Socio | N : 1 **unidireccional** | Solo `@ManyToOne` en Acceso | Acceso (`socio_id`) |

> **Fíjate:**
> - **`@Version` (bloqueo optimista):** cuando queda una sola plaza y dos socios reservan a la vez, ambos leen `plazasOcupadas = 19`. Sin control de versión, los dos guardarían 20 y se habría vendido una plaza de más. Con `@Version`, el segundo `UPDATE ... WHERE version = ?` no encuentra la fila y lanza `OptimisticLockException`.
> - **`@OrderBy`:** la lista de suscripciones llega ya ordenada desde la base de datos, sin hacer `sort` en Java.
> - **No todas las relaciones tienen que ser bidireccionales.** Mapear `List<Acceso>` en Socio obligaría a cargar miles de registros. Los accesos se consultan con JPQL cuando hace falta.
> - Añade la restricción `UNIQUE(socio_id, sesion_id)` en ReservaClase.

## Conceptos JPA que se practican

- `@Version` y `OptimisticLockException`
- `@OrderBy` en colecciones
- Historiales con periodo vigente (`fechaFin IS NULL`)
- Relaciones unidireccionales a propósito
- `Boolean` frente a `boolean` para valores nulos

## Ejercicios propuestos

1. Implementa el modelo. Comprueba en el log SQL que el `UPDATE` de `Sesion` incluye `where id=? and version=?`.
2. **Simula la concurrencia:** abre dos `EntityManager`, lee la misma sesión en los dos, modifica `plazasOcupadas` en ambos y haz commit. Captura la excepción en el segundo.
3. Método `reservarPlaza(socio, sesion)` que valide: plan con clases, suscripción vigente, plazas libres, límite semanal y que no esté ya reservada.
4. Método `cambiarPlan(socio, nuevoPlan)` que cierre la suscripción vigente (`fechaFin = hoy`) y abra otra.
5. Consulta JPQL: actividades con su porcentaje medio de ocupación en el último mes.
6. Consulta JPQL: socios que han reservado más de 3 clases y no han ido a ninguna (`HAVING`).
7. Consulta JPQL: socios que están ahora mismo dentro del gimnasio.
