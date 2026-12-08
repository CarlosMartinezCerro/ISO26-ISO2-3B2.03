# CdU35 · Auditar actividades y acceso a datos: diseño de pruebas

Requisito: RF-26. Actor de consulta: administrador con `AUDITAR_ACCESOS` (D-024). La identidad real dependerá del proveedor de CdU38. En esta iteración, las escrituras de auditoría tendrán actor y rol desconocidos y la consulta REST se denegará sin identidad autenticada.

## Alcance y unidades

| Unidad | Clase / nivel | Propósito |
|---|---|---|
| EA | `EventoAuditoria` | Validar campos obligatorios y opcionales sin datos clínicos |
| FA | `FiltrosAuditoria` | Validar rango de fechas y paginación |
| RA | `AuditoriaRepositorioMySql` | Inserción append-only, filtros, orden, conteo y errores SQL |
| SA | `ServicioAuditoriaImpl` | Registrar y consultar con permiso |
| IA | filtro de rutas | Registrar inicio y resultado funcional, rechazar si falla auditoría |
| AR | `RutasAuditoria` | Validar autenticación, permiso, filtros, JSON y códigos HTTP |
| CH | `ClienteAuditoriaHttp` | Contrato GET, serialización, respuestas y comunicación |
| CA | controlador cliente | Validaciones de filtros, resultados y errores |
| VA | ventana | Filtros, resultados, paginación y mensajes observables |

No se prueba un inicio de sesión en CdU35. La consulta de UI queda inaccesible hasta que CdU38 integre una identidad fiable; las pruebas REST cubren `401` sin identidad y `403` con identidad sin permiso.

## Técnicas (T.4)

- Clases de equivalencia para filtros válidos/inválidos, usuario autorizado/no autorizado y resultados correcto/rechazado/error.
- Valores límite para página 0, última página vacía, tamaños 1 y 100, tamaño 0/101 y fecha inicial igual a la final.
- Conjetura de errores para actor o recurso opcional nulo, SQL no disponible, evento final no persistido, JSON inválido, filtros mal formados, fechas invertidas e inyección en valores de búsqueda.
- *Each use* para una variable y *pairwise* en la consulta para combinaciones de rango de fecha, acción, recurso y resultado. Los filtros se parametrizan en SQL.
- Cobertura de decisiones sobre autorización (identidad disponible AND permiso presente) y validación del rango y tamaño. MC/DC solo se afirmará si las pruebas demuestran la independencia de ambas condiciones.

## Oráculos esenciales por unidad

