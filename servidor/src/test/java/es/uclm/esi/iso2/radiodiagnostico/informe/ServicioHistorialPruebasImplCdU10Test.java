package es.uclm.esi.iso2.radiodiagnostico.informe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.PrioridadSolicitud;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudPrueba;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudRepositorio;
import es.uclm.esi.iso2.radiodiagnostico.solicitud.SolicitudRepositorioEnMemoria;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

/**
 * Pruebas del servicio del CdU10 diseñadas en {@code docs/testing/CdU10-diseno-pruebas.md}
 * (unidades SH y SC): each use, pairwise, decisiones y MC/DC.
 *
 * <p>Los casos de SH y sus resultados esperados se leen de {@code /cdu10/sh-eachuse.csv} y
 * {@code /cdu10/sh-pairwise.csv}, generados a partir de las tablas 6.1 y 7.1 del diseño. Se usan
 * los repositorios en memoria del CdU17 y del CdU25. Todos los DNI son ficticios.
 */
@DisplayName("CdU10 · Servicio de historial de pruebas (diseño de pruebas)")
class ServicioHistorialPruebasImplCdU10Test {

    private static final String PACIENTE = "12345678Z";
    private static final String OTRO_PACIENTE = "87654321X";

    private static final Imagen IMG_001 = imagen("IMG-001", "INF-10", PACIENTE, "TAC",
            LocalDateTime.of(2026, 5, 10, 10, 0), "PACS-1");
    private static final Imagen IMG_002 = imagen("IMG-002", "INF-11", PACIENTE, "Ecografía",
            LocalDateTime.of(2026, 5, 11, 9, 0), "PACS-2");
    private static final Imagen IMG_003 = imagen("IMG-003", "INF-12", PACIENTE, "Mamografía",
            null, "PACS-3");
    private static final Imagen IMG_OTRO = imagen("IMG-900", "INF-90", OTRO_PACIENTE, "TAC",
            LocalDateTime.of(2026, 6, 1, 8, 0), "PACS-9");
    private static final SolicitudPrueba SOL_001 = new SolicitudPrueba("SOL-001", PACIENTE,
            "Resonancia magnética", PrioridadSolicitud.ORDINARIO, EstadoSolicitud.PENDIENTE);
    private static final SolicitudPrueba SOL_002 = new SolicitudPrueba("SOL-002", PACIENTE,
            "Mamografía", PrioridadSolicitud.URGENTE, EstadoSolicitud.CITADA);
    private static final SolicitudPrueba SOL_OTRO = new SolicitudPrueba("SOL-900", OTRO_PACIENTE,
            "TAC", PrioridadSolicitud.PREFERENTE, EstadoSolicitud.PENDIENTE);

