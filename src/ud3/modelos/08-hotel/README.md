# Modelo 08 · Cadena hotelera

**Nivel:** intermedio
**Diagrama:** [hotel.puml](hotel.puml)

## Contexto

Una pequeña cadena hotelera gestiona varios hoteles. Cada hotel tiene habitaciones de distintos tipos (individual, doble, suite…), con un precio por noche según el tipo. Un huésped titular reserva una habitación para unas fechas y puede ir acompañado de otros huéspedes registrados. Durante la estancia se cargan servicios extra (desayuno, parking, spa…) y al terminar se emite una factura.

## Entidades y atributos

### Hotel → tabla `hoteles`

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| nombre | String | Nombre del hotel. Es único dentro de la cadena. |
| ciudad, direccion | String | Ubicación. |
| estrellas | Integer | Categoría oficial (1 a 5). |

### TipoHabitacion → tabla `tipos_habitacion`
Catálogo de tipos con su precio base.

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| nombre | String | "Individual", "Doble", "Suite junior"… |
| capacidadMaxima | Integer | Número máximo de personas que caben. |
| precioNoche | BigDecimal | Precio por noche de este tipo. |

### Habitacion → tabla `habitaciones`

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| numero | String | Número que figura en la puerta ("101", "2B"). **No es único por sí solo**: se repite entre hoteles. |
| planta | Integer | Planta en la que está. |
| vistasMar | boolean | Si tiene vistas al mar (puede llevar suplemento). |
| estado | EstadoHabitacion (enum) | Situación en este momento: `DISPONIBLE`, `OCUPADA`, `LIMPIEZA` o `MANTENIMIENTO`. |

### Huesped → tabla `huespedes`

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| documento | String | DNI o pasaporte. Es único. La ley obliga a registrarlo. |
| nombre, apellidos | String | Nombre completo. |
| nacionalidad | String | País del documento. |
| fechaNacimiento | LocalDate | Para distinguir adultos de niños. |
| telefono, email | String | Datos de contacto (normalmente solo los da el titular). |

### Reserva → tabla `reservas`

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| localizador | String | Código que recibe el cliente ("HX7K2P"). Es único. |
| fechaReserva | LocalDateTime | Momento en que se hizo la reserva. |
| fechaEntrada | LocalDate | Día de llegada. |
| fechaSalida | LocalDate | Día de salida. Las noches son la diferencia entre las dos fechas. |
| numAdultos, numNinos | Integer | Ocupantes. Juntos no pueden superar la `capacidadMaxima` del tipo. |
| estado | EstadoReserva (enum) | `CONFIRMADA → CHECK_IN → CHECK_OUT`, o bien `CANCELADA`. |
| precioTotal | BigDecimal | Importe del alojamiento (noches × precio). No incluye los extras. |

### ServicioExtra → tabla `servicios_extra`

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| nombre | String | "Desayuno buffet", "Parking", "Spa"… |
| precio | BigDecimal | Precio por unidad o por día. |

### ConsumoServicio → tabla `consumos`
Cada vez que se carga un servicio a una reserva.

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| fecha | LocalDate | Día del consumo. |
| cantidad | Integer | Unidades (por ejemplo 2 desayunos). |
| importe | BigDecimal | `cantidad × precio` en el momento del consumo. Se guarda por si el precio cambia después. |

### Factura → tabla `facturas`

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| numero | String | Número legal correlativo ("F-2026-00042"). Es único. |
| fechaEmision | LocalDate | Fecha en que se emite (normalmente el día del check-out). |
| baseImponible | BigDecimal | Alojamiento más extras, sin impuestos. |
| porcentajeIva | BigDecimal | Por ejemplo 10,00. |
| total | BigDecimal | Base más IVA. |

## Relaciones

| Relación | Cardinalidad | Anotación JPA sugerida | Lado propietario (FK) |
|---|---|---|---|
| Hotel – Habitacion | 1 : N composición | `@OneToMany(mappedBy, cascade=ALL)` / `@ManyToOne(optional=false)` | Habitacion (`hotel_id`) |
| TipoHabitacion – Habitacion | 1 : N | `@ManyToOne` en Habitacion | Habitacion (`tipo_id`) |
| Reserva – Habitacion | N : 1 | `@ManyToOne(optional=false)` | Reserva (`habitacion_id`) |
| Reserva – Huesped (**titular**) | N : 1 | `@ManyToOne(optional=false) @JoinColumn(name="titular_id")` | Reserva |
| Reserva – Huesped (**acompañantes**) | N : M | `@ManyToMany @JoinTable(name="reserva_acompanantes")` | Reserva |
| Reserva – ConsumoServicio | 1 : N composición | `@OneToMany(mappedBy, cascade=ALL, orphanRemoval=true)` | ConsumoServicio (`reserva_id`) |
| ConsumoServicio – ServicioExtra | N : 1 | `@ManyToOne` | ConsumoServicio (`servicio_id`) |
| Reserva – Factura | 1 : 1 opcional | `@OneToOne(mappedBy)` en Reserva / `@OneToOne` en Factura | Factura (`reserva_id`, único) |

> **Fíjate:**
> - **La misma entidad aparece con dos papeles:** el huésped puede ser titular (N:1) o acompañante (N:M). Son dos asociaciones distintas con dos mapeos distintos.
> - **Unicidad compuesta:** `numero` solo es único dentro de su hotel → `@UniqueConstraint(columnNames = {"hotel_id", "numero"})`.
> - **Solapamiento de fechas:** dos reservas de la misma habitación se solapan si `entradaA < salidaB AND entradaB < salidaA`. Es la clave para comprobar si una habitación está disponible.

## Conceptos JPA que se practican

- Una entidad relacionada dos veces con otra, una vez con `@ManyToOne` y otra con `@ManyToMany`
- Restricción única compuesta en la que interviene una FK
- Composición con cascada
- Consultas con rangos de fechas y `NOT EXISTS`

## Ejercicios propuestos

1. Implementa el modelo con la restricción única `(hotel_id, numero)`.
2. Consulta JPQL: habitaciones disponibles de un hotel entre dos fechas para N personas (`NOT EXISTS` con reservas solapadas no canceladas).
3. Método de servicio `reservar(...)`: comprueba capacidad y disponibilidad, calcula `precioTotal` (`ChronoUnit.DAYS.between`) y genera un localizador aleatorio único.
4. Método `checkOut(localizador)`: cambia el estado, pone la habitación en `LIMPIEZA` y genera la factura con los consumos.
5. Consulta JPQL: porcentaje de ocupación de cada hotel en un mes.
6. Consulta JPQL: huéspedes que han estado alojados (como titulares **o** acompañantes) en más de un hotel de la cadena.
7. **Ampliación:** permite que una reserva incluya varias habitaciones. ¿Qué cambia en el modelo?
