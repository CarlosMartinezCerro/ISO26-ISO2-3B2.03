package es.uclm.esi.iso2.radiodiagnostico.notificacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import es.uclm.esi.iso2.radiodiagnostico.informe.HistorialClinicoNoDisponibleException;
import es.uclm.esi.iso2.radiodiagnostico.informe.Informe;
import es.uclm.esi.iso2.radiodiagnostico.informe.InformeNoEncontradoException;
import es.uclm.esi.iso2.radiodiagnostico.informe.InformeResumen;
import es.uclm.esi.iso2.radiodiagnostico.informe.ServicioInforme;
import es.uclm.esi.iso2.radiodiagnostico.paciente.Paciente;
import es.uclm.esi.iso2.radiodiagnostico.paciente.PacienteRepositorioEnMemoria;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU7, unidades SI ({@code notificarInforme}, método crítico), SM ({@code mensaje}) y SC (constructor) de
 * {@link ServicioNotificacionInformeImpl}. El servicio de informes es un doble; el de notificaciones es el
 * real del CdU5 con pacientes y notificaciones en memoria y una pasarela falsa.
 * Diseño: docs/testing/CdU7-diseno-pruebas.md.
 */
@DisplayName("CdU7 · ServicioNotificacionInformeImpl")
class ServicioNotificacionInformeImplCdU7Test {

    static final long ID = 7L;
    static final LocalDate FECHA = LocalDate.of(2026, 11, 30);
    private static final Map<String, String> VALORES = new HashMap<>();

    static {
        VALORES.put("D1", "12345678Z");
        VALORES.put("D2", " 12345678z ");
        VALORES.put("D3", null);
        VALORES.put("D4", "");
        VALORES.put("D5", " ");
        VALORES.put("E1", "Radiología");
        VALORES.put("E2", null);
        VALORES.put("E3", "  ");
        VALORES.put("E4", "e".repeat(ServicioNotificacionInformeImpl.MAXIMO_ESPECIALIDAD));
        VALORES.put("E5", "e".repeat(ServicioNotificacionInformeImpl.MAXIMO_ESPECIALIDAD + 1));
        VALORES.put("E6", "e".repeat(450));
    }

    // ------------------------------------------------------------------ SI · each use

