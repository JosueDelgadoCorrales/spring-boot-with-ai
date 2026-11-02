# Laboratorio: Migraciones de base de datos con Liquibase

- **Curso:** IF-6100
- **Estudiante:** Josué Delgado Corrales, carné C32506
- **Modalidad:** versión individual. Dev A y Dev B se simularon con dos clones locales.
- **Fecha de ejecución:** 2026-11-02

> **Uso de IA generativa:** se usó Claude Code (Anthropic) para la elaboración de este laboratorio: escribir el código, ejecutar los comandos y redactar los comentarios de revisión y este documento. Ver la [declaración completa](#declaración-de-uso-de-ia).

> **Nota sobre la evidencia:** los bloques `text` son salida real en texto de esta ejecución, en forma de extractos: se omitieron líneas y, en algunos logs, el prefijo de fecha y logger para que se lean. El bloque `bash` de la Parte 7 es el comando usado, no salida. No son capturas de pantalla: si el profesor las exige, las debe tomar el estudiante.

## Entorno

| Elemento | Versión |
|---|---|
| Spring Boot | 4.1.1 |
| Liquibase | 5.0.3 |
| H2 | 2.4.240 |
| Java (toolchain del proyecto) | 27 |
| Gradle | 9.7.1 |

Cada PR se simuló con una rama mergeada a `main` en un repositorio bare local, sin remoto hacia GitHub. Al momento de redactar este documento nada se había subido a GitHub.

`bootRun` corrió sin cambiar la lógica del proyecto. La toolchain pide Java 27, que está instalado en `~/.jdks/openjdk-27`, y Gradle se lanzó con la propiedad `org.gradle.java.installations.paths` apuntando a esa carpeta. La app corrió en los puertos 18081 (Dev A) y 18082 (Dev B) con la variable de entorno `SERVER_PORT`, sin tocar el repositorio.

## Parte 1. Setup de Liquibase (Dev A)

Rama `feat/liquibase-setup`. Se agregó `spring-boot-starter-liquibase`, se cambió la URL a `jdbc:h2:file:./data/appointments`, se puso `ddl-auto: none`, se apuntó `spring.liquibase.change-log` al master y se ignoró `data/`.

Salida de la primera corrida de `bootRun`:

```text
Running Changeset: db/changelog/changes/001-create-appointments.sql::001-create-appointments::dev-a
Liquibase: Update has been successful. Rows affected: 0
Started SpringBootIaApplication in 26.562 seconds (process running for 28.681)
```

Tablas en H2 al final del laboratorio. En la Parte 1 estaban las tres primeras de esta lista, sin `PATIENTS`, que llega con 003:

```text
TABLE_NAME            | TABLE_SCHEMA
APPOINTMENTS          | PUBLIC
DATABASECHANGELOG     | PUBLIC
DATABASECHANGELOGLOCK | PUBLIC
PATIENTS              | PUBLIC
(4 rows, 82 ms)
```

## Parte 2. Autorrevisión y Dev B

La revisión del PR 1 dejó tres comentarios en líneas específicas (detalle en `PRs-preparados.md`), dos con ajuste en un commit nuevo:

1. **Usuario de H2.** Con la URL `file:` la base quedó creada con usuario vacío y `sa` fallaba con `Wrong user name or password`. Se agregó `username: sa` a `application.yaml`. El enunciado no lo pedía; se agregó porque `sa` es el usuario que propone la consola H2. Se probó con el cliente H2 Shell, no con la pantalla de login de `/h2-console`.
2. **Descripción del changeset.** Se agregó `--comment:` para que `DATABASECHANGELOG.COMMENTS` no quede vacío.
3. **`data/` sin anclar.** Queda como pide el enunciado; solo se dejó la observación.

Como la base local de Dev A se había creado con usuario vacío, se recreó tras el ajuste. Después del merge, Dev B actualizó, corrió y verificó 001:

```text
Running Changeset: db/changelog/changes/001-create-appointments.sql::001-create-appointments::dev-a
Liquibase: Update has been successful. Rows affected: 0
Started SpringBootIaApplication in 23.448 seconds (process running for 25.916)
```

## Parte 3. Trabajo en paralelo

Ambas ramas salieron del mismo commit (`8be7f2a`): Dev A con `002-add-status.sql` y Dev B con `003-create-patients.sql`. Cada una agregó su `include` al final del master. Se mergeó primero la de Dev A.

Antes de aplicar 002 se insertó una fila en la base de Dev A, para comprobar que `NOT NULL` con `DEFAULT` rellena lo existente:

```text
REASON            | STATUS
fila previa a 002 | SCHEDULED
(1 row, 100 ms)
```

## Parte 4. Conflicto real

`git merge main` en la rama de Dev B:

```text
Auto-merging src/main/resources/db/changelog/db.changelog-master.yaml
CONFLICT (content): Merge conflict in src/main/resources/db/changelog/db.changelog-master.yaml
Automatic merge failed; fix conflicts and then commit the result.
```

Archivo con marcadores:

```yaml
databaseChangeLog:
  - include:
      file: db/changelog/changes/001-create-appointments.sql
  - include:
<<<<<<< HEAD
      file: db/changelog/changes/003-create-patients.sql
=======
      file: db/changelog/changes/002-add-status.sql
>>>>>>> main
```

Se resolvió conservando los `include` 001, 002 y 003. Orden real de ejecución en cada base:

Dev A:

```text
ID                      | AUTHOR | ORDEREXECUTED
001-create-appointments | dev-a  | 1
002-add-status          | dev-a  | 2
003-create-patients     | dev-b  | 3
(3 rows, 104 ms)
```

Dev B (ya había corrido 003 en su rama antes de recibir 002):

```text
ID                      | AUTHOR | ORDEREXECUTED
001-create-appointments | dev-a  | 1
003-create-patients     | dev-b  | 2
002-add-status          | dev-a  | 3
(3 rows, 90 ms)
```

**Pregunta: ¿por qué importa el orden de los `include`?**

Liquibase ejecuta los changesets en el orden en que los lee del master, así que ese orden define la secuencia con que se construye el esquema. Un changeset que depende de otro debe ir después. En una prueba desechable sobre base vacía se puso 002 antes de 001, y el arranque falló:

```text
ERROR: Exception Primary Reason:  Table "APPOINTMENTS" not found; SQL statement:
```

La salida de arriba muestra además que el orden del archivo no garantiza el orden real en cada ambiente: Dev A registró 001, 002, 003 y Dev B registró 001, 003, 002, porque Liquibase aplica lo pendiente en cada base. Aquí no causó daño porque 002 y 003 son independientes, pero si fueran dependientes el resultado cambiaría según el ambiente. Por eso el master debe conservar el orden lógico y al resolver conflictos no se debe perder ni reordenar ningún `include`.

## Parte 5. Id de changeset duplicado

Dev A creó `004-add-notes.sql` (`dev-a:004-change`) y Dev B `004-add-duration.sql` (`dev-b:004-change`). Tras el merge de A, Dev B recibió otro conflicto real en el master, renombró a `005-add-duration.sql`, cambió el id a `005-add-duration`, ajustó el `include`, corrió y mergeó.

Salida de la corrida real de Dev B:

```text
Running Changeset: db/changelog/changes/004-add-notes.sql::004-change::dev-a
Running Changeset: db/changelog/changes/005-add-duration.sql::005-add-duration::dev-b
Liquibase: Update has been successful. Rows affected: 0
Started SpringBootIaApplication in 18.581 seconds (process running for 20.245)
```

**Pregunta: ¿qué habría pasado sin notar el id duplicado?**

Se probó en una base desechable, y Liquibase **no dio error**. La identidad de un changeset es `id + author + ruta del archivo`, y aquí cambian el autor y la ruta, así que los trató como dos changesets distintos y corrió los dos:

```text
ID                      | AUTHOR | FILENAME                                         | ORDEREXECUTED
001-create-appointments | dev-a  | db/changelog/changes/001-create-appointments.sql | 1
002-add-status          | dev-a  | db/changelog/changes/002-add-status.sql          | 2
003-create-patients     | dev-b  | db/changelog/changes/003-create-patients.sql     | 3
004-change              | dev-a  | db/changelog/changes/004-add-notes.sql           | 4
004-change              | dev-b  | db/changelog/changes/004-add-duration.sql        | 5
(5 rows, 70 ms)
```

Es decir, el problema no habría saltado en el arranque y habría quedado `004-change` dos veces en `DATABASECHANGELOG`, con dos archivos numerados 004. Eso confunde a quien lea el historial, aunque el orden de ejecución lo sigue fijando el master: notes en 4 y duration en 5.

El daño real llega si alguien corrige el nombre **después** de aplicarlo. En la misma base se aplicó el renombrado a 005: Liquibase lo vio como un changeset nuevo, intentó agregar la columna otra vez y la app no arrancó:

```text
Running Changeset: db/changelog/changes/005-add-duration.sql::005-add-duration::dev-b
ERROR: Exception Primary Reason:  Duplicate column name "DURATION_MINUTES"; SQL statement:
```

Por eso el renombrado se hizo antes de que el changeset llegara a `main`. La base real de Dev B nunca corrió el `004-change` de Dev B; solo la base desechable.

Liquibase sí rechaza el duplicado exacto (mismo id, autor y archivo), también probado en una base desechable:

```text
2026-11-02T14:32:26.297-06:00  INFO 3228 --- [springBootIA] [           main] liquibase.ui                             : ERROR: Exception Primary Reason:  Validation Failed:
     1 changesets had duplicate identifiers
          db/changelog/changes/003-create-patients.sql::003-create-patients::dev-b

```

## Parte 6. Error real de checksum

Con la app ya ejecutada, Dev A editó 001 de `VARCHAR(255)` a `VARCHAR(500)` y volvió a correr. Extracto real del log, 5 de sus 137 líneas:

```text
2026-11-02T14:30:35.760-06:00  INFO 36168 --- [springBootIA] [           main] liquibase.ui                             : ERROR: Exception Primary Class:  ValidationFailedException
2026-11-02T14:30:35.760-06:00  INFO 36168 --- [springBootIA] [           main] liquibase.ui                             : ERROR: Exception Primary Reason:  Validation Failed:
     1 changesets check sum
          db/changelog/changes/001-create-appointments.sql::001-create-appointments::dev-a was: 9:db24c10561144bf66e857a3ecd501725 but is now: 9:234edec3a6e302a66ef13210b707b60b
BUILD FAILED in 24s
```

Se revirtió la edición y el cambio se hizo con un changeset nuevo, `006-widen-reason.sql`. Dev B actualizó y confirmó:

```text
Running Changeset: db/changelog/changes/006-widen-reason.sql::006-widen-reason::dev-a
Liquibase: Update has been successful. Rows affected: 0
Started SpringBootIaApplication in 22.5 seconds (process running for 25.076)
```

**Pregunta: ¿por qué no se edita un changeset aplicado?**

Porque Liquibase guarda el checksum (`MD5SUM`) de cada changeset aplicado y lo compara en cada arranque. Si el archivo cambió, falla la validación y la app no levanta, como muestra el error de arriba. Además, aunque se forzara, no serviría: 001 ya está marcado como ejecutado y no vuelve a correr, de modo que la base seguiría con `VARCHAR(255)` mientras el archivo dice `VARCHAR(500)`, y cada ambiente quedaría distinto según cuándo lo aplicó. Un changeset aplicado es historia: la corrección va en un changeset nuevo. Tras crear 006, el MD5 de 001 siguió siendo `9:db24c10561144bf66e857a3ecd501725`.

## Parte 7. Rollback

### Efecto de `--rollback` en el checksum

Se agregó `--rollback` a 005 y 006, ya aplicados. No estaba claro si eso alteraba el checksum, así que se midió.

Antes:

```text
005-add-duration | dev-b  | 9:31851b03a848b1026f25301ecd54c4e6 | 5             | 2026-11-02 14:29:23.701179
006-widen-reason | dev-a  | 9:79b4fb0ea60e4c3e4b4042e07a3dca32 | 6             | 2026-11-02 14:30:59.801317
(2 rows, 97 ms)
```

Después de correr la app:

```text
005-add-duration | dev-b  | 9:31851b03a848b1026f25301ecd54c4e6 | 5             | 2026-11-02 14:29:23.701179
006-widen-reason | dev-a  | 9:79b4fb0ea60e4c3e4b4042e07a3dca32 | 6             | 2026-11-02 14:30:59.801317
(2 rows, 69 ms)
```

**Resultado: el checksum no cambió.** La corrida no dio error de validación:

```text
Run:                          0
Previously run:               6
Started SpringBootIaApplication in 20.288 seconds (process running for 21.762)
```

### Rollback del último changeset

Se usó el CLI de Liquibase 5.0.3 que viene dentro del `liquibase-core` del proyecto, con la clase `liquibase.integration.commandline.Main`:

```bash
java -cp "<runtimeClasspath del proyecto>" liquibase.integration.commandline.Main \
  --url=jdbc:h2:file:./data/appointments --username=sa --password= \
  --changeLogFile=db/changelog/db.changelog-master.yaml rollbackCount 1
```

La clase moderna `LiquibaseCommandLine` no arrancó con ese classpath (`NoClassDefFoundError: picocli/CommandLine$IFactory`). Por eso se usó `Main`, sin agregar plugins ni dependencias al proyecto.

```text
Starting Liquibase at 14:34:32 using Java 27 (version 5.0.3 #10665 built at 2026-05-13 17:55+0000)
Rolling Back Changeset: db/changelog/changes/006-widen-reason.sql::006-widen-reason::dev-a
Liquibase: Rollback has been successful.
```

Verificación en H2 tras el rollback (006 ya no está y `reason` volvió a 255):

```text
ID                      | AUTHOR | ORDEREXECUTED
001-create-appointments | dev-a  | 1
002-add-status          | dev-a  | 2
003-create-patients     | dev-b  | 3
004-change              | dev-a  | 4
005-add-duration        | dev-b  | 5
(5 rows, 69 ms)
COLUMN_NAME | CHARACTER_MAXIMUM_LENGTH | IS_NULLABLE
REASON      | 255                      | YES
(1 row, 119 ms)
```

Al volver a levantar la app, 006 se aplicó de nuevo:

```text
Running Changeset: db/changelog/changes/006-widen-reason.sql::006-widen-reason::dev-a
Run:                          1
Previously run:               5
Liquibase: Update has been successful. Rows affected: 0
Started SpringBootIaApplication in 20.573 seconds (process running for 22.21)
```

Estado después (mismo MD5, `DATEEXECUTED` nuevo, `reason` en 500):

```text
005-add-duration | dev-b  | 9:31851b03a848b1026f25301ecd54c4e6 | 5             | 2026-11-02 14:29:23.701179
006-widen-reason | dev-a  | 9:79b4fb0ea60e4c3e4b4042e07a3dca32 | 6             | 2026-11-02 14:35:04.265536
(2 rows, 90 ms)
REASON      | 500
(1 row, 181 ms)
```

### Límites del rollback (probados en copias de la base)

- **Datos que ya no caben.** Con un `reason` de 300 caracteres, el rollback de 006 falló y el changeset siguió registrado. Reducir una columna no siempre es reversible.
- **Changesets sin script.** 002, 003 y 004 no tienen `--rollback`, porque el enunciado solo lo pide en 001, 005 y 006. Con `rollbackCount 3` se revirtieron 006 y 005, y el proceso se detuvo en 004, dejando la base a medio camino:

```text
Rolling Back Changeset: db/changelog/changes/006-widen-reason.sql::006-widen-reason::dev-a
Rolling Back Changeset: db/changelog/changes/005-add-duration.sql::005-add-duration::dev-b
Rolling Back Changeset: db/changelog/changes/004-add-notes.sql::004-change::dev-a
ERROR: Exception Primary Reason:  Liquibase does not support automatic rollback generation for raw sql changes (did you mean to specify keyword "empty" to ignore rolling back this change?)
```

## Salida final de `SELECT * FROM DATABASECHANGELOG`

Base de Dev A:

```text
ID                      | AUTHOR | FILENAME                                         | DATEEXECUTED               | ORDEREXECUTED | EXECTYPE | MD5SUM                             | DESCRIPTION | COMMENTS                                        | TAG  | LIQUIBASE | CONTEXTS | LABELS | DEPLOYMENT_ID
001-create-appointments | dev-a  | db/changelog/changes/001-create-appointments.sql | 2026-11-02 14:19:24.469166 | 1             | EXECUTED | 9:db24c10561144bf66e857a3ecd501725 | sql         | Create the appointments table                   | null | 5.0.3     | null     | null   | 3650758000
002-add-status          | dev-a  | db/changelog/changes/002-add-status.sql          | 2026-11-02 14:21:52.067089 | 2             | EXECUTED | 9:1dcb03ace80b1239b831abeeb85dfbcd | sql         | Add the status column to appointments           | null | 5.0.3     | null     | null   | 3650906475
003-create-patients     | dev-b  | db/changelog/changes/003-create-patients.sql     | 2026-11-02 14:25:28.022799 | 3             | EXECUTED | 9:965e8d8c9260484c81e85cb272694639 | sql         | Create the patients table                       | null | 5.0.3     | null     | null   | 3651123101
004-change              | dev-a  | db/changelog/changes/004-add-notes.sql           | 2026-11-02 14:27:06.001748 | 4             | EXECUTED | 9:01a2fba70dad93d5427bf2fa20ae259d | sql         | Add the notes column to appointments            | null | 5.0.3     | null     | null   | 3651221431
005-add-duration        | dev-b  | db/changelog/changes/005-add-duration.sql        | 2026-11-02 14:29:23.701179 | 5             | EXECUTED | 9:31851b03a848b1026f25301ecd54c4e6 | sql         | Add the duration_minutes column to appointments | null | 5.0.3     | null     | null   | 3651359111
006-widen-reason        | dev-a  | db/changelog/changes/006-widen-reason.sql        | 2026-11-02 14:35:04.265536 | 6             | EXECUTED | 9:79b4fb0ea60e4c3e4b4042e07a3dca32 | sql         | Widen appointments.reason to 500 characters     | null | 5.0.3     | null     | null   | 3651700006
(6 rows, 104 ms)
```

Base de Dev B (mismos MD5, distinto orden entre 002 y 003 por lo explicado en la Parte 4):

```text
ID                      | AUTHOR | FILENAME                                         | DATEEXECUTED               | ORDEREXECUTED | EXECTYPE | MD5SUM                             | DESCRIPTION | COMMENTS                                        | TAG  | LIQUIBASE | CONTEXTS | LABELS | DEPLOYMENT_ID
001-create-appointments | dev-a  | db/changelog/changes/001-create-appointments.sql | 2026-11-02 14:20:34.732808 | 1             | EXECUTED | 9:db24c10561144bf66e857a3ecd501725 | sql         | Create the appointments table                   | null | 5.0.3     | null     | null   | 3650829427
003-create-patients     | dev-b  | db/changelog/changes/003-create-patients.sql     | 2026-11-02 14:22:54.76273  | 2             | EXECUTED | 9:965e8d8c9260484c81e85cb272694639 | sql         | Create the patients table                       | null | 5.0.3     | null     | null   | 3650967625
002-add-status          | dev-a  | db/changelog/changes/002-add-status.sql          | 2026-11-02 14:24:31.485739 | 3             | EXECUTED | 9:1dcb03ace80b1239b831abeeb85dfbcd | sql         | Add the status column to appointments           | null | 5.0.3     | null     | null   | 3651063926
004-change              | dev-a  | db/changelog/changes/004-add-notes.sql           | 2026-11-02 14:28:41.257385 | 4             | EXECUTED | 9:01a2fba70dad93d5427bf2fa20ae259d | sql         | Add the notes column to appointments            | null | 5.0.3     | null     | null   | 3651316778
005-add-duration        | dev-b  | db/changelog/changes/005-add-duration.sql        | 2026-11-02 14:28:41.287353 | 5             | EXECUTED | 9:31851b03a848b1026f25301ecd54c4e6 | sql         | Add the duration_minutes column to appointments | null | 5.0.3     | null     | null   | 3651316778
006-widen-reason        | dev-a  | db/changelog/changes/006-widen-reason.sql        | 2026-11-02 14:31:50.156674 | 6             | EXECUTED | 9:79b4fb0ea60e4c3e4b4042e07a3dca32 | sql         | Widen appointments.reason to 500 characters     | null | 5.0.3     | null     | null   | 3651505223
(6 rows, 62 ms)
```

Esquema final de `appointments`:

```text
COLUMN_NAME      | DATA_TYPE         | CHARACTER_MAXIMUM_LENGTH | COLUMN_DEFAULT | IS_NULLABLE
ID               | UUID              | null                     | null           | NO
PATIENT_ID       | UUID              | null                     | null           | NO
DATE_TIME        | TIMESTAMP         | null                     | null           | NO
REASON           | CHARACTER VARYING | 500                      | null           | YES
STATUS           | CHARACTER VARYING | 20                       | 'SCHEDULED'    | NO
NOTES            | CHARACTER VARYING | 500                      | null           | YES
DURATION_MINUTES | INTEGER           | null                     | 30             | YES
(7 rows, 136 ms)
```

## Verificación funcional

Con `main` al final de la Parte 7, sobre una base vacía, se aplicaron los 6 changesets. `POST /appointments` con un `reason` de 300 caracteres respondió 201 y el `GET` respondió 200. La fila quedó con `status = SCHEDULED` y `duration_minutes = 30`, valores que pone la base porque `AppointmentEntity` no mapea esas columnas.

**Observación sobre `gradlew test`.** La primera corrida falló en `contextLoads` con un `AssertionError` interno de H2 (`45056 != 40960`, en `RandomAccessStore.shrinkStoreIfPossible`). Las 9 corridas siguientes pasaron, incluida una sobre la misma base que había fallado. No se pudo reproducir, así que la causa no está establecida y queda abierta. Se sabe que el test usa la misma base de archivo `./data/appointments` que la app, salvo que se le indique otra.

## Declaración de uso de IA

Se usó Claude Code (Anthropic) para la elaboración de este laboratorio: escribir el código y los changesets, ejecutar los comandos, simular a Dev A y Dev B, resolver los conflictos y redactar los comentarios de revisión, las respuestas y este documento. No hubo una segunda persona: las revisiones de PR son autorrevisiones generadas por IA. Los commits llevan la línea `Co-Authored-By: Claude`. El estudiante debe revisar y comprender este material antes de entregarlo.
