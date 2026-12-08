package es.uclm.esi.iso2.radiodiagnostico.configuracion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * CdU33, unidades SH, SA, SM, SG y SK. Diseño: docs/testing/CdU33-diseno-pruebas.md.
 * Los casos de decisiones, de MC/DC y de pairwise que repiten entradas de each use se indican en el
 * nombre del caso que los implementa. Los ⚠ (anexo A) están en métodos aparte.
 */
@DisplayName("CdU33 · ServicioConfiguracionImpl")
class ServicioConfiguracionImplCdU33Test {

    @Nested
    @DisplayName("SH, SA, SM, SG y SK · Each use")
    class EachUse {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SH-EU-01 a SH-EU-25")
        @CsvSource(delimiter = '|', value = {
                "SH-EU-01 = SH-DC-01 = SH-MC-03 = SH-MC-06 = SH-MC-09 = SH-PW-01 | A1 C1 D1 R1 | OK",
                "SH-EU-02 = SH-PW-27 | A2 C3 D4 R1 | OK",
                "SH-EU-03 | A3 C1 D10 R1 | OK",
                "SH-EU-04 | A7 C3 D4 R1 | OK",
                "SH-EU-05 = SH-PW-81 | A1 C1 D11 R1 | OK",
                "SH-EU-06 | A1 C1 D7 R1 | OK",
                "SH-EU-07 | A1 C2 D1 R1 | OK",
                "SH-EU-08 = SH-DC-02 | A5 C1 D1 R1 | DI(horaApertura)",
                "SH-EU-09 = SH-DC-03 | A1 C6 D1 R1 | DI(horaCierre)",
                "SH-EU-10 = SH-DC-04 = SH-PW-65 | A1 C1 D9 R1 | DI(duracionMinutos)",
                "SH-EU-11 = SH-DC-05 | A1 C1 D2 R1 | DI(duracion)",
                "SH-EU-12 | A1 C1 D3 R1 | DI(duracion)",
                "SH-EU-13 | A1 C1 D5 R1 | DI(duracion)",
                "SH-EU-14 | A1 C1 D6 R1 | DI(duracion)",
                "SH-EU-15 = SH-PW-57 | A1 C1 D8 R1 | DI(duracion)",
                "SH-EU-16 = SH-PW-89 | A1 C1 D12 R1 | DI(duracion)",
                "SH-EU-17 = SH-DC-06 = SH-MC-01 = SH-MC-04 | A4 C1 D1 R1 | DI(minutos)",
                "SH-EU-18 = SH-MC-02 | A1 C7 D1 R1 | DI(minutos)",
                "SH-EU-19 = SH-DC-07 | A6 C1 D1 R1 | DI(orden)",
                "SH-EU-20 | A1 C4 D1 R1 | DI(orden)",
                "SH-EU-21 | A1 C5 D1 R1 | DI(orden)",
                "SH-EU-22 | A1 C8 D1 R1 | DI(orden)",
                "SH-EU-23 = SH-DC-08 = SH-MC-07 | A3 C1 D1 R1 | DI(tramos)",
                "SH-EU-24 = SH-MC-08 | A1 C3 D1 R1 | DI(tramos)",
                "SH-EU-25 | A1 C1 D1 R2 | ISE"})
        void cambiarHorarioEachUse(String id, String entradas, String esperado) {
            comprobarHorario(id, entradas, esperado);
        }