| ID | Técnica | Entradas concretas | Oráculo | Postcondición |
|---|---|---|---|---|
| EA-EU-01 | Equivalencia | Evento con instante, acción, recurso, resultado; actor/rol/id nulos | Evento válido y opcionales nulos preservados | No se modifica la entrada |
| EA-CE-01 | Equivalencia | Acción vacía | Excepción de validación | No se crea evento |
| FA-VL-01 | Límite | `pagina=0`, `tamano=1`, fechas iguales | Filtros válidos | Sin acceso al repositorio |
| FA-VL-02 | Límite | `tamano=0` o `101` | Excepción de validación | Sin acceso al repositorio |
| FA-CE-01 | Equivalencia | `desde > hasta` | Excepción de rango | Sin acceso al repositorio |
| RA-EU-01 | Each use | Evento completo | Inserción parametrizada | Evento recuperable |
| RA-CE-01 | Equivalencia | Error SQL al insertar | Excepción de persistencia | No se presenta como guardado |
| RA-PW-01 | Pairwise | Cada fila de `auditoria-consulta-pairwise.csv` | Solo eventos que satisfacen todos los filtros | Conteo y página coinciden |
| RA-CE-02 | Equivalencia | Filtro con comillas / texto SQL | Búsqueda literal parametrizada | Datos no alterados |
| SA-EU-01 | Each use | Registrar evento con actor ausente | Repositorio recibe actor/rol nulos | Evento registrado |
| SA-CE-01 | Equivalencia | Repositorio falla al guardar inicio | Error propagado | Caso de uso no se ejecuta |
| SA-CE-02 | Equivalencia | Identidad con permiso `AUDITAR_ACCESOS` | Página devuelta | Sin mutación de eventos |
| SA-CE-03 | Equivalencia | Identidad sin permiso | Acceso denegado | No se consulta el repositorio |
| IA-CE-01 | Decisión | Persistencia de inicio falla | `503`; handler de negocio no invocado | Operación no ejecutada |
| IA-EU-01 | Each use | Handler devuelve `200` | Se añade resultado `EXITOSA` | Dos eventos inmutables vinculados |
| IA-EU-02 | Each use | Handler devuelve `400` | Se añade resultado `RECHAZADA` | Dos eventos inmutables vinculados |
| IA-CE-02 | Error guessing | Persistencia del resultado final falla | `503` y mensaje de resultado posiblemente aplicado | Evento de inicio permanece |
| AR-DC-01 | Decisión | Sin identidad / identidad sin permiso / identidad con permiso | `401` / `403` / `200` | Solo el último caso consulta el repositorio |
| AR-VL-01 | Límite | Página fuera de rango | `200`, lista vacía, total real | No se altera el histórico |
| AR-CE-01 | Error guessing | Instante o página mal formado | `400` | Sin consulta de repositorio |
| CH-EU-01 | Each use | Filtros válidos | GET con parámetros URL-encoded y resultado parseado | Sin estado compartido |
| CH-CE-01 | Error guessing | Respuesta vacía, JSON mal formado o error HTTP | Error de comunicación explícito | No se muestra lista como éxito |
| CA-EU-01 | Each use | Respuesta válida | Vista recibe página y total | Controlador queda listo para nueva consulta |
| CA-CE-01 | Error guessing | Error 401/403/503 | Vista muestra error | No muestra datos previos como nuevos |
| AR-CE-02 | Error guessing | Repositorio de auditoria no disponible y peticion a ruta protegida | `503`; el handler no se ejecuta | No se procesa la operacion sin registrar el inicio |
| CA-EU-01 | Each use | Servicio devuelve una pagina | `200` con resultado correcto y la misma pagina | No se modifica la pagina |
| CA-CE-01 | Equivalencia | Identidad ausente | `401` y cuerpo de error | Sin pagina de resultados |
| CA-CE-02 | Equivalencia | Servicio deniega permiso | `403` y cuerpo de error | Sin pagina de resultados |
| CA-CE-03 | Equivalencia | Servicio rechaza filtros | `400` y cuerpo de error | Sin pagina de resultados |
| CA-CE-04 | Error guessing | Error de persistencia | `503` sin exponer detalle interno | Sin pagina de resultados |
| CA-CE-05 | Error guessing | Excepcion inesperada | `500` sin exponer detalle interno | Sin pagina de resultados |
| CA-CE-06 | Equivalencia | Servicio nulo al construir controlador | `NullPointerException` | Controlador no construido |
| VA-EU-01 | Each use | Página con eventos | Tabla muestra acción, instante, recurso y resultado | Filtros permanecen visibles |
| VA-VL-01 | Límite | Página 0 y última página | Navegación habilitada/deshabilitada según total | Índice no sale de rango |

## Pairwise

Factores: rango (`sin-fechas`, `igual`, `válido`), acción (`sin-filtro`, `coincide`, `no-coincide`), recurso (`sin-filtro`, `coincide`, `no-coincide`) y resultado (`sin-filtro`, `EXITOSA`, `RECHAZADA`). Restricciones: para `rango=igual`, se usa el mismo instante en ambos extremos; `no-coincide` siempre usa un valor sintácticamente válido. La semilla de 9 filas cubre los 54 pares permitidos exactamente una vez (4 factores, 6 pares de factores, 9 pares de valores por pareja); la misma semilla alimenta los tests con `@CsvFileSource`.

## Política de fallo

Se prueba el fallo al persistir el evento inicial antes de invocar el endpoint y el fallo al persistir el resultado después de la operación. El segundo caso devuelve un error explícito: los cambios de negocio podrían estar aplicados. No se presume rollback transaccional.

