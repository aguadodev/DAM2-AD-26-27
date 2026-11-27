# Modelo 07 · Red social

**Nivel:** avanzado (N:M reflexiva, comentarios anidados)
**Diagrama:** [red-social.puml](red-social.puml)

## Contexto

Una startup quiere crear una pequeña red social. Cada usuario tiene un perfil público y puede seguir a otros usuarios. Los usuarios publican mensajes etiquetados con hashtags. En las publicaciones se puede comentar y responder a otros comentarios, formando hilos, y también se puede dar "me gusta".

## Entidades y atributos

### Usuario → tabla `usuarios`
Cuenta con la que se inicia sesión.

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| username | String | Nombre de usuario (`@ana_dev`). Es único. |
| email | String | Correo de la cuenta. Es único. |
| passwordHash | String | Contraseña **cifrada con un hash** (BCrypt…). Nunca se guarda en claro. |
| fechaRegistro | LocalDateTime | Momento en que se creó la cuenta. |
| activo | boolean | `false` si la cuenta está suspendida o desactivada. |

### Perfil → tabla `perfiles`
Datos públicos que se muestran a los demás. Están separados del usuario para no cargar la parte de seguridad cuando solo se quiere mostrar el perfil.

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador. Puede compartirse con el usuario mediante `@MapsId`. |
| nombreMostrado | String | Nombre visible ("Ana García"). |
| biografia | String | Texto de presentación. |
| avatarUrl | String | Ruta a la foto de perfil. |
| fechaNacimiento | LocalDate | Opcional. |
| privado | boolean | Si es `true`, solo los seguidores ven sus publicaciones. |

### Publicacion → tabla `publicaciones`

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| texto | String | Contenido del mensaje (máximo 500 caracteres). |
| imagenUrl | String | Imagen adjunta (opcional). |
| fechaPublicacion | LocalDateTime | Momento de publicación. |
| visibilidad | Visibilidad (enum) | `PUBLICA`, `SOLO_SEGUIDORES` o `PRIVADA`. |

### Comentario → tabla `comentarios`

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| texto | String | Contenido del comentario. |
| fecha | LocalDateTime | Momento en que se escribió. |
| *(comentarioPadre)* | Comentario | Comentario al que responde. Es null si comenta directamente la publicación. |

### MeGusta → tabla `me_gusta`

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| fecha | LocalDateTime | Momento en que se dio el "me gusta". Por este atributo **no basta** con un `@ManyToMany`. |

### Hashtag → tabla `hashtags`

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| nombre | String | Etiqueta en minúsculas y sin `#` (`"java"`, `"jpa"`). Es única. |

## Relaciones

| Relación | Cardinalidad | Anotación JPA sugerida | Lado propietario (FK) |
|---|---|---|---|
| Usuario – Perfil | 1 : 1 | `@OneToOne(mappedBy)` en Usuario / `@OneToOne @MapsId` en Perfil | Perfil |
| Usuario – Usuario (seguir) | N : M **reflexiva** | `@ManyToMany @JoinTable(name="seguimientos", joinColumns=seguidor_id, inverseJoinColumns=seguido_id) siguiendo` + `@ManyToMany(mappedBy="siguiendo") seguidores` | Usuario (lado `siguiendo`) |
| Usuario – Publicacion | 1 : N | `@OneToMany(mappedBy)` / `@ManyToOne` | Publicacion (`autor_id`) |
| Publicacion – Comentario | 1 : N composición | `@OneToMany(cascade=ALL, orphanRemoval=true)` | Comentario (`publicacion_id`) |
| Usuario – Comentario | 1 : N | `@ManyToOne` en Comentario | Comentario (`autor_id`) |
| Comentario – Comentario | 1 : N reflexiva | `@ManyToOne comentarioPadre` + `@OneToMany(mappedBy) respuestas` | Comentario (`padre_id`) |
| Usuario – MeGusta | 1 : N | `@ManyToOne` en MeGusta | MeGusta (`usuario_id`) |
| Publicacion – MeGusta | 1 : N | `@OneToMany(mappedBy)` / `@ManyToOne` | MeGusta (`publicacion_id`) |
| Publicacion – Hashtag | N : M | `@ManyToMany` + `@JoinTable(name="publicaciones_hashtags")` | Publicacion |

> **Fíjate:**
> - **N:M reflexiva:** "seguir" es una relación entre usuarios y no es simétrica (que yo te siga no significa que tú me sigas). Hay una sola tabla `seguimientos` y dos colecciones Java: `siguiendo` (lado propietario) y `seguidores` (lado inverso con `mappedBy`).
> - Si quisieras guardar **cuándo** empezó alguien a seguir a otro, la relación tendría un atributo y habría que convertirla en una entidad `Seguimiento`, igual que se ha hecho con `MeGusta`.
> - **Cuidado con `toString()`, `equals()` y `hashCode()`** en relaciones bidireccionales y reflexivas: si incluyen las colecciones, provocan recursión infinita (`StackOverflowError`).

## Conceptos JPA que se practican

- `@ManyToMany` reflexiva con `@JoinTable` explícito
- Árboles de comentarios (autorreferencia 1:N)
- Entidad intermedia frente a `@ManyToMany` según tenga atributos o no
- `@OneToOne` con `@MapsId`
- Rendimiento: problema N+1, `JOIN FETCH`, `@BatchSize`, paginación

## Ejercicios propuestos

1. Implementa el modelo. Escribe los métodos `seguir(Usuario otro)` y `dejarDeSeguir(Usuario otro)` actualizando **los dos lados** de la relación.
2. Consulta JPQL: el *timeline* de un usuario, es decir, las publicaciones de las cuentas a las que sigue ordenadas por fecha descendente y paginadas de 20 en 20 (`setFirstResult` / `setMaxResults`).
3. Consulta JPQL: los 10 hashtags más usados en la última semana.
4. Consulta JPQL: "amigos", es decir, usuarios que se siguen mutuamente con uno dado.
5. Consulta JPQL: número de "me gusta" de cada publicación de un usuario.
6. Muestra un hilo de comentarios con sangría según su nivel de anidamiento.
7. Activa el log de SQL, carga 10 publicaciones y accede a sus comentarios. Cuenta las SELECT que se lanzan (problema N+1) y arréglalo.
8. **Ampliación:** cambia "seguir" a una entidad `Seguimiento` con `fecha` y `estado` (`PENDIENTE`/`ACEPTADO`) para los perfiles privados.
