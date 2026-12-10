package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.lang.reflect.RecordComponent;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import es.uclm.esi.iso2.radiodiagnostico.informe.AlmacenInformesLocal;
import es.uclm.esi.iso2.radiodiagnostico.informe.AlmacenInformesLocalJson;
import es.uclm.esi.iso2.radiodiagnostico.informe.DatosCreacionInforme;
import es.uclm.esi.iso2.radiodiagnostico.informe.ErrorGuardadoLocalException;
import es.uclm.esi.iso2.radiodiagnostico.vista.VistaGuardarInformeLocal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU39, unidades CG, CD y CC y casos de integración IT. Diseño: docs/testing/CdU39-diseno-pruebas.md
 * (apartados 4.1, 6.1, 6.4 y 7). Las pruebas que tocan el disco usan {@code @TempDir}. Datos ficticios (RGPD).
 */
@DisplayName("CdU39 · ControladorGuardarInformeLocalImpl")
class ControladorGuardarInformeLocalImplCdU39Test {

    // Mensajes del diseño (tabla de códigos), escritos aquí para no usar las constantes del código como oráculo.
    private static final String FECHA_MAL = "La fecha no tiene un formato válido (dd/mm/aaaa).";
    private static final String FALTAN = "Faltan campos obligatorios: ";
    private static final String RUTA = "No se pudo guardar el informe: la ruta elegida no es válida.";
    private static final String GENERICO = "No se pudo guardar el informe.";
    private static final String GUARDADO = "Informe guardado en ";

    // Valores del apartado 4.1 (índice = número del código - 1).
    private static final LocalDate[] FECHA = {LocalDate.of(2026, 12, 10), LocalDate.of(2028, 2, 29), null, null, null, null};
    private static final String[] TEXTO_FECHA = {"10/12/2026", "29/02/2028", "", "  ", "10-12-2026", null};
    private static final String[] MEDICO = {"00000000T", " 00000000T ", "", "  ", null, "X"};
    private static final String[] PACIENTE = {"11111111H", " 11111111H ", "", "  ", null};
    private static final String[] ESPECIALIDAD = {"Traumatología", " Traumatología ", "", "  ", null};
    private static final String[] CONSULTA = {"Dolor de rodilla", " Dolor de rodilla ", "", "  ", null};
    private static final String[] DIAGNOSTICO = {"Esguince leve", " Esguince leve ", "", "  ", null};
    /** motivo, pruebas, tratamiento, anamnesis, antecedentes e historial. */
    private static final String[] OPCIONALES = {"Caída en la montaña", "Radiografía", "Reposo", "Sin alergias",
        "Ninguno", "Sin historial previo"};
    private static final Boolean[] ALTA = {false, true, null};
    private static final Map<String, String> NOMBRE_CAMPO = Map.of("M", "DNI del médico", "P", "DNI del paciente",
            "E", "especialidad", "A", "consulta actual", "G", "diagnóstico", "F", "fecha");
    private static final String MENSAJE_R2 =
            "No se pudo guardar el informe en T/informe.json: no hay permiso para escribir en esa ruta.";

    @TempDir
    Path carpeta;

    // ---------------------------------------------------------------- casos

