# CdU38 · Iniciar sesión (RF-27): diseño de pruebas

## Objetivo y alcance

Verificar el hash de credenciales, autenticación sin enumeración de cuentas, manejo de cuentas deshabilitadas, sesiones y autorización de endpoints. El flujo usa una cookie compartida por el cliente y derivación de identidad en el servidor; las pruebas cubren inicio, operación autorizada, cierre y protección de origen.

## Clases y técnicas

| Unidad | Pruebas | Técnicas |
|---|---|---|
| `ServicioAutenticacionImpl` | credenciales correctas e incorrectas, cuenta inexistente/deshabilitada, identificador y secreto vacíos | clases de equivalencia, conjetura de errores |
| `GestorSesiones` | creación de tokens diferentes, recuperación por identidad, aislamiento e invalidación | clases de equivalencia, each use |
| `HashContrasenas` | salt aleatorio y verificación resistente a comparación por prefijo | valores límite del coste configurado |

## Casos y resultados esperados

1. Una cuenta válida produce la identidad funcional y rol registrados; la contraseña no aparece en la identidad.
2. Clave errónea y usuario desconocido devuelven el mismo resultado vacío.
3. Una cuenta inhabilitada no puede autenticarse aunque la clave sea correcta.
4. Datos vacíos o identificadores no válidos se rechazan sin consultar identidades alternativas.
5. Dos inicios de sesión crean tokens aleatorios independientes y recuperan identidades distintas.
6. La invalidación hace que el token deje de resolver una identidad.

## Limitaciones del conjunto actual

Limitaciones: no se ha probado expiración con reloj controlable ni el repositorio MySQL contra una instancia real. La autorización central exige permiso configurado por CdU34; el acceso por propiedad a cada objeto clínico depende de cada endpoint y no queda resuelto de forma uniforme. CdU12 inyecta el médico autenticado y CdU14 limita agenda/sesiones a la identidad, pero aún requieren más pruebas HTTP de integración. La cobertura JaCoCo local del paquete de autenticación queda por debajo del umbral global.


## Prueba HTTP añadida

AutenticacionCdU38Test.loginMantieneCookieAutorizaYLogoutInvalida valida 401 sin sesión, login 200, cookie HttpOnly/SameSite=Lax, conservación automática de cookies en HttpClient, acceso permitido con SOLICITAR_PRUEBAS, logout 204, rechazo posterior 401 y rechazo de Origin ajeno. Las pruebas del cliente CdU19 comprueban que no se envía `X-Medico`.

## Cuentas de demostración para desarrollo

Las cuentas se crean únicamente al ejecutar manualmente `ProvisionadorCuentasDemo`; no se provisionan al arrancar el servidor. Ejecútelo desde una terminal interactiva y asegúrese de haber aplicado `schema.sql` en la base de datos de desarrollo:

```sh
mvn -Dmaven.compiler.source=21 -Dmaven.compiler.target=21 \
  -pl servidor compile exec:java \
  -Dexec.mainClass=es.uclm.esi.iso2.radiodiagnostico.autenticacion.ProvisionadorCuentasDemo
```

El programa solicita URL JDBC (por defecto `jdbc:mysql://localhost:3306/radiodiagnostico`), usuario y contraseña; esta última se oculta cuando hay consola disponible. Antes de conectar exige escribir exactamente `DESARROLLO`. Comprueba la conexión y, si falla, no crea cuentas. Si no detecta consola interactiva, ejecútelo desde una terminal compatible. No se guardan las credenciales de conexión en archivos.

Ejemplo de interacción:

```text
URL JDBC MySQL [jdbc:mysql://localhost:3306/radiodiagnostico]:
Usuario MySQL: usuario_local
Contraseña MySQL:
Escriba exactamente DESARROLLO para confirmar: DESARROLLO
Conexión a MySQL comprobada.
Cuenta demo.paciente creada con rol PACIENTE.
...
```

El provisionador genera los hashes con PBKDF2 y sales aleatorias mediante `HashContrasenas`, y usa `guardarSiNoExiste`. Si una cuenta ya existe, conserva todos sus datos y lo informa; no la actualiza ni la habilita. No crea pacientes ni otros datos clínicos.

| Usuario | Contraseña | Rol |
|---|---|---|
| `demo.paciente` | `CdU38-Paciente!` | `PACIENTE` |
| `demo.medico` | `CdU38-Medico!` | `MEDICO` |
| `demo.administrativo` | `CdU38-Administrativo!` | `PERSONAL_ADMINISTRATIVO` |
| `demo.administrador` | `CdU38-Administrador!` | `ADMINISTRADOR` |

El DNI funcional del médico es `00000001R`, marcado como ficticio en `RegistroMedicosSimulado` y admitido por ese registro. Para evitar asociar las otras cuentas a DNIs reales, sus identificadores funcionales son `DEMO-PACIENTE-CDU38`, `DEMO-ADMINISTRATIVO-CDU38` y `DEMO-ADMINISTRADOR-CDU38`; son valores de asociación, no pacientes creados.

## Resultado de la verificación

Ejecución final: `mvn clean verify` — BUILD SUCCESS. Surefire: servidor 4.272 pruebas (0 fallos, 0 errores, 17 omitidas); cliente 3.040 pruebas (0 fallos, 0 errores, 0 omitidas). Los umbrales globales JaCoCo se cumplen en ambos módulos. El chequeo específico legado del CdU22 mantiene un aviso de cobertura en `ControladorAltaPacienteImpl` (68 % líneas y 50 % ramas), sin hacer fallar el build.

JaCoCo: servidor 82,19 % líneas y 69,89 % ramas; cliente 84,66 % líneas y 79,28 % ramas. El paquete nuevo `autenticacion` queda en 59,22 % líneas en servidor y el nuevo cliente de autenticación en 18,52 %; requieren más pruebas para llegar al 75 % local. La comprobación global del 75 % pasa. El chequeo específico legado de CdU22 informa un aviso por `ControladorAltaPacienteImpl` (68 % líneas/50 % ramas), sin hacer fallar el build.

Pendiente: pruebas de expiración efectiva, repositorio MySQL real, matriz 403 para todos los roles/rutas, auditoría con sesión real y recorrido visual JavaFX. Los manuales externos mencionados en la versión anterior no están disponibles en el repositorio.
