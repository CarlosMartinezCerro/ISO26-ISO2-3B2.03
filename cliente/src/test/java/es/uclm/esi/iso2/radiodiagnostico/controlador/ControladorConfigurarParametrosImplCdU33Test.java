package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.configuracion.ClienteConfiguracion;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.DatosHorario;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.DatosTipoPrueba;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.ErrorComunicacionException;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.HorarioCitacion;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.ResultadoConfiguracion;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.ResultadoParametros;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.TipoPrueba;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaConfigurarParametros;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU33, unidades CL, CH, CR, CA, CM y CC. Diseño: docs/testing/CdU33-diseno-pruebas.md (apartados 4.7 y 4.8).
 * La vista y el cliente son dobles hechos a mano. Datos ficticios (RGPD).
 */
@DisplayName("CdU33 · ControladorConfigurarParametrosImpl")
class ControladorConfigurarParametrosImplCdU33Test {

    private static final HorarioCitacion HORARIO = new HorarioCitacion(LocalTime.of(9, 0), LocalTime.of(14, 0), 60);
    private static final List<TipoPrueba> TIPOS = List.of(new TipoPrueba("TAC", true, true));
    private static final ResultadoParametros PARAMETROS =
            new ResultadoParametros(true, "Parámetros del sistema.", HORARIO, TIPOS);
    private static final String EXITO = "Operación realizada.";
    private static final String RECHAZO = "Dato no válido.";

    @Nested
    @DisplayName("CL, CH, CA y CM · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CL-EU-01 a CL-EU-05")
        @CsvSource(delimiter = '|', value = {
                "CL-EU-01 = CL-DC-01 (e8 true) | C1 | MOSTRAR",
                "CL-EU-02 = CL-DC-01 (e8 false) | C2 | VACIA+ERROR",
                "CL-EU-03 | C3 | SIN_CONEXION",
                "CL-EU-04 = CL-DC-01 (e7) | C4 | SIN_CONEXION",
                "CL-EU-05 | C5 | IAE"})
        void cargar(String id, String entrada, String esperado) {
            VistaFalsa vista = new VistaFalsa();
            ClienteFalso cliente = new ClienteFalso();
            cliente.consulta = switch (entrada.trim()) {
                case "C1" -> PARAMETROS;
                case "C2" -> new ResultadoParametros(false, RECHAZO, null, List.of());
                case "C3" -> new ErrorComunicacionException("Servidor no disponible", null);
                case "C4" -> null;
                default -> new IllegalArgumentException("no previsto");
            };
            ControladorConfigurarParametrosImpl controlador = new ControladorConfigurarParametrosImpl(vista, cliente);

            switch (esperado.trim()) {
                case "MOSTRAR" -> {
                    controlador.cargar();
                    assertEquals(List.of(HORARIO, TIPOS), vista.mostrado, id);
                    assertEquals(List.of(), vista.errores, id);
                }
                case "VACIA+ERROR" -> {
                    controlador.cargar();
                    assertEquals(new ArrayList<>(java.util.Arrays.asList(null, List.of())), vista.mostrado, id);
                    assertEquals(List.of(RECHAZO), vista.errores, id);
                }
                case "SIN_CONEXION" -> {
                    controlador.cargar();
                    assertNull(vista.mostrado, id);
                    assertEquals(List.of(ControladorConfigurarParametrosImpl.MENSAJE_SIN_CONEXION), vista.errores, id);
                }
                default -> assertThrows(IllegalArgumentException.class, controlador::cargar, id);
            }
            assertEquals(1, cliente.consultas, id + ": una consulta");
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CH-EU-01 a CH-EU-08, CA-EU-01 a CA-EU-11 y CM-EU-01 a CM-EU-08")
        @CsvSource(delimiter = '|', value = {
                "CH-EU-01 = CH-PW-01 = CH-DC-01 (false) | V1 R1 Q1 | EXITO+RECARGA",
                "CH-EU-02 | V1 R1 Q2 | EXITO+SIN_CONEXION",
                "CH-EU-03 = CH-PW-03 | V1 R1 Q3 | EXITO+SIN_CONEXION",
                "CH-EU-04 = CH-DC-02 (e6) | V1 R2 Q1 | ERROR(servidor)",
                "CH-EU-05 = CH-PW-07 | V1 R3 Q1 | SIN_CONEXION",
                "CH-EU-06 = CH-PW-10 = CH-DC-02 (e5) | V1 R4 Q1 | SIN_CONEXION",
                "CH-EU-07 = CH-PW-13 | V1 R5 Q1 | IAE",
                "CH-EU-08 = CH-DC-01 (true) | V2 R1 Q1 | INCOMPLETO",
                "CA-EU-01 = CA-PW-01 | V1 R1 Q1 | EXITO+RECARGA",
                "CA-EU-02 | V3 R1 Q1 | EXITO+RECARGA",
                "CA-EU-03 = CA-PW-16 = CA-DC-01 (e3 false) | V4 R1 Q1 | EXITO+RECARGA",
                "CA-EU-04 | V1 R1 Q2 | EXITO+SIN_CONEXION",
                "CA-EU-05 | V1 R1 Q3 | EXITO+SIN_CONEXION",
                "CA-EU-06 | V1 R2 Q1 | ERROR(servidor)",
                "CA-EU-07 | V1 R3 Q1 | SIN_CONEXION",
                "CA-EU-08 = CA-PW-04 | V1 R4 Q1 | SIN_CONEXION",
                "CA-EU-09 = CA-PW-05 | V1 R5 Q1 | IAE",
                "CA-EU-10 = CA-DC-01 (e2) | V2 R1 Q1 | INCOMPLETO",
                "CA-EU-11 = CA-PW-21 = CA-DC-01 (e3 true) | V5 R1 Q1 | NOMBRE_LARGO",
                "CM-EU-01 = CM-PW-01 = CM-DC-01 (false) | V1 R1 Q1 | EXITO+RECARGA",
                "CM-EU-02 | V1 R1 Q2 | EXITO+SIN_CONEXION",
                "CM-EU-03 = CM-PW-03 | V1 R1 Q3 | EXITO+SIN_CONEXION",
                "CM-EU-04 | V1 R2 Q1 | ERROR(servidor)",
                "CM-EU-05 = CM-PW-07 | V1 R3 Q1 | SIN_CONEXION",
                "CM-EU-06 = CM-PW-10 | V1 R4 Q1 | SIN_CONEXION",
                "CM-EU-07 = CM-PW-13 | V1 R5 Q1 | IAE",
                "CM-EU-08 = CM-DC-01 (true) | V2 R1 Q1 | SIN_SELECCION"})
        void cambiosEachUse(String id, String entradas, String esperado) {
            comprobarCambio(id, entradas, esperado);
        }
    }