    @Nested
    @DisplayName("CG · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CG-EU-01 a CG-EU-29")
        @CsvSource(delimiter = '|', value = {
                "CG-EU-01 = CG-PW-01 = CD-PW-01 = CG-DC-01..09 (false) = CG-MC-01 | F1 M1 P1 E1 A1 G1 O1 L1 D1 R1 | EXITO",
                "CG-EU-02 | F2 M2 P2 E2 A2 G2 O2 L2 D1 R1 | EXITO",
                "CG-EU-03 = CG-DC-03 (true) | F1 M6 P2 E1 A2 G1 O3 L3 D1 R1 | EXITO",
                "CG-EU-04 | F2 M2 P1 E2 A1 G2 O4 L1 D1 R1 | EXITO",
                "CG-EU-05 = CG-DC-05 (true) = CG-MC-03 | F3 M1 P1 E1 A1 G1 O1 L1 D1 R1 | FALTAN(F)",
                "CG-EU-06 | F4 M1 P1 E1 A1 G1 O1 L1 D1 R1 | FALTAN(F)",
                "CG-EU-07 = CG-DC-02 (true) = CG-MC-04 | F5 M1 P1 E1 A1 G1 O1 L1 D1 R1 | FECHA_MAL",
                "CG-EU-08 = CG-MC-02 | F6 M1 P1 E1 A1 G1 O1 L1 D1 R1 | FALTAN(F)",
                "CG-EU-09 = CG-DC-04 (M) = CG-DC-06 (true) | F1 M3 P1 E1 A1 G1 O1 L1 D1 R1 | FALTAN(M)",
                "CG-EU-10 | F1 M4 P1 E1 A1 G1 O1 L1 D1 R1 | FALTAN(M)",
                "CG-EU-11 | F1 M5 P1 E1 A1 G1 O1 L1 D1 R1 | FALTAN(M)",
                "CG-EU-12 = CG-DC-04 (P) | F1 M1 P3 E1 A1 G1 O1 L1 D1 R1 | FALTAN(P)",
                "CG-EU-13 | F1 M1 P4 E1 A1 G1 O1 L1 D1 R1 | FALTAN(P)",
                "CG-EU-14 | F1 M1 P5 E1 A1 G1 O1 L1 D1 R1 | FALTAN(P)",
                "CG-EU-15 = CG-DC-04 (E) | F1 M1 P1 E3 A1 G1 O1 L1 D1 R1 | FALTAN(E)",
                "CG-EU-16 | F1 M1 P1 E4 A1 G1 O1 L1 D1 R1 | FALTAN(E)",
                "CG-EU-17 | F1 M1 P1 E5 A1 G1 O1 L1 D1 R1 | FALTAN(E)",
                "CG-EU-18 = CG-DC-04 (A) | F1 M1 P1 E1 A3 G1 O1 L1 D1 R1 | FALTAN(A)",
                "CG-EU-19 | F1 M1 P1 E1 A4 G1 O1 L1 D1 R1 | FALTAN(A)",
                "CG-EU-20 | F1 M1 P1 E1 A5 G1 O1 L1 D1 R1 | FALTAN(A)",
                "CG-EU-21 = CG-DC-04 (G) | F1 M1 P1 E1 A1 G3 O1 L1 D1 R1 | FALTAN(G)",
                "CG-EU-22 | F1 M1 P1 E1 A1 G4 O1 L1 D1 R1 | FALTAN(G)",
                "CG-EU-23 | F1 M1 P1 E1 A1 G5 O1 L1 D1 R1 | FALTAN(G)",
                "CG-EU-24 = CD-PW-06 = CG-DC-08 (true) | F1 M1 P1 E1 A1 G1 O1 L1 D2 R1 | CANCELA",
                "CG-EU-25 = CD-PW-11 = CG-DC-07 (true) | F1 M1 P1 E1 A1 G1 O1 L1 D3 R1 | RUTA",
                "CG-EU-26 = CD-PW-02 = CG-DC-09 (true) = CG-DC-10 (false) = CG-MC-07 | F1 M1 P1 E1 A1 G1 O1 L1 D1 R2 | ERROR(almacén)",
                "CG-EU-27 = CD-PW-03 = CG-DC-10 (true) = CG-MC-05 | F1 M1 P1 E1 A1 G1 O1 L1 D1 R3 | ERROR(genérico)",
                "CG-EU-28 = CD-PW-04 = CG-MC-06 | F1 M1 P1 E1 A1 G1 O1 L1 D1 R4 | ERROR(genérico)",
                "CG-EU-29 = CD-PW-05 | F1 M1 P1 E1 A1 G1 O1 L1 D1 R5 | ISE"})
        void guardarEachUse(String id, String entradas, String esperado) {
            comprobar(id, Caso.de(entradas), esperado);
        }

