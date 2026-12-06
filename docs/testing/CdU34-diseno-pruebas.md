# CdU34 · Configurar roles y permisos: diseño de las pruebas

Requisito: RF-25, los administradores gestionan roles y permisos. Prioridad 4.
Metodología: ISO II, T.4 Gestión de Testing, con `CdU23-diseno-pruebas.md` como referencia. Las reglas son las de la decisión D-022.

**Cómo leer las tablas:** igual que en `CdU23-diseno-pruebas.md`. Unidades:
- **Servicio:** `SR` `configurar`, `SO` `consultar`, `SE` `restablecer`, `ST` `tienePermiso`, `SK` constructor.
- **Repositorio y modelo:** `RM` repositorio en memoria, `PD` permisos por defecto, `RC` `desdeCodigo` de `Rol` y `Permiso`.
- **Servidor:** `CR` controlador.
- **Cliente:** `HR` cliente HTTP, `CC` `cargar`, `CS` `seleccionarRol`, `CG` `guardar`, `CE` `restablecer`, `CK` constructor del controlador.
- **Ventana:** `VR` `mostrarRoles`, `VS` `obtenerRolSeleccionado`, `VM` marcar y leer permisos, `VB` botones y lista.

---

## 1. Pseudocódigo

### 1.1 `ServicioRolesImpl`

```
configurar(codigoRol, codigosPermisos)
    rol <- rol(codigoRol)
    d3: si codigosPermisos es null -> DatosRolInvalidosException("La lista de permisos es obligatoria.")
    para cada codigo:
        d4: si codigo es null o está en blanco -> DatosRolInvalidosException("La lista de permisos tiene un permiso vacío.")
        d5: si no es ningún permiso -> DatosRolInvalidosException("No existe el permiso X.")
        añadir al conjunto (los repetidos cuentan una vez)
    d6: si rol es ADMINISTRADOR y el conjunto no tiene GESTIONAR_ROLES_Y_PERMISOS -> ConfiguracionRolConflictoException
    guardar y devolver el rol con sus permisos

restablecer(codigoRol)
    rol <- rol(codigoRol); guardar PermisosPorDefecto.de(rol)

rol(codigo)
    d1: si codigo es null o está en blanco -> DatosRolInvalidosException("El campo rol es obligatorio.")
    d2: si, recortado y en mayúsculas (Locale.ROOT), no es ningún rol -> RolNoEncontradoException("No existe el rol X.")

tienePermiso(rol, permiso)
    d7: si rol o permiso es null -> false; si no, lo que diga el repositorio
```

### 1.2 Controladores

```
ControladorRoles (servidor): consultar | configurar | restablecer
    d8: configurar con datos null -> 400 sin llamar al servicio
    DatosRolInvalidos -> 400, RolNoEncontrado -> 404, ConfiguracionRolConflicto -> 409,
    cualquier otra RuntimeException -> 500 con mensaje genérico

ControladorConfigurarRolesImpl (cliente)
    cargar: respuesta null o excepción -> sin conexión; incorrecta -> su mensaje; correcta -> apunta y muestra
    seleccionarRol: sin cargar, sin rol o rol desconocido -> desmarca todo, sin error
    guardar / restablecer:
        d9:  sin cargar -> "Cargue primero los roles."
        d10: sin rol o rol desconocido -> "Seleccione un rol."
        respuesta null o excepción -> sin conexión; incorrecta -> su mensaje
        correcta -> sustituye el rol apuntado, marca sus permisos y avisa del éxito
```

---

## 2. Unidades de prueba

| Unidad | Clase de prueba | Técnicas |
|---|---|---|
| SR, SO, SE, ST, SK | `ServicioRolesImplCdU34Test` | Each use, pairwise, valores límite, decisiones, MC/DC, conjetura de errores |
| RM, PD, RC | `RolRepositorioCdU34Test` | Each use, clases de equivalencia, conjetura de errores |
| CR | `ControladorRolesCdU34Test` | Producto cartesiano (operación × respuesta), decisiones |
| HR | `ClienteRolesHttpCdU34Test` | Each use, conjetura de errores |
| CC, CS, CG, CE, CK | `ControladorConfigurarRolesImplCdU34Test` | Each use, pairwise, decisiones |
| VR, VS, VM, VB | `VentanaConfigurarRolesCdU34Test` | Each use, conjetura de errores |
| Rutas | `RutasRolesTest` | Integración (7 tests) |

