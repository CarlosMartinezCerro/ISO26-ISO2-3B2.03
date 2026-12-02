package es.uclm.esi.iso2.radiodiagnostico.informe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.sistemasexternos.HistorialClinico;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

class ServicioInformeImplCdU16Test {

    private HistorialFalso historial;
    private ServicioInformeImpl servicio;

    @BeforeEach
    void preparar() {
        historial = new HistorialFalso();
        servicio = new ServicioInformeImpl(historial);
    }

    @Nested
    @DisplayName("Each use")
    class EachUse {

        @Test
        @DisplayName("CI-E06: crea el informe delegando en el historial")
        void creaInformeDelegandoEnHistorial() {
            Informe entrada = informe("87654321B", "Radiologia", "Consulta", "Diagnostico",
                    LocalDate.of(2025, 3, 1));
            Informe archivado = entrada.conId(14);
            historial.informeArchivado = archivado;

            Informe resultado = servicio.crearInforme(entrada);

            assertSame(archivado, resultado);
            assertSame(entrada, historial.informeRecibido);
            assertEquals(1, historial.llamadasArchivar);
        }

        @Test
        @DisplayName("SA-E03: incorpora al informe los antecedentes del historial")
        void obtieneAntecedentesDelHistorial() {
            Informe entrada = informe("87654321B", "Radiologia", "Consulta", "Diagnostico",
                    LocalDate.of(2025, 3, 1));
            Informe actualizado = entrada.conAntecedentes("Antecedentes", "Historial");
            historial.informeConAntecedentes = actualizado;

            Informe resultado = servicio.obtenerAntecedentes(entrada);

            assertSame(actualizado, resultado);
            assertSame(entrada, historial.informeRecibido);
            assertEquals(1, historial.llamadasAntecedentes);
        }
    }