        @Test
        @DisplayName("SH-MC-05: apertura con nanosegundos (08:00:00.5)")
        void aperturaConNanosegundos() {
            CasoConfiguracion caso = new CasoConfiguracion("A1 C1 D1 R1");
            esperarDi("SH-MC-05", "minutos",
                    () -> caso.servicio.cambiarHorario(LocalTime.of(8, 0, 0, 500_000_000), LocalTime.of(20, 0), 30));
            assertEquals(Optional.empty(), caso.repositorio.horarioGuardado());
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SA-EU-01 a SA-EU-18")
        @CsvSource(delimiter = '|', value = {
                "SA-EU-01 = SA-DC-01 = SA-MC-03 = SA-PW-01 | N1 S1 R1 | OK",
                "SA-EU-02 = SA-PW-05 | N2 S2 R1 | OK",
                "SA-EU-03 | N3 S1 R1 | OK",
                "SA-EU-04 = SA-PW-10 | N4 S1 R1 | OK",
                "SA-EU-05 = SA-PW-40 | N14 S1 R1 | OK",
                "SA-EU-06 = SA-PW-43 | N15 S1 R1 | OK",
                "SA-EU-07 = SA-DC-03 = SA-PW-13 | N5 S1 R1 | DI(longitud)",
                "SA-EU-08 = SA-DC-02 = SA-MC-01 = SA-PW-16 | N6 S1 R1 | DI(nombre)",
                "SA-EU-09 = SA-PW-19 | N7 S1 R1 | DI(nombre)",
                "SA-EU-10 = SA-MC-02 = SA-PW-22 | N8 S1 R1 | DI(nombre)",
                "SA-EU-11 = SA-PW-25 | N9 S1 R1 | DI(nombre)",
                "SA-EU-12 = SA-DC-04 | N1 S3 R1 | DI(admiteSeguimiento)",
                "SA-EU-13 = SA-DC-05 = SA-PW-28 | N10 S1 R1 | DI(duplicado)",
                "SA-EU-14 = SA-PW-31 | N11 S1 R1 | DI(duplicado)",
                "SA-EU-15 = SA-PW-34 | N12 S1 R1 | DI(duplicado)",
                "SA-EU-17 | N1 S1 R2 | ISE",
                "SA-EU-18 | N1 S1 R3 | ISE"})
        void darDeAltaEachUse(String id, String entradas, String esperado) {
            comprobarAlta(id, entradas, esperado);
        }

        @Test
        @DisplayName("SA-EU-16 = SA-PW-37 · Posible fallo PX-1: «Ecografia» es un duplicado de «Ecografía»")
        void posibleFalloPx1Alta() {
            comprobarAlta("SA-EU-16", "N13 S1 R1", "DI(duplicado)");
        }

        @Test
        @DisplayName("SA-EU-19 = SA-PW-46 · Posible fallo PX-3: el alta rechaza los nombres con «/»")
        void posibleFalloPx3Alta() {
            comprobarAlta("SA-EU-19", "N16 S1 R1", "DI(barra)");
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SM-EU-01 a SM-EU-12")
        @CsvSource(delimiter = '|', value = {
                "SM-EU-01 = SM-DC-01 = SM-PW-01 | N1 D1 S1 E1 | OK(true,true)",
                "SM-EU-02 = SM-MC-02 | N2 D2 S2 E1 | OK(false,false)",
                "SM-EU-03 = SM-MC-01 | N1 D1 S2 E2 | OK(true,false)",
                "SM-EU-04 = SM-DC-04 | N3 D1 S1 E1 | TNE",
                "SM-EU-05 = SM-PW-13 | N4 D1 S1 E1 | DI(nombre)",
                "SM-EU-06 = SM-PW-17 | N5 D1 S1 E1 | DI(nombre)",
                "SM-EU-07 = SM-PW-21 | N6 D1 S1 E1 | DI(nombre)",
                "SM-EU-08 = SM-DC-02 | N1 D3 S1 E1 | DI(disponible)",
                "SM-EU-09 = SM-DC-03 | N1 D1 S3 E1 | DI(admiteSeguimiento)",
                "SM-EU-10 = SM-DC-05 = SM-MC-03 | N1 D2 S1 E2 | DI(ultimo)",
                "SM-EU-11 | N1 D1 S1 E3 | ISE",
                "SM-EU-12 | N1 D1 S1 E4 | ISE"})
        void modificarEachUse(String id, String entradas, String esperado) {
            comprobarCambio(id, entradas, esperado);
        }

        @Test
        @DisplayName("SM-EU-13 = SM-PW-25 · Posible fallo PX-1: «Ecografia» es el tipo «Ecografía»")
        void posibleFalloPx1Modificar() {
            comprobarCambio("SM-EU-13", "N7 D1 S1 E1", "OK(true,true)");
        }

        @Test
        @DisplayName("SG-EU-01 = SG-DC-01: horario sin configurar")
        void horarioSinConfigurar() {
            assertEquals(HorarioCitacion.POR_DEFECTO, new CasoConfiguracion("R1").servicio.horario());
        }

        @Test
        @DisplayName("SG-EU-02 = SG-DC-02: horario configurado")
        void horarioConfigurado() {
            CasoConfiguracion caso = new CasoConfiguracion("R1");
            HorarioCitacion nuevo = new HorarioCitacion(LocalTime.of(9, 0), LocalTime.of(14, 0), 60);
            caso.repositorio.guardarHorario(nuevo);

            assertEquals(nuevo, caso.servicio.horario());
        }

        @Test
        @DisplayName("SG-EU-03: restablecer el horario")
        void restablecer() {
            CasoConfiguracion caso = new CasoConfiguracion("R1");
            caso.servicio.cambiarHorario(LocalTime.of(9, 0), LocalTime.of(14, 0), 60);

            assertEquals(HorarioCitacion.POR_DEFECTO, caso.servicio.restablecerHorario());
            assertEquals(HorarioCitacion.POR_DEFECTO, caso.servicio.horario());
            assertEquals(Optional.empty(), caso.repositorio.horarioGuardado());
        }

        @Test
        @DisplayName("SG-EU-04: catálogo por defecto, en orden")
        void catalogo() {
            assertEquals(TipoPrueba.POR_DEFECTO, new CasoConfiguracion("R1").servicio.tiposPrueba());
        }

        @Test
        @DisplayName("SG-EU-05: falla la lectura del horario")
        void falloAlLeerHorario() {
            CasoConfiguracion caso = new CasoConfiguracion("R1");
            caso.repositorio.falloLeerHorario = true;

            assertThrows(IllegalStateException.class, caso.servicio::horario);
        }

        @Test
        @DisplayName("SG-EU-06: falla el borrado del horario")
        void falloAlBorrar() {
            CasoConfiguracion caso = new CasoConfiguracion("R1");
            caso.repositorio.falloBorrarHorario = true;

            assertThrows(IllegalStateException.class, caso.servicio::restablecerHorario);
        }

        @Test
        @DisplayName("SK-EU-01: constructor correcto")
        void constructorCorrecto() {
            assertNotNull(new ServicioConfiguracionImpl(new ParametrosRepositorioEnMemoria()));
        }

        @Test
        @DisplayName("SK-EU-02: el repositorio es obligatorio")
        void repositorioObligatorio() {
            assertThrows(NullPointerException.class, () -> new ServicioConfiguracionImpl(null));
        }
    }

    @Nested
    @DisplayName("SH, SA y SM · Pairwise")
    class Pairwise {

        @ParameterizedTest(name = "{0}")
        @DisplayName("SH-PW-01 a SH-PW-96 (sin los que repiten each use)")
        @CsvFileSource(resources = "/cdu33/sh-pairwise.csv", delimiter = '|')
        void cambiarHorarioPairwise(String id, String entradas, String esperado) {
            comprobarHorario(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SA-PW-01 a SA-PW-49 (sin los que repiten each use)")
        @CsvFileSource(resources = "/cdu33/sa-pairwise.csv", delimiter = '|')
        void darDeAltaPairwise(String id, String entradas, String esperado) {
            comprobarAlta(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("SM-PW-01 a SM-PW-28 (sin los que repiten each use ni los ⚠)")
        @CsvFileSource(resources = "/cdu33/sm-pairwise.csv", delimiter = '|')
        void modificarPairwise(String id, String entradas, String esperado) {
            comprobarCambio(id, entradas, esperado);
        }

        @ParameterizedTest(name = "{0}")
        @DisplayName("Posible fallo PX-1: «Ecografia» es el tipo «Ecografía»")
        @CsvFileSource(resources = "/cdu33/sm-pairwise-px1.csv", delimiter = '|')
        void posibleFalloPx1Pairwise(String id, String entradas, String esperado) {
            comprobarCambio(id, entradas, esperado);
        }
    }

    /** SH: resultado y postcondición (si no es OK, el horario vigente sigue siendo el por defecto). */
    private static void comprobarHorario(String id, String entradas, String esperado) {
        CasoConfiguracion caso = new CasoConfiguracion(entradas);
        Executable llamada = () -> caso.servicio.cambiarHorario(caso.apertura(), caso.cierre(), caso.duracion());
        String resultado = esperado.trim();

        if (resultado.equals("OK")) {
            HorarioCitacion nuevo = new HorarioCitacion(caso.apertura(), caso.cierre(), caso.duracion());
            assertEquals(nuevo, caso.servicio.cambiarHorario(caso.apertura(), caso.cierre(), caso.duracion()), id);
            assertEquals(Optional.of(nuevo), caso.repositorio.horarioGuardado(), id + ": queda guardado");
            assertEquals(nuevo, caso.servicio.horario(), id + ": es el vigente");
            return;
        }
        esperarFallo(id, resultado, llamada);
        assertEquals(Optional.empty(), caso.repositorio.horarioGuardado(), id + ": no se guarda nada");
        assertEquals(HorarioCitacion.POR_DEFECTO, caso.servicio.horario(), id + ": sigue el horario por defecto");
    }

    /** SA: resultado y postcondición (el tipo queda al final, disponible; si no es OK, el catálogo no cambia). */
    private static void comprobarAlta(String id, String entradas, String esperado) {
        CasoConfiguracion caso = new CasoConfiguracion(entradas);
        String resultado = esperado.trim();

        if (resultado.equals("OK")) {
            TipoPrueba nuevo = new TipoPrueba(caso.nombreAlta().trim(), caso.seguimiento(), true);
            assertEquals(nuevo, caso.servicio.darDeAltaTipoPrueba(caso.nombreAlta(), caso.seguimiento()), id);
            List<TipoPrueba> esperados = new ArrayList<>(caso.catalogoInicial);
            esperados.add(nuevo);
            assertEquals(esperados, caso.repositorio.catalogoGuardado(), id + ": queda al final del catálogo");
            return;
        }
        esperarFallo(id, resultado, () -> caso.servicio.darDeAltaTipoPrueba(caso.nombreAlta(), caso.seguimiento()));
        assertEquals(caso.catalogoInicial, caso.repositorio.catalogoGuardado(), id + ": el catálogo no cambia");
    }

    /** SM: resultado y postcondición (el tipo encontrado, con su nombre de alta; si no es OK, nada cambia). */
    private static void comprobarCambio(String id, String entradas, String esperado) {
        CasoConfiguracion caso = new CasoConfiguracion(entradas);
        String resultado = esperado.trim();

        if (resultado.startsWith("OK(")) {
            String[] marcas = resultado.substring(3, resultado.length() - 1).split(",");
            TipoPrueba modificado = new TipoPrueba(caso.nombreEncontrado(), Boolean.parseBoolean(marcas[1]),
                    Boolean.parseBoolean(marcas[0]));
            assertEquals(modificado, caso.servicio.modificarTipoPrueba(caso.nombreCambio(), caso.disponible(),
                    caso.seguimiento()), id);
            List<TipoPrueba> esperados = caso.catalogoInicial.stream()
                    .map(tipo -> tipo.nombre().equals(modificado.nombre()) ? modificado : tipo).toList();
            assertEquals(esperados, caso.repositorio.catalogoGuardado(), id + ": solo cambia ese tipo, en su sitio");
            return;
        }
        esperarFallo(id, resultado, () -> caso.servicio.modificarTipoPrueba(caso.nombreCambio(), caso.disponible(),
                caso.seguimiento()));
        assertEquals(caso.catalogoInicial, caso.repositorio.catalogoGuardado(), id + ": el catálogo no cambia");
    }

    private static void esperarFallo(String id, String resultado, Executable llamada) {
        if (resultado.startsWith("DI(")) {
            esperarDi(id, resultado.substring(3, resultado.length() - 1), llamada);
            return;
        }
        Class<? extends RuntimeException> tipo = switch (resultado) {
            case "TNE" -> TipoPruebaNoEncontradoException.class;
            case "ISE" -> IllegalStateException.class;
            default -> throw new IllegalArgumentException("Resultado desconocido: " + resultado);
        };
        assertThrows(tipo, llamada, id);
    }

    private static void esperarDi(String id, String codigo, Executable llamada) {
        DatosParametrosInvalidosException e = assertThrows(DatosParametrosInvalidosException.class, llamada, id);
        String fragmento = CasoConfiguracion.MENSAJE_DI.get(codigo);
        assertTrue(e.getMessage().contains(fragmento),
                () -> id + ": el mensaje «" + e.getMessage() + "» debe contener «" + fragmento + "»");
    }
}