    @Nested
    @DisplayName("CH, CR, CA, CM y CC · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CH-PW-01 a CH-PW-15 (sin los que repiten each use)")
        @CsvFileSource(resources = "/cdu33/ch-pairwise.csv", delimiter = '|')
        void cambiarHorarioPairwise(String id, String entradas, String esperado) {
            comprobarCambio(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CA-PW-01 a CA-PW-25 (sin los que repiten each use)")
        @CsvFileSource(resources = "/cdu33/ca-pairwise.csv", delimiter = '|')
        void darDeAltaPairwise(String id, String entradas, String esperado) {
            comprobarCambio(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CM-PW-01 a CM-PW-15 (sin los que repiten each use)")
        @CsvFileSource(resources = "/cdu33/cm-pairwise.csv", delimiter = '|')
        void modificarPairwise(String id, String entradas, String esperado) {
            comprobarCambio(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CR-PW-01 a CR-PW-15 (each use: 01, 02, 03, 04, 07, 10 y 13)")
        @CsvSource(delimiter = '|', value = {
                "CR-PW-01 | R1 Q1 | EXITO+RECARGA", "CR-PW-02 | R1 Q2 | EXITO+SIN_CONEXION",
                "CR-PW-03 | R1 Q3 | EXITO+SIN_CONEXION", "CR-PW-04 | R2 Q1 | ERROR(servidor)",
                "CR-PW-05 | R2 Q2 | ERROR(servidor)", "CR-PW-06 | R2 Q3 | ERROR(servidor)",
                "CR-PW-07 | R3 Q1 | SIN_CONEXION", "CR-PW-08 | R3 Q2 | SIN_CONEXION", "CR-PW-09 | R3 Q3 | SIN_CONEXION",
                "CR-PW-10 | R4 Q1 | SIN_CONEXION", "CR-PW-11 | R4 Q2 | SIN_CONEXION", "CR-PW-12 | R4 Q3 | SIN_CONEXION",
                "CR-PW-13 | R5 Q1 | IAE", "CR-PW-14 | R5 Q2 | IAE", "CR-PW-15 | R5 Q3 | IAE"})
        void restablecerPairwise(String id, String entradas, String esperado) {
            comprobarCambio(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CC-PW-01 a CC-PW-04 (each use: 01 a 03)")
        @CsvSource(delimiter = '|', value = {
                "CC-PW-01 | V V", "CC-PW-02 | V N", "CC-PW-03 | N V", "CC-PW-04 | N N"})
        void constructorPairwise(String id, String entradas) {
            String[] codigos = entradas.trim().split(" ");
            VistaFalsa vista = codigos[0].equals("V") ? new VistaFalsa() : null;
            ClienteFalso cliente = codigos[1].equals("V") ? new ClienteFalso() : null;
            if (vista != null && cliente != null) {
                assertNotNull(new ControladorConfigurarParametrosImpl(vista, cliente), id);
            } else {
                assertThrows(NullPointerException.class, () -> new ControladorConfigurarParametrosImpl(vista, cliente),
                        id);
            }
        }
    }

    /** CH, CR, CA y CM: lo que muestra la vista y lo que recibe el cliente (apartado 4.8). */
    private static void comprobarCambio(String id, String entradas, String esperado) {
        String unidad = id.trim().substring(0, 2);
        String[] codigos = entradas.trim().split(" ");
        String v = unidad.equals("CR") ? "V1" : codigos[0];
        String r = codigos[codigos.length - 2];
        String q = codigos[codigos.length - 1];

        VistaFalsa vista = new VistaFalsa();
        Object datos = datos(unidad, v);
        vista.horario = (DatosHorario) (unidad.equals("CH") ? datos : null);
        vista.nuevoTipo = (DatosTipoPrueba) (unidad.equals("CA") ? datos : null);
        vista.cambioTipo = (DatosTipoPrueba) (unidad.equals("CM") ? datos : null);
        ClienteFalso cliente = new ClienteFalso();
        cliente.cambio = switch (r) {
            case "R1" -> new ResultadoConfiguracion(true, EXITO);
            case "R2" -> new ResultadoConfiguracion(false, RECHAZO);
            case "R3" -> new ErrorComunicacionException("Servidor no disponible", null);
            case "R4" -> null;
            default -> new IllegalArgumentException("no previsto");
        };
        cliente.consulta = switch (q) {
            case "Q1" -> PARAMETROS;
            case "Q2" -> new ErrorComunicacionException("Servidor no disponible", null);
            default -> null;
        };
        ControladorConfigurarParametrosImpl controlador = new ControladorConfigurarParametrosImpl(vista, cliente);
        Runnable accion = switch (unidad) {
            case "CH" -> controlador::cambiarHorario;
            case "CR" -> controlador::restablecerHorario;
            case "CA" -> controlador::darDeAltaTipoPrueba;
            default -> controlador::modificarTipoPrueba;
        };

        String resultado = esperado.trim();
        if (resultado.equals("IAE")) {
            assertThrows(IllegalArgumentException.class, accion::run, id);
            return;
        }
        accion.run();
        String sinConexion = ControladorConfigurarParametrosImpl.MENSAJE_SIN_CONEXION;
        switch (resultado) {
            case "EXITO+RECARGA" -> comprobarVista(id, vista, List.of(EXITO), List.of(), List.of(HORARIO, TIPOS));
            case "EXITO+SIN_CONEXION" -> comprobarVista(id, vista, List.of(EXITO), List.of(sinConexion), null);
            case "ERROR(servidor)" -> comprobarVista(id, vista, List.of(), List.of(RECHAZO), null);
            case "SIN_CONEXION" -> comprobarVista(id, vista, List.of(), List.of(sinConexion), null);
            case "INCOMPLETO" -> comprobarVista(id, vista, List.of(), List.of(unidad.equals("CH")
                    ? ControladorConfigurarParametrosImpl.MENSAJE_HORARIO_INCOMPLETO
                    : ControladorConfigurarParametrosImpl.MENSAJE_TIPO_INCOMPLETO), null);
            case "NOMBRE_LARGO" -> comprobarVista(id, vista, List.of(),
                    List.of(ControladorConfigurarParametrosImpl.MENSAJE_NOMBRE_LARGO), null);
            case "SIN_SELECCION" -> comprobarVista(id, vista, List.of(),
                    List.of(ControladorConfigurarParametrosImpl.MENSAJE_SIN_SELECCION), null);
            default -> throw new IllegalArgumentException("Resultado desconocido: " + resultado);
        }
        boolean llamaAlCliente = !List.of("INCOMPLETO", "NOMBRE_LARGO", "SIN_SELECCION").contains(resultado);
        assertEquals(llamaAlCliente ? 1 : 0, cliente.cambios.size(), id + ": envíos al cliente");
        if (llamaAlCliente) {
            assertEquals(unidad.equals("CR") ? "restablecer" : datos, cliente.cambios.get(0), id + ": datos sin cambios");
        }
        assertEquals(resultado.startsWith("EXITO") ? 1 : 0, cliente.consultas, id + ": recargas");
    }

    private static Object datos(String unidad, String v) {
        return switch (unidad + v) {
            case "CHV1" -> new DatosHorario(LocalTime.of(9, 0), LocalTime.of(14, 0), 60);
            case "CAV1" -> new DatosTipoPrueba("Densitometría", true, null);
            case "CAV3" -> new DatosTipoPrueba("a".repeat(99), true, null);
            case "CAV4" -> new DatosTipoPrueba("a".repeat(100), true, null);
            case "CAV5" -> new DatosTipoPrueba("a".repeat(101), true, null);
            case "CMV1" -> new DatosTipoPrueba("TAC", true, true);
            default -> null;
        };
    }

    private static void comprobarVista(String id, VistaFalsa vista, List<String> exitos, List<String> errores,
                                       List<Object> mostrado) {
        assertEquals(exitos, vista.exitos, id + ": éxitos");
        assertEquals(errores, vista.errores, id + ": errores");
        assertEquals(mostrado, vista.mostrado, id + ": parámetros mostrados");
    }

    private static final class VistaFalsa implements VistaConfigurarParametros {
        DatosHorario horario;
        DatosTipoPrueba nuevoTipo;
        DatosTipoPrueba cambioTipo;
        List<Object> mostrado;
        final List<String> exitos = new ArrayList<>();
        final List<String> errores = new ArrayList<>();

        @Override
        public void mostrarParametros(HorarioCitacion horarioMostrado, List<TipoPrueba> tiposPrueba) {
            mostrado = new ArrayList<>();
            mostrado.add(horarioMostrado);
            mostrado.add(tiposPrueba);
        }

        @Override
        public DatosHorario obtenerHorario() {
            return horario;
        }

        @Override
        public DatosTipoPrueba obtenerNuevoTipo() {
            return nuevoTipo;
        }

        @Override
        public DatosTipoPrueba obtenerCambioTipo() {
            return cambioTipo;
        }

        @Override
        public void mostrarExito(String mensaje) {
            exitos.add(mensaje);
        }

        @Override
        public void mostrarError(String mensaje) {
            errores.add(mensaje);
        }
    }

    /** Responde con {@link #cambio} y {@link #consulta}; si son una excepción, la lanza. */
    private static final class ClienteFalso implements ClienteConfiguracion {
        Object cambio;
        Object consulta;
        int consultas;
        final List<Object> cambios = new ArrayList<>();

        private static <T> T responder(Object respuesta, Class<T> tipo) {
            if (respuesta instanceof RuntimeException e) {
                throw e;
            }
            return tipo.cast(respuesta);
        }

        @Override
        public ResultadoParametros consultar() {
            consultas++;
            return responder(consulta, ResultadoParametros.class);
        }

        @Override
        public ResultadoConfiguracion cambiarHorario(DatosHorario datos) {
            cambios.add(datos);
            return responder(cambio, ResultadoConfiguracion.class);
        }

        @Override
        public ResultadoConfiguracion restablecerHorario() {
            cambios.add("restablecer");
            return responder(cambio, ResultadoConfiguracion.class);
        }

        @Override
        public ResultadoConfiguracion darDeAltaTipoPrueba(DatosTipoPrueba datos) {
            cambios.add(datos);
            return responder(cambio, ResultadoConfiguracion.class);
        }

        @Override
        public ResultadoConfiguracion modificarTipoPrueba(DatosTipoPrueba datos) {
            cambios.add(datos);
            return responder(cambio, ResultadoConfiguracion.class);
        }
    }
}