    @Nested
    @DisplayName("Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CI-PW: combina variables requeridas al crear")
        @CsvFileSource(resources = "/cdu16/servicio-crear-pairwise.csv",
                numLinesToSkip = 1, encoding = "UTF-8")
        void crearInformePairwise(String caso, String dni, String especialidad,
                String consulta, String diagnostico, String fecha, String archivado,
                String esperado) {
            Informe entrada = informe(
                    valor(dni, "87654321B"),
                    valor(especialidad, "Radiologia"),
                    valor(consulta, "Consulta"),
                    valor(diagnostico, "Diagnostico"),
                    "V".equals(fecha) ? LocalDate.of(2025, 3, 1) : null);
            if ("FALLA".equals(archivado)) {
                historial.falloArchivar =
                        new HistorialClinicoNoDisponibleException("caido");
            } else {
                historial.informeArchivado = entrada.conId(14);
            }

            comprobarSalidaCrear(entrada, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SA-PW: combina DNI, especialidad y respuesta externa")
        @CsvFileSource(resources = "/cdu16/servicio-antecedentes-pairwise.csv",
                numLinesToSkip = 1, encoding = "UTF-8")
        void obtenerAntecedentesPairwise(String caso, String dni, String especialidad,
                String respuestaHistorial, String esperado) {
            Informe entrada = informe(
                    valor(dni, "87654321B"),
                    valor(especialidad, "Radiologia"),
                    "Consulta",
                    "Diagnostico",
                    LocalDate.of(2025, 3, 1));
            if ("FALLA".equals(respuestaHistorial)) {
                historial.falloAntecedentes =
                        new HistorialClinicoNoDisponibleException("caido");
            } else {
                historial.informeConAntecedentes =
                        entrada.conAntecedentes("Antecedentes", "Historial");
            }

            if ("OK".equals(esperado)) {
                assertSame(historial.informeConAntecedentes,
                        servicio.obtenerAntecedentes(entrada));
                assertEquals(1, historial.llamadasAntecedentes);
            } else if ("DNI".equals(esperado)) {
                assertThrows(DniPacienteInvalidoException.class,
                        () -> servicio.obtenerAntecedentes(entrada));
                assertEquals(0, historial.llamadasAntecedentes);
            } else {
                assertThrows(DatosInformeInvalidosException.class,
                        () -> servicio.obtenerAntecedentes(entrada));
                assertEquals(0, historial.llamadasAntecedentes);
            }
        }
    }

    @Nested
    @DisplayName("Valores límite")
    class ValoresLimite {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CI-L: rechaza el límite inválido de cada campo obligatorio")
        @CsvFileSource(resources = "/cdu16/servicio-limites.csv",
                numLinesToSkip = 1, encoding = "UTF-8")
        void rechazaCampoObligatorioEnLimite(String caso, String campo, String valor,
                String esperado) {
            String dni = "87654321B";
            String especialidad = "Radiologia";
            String consulta = "Consulta";
            String diagnostico = "Diagnostico";
            LocalDate fecha = LocalDate.of(2025, 3, 1);
            String actual = "NULL".equals(valor) ? null : "EMPTY".equals(valor) ? "" : " ";

            switch (campo) {
                case "dni" -> dni = actual;
                case "especialidad" -> especialidad = actual;
                case "consulta" -> consulta = actual;
                case "diagnostico" -> diagnostico = actual;
                case "fecha" -> fecha = null;
                default -> throw new IllegalArgumentException("Campo desconocido: " + campo);
            }

            Informe entrada = informe(dni, especialidad, consulta, diagnostico, fecha);
            if ("DNI".equals(esperado)) {
                assertThrows(DniPacienteInvalidoException.class,
                        () -> servicio.crearInforme(entrada));
            } else {
                assertThrows(DatosInformeInvalidosException.class,
                        () -> servicio.crearInforme(entrada));
            }
            assertEquals(0, historial.llamadasArchivar);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SA-L: rechaza el límite inválido de DNI y especialidad")
        @CsvFileSource(resources = "/cdu16/servicio-antecedentes-limites.csv",
                numLinesToSkip = 1, encoding = "UTF-8")
        void rechazaAntecedenteEnLimite(String caso, String informePresente,
                String dni, String especialidad, String esperado) {
            Informe entrada = "NULL".equals(informePresente)
                    ? null
                    : informe(valorLimite(dni, "87654321B"),
                            valorLimite(especialidad, "Radiologia"),
                            "Consulta", "Diagnostico", LocalDate.of(2025, 3, 1));

            if ("DNI".equals(esperado)) {
                assertThrows(DniPacienteInvalidoException.class,
                        () -> servicio.obtenerAntecedentes(entrada));
            } else {
                assertThrows(DatosInformeInvalidosException.class,
                        () -> servicio.obtenerAntecedentes(entrada));
            }
            assertEquals(0, historial.llamadasAntecedentes);
        }
    }

    @Nested
    @DisplayName("Conjetura de errores")
    class ConjeturaErrores {

        @Test
        @DisplayName("CI-E01: informe nulo se rechaza antes de consultar el historial")
        void rechazaInformeNulo() {
            assertThrows(DatosInformeInvalidosException.class,
                    () -> servicio.crearInforme(null));
            assertEquals(0, historial.llamadasArchivar);
        }

        @Test
        @DisplayName("CI-E05: propaga el fallo al archivar")
        void propagaFalloAlArchivar() {
            HistorialClinicoNoDisponibleException esperado =
                    new HistorialClinicoNoDisponibleException("caido");
            historial.falloArchivar = esperado;

            HistorialClinicoNoDisponibleException resultado =
                    assertThrows(HistorialClinicoNoDisponibleException.class,
                            () -> servicio.crearInforme(informeValido()));

            assertSame(esperado, resultado);
            assertEquals(1, historial.llamadasArchivar);
        }

        @Test
        @DisplayName("SA-E01: propaga el fallo al obtener antecedentes")
        void propagaFalloAlObtenerAntecedentes() {
            HistorialClinicoNoDisponibleException esperado =
                    new HistorialClinicoNoDisponibleException("caido");
            historial.falloAntecedentes = esperado;

            HistorialClinicoNoDisponibleException resultado =
                    assertThrows(HistorialClinicoNoDisponibleException.class,
                            () -> servicio.obtenerAntecedentes(informeValido()));

            assertSame(esperado, resultado);
            assertEquals(1, historial.llamadasAntecedentes);
        }

        @Test
        @DisplayName("SA-E02: valida informe, DNI y especialidad antes de delegar")
        void validaAntecedentesAntesDeDelegar() {
            assertThrows(DatosInformeInvalidosException.class,
                    () -> servicio.obtenerAntecedentes(null));
            assertThrows(DniPacienteInvalidoException.class,
                    () -> servicio.obtenerAntecedentes(
                            informe(" ", "Radiologia", "Consulta", "Diagnostico",
                                    LocalDate.of(2025, 3, 1))));
            assertThrows(DatosInformeInvalidosException.class,
                    () -> servicio.obtenerAntecedentes(
                            informe("87654321B", " ", "Consulta", "Diagnostico",
                                    LocalDate.of(2025, 3, 1))));
            assertEquals(0, historial.llamadasAntecedentes);
        }

        @Test
        @DisplayName("Constructor rechaza el historial nulo")
        void rechazaHistorialNulo() {
            assertThrows(NullPointerException.class, () -> new ServicioInformeImpl(null));
        }
    }

    private void comprobarSalidaCrear(Informe entrada, String esperado) {
        switch (esperado) {
            case "OK" -> {
                assertSame(historial.informeArchivado, servicio.crearInforme(entrada));
                assertEquals(1, historial.llamadasArchivar);
            }
            case "DNI" -> {
                assertThrows(DniPacienteInvalidoException.class,
                        () -> servicio.crearInforme(entrada));
                assertEquals(0, historial.llamadasArchivar);
            }
            default -> {
                assertThrows(DatosInformeInvalidosException.class,
                        () -> servicio.crearInforme(entrada));
                assertEquals(0, historial.llamadasArchivar);
            }
        }
    }

    private static String valor(String validez, String valido) {
        return "V".equals(validez) ? valido : " ";
    }

    private static String valorLimite(String valor, String valido) {
        return switch (valor) {
            case "NULL" -> null;
            case "EMPTY" -> "";
            case "SPACE" -> " ";
            case "VALID" -> valido;
            default -> throw new IllegalArgumentException("Valor desconocido: " + valor);
        };
    }

    private static Informe informeValido() {
        return informe("87654321B", "Radiologia", "Consulta", "Diagnostico",
                LocalDate.of(2025, 3, 1));
    }

    private static Informe informe(String dni, String especialidad, String consulta,
            String diagnostico, LocalDate fecha) {
        return new Informe("12345678A", dni, especialidad, "Motivo", consulta,
                diagnostico, "", "", false, fecha, "");
    }

    private static final class HistorialFalso implements HistorialClinico {
        private Informe informeArchivado;
        private Informe informeConAntecedentes;
        private Informe informeRecibido;
        private RuntimeException falloArchivar;
        private RuntimeException falloAntecedentes;
        private int llamadasArchivar;
        private int llamadasAntecedentes;

        @Override
        public Informe archivar(Informe informe) {
            llamadasArchivar++;
            informeRecibido = informe;
            if (falloArchivar != null) {
                throw falloArchivar;
            }
            return informeArchivado;
        }

        @Override
        public Informe getAntecedentes(Informe informe) {
            llamadasAntecedentes++;
            informeRecibido = informe;
            if (falloAntecedentes != null) {
                throw falloAntecedentes;
            }
            return informeConAntecedentes;
        }

        @Override
        public List<InformeResumen> getInformes(String dniPaciente) {
            return List.of();
        }

        @Override
        public Informe getInforme(long idInforme) {
            return null;
        }
    }
}