    @Nested
    @DisplayName("SH y SC · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0} · {1}")
        @CsvFileSource(resources = "/cdu10/sh-eachuse.csv", numLinesToSkip = 1, encoding = "UTF-8")
        @DisplayName("SH · each use (apartado 6.1)")
        void eachUse(String id, String objetivo, String dni, String imagenes, String solicitudes,
                     String repositorio, String resultado, String numero, String ids, String estados) {
            comprobar(dni, imagenes, solicitudes, repositorio, resultado, numero, ids, estados);
        }
    }

    @Nested
    @DisplayName("SH y SC · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0} · {1} {2} {3} {4} → {5}")
        @CsvFileSource(resources = "/cdu10/sh-pairwise.csv", numLinesToSkip = 1, encoding = "UTF-8")
        @DisplayName("SH · pairwise generado con PICT (apartado 7.1)")
        void pairwise(String id, String dni, String imagenes, String solicitudes, String repositorio,
                      String resultado, String numero, String ids, String estados) {
            comprobar(dni, imagenes, solicitudes, repositorio, resultado, numero, ids, estados);
        }

        @Test
        @DisplayName("SC-PW-01 a 04 · Los dos repositorios son obligatorios")
        void constructor() {
            ImagenRepositorio imagenes = new ImagenRepositorioEnMemoria();
            SolicitudRepositorio solicitudes = new SolicitudRepositorioEnMemoria();

            assertEquals(List.of(), new ServicioHistorialPruebasImpl(imagenes, solicitudes)
                    .consultarPruebasHistoricas(PACIENTE));
            assertThrows(NullPointerException.class, () -> new ServicioHistorialPruebasImpl(null, solicitudes));
            assertThrows(NullPointerException.class, () -> new ServicioHistorialPruebasImpl(imagenes, null));
            assertThrows(NullPointerException.class, () -> new ServicioHistorialPruebasImpl(null, null));
        }
    }

    /** Prepara el escenario con los códigos del apartado 4.1 y aplica el oráculo del caso. */
    private void comprobar(String dni, String imagenes, String solicitudes, String repositorio,
                           String resultado, String numero, String ids, String estados) {
        Escenario e = new Escenario(imagenes, solicitudes, repositorio);
        ServicioHistorialPruebas servicio = new ServicioHistorialPruebasImpl(e.imagenes, e.solicitudes);
        List<Imagen> imagenesAntes = e.imagenes.memoria.buscarPorPaciente(PACIENTE);
        List<SolicitudPrueba> solicitudesAntes = e.solicitudes.memoria.buscarPorPaciente(PACIENTE);

        switch (resultado) {
            case "DI" -> {
                DniPacienteInvalidoException error = assertThrows(DniPacienteInvalidoException.class,
                        () -> servicio.consultarPruebasHistoricas(dni(dni)));
                assertEquals("El DNI del paciente es obligatorio.", error.getMessage());
            }
            case "ISE" -> assertThrows(IllegalStateException.class,
                    () -> servicio.consultarPruebasHistoricas(dni(dni)));
            default -> {
                List<PruebaHistorica> historial = servicio.consultarPruebasHistoricas(dni(dni));
                assertEquals(Integer.parseInt(numero), historial.size(), "número de pruebas");
                List<String> idsEsperados = ids == null ? List.of() : Arrays.asList(ids.split("\\|"));
                List<String> estadosEsperados =
                        estados == null ? List.of() : Arrays.asList(estados.split("\\|"));
                assertEquals(idsEsperados, historial.stream().map(PruebaHistorica::idPrueba).toList(),
                        "orden de las pruebas");
                assertEquals(estadosEsperados, historial.stream().map(PruebaHistorica::estado).toList());
                historial.forEach(ServicioHistorialPruebasImplCdU10Test::comprobarCampos);
                assertThrows(UnsupportedOperationException.class, () -> historial.add(null),
                        "la lista devuelta no se puede modificar");
            }
        }
        // PC1: la consulta no modifica los repositorios.
        assertEquals(imagenesAntes, e.imagenes.memoria.buscarPorPaciente(PACIENTE), "PC1 imágenes");
        assertEquals(solicitudesAntes, e.solicitudes.memoria.buscarPorPaciente(PACIENTE), "PC1 solicitudes");
    }

    /** Cada prueba lleva los datos de la imagen o de la solicitud de la que sale. */
    private static void comprobarCampos(PruebaHistorica p) {
        assertEquals(PACIENTE, p.dniPaciente(), "solo pruebas del paciente");
        Optional<Imagen> imagen = List.of(IMG_001, IMG_002, IMG_003).stream()
                .filter(i -> i.id().equals(p.idPrueba())).findFirst();
        if (imagen.isPresent()) {
            assertEquals(imagen.get().tipoPrueba(), p.tipoPrueba());
            assertEquals(imagen.get().idInforme(), p.idInforme());
            assertEquals(imagen.get().referenciaPacs(), p.referenciaPacs());
            assertEquals(imagen.get().fechaCreacion(), p.fecha());
        } else {
            SolicitudPrueba solicitud = List.of(SOL_001, SOL_002).stream()
                    .filter(s -> s.id().equals(p.idPrueba())).findFirst().orElseThrow();
            assertEquals(solicitud.tipoPrueba(), p.tipoPrueba());
            assertEquals("-", p.idInforme());
            assertEquals("-", p.referenciaPacs());
            assertNull(p.fecha());
        }
    }

    // ---------------------------------------------------------------- Auxiliares

    /** Traduce el código D del apartado 4.1 al DNI que se pasa al servicio. */
    private static String dni(String codigo) {
        return switch (codigo) {
            case "D1" -> PACIENTE;
            case "D2" -> " 12345678z ";
            case "D3" -> null;
            case "D4" -> "";
            case "D5" -> " ";
            case "D6" -> "\t";
            case "D7" -> "X1234567L";
            default -> throw new IllegalArgumentException(codigo);
        };
    }

    private static Imagen imagen(String id, String informe, String dni, String tipo,
                                 LocalDateTime fecha, String pacs) {
        return new Imagen(id, informe, dni, "MED-1", tipo, id + ".dcm", new byte[] {1, 2}, fecha, pacs);
    }

    /** Precondiciones del caso: las pruebas que hay y si los repositorios responden (I, S, R). */
    private static final class Escenario {

        private final ImagenesQuePuedenFallar imagenes = new ImagenesQuePuedenFallar();
        private final SolicitudesQuePuedenFallar solicitudes = new SolicitudesQuePuedenFallar();

        Escenario(String i, String s, String r) {
            imagenes.memoria.guardar(IMG_OTRO);
            switch (i) {
                case "I1" -> imagenes.memoria.guardar(IMG_001);
                case "I2" -> {
                    imagenes.memoria.guardar(IMG_001);
                    imagenes.memoria.guardar(IMG_002);
                }
                case "I3" -> imagenes.memoria.guardar(IMG_003);
                default -> {
                    // I0: ninguna imagen del paciente.
                }
            }
            solicitudes.memoria.guardar(SOL_OTRO);
            switch (s) {
                case "S1" -> solicitudes.memoria.guardar(SOL_001);
                case "S2" -> solicitudes.memoria.guardar(SOL_002);
                case "S3" -> {
                    solicitudes.memoria.guardar(SOL_001);
                    solicitudes.memoria.guardar(SOL_002);
                }
                default -> {
                    // S0: ninguna solicitud del paciente.
                }
            }
            imagenes.falla = "R2".equals(r);
            solicitudes.falla = "R3".equals(r);
        }
    }

    /** Repositorio de imágenes en memoria que puede fallar al buscar por paciente (R2). */
    private static final class ImagenesQuePuedenFallar implements ImagenRepositorio {

        private final ImagenRepositorioEnMemoria memoria = new ImagenRepositorioEnMemoria();
        private boolean falla;

        @Override
        public void guardar(Imagen imagen) {
            memoria.guardar(imagen);
        }

        @Override
        public Optional<Imagen> buscarPorId(String id) {
            return memoria.buscarPorId(id);
        }

        @Override
        public List<Imagen> buscarPorInforme(String idInforme) {
            return memoria.buscarPorInforme(idInforme);
        }

        @Override
        public List<Imagen> buscarPorPaciente(String dniPaciente) {
            if (falla) {
                throw new IllegalStateException("Base de datos de imágenes no disponible");
            }
            return memoria.buscarPorPaciente(dniPaciente);
        }

        @Override
        public int contar() {
            return memoria.contar();
        }
    }

    /** Repositorio de solicitudes en memoria que puede fallar al buscar por paciente (R3). */
    private static final class SolicitudesQuePuedenFallar implements SolicitudRepositorio {

        private final SolicitudRepositorioEnMemoria memoria = new SolicitudRepositorioEnMemoria();
        private boolean falla;

        @Override
        public List<SolicitudPrueba> buscarPorPaciente(String dniPaciente) {
            if (falla) {
                throw new IllegalStateException("Base de datos de solicitudes no disponible");
            }
            return memoria.buscarPorPaciente(dniPaciente);
        }

        @Override
        public Optional<SolicitudPrueba> buscarPorId(String id) {
            return memoria.buscarPorId(id);
        }

        @Override
        public List<SolicitudPrueba> buscarPorEstado(EstadoSolicitud estado) {
            return memoria.buscarPorEstado(estado);
        }

        @Override
        public void guardar(SolicitudPrueba solicitud) {
            memoria.guardar(solicitud);
        }

        @Override
        public int contar() {
            throw new UnsupportedOperationException();
        }

        @Override
        public java.util.Map<es.uclm.esi.iso2.radiodiagnostico.solicitud.PrioridadSolicitud, Integer>
                contarPorPrioridad() {
            throw new UnsupportedOperationException();
        }
    }
}