### Exclusiones justificadas
- `mostrarExito` y `mostrarError` de la ventana abren un diálogo que bloquea el hilo de JavaFX. Se comprueban a mano.
- `PermisoDisponible`, `RolPermisos` y `ResultadoRoles` son records sin lógica; sus constructores compactos (listas null → vacías) se cubren desde HR-EU-08.

---

## 3. Variables

| Unidad | Variable | Descripción |
|---|---|---|
| SR | R | Código del rol |
| SR | P | Lista de permisos, sin contar `GESTIONAR_ROLES_Y_PERMISOS` |
| SR | G | Si la lista incluye además `GESTIONAR_ROLES_Y_PERMISOS` |
| CG, CE | C | Si los roles se han cargado |
| CG, CE | S | Rol elegido en la vista |
| CG, CE | K | Respuesta del cliente HTTP |

---

## 4. Valores de prueba

### 4.1 SR y SE

| Variable | Válidos | Inválidos |
|---|---|---|
| R | R1 `MEDICO`, R2 `" medico "`, R3 `ADMINISTRADOR`, R7 `PACIENTE` | R4 null, R5 `"   "`, R6 `JEFE` |
| P | P1 vacía, P2 `[CONSULTAR_CITAS]`, P3 con un repetido, P4 los 16 sin la gestión, P9 en minúsculas y con espacios | P5 null, P6 con un null, P7 con `"  "`, P8 con `VOLAR` |
| G | G1 sí, G2 no | (G2 con R3 da conflicto) |

### 4.2 Valores límite (SR)
- **Tamaño de la lista:** 0, 1, 16 (administrador sin la gestión), 17 (todos) y 18 (todos más un repetido, se guardan 17).
- **Código del rol alrededor de `ADMINISTRADOR`:** `ADMINISTRADO` (uno menos) y `ADMINISTRADORX` (uno más) no existen.

### 4.3 CR
Operación {consultar, configurar, restablecer} × respuesta del servicio {correcta, DatosRolInvalidos, RolNoEncontrado, ConfiguracionRolConflicto, otra RuntimeException}.

### 4.4 CG y CE
C {C1 cargados, C2 sin cargar} · S {S1 `MEDICO`, S2 ninguno, S3 `JEFE`} · K {K1 correcta, K2 rechazada, K3 null, K4 sin conexión}.

---

## 5. Número máximo de casos

| Unidad | Producto cartesiano | Pares | Casos usados |
|---|---|---|---|
| SR (solo válidos) | 4 × 5 × 2 = 40 | 38 | 20 (pairwise) |
| SR (con inválidos) | 7 × 9 × 2 = 126 | — | 13 (each use) |
| CR | 3 × 5 = 15 | — | 15 (producto cartesiano) |
| CG, CE | 2 × 3 × 4 = 24 | 26 | 12 (pairwise), cada uno con las dos operaciones |

---

## 6. Each use

### 6.1 SR (`configurar`)

| Id | R | P | G | Esperado |
|---|---|---|---|---|
| SR-EU-01 = SR-MC-03 | R1 | P2 | G2 | OK |
| SR-EU-02 | R2 | P3 | G1 | OK |
| SR-EU-03 = SR-MC-02 | R3 | P4 | G1 | OK (los 17) |
| SR-EU-04 | R7 | P1 | G2 | OK (sin permisos) |
| SR-EU-05 | R1 | P9 | G2 | OK |
| SR-EU-06 | R4 | P2 | G2 | 400: el rol es obligatorio |
| SR-EU-07 | R5 | P2 | G2 | 400: el rol es obligatorio |
| SR-EU-08 | R6 | P2 | G2 | 404: no existe el rol JEFE |
| SR-EU-09 | R1 | P5 | G2 | 400: la lista es obligatoria |
| SR-EU-10 | R1 | P6 | G2 | 400: permiso vacío |
| SR-EU-11 | R1 | P7 | G2 | 400: permiso vacío |
| SR-EU-12 | R1 | P8 | G2 | 400: no existe el permiso VOLAR |
| SR-EU-13 = SR-MC-01 | R3 | P2 | G2 | 409: el administrador conserva la gestión |

