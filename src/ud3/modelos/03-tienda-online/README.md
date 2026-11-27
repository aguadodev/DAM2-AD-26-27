# Modelo 03 · Tienda online

**Nivel:** intermedio
**Diagrama:** [tienda.puml](tienda.puml)

## Contexto

Una pequeña tienda de comercio electrónico vende productos organizados en categorías, que a su vez pueden tener subcategorías (Informática → Portátiles → Gaming). Los clientes hacen pedidos y cada pedido tiene varias líneas, una por producto. Los pedidos se pagan una sola vez y se envían a una dirección de entrega, que puede no ser la dirección habitual del cliente.

## Entidades y atributos

### Cliente → tabla `clientes`

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| email | String | Correo con el que inicia sesión. Es único. |
| nombre, apellidos | String | Nombre completo. |
| telefono | String | Teléfono de contacto para la empresa de transporte. |
| fechaRegistro | LocalDateTime | Momento en que creó la cuenta. |
| direccionHabitual | Direccion (embebido) | Dirección que se propone por defecto al hacer un pedido. |

### Direccion → **no tiene tabla propia** (`@Embeddable`)
Agrupa los campos de una dirección postal. Sus columnas se guardan **dentro** de la tabla de la entidad que la contiene.

| Atributo | Tipo | Significado |
|---|---|---|
| calle | String | Nombre de la vía. |
| numero | String | Número, piso y puerta ("12, 3º B"). Es String porque puede llevar letras. |
| codigoPostal | String | Código postal. Es String para no perder el cero inicial ("08001"). |
| ciudad | String | Localidad. |
| provincia | String | Provincia. |

### Pedido → tabla `pedidos`

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| numeroPedido | String | Código que ve el cliente, por ejemplo `PED-2026-000123`. Es único. |
| fecha | LocalDateTime | Momento en que se confirmó el pedido. |
| estado | EstadoPedido (enum) | Situación del pedido: `PENDIENTE → PAGADO → ENVIADO → ENTREGADO` o `CANCELADO`. |
| direccionEntrega | Direccion (embebido) | Dónde se envía. Se **copia** en el pedido para que no cambie si el cliente edita luego su dirección. |
| total | BigDecimal | Importe total (suma de las líneas). Se usa `BigDecimal` porque es dinero. |

### LineaPedido → tabla `lineas_pedido`
Cada producto distinto que aparece en un pedido.

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| cantidad | Integer | Unidades pedidas (≥ 1). |
| precioUnitario | BigDecimal | Precio del producto **en el momento de la compra**. Aunque el precio cambie después, la línea conserva el que se pagó. |
| descuento | BigDecimal | Porcentaje de descuento aplicado (opcional). |

### Producto → tabla `productos`

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| sku | String | Código de referencia interno del almacén (*Stock Keeping Unit*). Es único. |
| nombre | String | Nombre comercial. |
| descripcion | String | Texto largo para la ficha del producto (`@Lob` o `length` grande). |
| precio | BigDecimal | Precio actual de venta. |
| stock | Integer | Unidades en el almacén. |
| activo | boolean | `false` si el producto está descatalogado: no se muestra, pero se conserva para los pedidos antiguos. |

### Categoria → tabla `categorias`

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| nombre | String | Nombre de la categoría. |
| descripcion | String | Texto opcional. |
| *(padre)* | Categoria | Categoría de la que cuelga. Es `null` en las categorías raíz. |

### Pago → tabla `pagos`

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| fechaPago | LocalDateTime | Momento en que se confirmó el cobro. |
| importe | BigDecimal | Cantidad cobrada. |
| metodo | MetodoPago (enum) | `TARJETA`, `TRANSFERENCIA`, `PAYPAL` o `BIZUM`. |
| referenciaExterna | String | Identificador de la operación en la pasarela de pago. |

## Relaciones

| Relación | Cardinalidad | Anotación JPA sugerida | Lado propietario (FK) |
|---|---|---|---|
| Cliente – Pedido | 1 : N | `@OneToMany(mappedBy)` / `@ManyToOne` | Pedido (`cliente_id`) |
| Pedido – LineaPedido | 1 : N **composición** | `@OneToMany(mappedBy, cascade=ALL, orphanRemoval=true)` | LineaPedido (`pedido_id`) |
| LineaPedido – Producto | N : 1 | `@ManyToOne` unidireccional | LineaPedido (`producto_id`) |
| Producto – Categoria | N : M | `@ManyToMany` + `@JoinTable(name="productos_categorias")` | Producto |
| Categoria – Categoria | 1 : N **reflexiva** | `@ManyToOne padre` + `@OneToMany(mappedBy="padre") subcategorias` | Categoria (`padre_id`) |
| Pedido – Pago | 1 : 1 opcional | `@OneToOne(mappedBy)` en Pedido / `@OneToOne` en Pago | Pago (`pedido_id`, único) |

> **Fíjate:**
> - **Relación reflexiva:** Categoria se relaciona consigo misma. Es el mismo patrón `@ManyToOne`/`@OneToMany` de siempre, solo que las dos puntas son la misma clase.
> - **Composición** (rombo negro): las líneas solo existen dentro de su pedido. Si quitas una línea de la lista, `orphanRemoval` la borra de la base de datos.
> - **@Embeddable:** como `Direccion` aparece dos veces en tablas distintas, en `Pedido` conviene renombrar las columnas con `@AttributeOverrides` para que se llamen `entrega_calle`, `entrega_ciudad`, etc.

## Conceptos JPA que se practican

- `@Embeddable` / `@Embedded` / `@AttributeOverrides`
- Relación reflexiva (autorreferencia)
- `cascade` y `orphanRemoval` en una composición
- `@OneToOne` con `mappedBy`
- `BigDecimal` con `@Column(precision = 10, scale = 2)`

## Ejercicios propuestos

1. Implementa el modelo. Pon la anotación `@Column(precision, scale)` en los importes.
2. Crea el árbol Informática → (Portátiles, Componentes → (Tarjetas gráficas, Memoria RAM)) y escribe un método recursivo que lo muestre con sangría.
3. Escribe un método `Pedido.addLinea(Producto p, int cantidad)` que copie el precio actual del producto en la línea y recalcule el total.
4. Comprueba qué pasa al hacer `pedido.getLineas().remove(0)` y un `merge` con y sin `orphanRemoval`.
5. Consulta JPQL: los 5 productos más vendidos (por unidades) del último mes.
6. Consulta JPQL: clientes que nunca han hecho un pedido.
7. Al cancelar un pedido, el stock de los productos debe volver a subir. Impleméntalo dentro de una transacción.