    @Nested
    @DisplayName("SI · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SI-EU-01 a SI-EU-04: valores válidos combinados")
        @CsvSource(delimiter = '|', value = {
                "SI-EU-01 = SI-DC-01 = SI-MC-01 | C1 D1 X1 E1 F1 P1 G1 R1 | OK(600111222) | env=1 guard=1",
                "SI-EU-02 = SI-DC-02 | C2 D2 X1 E4 F1 P2 G1 R1 | OK(12345678Z) | env=1 guard=1",
                "SI-EU-03 | C1 D2 X1 E5 F1 P1 G1 R1 | OK(600111222) | env=1 guard=1",
                "SI-EU-04 | C2 D1 X1 E6 F1 P1 G1 R1 | OK(12345678Z) | env=1 guard=1"})
        void validos(String id, String entradas, String esperado, String post) {
            comprobar(id, entradas, esperado, post);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SI-EU-05 a SI-EU-15: un solo valor inválido o alternativo")
        @CsvSource(delimiter = '|', value = {
                "SI-EU-05 = SI-DC-03 | C3 D1 X1 E1 F1 P1 G1 R1 | NI(canal) | env=0 guard=0",
                "SI-EU-06 = SI-MC-02 | C1 D3 X1 E1 F1 P1 G1 R1 | NI(informe) | env=0 guard=0",
                "SI-EU-07 = SI-MC-03 | C1 D4 X1 E1 F1 P1 G1 R1 | NI(informe) | env=0 guard=0",
                "SI-EU-08 = SI-MC-04 | C1 D5 X1 E1 F1 P1 G1 R1 | NI(informe) | env=0 guard=0",
                "SI-EU-09 = SI-MC-05 | C1 D1 X4 E1 F1 P1 G1 R1 | NI(informe) | env=0 guard=0",
                "SI-EU-10 | C1 D1 X2 E1 F1 P1 G1 R1 | INE | env=0 guard=0",
                "SI-EU-11 | C1 D1 X3 E1 F1 P1 G1 R1 | HCND | env=0 guard=0",
                "SI-EU-12 | C1 D1 X1 E1 F1 P3 G1 R1 | PNE | env=0 guard=0",
                "SI-EU-13 | C1 D1 X1 E1 F1 P2 G1 R1 | NI(telefono) | env=0 guard=0",
                "SI-EU-14 | C1 D1 X1 E1 F1 P1 G2 R1 | PND | env=1 guard=0",
                "SI-EU-15 | C1 D1 X1 E1 F1 P1 G1 R2 | ISE | env=1 guard=0"})
        void invalidos(String id, String entradas, String esperado, String post) {
            comprobar(id, entradas, esperado, post);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SI-EU-16 a SI-EU-18: E y F sin especialidad o sin fecha")
        @CsvSource(delimiter = '|', value = {
                "SI-EU-16 = SM-MC-02 | C1 D1 X1 E2 F1 P1 G1 R1 | OK(600111222) | env=1 guard=1",
                "SI-EU-17 = SM-MC-03 | C1 D1 X1 E3 F1 P1 G1 R1 | OK(600111222) | env=1 guard=1",
                "SI-EU-18 = SM-DC-02 | C1 D1 X1 E1 F2 P1 G1 R1 | OK(600111222) | env=1 guard=1"})
        void sinDatosOpcionales(String id, String entradas, String esperado, String post) {
            comprobar(id, entradas, esperado, post);
        }
    }

    // ------------------------------------------------------------------ SI · pairwise

    @ParameterizedTest(name = "{0}")
    @DisplayName("SI · Pairwise (IPO, 39 casos, 311 pares)")
    @CsvFileSource(resources = "/cdu7/si-pairwise.csv", delimiter = '|', numLinesToSkip = 1)
    void pairwise(String id, String entradas, String esperado, String post) {
        comprobar(id, entradas, esperado, post);
    }

    // ------------------------------------------------------------------ SM · mensaje

    @Nested
    @DisplayName("SM · Mensaje del aviso (VL sobre la especialidad)")
    class Mensaje {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SM-VL-01 a SM-VL-06")
        @CsvSource(delimiter = '|', value = {
                "SM-VL-01 | E1 | Radiología",
                "SM-VL-02 | E4 | 60 e",
                "SM-VL-03 | E5 | 57 e + ...",
                "SM-VL-04 | E6 | 57 e + ...",
                "SM-VL-05 | E2 | ''",
                "SM-VL-06 | E3 | ''"})
        void especialidad(String id, String e, String enMensaje) {
            String texto = ServicioNotificacionInformeImpl.mensaje(ID, informe(VALORES.get("D1"), VALORES.get(e), FECHA));
            String especialidad = switch (enMensaje) {
                case "60 e" -> "e".repeat(60);
                case "57 e + ..." -> "e".repeat(57) + "...";
                default -> enMensaje;
            };
            assertEquals(esperadoMensaje(ID, especialidad, FECHA), texto, id);
            assertTrue(texto.length() <= ServicioNotificacionesImpl.MAXIMO_MENSAJE, id + ": cabe en un aviso del CdU5");
        }

        @Test
        @DisplayName("SM-VL-07: el número de informe más grande también cabe")
        void idMaximo() {
            String texto = ServicioNotificacionInformeImpl.mensaje(Long.MAX_VALUE,
                    informe("12345678Z", VALORES.get("E6"), FECHA));
            assertTrue(texto.endsWith("número " + Long.MAX_VALUE + "."), texto);
            assertTrue(texto.length() <= ServicioNotificacionesImpl.MAXIMO_MENSAJE);
        }

        @Test
        @DisplayName("SM-CJ-01: la especialidad se recorta antes de cortarla")
        void especialidadConEspacios() {
            String texto = ServicioNotificacionInformeImpl.mensaje(ID, informe("12345678Z", "  TAC  ", null));
            assertEquals("Su informe de TAC ya está disponible. Puede consultarlo en la aplicación con el número 7.",
                    texto);
        }
    }

    // ------------------------------------------------------------------ SC · constructor

    @Nested
    @DisplayName("SC · Constructor")
    class Constructor {

        @Test
        @DisplayName("SC-EU-01: sin servicio de informes")
        void sinInformes() {
            assertThrows(NullPointerException.class,
                    () -> new ServicioNotificacionInformeImpl(null, new Entorno("C1 D1 X1 E1 F1 P1 G1 R1").notificaciones));
        }

        @Test
        @DisplayName("SC-EU-02: sin servicio de notificaciones")
        void sinNotificaciones() {
            assertThrows(NullPointerException.class,
                    () -> new ServicioNotificacionInformeImpl(new InformesFalsos("X1", "D1", "E1", "F1"), null));
        }
    }

    // ------------------------------------------------------------------ intérprete

    /**
     * Prepara el entorno según las entradas (C D X E F P G R), llama a {@code notificarInforme(7, canal)} y
     * compara el resultado y la postcondición (avisos intentados en la pasarela y guardados).
     */
    static void comprobar(String id, String entradas, String esperado, String post) {
        Entorno entorno = new Entorno(entradas);
        String obtenido;
        try {
            Notificacion n = entorno.servicio().notificarInforme(ID, entorno.canal);
            obtenido = "OK(" + n.destino() + ")";
            assertEquals(TipoNotificacion.INFORME, n.tipo(), id + ": tipo");
            assertEquals("12345678Z", n.dniPaciente(), id + ": paciente del informe");
            assertEquals(ServicioNotificacionInformeImpl.ASUNTO, n.asunto(), id + ": asunto");
            assertEquals(ServicioNotificacionInformeImpl.mensaje(ID, entorno.informes.informe), n.mensaje(), id);
            assertTrue(n.mensaje().contains("número " + ID + "."), id + ": el mensaje lleva el número de informe");
        } catch (NotificacionInvalidaException e) {
            obtenido = "NI(" + campo(e.getMessage()) + ")";
        } catch (InformeNoEncontradoException e) {
            obtenido = "INE";
        } catch (HistorialClinicoNoDisponibleException e) {
            obtenido = "HCND";
        } catch (PacienteNoEncontradoException e) {
            obtenido = "PNE";
        } catch (PasarelaNoDisponibleException e) {
            obtenido = "PND";
        } catch (IllegalStateException e) {
            obtenido = "ISE";
        }
        assertEquals(esperado, obtenido, id);
        assertEquals(post, "env=" + entorno.enviados + " guard=" + entorno.repositorio.contar(), id + ": Post.");
    }

    private static String campo(String mensaje) {
        if (mensaje.contains("canal")) {
            return "canal";
        }
        if (mensaje.contains("no tiene paciente")) {
            return "informe";
        }
        if (mensaje.contains("teléfono")) {
            return "telefono";
        }
        if (mensaje.contains("mensaje")) {
            return "mensaje";
        }
        return mensaje;
    }

    static String esperadoMensaje(long id, String especialidad, LocalDate fecha) {
        return "Su informe" + (especialidad.isEmpty() ? "" : " de " + especialidad)
                + (fecha == null ? "" : " del 30/11/2026")
                + " ya está disponible. Puede consultarlo en la aplicación con el número " + id + ".";
    }

    static Informe informe(String dni, String especialidad, LocalDate fecha) {
        return new Informe(ID, "MED-001", dni, especialidad, "Motivo", "", "", "", "Diagnóstico", "", "", false,
                fecha, "");
    }

    /** Dobles y servicio real del CdU5 preparados según las entradas. */
    static final class Entorno {
        final CanalNotificacion canal;
        final InformesFalsos informes;
        final NotificacionRepositorio repositorio;
        final ServicioNotificaciones notificaciones;
        int enviados;

        Entorno(String entradas) {
            String[] v = entradas.split(" ");
            canal = switch (v[0]) {
                case "C1" -> CanalNotificacion.SMS;
                case "C2" -> CanalNotificacion.APLICACION;
                default -> null;
            };
            informes = new InformesFalsos(v[2], v[1], v[3], v[4]);
            PacienteRepositorioEnMemoria pacientes = new PacienteRepositorioEnMemoria();
            if (!"P3".equals(v[5])) {
                pacientes.guardar(new Paciente("12345678Z", "Juan", "García", LocalDate.of(1980, 1, 1),
                        "P1".equals(v[5]) ? "600111222" : null));
            }
            NotificacionRepositorioEnMemoria memoria = new NotificacionRepositorioEnMemoria();
            boolean falla = "R2".equals(v[7]);
            repositorio = new NotificacionRepositorio() {
                @Override
                public void guardar(Notificacion notificacion) {
                    if (falla) {
                        throw new IllegalStateException("BD caída");
                    }
                    memoria.guardar(notificacion);
                }

                @Override
                public List<Notificacion> buscarPorPaciente(String dni) {
                    return memoria.buscarPorPaciente(dni);
                }

                @Override
                public int contar() {
                    return memoria.contar();
                }
            };
            boolean caida = "G2".equals(v[6]);
            notificaciones = new ServicioNotificacionesImpl(pacientes, repositorio, n -> {
                enviados++;
                if (caida) {
                    throw new PasarelaNoDisponibleException("Pasarela caída");
                }
            });
        }

        ServicioNotificacionInforme servicio() {
            return new ServicioNotificacionInformeImpl(informes, notificaciones);
        }
    }

    /** Servicio de informes falso: X1 existe, X2 no existe, X3 historial caído, X4 devuelve null. */
    static final class InformesFalsos implements ServicioInforme {
        final String x;
        final Informe informe;

        InformesFalsos(String x, String d, String e, String f) {
            this.x = x;
            this.informe = informe(VALORES.get(d), VALORES.get(e), "F1".equals(f) ? FECHA : null);
        }

        @Override
        public Informe obtenerInforme(long id) {
            return switch (x) {
                case "X1" -> informe;
                case "X2" -> throw new InformeNoEncontradoException(id);
                case "X3" -> throw new HistorialClinicoNoDisponibleException("Historial caído");
                default -> null;
            };
        }

        @Override
        public Informe crearInforme(Informe informe) {
            throw fallo();
        }

        @Override
        public Informe obtenerAntecedentes(Informe informe) {
            throw fallo();
        }

        @Override
        public List<InformeResumen> listarInformes(String dni) {
            throw fallo();
        }

        private static AssertionError fallo() {
            fail("El CdU7 solo consulta un informe");
            return new AssertionError();
        }
    }
}