## Dependencias y limitaciones

- CdU38 debe proporcionar una identidad autenticada de servidor para habilitar la consulta autorizada y ocultar la opción en JavaFX.
- Las rutas existentes no comparten transacciones; el registro de inicio y final ofrece trazabilidad, pero no atomicidad.
- Las pruebas de repositorio usarán dobles JDBC deterministas; no dependerán de MySQL externo.
- JUnit 6.1.2 queda definido por la propiedad `junit.jupiter.version` del POM raíz.

## Anexo: revisión correctiva de la PR #190

Se añadieron estas verificaciones con patrón AAA:

| ID | Nivel / técnica T.4 | Entrada | Oráculo y postcondición | Evidencia |
|---|---|---|---|---|
| RA-EU-04 | Repositorio, each use | Consulta paginada con filtro de acción | Dos SELECT en una conexión `REPEATABLE_READ`; filas y total se devuelven tras `commit` | `AuditoriaRepositorioMySqlTest.paginaConsistenteEnUnaTransaccion` |
| RA-CE-04 | Repositorio, conjetura de errores | SELECT falla con SQLState 08006 | `ErrorAuditoriaException`; se invoca `rollback` | `AuditoriaRepositorioMySqlTest.paginaFallaYRevierte` |
| AR-DC-03 | Integración REST, clases de equivalencia de identidad confiable/suplantada | Proveedor entrega ADMINISTRADOR; query incluye `actor=admin-falso&rol=MEDICO` | HTTP 200 autorizado por proveedor; una llamada al proveedor; ambos eventos tienen la identidad fiable | `RutasAuditoriaCdU35Test.identidadConfiableSeCapturaUnaVez` |
| CH-CE-04 | Cliente HTTP, conjetura de errores | HTTP 503 con JSON que afirma `correcto=true` | El resultado del cliente es fallo y no contiene página | `ClienteAuditoriaHttpTest.estadoHttpPrimaSobreElCuerpo` |
| RT-01…RT-48 | Integración REST, each use | Un método y una ruta concreta por cada fila de la matriz | Dos eventos; acción, recurso, ID y resultado coinciden con la respuesta HTTP; sin cuerpo sensible | `MatrizRutasAuditoriaCdU35Test.rutaRegistraInicioResultadoYClasificacion` + `matriz-rutas-auditoria.csv` |
| RT-NF-01 | Integración REST, ruta no funcional | GET `/health` sintético | HTTP 200 y cero eventos | `MatrizRutasAuditoriaCdU35Test.rutaDeSaludNoGeneraEventos` |
| VA-EU-02/03 | Ventana, each use | Acciones/recursos emitidos y estado de carga | Los filtros exponen categorías auditadas y las acciones se deshabilitan al consultar | `VentanaAuditoriaTest.filtrosIncluyenAccionesYRecursosRegistrados` / `estadoDeCargaDeshabilitaAcciones` |

La matriz de rutas comprueba el cruce método/ruta/recurso/acción como *each use*: no usa PICT porque recorre cada endpoint real declarado, en vez de combinar variables independientes de un formulario. Las comprobaciones de HTTP 200, 400, 401, 403, 500 y 503 permanecen además en sus pruebas específicas con oráculos concretos. `MINIMAX` no se aplica: esta suite verifica un contrato de auditoría determinista, sin estrategia de selección de pruebas basada en coste/riesgo.

La prueba integral registra los bloques `Rutas...` de producción con dobles de controlador para comprobar que la capa transversal intercepta todas las rutas sin duplicar la lógica de negocio. Las pruebas específicas por controlador siguen verificando sus respuestas. La consulta MySQL ya no ejecuta `buscar` y `contar` en conexiones distintas: ambas operaciones quedan en una transacción de lectura repetible.

El documento [`CdU35-matriz-cobertura-auditoria.md`](CdU35-matriz-cobertura-auditoria.md) contiene el inventario completo, el estado de cada ruta, garantías de append-only y límites de migración/identidad.