### 6.2 SO, SE y ST
- **SO-EU-01:** los 4 roles, en orden, con sus permisos por defecto.
- **SO-EU-02:** consultar refleja lo configurado.
- **SE-EU-01 a SE-EU-06:** restablecer con R1, R2, R3 (OK), R4, R5 (400) y R6 (404).
- **ST-EU-01 a ST-EU-05:** permiso que tiene, que no tiene, rol null, permiso null y después de configurar.

### 6.3 Cliente
- **HR:** cada operación con su método y su ruta (`GET /roles`, `PUT` y `DELETE /roles/{rol}/permisos`); los códigos 400, 404, 409 y 500 llegan como resultado; listas que faltan se leen como vacías.
- **CC, CS, CG, CE:** cada respuesta del cliente al menos una vez en cada operación (CC-EU, CS-EU, CG-EU, CE-EU).
- **VR, VS, VM, VB:** una casilla por permiso, códigos del rol elegido, marcar y leer (todos, desordenados, con un código desconocido, ninguno) y los tres eventos.

---

## 7. Pairwise

### 7.1 SR
Modelo `CdU34-SR.pict.txt`. Los 20 casos de `servidor/src/test/resources/cdu34/sr-pairwise.csv` (semilla `CdU34-SR.semilla.txt`) cubren los 38 pares. El caso SR-PW-07 (R3, P2, G2) es el único que da conflicto.

### 7.2 CG y CE
Modelo `CdU34-CG.pict.txt`. Los 12 casos de `cliente/src/test/resources/cdu34/cg-pairwise.csv` (semilla `CdU34-CG.semilla.txt`) cubren los 26 pares. Cada caso se ejecuta con `guardar` y con `restablecer`.

**Enmascaramiento:** con C2 (sin cargar) o con S2/S3 el controlador no llega a llamar al cliente, así que en esos casos el valor de K no influye. Por eso las combinaciones K2, K3 y K4 con C1 y S1 se cubren también en each use (CG-EU-03, CC-EU-02 a CC-EU-04).

### 7.3 CR
Producto cartesiano completo (15 casos, CR-EU-01 a CR-EU-15): con tan pocos valores no merece la pena reducirlo.

---

## 8. Cobertura de decisiones

| Decisión | Verdadero | Falso |
|---|---|---|
| d1 rol null o en blanco | SR-EU-06, SR-EU-07 | SR-EU-01 |
| d2 rol desconocido | SR-EU-08, SR-VL-07, SR-VL-08 | SR-EU-01 |
| d3 lista null | SR-EU-09 | SR-EU-01 |
| d4 permiso null o en blanco | SR-EU-10, SR-EU-11 | SR-EU-01 |
| d5 permiso desconocido | SR-EU-12 | SR-EU-01 |
| d6 administrador sin la gestión | SR-EU-13 | SR-EU-03, SR-EU-01 |
| d7 argumentos null en `tienePermiso` | ST-EU-03, ST-EU-04 | ST-EU-01 |
| d8 datos null en el controlador | CR-EU-16 | CR-EU-06 |
| d9 sin cargar (cliente) | CG-PW-02 | CG-EU-01 |
| d10 sin rol o rol desconocido (cliente) | CG-PW-03, CG-PW-05 | CG-EU-01 |
| correcta sin roles en la respuesta | CD-01 | CG-EU-01 |

---

## 9. MC/DC

**d6:** `rol == ADMINISTRADOR && !permisos.contains(GESTIONAR_ROLES_Y_PERMISOS)`

| Id | A: es administrador | B: no tiene la gestión | Resultado |
|---|---|---|---|
| SR-MC-01 (= SR-EU-13) | V | V | V (409) |
| SR-MC-02 (= SR-EU-03) | V | F | F |
| SR-MC-03 (= SR-EU-01) | F | V | F |

MC-01 frente a MC-02 muestra el efecto de B; MC-01 frente a MC-03, el de A.

**d1 y d4:** `codigo == null || codigo.isBlank()`: null (V, –), en blanco (F, V) y con texto (F, F). Casos SR-EU-06, SR-EU-07 y SR-EU-01 para el rol; SR-EU-10, SR-EU-11 y SR-EU-01 para los permisos.

---

## 10. Anexo A · Posibles fallos (conjetura de errores)

