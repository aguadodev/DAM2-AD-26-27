# Modelo 02 · Instituto de Formación Profesional

**Nivel:** intermedio
**Diagrama:** [instituto.puml](instituto.puml)

## Contexto

Un instituto de FP quiere gestionar su oferta de ciclos y las matrículas del alumnado. Cada ciclo formativo (DAM, DAW, SMR…) se compone de módulos. Cada módulo lo imparte un profesor, que pertenece a un departamento, y uno de los profesores es el jefe del departamento. Cada curso académico el alumnado se matricula de módulos concretos y al final recibe una nota.

## Entidades y atributos

### Departamento → tabla `departamentos`
Unidad organizativa del centro (Informática, FOL, Inglés…).

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| codigo | String | Código corto del departamento, por ejemplo `INF`. Es único. |
| nombre | String | Nombre completo, por ejemplo "Informática y Comunicaciones". |

### Profesor → tabla `profesores`

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| dni | String | Documento de identidad. Es único. |
| nombre, apellidos | String | Nombre completo. |
| email | String | Correo corporativo. Es único. |
| fechaIncorporacion | LocalDate | Fecha en que llegó al centro. |

### CicloFormativo → tabla `ciclos`

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| codigo | String | Siglas oficiales: `DAM`, `DAW`, `ASIR`, `SMR`… |
| nombre | String | Denominación oficial del título. |
| grado | GradoCiclo (enum) | `BASICO`, `MEDIO` o `SUPERIOR`. |
| horasTotales | Integer | Duración total del ciclo en horas (por ejemplo 2000). |

### Modulo → tabla `modulos`
Asignatura de un ciclo (Acceso a Datos, Programación…).

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| codigo | String | Código oficial del módulo, por ejemplo `MP0486`. |
| nombre | String | Nombre del módulo. |
| curso | Integer | Curso del ciclo en que se imparte (1 o 2). |
| horasSemanales | Integer | Horas lectivas a la semana. |

### Alumno → tabla `alumnos`

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| nia | String | Número de Identificación del Alumnado que asigna la administración. Es único. |
| nombre, apellidos | String | Nombre completo. |
| fechaNacimiento | LocalDate | Sirve para saber si es menor de edad. |
| email | String | Correo de contacto (opcional). |

### Matricula → tabla `matriculas`
Guarda que un alumno cursa un módulo en un curso académico concreto.

| Atributo | Tipo | Significado |
|---|---|---|
| id | Long | Identificador interno. |
| cursoAcademico | String | Curso escolar en formato `"2026-27"`. |
| fechaMatricula | LocalDate | Día en que se formalizó la matrícula. |
| convocatoria | Integer | Número de convocatoria (1ª, 2ª…). En FP hay un número máximo. |
| notaFinal | Double | Nota de 0 a 10. **Es `null` hasta que se evalúa.** |

## Relaciones

| Relación | Cardinalidad | Anotación JPA sugerida | Lado propietario (FK) |
|---|---|---|---|
| Departamento – Profesor (miembros) | 1 : N | `@OneToMany(mappedBy="departamento")` / `@ManyToOne` | Profesor (`departamento_id`) |
| Departamento – Profesor (jefe) | 1 : 1 opcional | `@OneToOne` | Departamento (`jefe_id`) |
| CicloFormativo – Modulo | 1 : N | `@OneToMany` / `@ManyToOne(optional=false)` | Modulo (`ciclo_id`) |
| Profesor – Modulo | 1 : N | `@ManyToOne` en Modulo (unidireccional) | Modulo (`profesor_id`, admite null) |
| Alumno – Matricula | 1 : N | `@OneToMany` / `@ManyToOne` | Matricula (`alumno_id`) |
| Modulo – Matricula | 1 : N | `@ManyToOne` en Matricula | Matricula (`modulo_id`) |

> **Fíjate:**
> - Entre **Departamento y Profesor hay dos relaciones distintas**: una dice a qué departamento pertenece el profesor y la otra quién es el jefe. Cada una necesita su propia columna FK y sus propios atributos Java (`departamento` en Profesor y `jefe` en Departamento).
> - `Matricula` es la **entidad intermedia** de una relación N:M entre Alumno y Modulo. Lleva atributos propios (nota, convocatoria…).
> - `GradoCiclo` es un **enum**. Guárdalo con `@Enumerated(EnumType.STRING)` y no con `ORDINAL`: así no se estropean los datos si un día se reordenan los valores.

## Conceptos JPA que se practican

- Dos relaciones entre el mismo par de entidades
- Entidad intermedia en lugar de `@ManyToMany`
- `@Enumerated(EnumType.STRING)`
- `@Table(uniqueConstraints = @UniqueConstraint(columnNames = {...}))`
- Relaciones opcionales (`optional = true`) y obligatorias (`optional = false`)

## Ejercicios propuestos

1. Implementa el modelo y crea la restricción única compuesta de `Matricula` que aparece en la nota del diagrama.
2. Carga datos de prueba: el ciclo DAM con 4 módulos de 2º, 3 profesores del departamento de Informática (uno de ellos jefe) y 5 alumnos matriculados.
3. Consulta JPQL: nota media de cada módulo en un curso académico (`GROUP BY`).
4. Consulta JPQL: alumnos que tienen algún módulo suspendido (`notaFinal < 5`).
5. Consulta JPQL: carga horaria semanal de cada profesor (suma de `horasSemanales` de sus módulos).
6. Prueba qué pasa si intentas borrar un profesor que es jefe de departamento. ¿Cómo lo resolverías?
7. **Ampliación:** añade una entidad `Grupo` (por ejemplo "2º DAM A") con un tutor (Profesor 1:1) y relaciona el alumnado con su grupo.