        @Test
        @DisplayName("CG-EU-30 = CG-DC-01 (true) · la vista devuelve null")
        void vistaSinDatos() {
            VistaFalsa vista = new VistaFalsa(null, null, destinoD1(), false);
            AlmacenFalso almacen = new AlmacenFalso("R1", destinoD1());
            new ControladorGuardarInformeLocalImpl(vista, almacen).guardarInforme();
            assertEquals(List.of(FALTAN + "DNI del médico, DNI del paciente, especialidad, consulta actual, "
                    + "diagnóstico, fecha."), vista.errores, "CG-EU-30");
            assertEquals(0, vista.selectorAbierto, "CG-EU-30: no se abre el selector");
            assertEquals(0, almacen.llamadas, "CG-EU-30: no se llama al almacén");
        }
    }

    @Nested
    @DisplayName("CG, CD y CC · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("CG-PW (los que no repiten each use)")
        @CsvFileSource(resources = "/cdu39/cg-pairwise.csv", delimiter = '|')
        void guardarPairwise(String id, String entradas, String esperado) {
            comprobar(id, Caso.de(entradas), esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CD-PW-07 a 10 y 12 a 15 · datos válidos, destino × almacén")
        @CsvSource(delimiter = '|', value = {
                "CD-PW-07 | D2 R2 | CANCELA", "CD-PW-08 | D2 R3 | CANCELA", "CD-PW-09 | D2 R4 | CANCELA",
                "CD-PW-10 | D2 R5 | CANCELA", "CD-PW-12 | D3 R2 | RUTA", "CD-PW-13 | D3 R3 | RUTA",
                "CD-PW-14 | D3 R4 | RUTA", "CD-PW-15 | D3 R5 | RUTA"})
        void destinoPorAlmacen(String id, String entradas, String esperado) {
            comprobar(id, Caso.de("F1 M1 P1 E1 A1 G1 O1 L1 " + entradas), esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("CC-PW-01 a 04 (CC-EU-01 a 03 = CC-PW-01 a 03) · constructor")
        @CsvSource(delimiter = '|', value = {
                "CC-PW-01 | V | V | CREADO", "CC-PW-02 | V | N | NPE", "CC-PW-03 | N | V | NPE", "CC-PW-04 | N | N | NPE"})
        void constructor(String id, String vista, String almacen, String esperado) {
            VistaGuardarInformeLocal v = "V".equals(vista) ? new VistaFalsa(null, null, null, false) : null;
            AlmacenInformesLocal a = "V".equals(almacen) ? new AlmacenFalso("R1", destinoD1()) : null;
            if ("CREADO".equals(esperado)) {
                assertNotNull(new ControladorGuardarInformeLocalImpl(v, a), id);
            } else {
                assertThrows(NullPointerException.class, () -> new ControladorGuardarInformeLocalImpl(v, a), id);
            }
        }
    }

    @Nested
    @DisplayName("IT · Integración con el almacén real")
    class Integracion {

        private final ObjectMapper lector = new ObjectMapper().registerModule(new JavaTimeModule());

        @Test
        @DisplayName("IT-01 · guardar de verdad sin extensión")
        void guardarDeVerdad() throws IOException {
            Caso caso = Caso.de("F2 M2 P2 E2 A2 G2 O2 L2 D1 R1");
            VistaFalsa vista = caso.vista(carpeta.resolve("informe"), false);
            new ControladorGuardarInformeLocalImpl(vista, new AlmacenInformesLocalJson()).guardarInforme();
            Path fichero = carpeta.resolve("informe.json").toAbsolutePath().normalize();
            assertTrue(Files.isRegularFile(fichero), "IT-01: se crea informe.json");
            assertEquals(List.of(GUARDADO + fichero), vista.exitos, "IT-01");
            assertEquals(1, vista.limpiezas, "IT-01: se limpia");
            assertEquals(caso.normalizados(), lector.readValue(fichero.toFile(), DatosCreacionInforme.class), "IT-01");
        }

        @Test
        @DisplayName("IT-02 · se reemplaza un fichero que ya existe")
        void reemplazar() throws IOException {
            Path fichero = carpeta.resolve("informe.json");
            Files.writeString(fichero, "contenido anterior");
            Caso caso = Caso.de("F1 M1 P1 E1 A1 G1 O1 L1 D1 R1");
            VistaFalsa vista = caso.vista(fichero, false);
            new ControladorGuardarInformeLocalImpl(vista, new AlmacenInformesLocalJson()).guardarInforme();
            assertEquals(caso.normalizados(), lector.readValue(fichero.toFile(), DatosCreacionInforme.class), "IT-02");
            assertEquals(1, vista.exitos.size(), "IT-02");
        }

        @Test
        @DisplayName("IT-03 · la carpeta no existe")
        void carpetaQueNoExiste() {
            Path destino = carpeta.resolve("no-existe").resolve("informe.json");
            VistaFalsa vista = Caso.de("F1 M1 P1 E1 A1 G1 O1 L1 D1 R1").vista(destino, false);
            new ControladorGuardarInformeLocalImpl(vista, new AlmacenInformesLocalJson()).guardarInforme();
            assertEquals(1, vista.errores.size(), "IT-03: un error");
            String error = vista.errores.get(0);
            assertTrue(error.contains(destino.toAbsolutePath().normalize().toString()), "IT-03: con la ruta: " + error);
            assertTrue(error.endsWith("la carpeta no existe."), "IT-03: " + error);
            assertEquals(0, vista.limpiezas, "IT-03: no se limpia");
            assertFalse(Files.exists(carpeta.resolve("no-existe")), "IT-03: no se crea la carpeta");
        }

        @Test
        @DisplayName("IT-04 · el fichero es UTF-8 con la fecha aaaa-mm-dd y alta false")
        void bytesDelFichero() throws IOException {
            Path fichero = guardarComoIt01();
            byte[] bytes = Files.readAllBytes(fichero);
            String texto = new String(bytes, StandardCharsets.UTF_8);
            assertTrue(contiene(bytes, "Traumatología".getBytes(StandardCharsets.UTF_8)), "IT-04: tildes en UTF-8");
            assertTrue(texto.matches("(?s).*\"fecha\"\\s*:\\s*\"2028-02-29\".*"), "IT-04: fecha: " + texto);
            assertTrue(texto.matches("(?s).*\"alta\"\\s*:\\s*false.*"), "IT-04: alta: " + texto);
        }

        @Test
        @DisplayName("IT-05 · el fichero tiene exactamente los campos de DatosCreacionInforme")
        void mismosCampos() throws IOException {
            Path fichero = guardarComoIt01();
            JsonNode raiz = lector.readTree(fichero.toFile());
            Set<String> campos = new TreeSet<>();
            for (Iterator<String> it = raiz.fieldNames(); it.hasNext(); ) {
                campos.add(it.next());
            }
            Set<String> esperados = new TreeSet<>();
            for (RecordComponent c : DatosCreacionInforme.class.getRecordComponents()) {
                esperados.add(c.getName());
            }
            assertEquals(esperados, campos, "IT-05");
            ObjectMapper estricto = new ObjectMapper().registerModule(new JavaTimeModule())
                    .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
            assertNotNull(estricto.readValue(fichero.toFile(), DatosCreacionInforme.class), "IT-05");
        }

        private Path guardarComoIt01() {
            VistaFalsa vista = Caso.de("F2 M2 P2 E2 A2 G2 O2 L2 D1 R1").vista(carpeta.resolve("informe"), false);
            new ControladorGuardarInformeLocalImpl(vista, new AlmacenInformesLocalJson()).guardarInforme();
            return carpeta.resolve("informe.json");
        }
    }

    // ---------------------------------------------------------------- oráculo

    private void comprobar(String id, Caso caso, String esperado) {
        VistaFalsa vista = caso.vista(caso.d == 3 ? null : caso.d == 2 ? null : destinoD1(), caso.d == 3);
        AlmacenFalso almacen = new AlmacenFalso("R" + caso.r, destinoD1());
        ControladorGuardarInformeLocalImpl controlador = new ControladorGuardarInformeLocalImpl(vista, almacen);

        if ("ISE".equals(esperado)) {
            assertThrows(IllegalStateException.class, controlador::guardarInforme, id);
            assertEquals(0, vista.limpiezas, id + ": no se limpia");
            return;
        }
        controlador.guardarInforme();

        if ("EXITO".equals(esperado)) {
            assertEquals(List.of(), vista.errores, id + ": sin errores");
            assertEquals(List.of(GUARDADO + destinoD1()), vista.exitos, id);
            assertEquals(1, vista.limpiezas, id + ": se limpia");
            assertEquals(List.of("informe-local-" + caso.fecha() + ".json"), vista.nombresSugeridos, id + ": nombre sugerido");
            assertEquals(1, almacen.llamadas, id + ": se llama al almacén");
            assertEquals(destinoD1(), almacen.destino, id + ": destino");
            assertEquals(caso.normalizados(), almacen.datos, id + ": datos normalizados");
            return;
        }
        assertEquals(List.of(), vista.exitos, id + ": sin éxito");
        assertEquals(0, vista.limpiezas, id + ": no se limpia");

        if (esperado.startsWith("FALTAN(") || "FECHA_MAL".equals(esperado)) {
            String mensaje = "FECHA_MAL".equals(esperado) ? FECHA_MAL : faltan(esperado);
            assertEquals(List.of(mensaje), vista.errores, id);
            assertEquals(0, vista.selectorAbierto, id + ": no se abre el selector");
            assertEquals(0, almacen.llamadas, id + ": no se llama al almacén");
            return;
        }
        switch (esperado) {
            case "CANCELA" -> {
                assertEquals(List.of(), vista.errores, id + ": sin mensajes");
                assertEquals(1, vista.selectorAbierto, id + ": se abre el selector");
                assertEquals(0, almacen.llamadas, id + ": no se llama al almacén");
            }
            case "RUTA" -> {
                assertEquals(List.of(RUTA), vista.errores, id);
                assertEquals(0, almacen.llamadas, id + ": no se llama al almacén");
            }
            case "ERROR(almacén)" -> {
                assertEquals(List.of(MENSAJE_R2), vista.errores, id);
                assertEquals(1, almacen.llamadas, id);
            }
            case "ERROR(genérico)" -> {
                assertEquals(List.of(GENERICO), vista.errores, id);
                assertEquals(1, almacen.llamadas, id);
            }
            default -> throw new IllegalArgumentException("Resultado desconocido: " + esperado);
        }
    }

    private static String faltan(String esperado) {
        String codigos = esperado.substring("FALTAN(".length(), esperado.length() - 1);
        List<String> nombres = new ArrayList<>();
        for (String c : codigos.split(",")) {
            nombres.add(NOMBRE_CAMPO.get(c));
        }
        return FALTAN + String.join(", ", nombres) + ".";
    }

    private Path destinoD1() {
        return carpeta.resolve("informe.json");
    }

    private static boolean contiene(byte[] bytes, byte[] buscado) {
        for (int i = 0; i + buscado.length <= bytes.length; i++) {
            if (Arrays.equals(Arrays.copyOfRange(bytes, i, i + buscado.length), buscado)) {
                return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- traducción de los códigos

    /** Un caso del apartado 4.1: cada letra con el número de su valor. */
    private static final class Caso {
        private final Map<Character, Integer> v = new HashMap<>();
        private int d;
        private int r;

        static Caso de(String entradas) {
            Caso caso = new Caso();
            for (String codigo : entradas.trim().split("\\s+")) {
                caso.v.put(codigo.charAt(0), Integer.parseInt(codigo.substring(1)));
            }
            caso.d = caso.v.get('D');
            caso.r = caso.v.get('R');
            return caso;
        }

        private int i(char letra) {
            return v.get(letra) - 1;
        }

        LocalDate fecha() {
            return FECHA[i('F')];
        }

        private String opcional(int n) {
            return switch (v.get('O')) {
                case 1 -> OPCIONALES[n];
                case 2 -> "";
                case 3 -> null;
                default -> " " + OPCIONALES[n] + " ";
            };
        }

        /** Lo que devuelve la vista falsa. */
        DatosCreacionInforme datos() {
            return new DatosCreacionInforme(MEDICO[i('M')], PACIENTE[i('P')], ESPECIALIDAD[i('E')], opcional(0),
                    CONSULTA[i('A')], DIAGNOSTICO[i('G')], opcional(1), opcional(2), ALTA[i('L')], fecha(),
                    opcional(3), opcional(4), opcional(5));
        }

        /** Lo que debe recibir el almacén: textos recortados, null como "" y alta false (PX-5, SU-5). */
        DatosCreacionInforme normalizados() {
            DatosCreacionInforme d = datos();
            return new DatosCreacionInforme(n(d.dniMedico()), n(d.dniPaciente()), n(d.especialidad()),
                    n(d.motivoConsulta()), n(d.consultaActual()), n(d.diagnostico()), n(d.pruebas()),
                    n(d.tratamiento()), false, d.fecha(), n(d.anamnesis()), n(d.antecedentes()),
                    n(d.historialEspecialidad()));
        }

        private static String n(String texto) {
            return texto == null ? "" : texto.trim();
        }

        VistaFalsa vista(Path destino, boolean rutaNoValida) {
            return new VistaFalsa(datos(), TEXTO_FECHA[i('F')], destino, rutaNoValida);
        }
    }

    // ---------------------------------------------------------------- dobles

    private static final class VistaFalsa implements VistaGuardarInformeLocal {
        private final DatosCreacionInforme datos;
        private final String textoFecha;
        private final Path destino;
        private final boolean rutaNoValida;
        final List<String> errores = new ArrayList<>();
        final List<String> exitos = new ArrayList<>();
        final List<String> nombresSugeridos = new ArrayList<>();
        int selectorAbierto;
        int limpiezas;

        VistaFalsa(DatosCreacionInforme datos, String textoFecha, Path destino, boolean rutaNoValida) {
            this.datos = datos;
            this.textoFecha = textoFecha;
            this.destino = destino;
            this.rutaNoValida = rutaNoValida;
        }

        @Override
        public DatosCreacionInforme obtenerDatos() {
            return datos;
        }

        @Override
        public String obtenerTextoFecha() {
            return textoFecha;
        }

        @Override
        public Path elegirDestino(String nombreSugerido) {
            selectorAbierto++;
            nombresSugeridos.add(nombreSugerido);
            if (rutaNoValida) {
                throw new InvalidPathException("informe?.json", "carácter no válido");
            }
            return destino;
        }

        @Override
        public void mostrarExito(String mensaje) {
            exitos.add(mensaje);
        }

        @Override
        public void mostrarError(String mensaje) {
            errores.add(mensaje);
        }

        @Override
        public void limpiar() {
            limpiezas++;
        }
    }

    private static final class AlmacenFalso implements AlmacenInformesLocal {
        private final String respuesta;
        private final Path ruta;
        int llamadas;
        DatosCreacionInforme datos;
        Path destino;

        AlmacenFalso(String respuesta, Path ruta) {
            this.respuesta = respuesta;
            this.ruta = ruta;
        }

        @Override
        public Path guardar(DatosCreacionInforme datos, Path destino) {
            llamadas++;
            this.datos = datos;
            this.destino = destino;
            return switch (respuesta) {
                case "R1" -> ruta;
                case "R2" -> throw new ErrorGuardadoLocalException(MENSAJE_R2, null);
                case "R3" -> throw new ErrorGuardadoLocalException(null, null);
                case "R4" -> throw new ErrorGuardadoLocalException(" ", null);
                default -> throw new IllegalStateException("fallo no previsto");
            };
        }
    }
}