| Id | Fallo que se busca | Resultado |
|---|---|---|
| SR-CE-01 | Guardar la lista de entrada sin copiarla | No falla |
| SR-CE-02 | Devolver una lista que se puede modificar | No falla |
| SR-CE-03 | Guardar la parte válida cuando un permiso no existe | No falla |
| SR-CE-04 | Guardar aunque el administrador pierda la gestión | No falla |
| SR-CE-05 | Pasar a mayúsculas con el idioma del sistema (en turco, `medico` → `MEDİCO`) | No falla. Se comprobó que el test detecta el fallo si se quita `Locale.ROOT` |
| SR-CE-06 | Cambiar otros roles al configurar uno | No falla |
| RM-CE-01 | `EnumSet.copyOf` con un conjunto vacío que no es `EnumSet` | No falla |
| RM-CE-02, RM-CE-03 | Compartir los conjuntos con quien llama | No falla |
| RM-CE-05 | Repositorios que comparten estado | No falla |
| HR-CE-01 a HR-CE-03 | Un rol con `../`, espacios o tildes que se sale de `/roles/` o rompe la URL | No falla |
| HR-CE-06 a HR-CE-08 | Respuesta vacía, `null` o que no es JSON | Error de comunicación |
| HR-CE-10 | Perder la marca de interrupción del hilo | No falla |
| VE-01, VE-02 | Casillas que se quedan marcadas o se duplican al recargar | No falla |

---

## 11. Dudas sobre el comportamiento esperado
- **¿Un rol puede quedarse sin permisos?** Sí (D-022). Un paciente sin permisos no podrá hacer nada cuando exista el CdU38, pero es decisión del administrador.
- **¿Restablecer el administrador?** Sí; sus permisos por defecto incluyen la gestión de roles, así que no hay conflicto.

---

## 12. Anexo C · Resultados de la ejecución

| Clase | Casos | Resultado |
|---|---|---|
| `ServicioRolesImplCdU34Test` | 61 | Pasan |
| `RolRepositorioCdU34Test` | 25 | Pasan |
| `ControladorRolesCdU34Test` | 18 | Pasan |
| `ClienteRolesHttpCdU34Test` | 20 | Pasan |
| `ControladorConfigurarRolesImplCdU34Test` | 27 | Pasan |
| `VentanaConfigurarRolesCdU34Test` | 13 | Se ejecutan con `mvn verify` (necesitan JavaFX) |
| `RutasRolesTest` (integración) | 7 | Se ejecutan con `mvn verify` (arrancan el servidor) |

Total: 164 casos del CdU34 más 7 de integración.

**Fallos encontrados: 1 (VB-1), corregido.**

| Id | Caso | Qué pasaba | Corrección |
|---|---|---|---|
| VB-1 | VB-EU-01 | En la primera ejecución con `mvn verify`, cambiar de rol en la lista no avisaba al controlador (`expected: <1> but was: <0>`). La ventana escuchaba el evento de acción de la `ComboBox`, que solo se lanza cuando la lista tiene su aspecto gráfico creado, es decir, cuando ya se está mostrando. | `alCambiarRol` escucha el valor de la lista (`valueProperty`), que cambia siempre. Si la lista se queda sin rol, el controlador solo desmarca las casillas (CS-EU-02). |

`mvn verify` → BUILD SUCCESS (2385 tests del proyecto) · cobertura de líneas: servidor 91 %, cliente 88 %.

| Clase | Líneas | Ramas | Qué queda sin cubrir |
|---|---|---|---|
| `ServicioRolesImpl`, `Rol`, `Permiso` | 100 % | 100 % | — |
| `ControladorRoles` | 100 % | 100 % | — |
| `RutasRoles`, `RolRepositorioEnMemoria`, `PermisosPorDefecto` | 100 % | sin ramas | — |
| `ResultadoRoles`, `RolPermisos` (servidor) | 100 % | 50 % | La lista null en el constructor del record: el servidor nunca la crea con null |
| `ControladorConfigurarRolesImpl` | 100 % | 100 % | — |
| `ClienteRolesHttp` | 91 % | 100 % | El `catch` al preparar el JSON de la petición: con una lista de textos no puede fallar |
| `VentanaConfigurarRoles` | 84 % | 100 % | `mostrarExito` y `mostrarError` (diálogos, excluidos en el apartado 2) |
| `VentanaConfigurarRoles.ConversorRol` | 50 % | 100 % | `fromString`: la lista no se puede escribir, así que JavaFX nunca lo llama |
| `RolPermisos` (cliente) | 100 % | 50 % | La lista null: se prueba con `ResultadoRoles` (HR-EU-08) pero no con un rol sin permisos |
