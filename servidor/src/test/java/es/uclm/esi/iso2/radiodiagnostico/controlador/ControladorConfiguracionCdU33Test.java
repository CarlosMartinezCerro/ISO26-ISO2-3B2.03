package es.uclm.esi.iso2.radiodiagnostico.controlador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.radiodiagnostico.configuracion.DatosHorario;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.DatosParametrosInvalidosException;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.DatosTipoPrueba;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.HorarioCitacion;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.ResultadoConfiguracion;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.ResultadoParametros;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.ServicioConfiguracion;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.TipoPrueba;
import es.uclm.esi.iso2.radiodiagnostico.configuracion.TipoPruebaNoEncontradoException;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * CdU33, unidades KQ, KH, KR, KA, KM y KK. Diseño: docs/testing/CdU33-diseno-pruebas.md (apartados 4.6 y 6.4).
 * El servicio es un doble que devuelve lo esperado o lanza la excepción indicada.
 */
@DisplayName("CdU33 · ControladorConfiguracion")
class ControladorConfiguracionCdU33Test {

    private static final HorarioCitacion HORARIO = new HorarioCitacion(LocalTime.of(9, 0), LocalTime.of(14, 0), 60);
    private static final DatosHorario DATOS_HORARIO = new DatosHorario(LocalTime.of(9, 0), LocalTime.of(14, 0), 60);

    private final ServicioFalso servicio = new ServicioFalso();
    private final ControladorConfiguracion controlador = new ControladorConfiguracion(servicio);

    @Test
    @DisplayName("KQ-EU-01: consulta")
    void consultar() {
        assertEquals(new ResultadoParametros(true, "Parámetros del sistema.", HORARIO, TipoPrueba.POR_DEFECTO),
                controlador.consultar());
    }

    @Test
    @DisplayName("KQ-EU-02: fallo de la base de datos")
    void consultarFallo() {
        servicio.fallo = new IllegalStateException("detalle interno");

        assertThrows(IllegalStateException.class, controlador::consultar);
    }

    @Test
    @DisplayName("KH-EU-01: cambio; el servicio recibe los datos sin cambios")
    void cambiarHorario() {
        assertEquals(new ResultadoConfiguracion(true, "Horario actualizado: 09:00-14:00, citas de 60 minutos."),
                controlador.cambiarHorario(DATOS_HORARIO));
        assertEquals(List.of(LocalTime.of(9, 0), LocalTime.of(14, 0), 60), servicio.recibidos);
    }

    @Test
    @DisplayName("KH-EU-02: rechazo")
    void cambiarHorarioRechazo() {
        servicio.fallo = new DatosParametrosInvalidosException("La hora de apertura debe ser anterior a la de cierre.");

        assertEquals(ResultadoConfiguracion.error("La hora de apertura debe ser anterior a la de cierre."),
                controlador.cambiarHorario(DATOS_HORARIO));
    }

    @Test
    @DisplayName("KH-EU-03: fallo de la base de datos")
    void cambiarHorarioFallo() {
        servicio.fallo = new IllegalStateException("detalle interno");

        assertThrows(IllegalStateException.class, () -> controlador.cambiarHorario(DATOS_HORARIO));
    }

    @Test
    @DisplayName("KR-EU-01: restablecer")
    void restablecer() {
        assertEquals(new ResultadoConfiguracion(true, "Horario restablecido: 08:00-20:00, citas de 30 minutos."),
                controlador.restablecerHorario());
    }

    @Test
    @DisplayName("KR-EU-02: fallo de la base de datos")
    void restablecerFallo() {
        servicio.fallo = new IllegalStateException("detalle interno");

        assertThrows(IllegalStateException.class, controlador::restablecerHorario);
    }

    @Test
    @DisplayName("KA-EU-01: alta")
    void alta() {
        assertEquals(new ResultadoConfiguracion(true, "Tipo de prueba Densitometría dado de alta."),
                controlador.darDeAltaTipoPrueba(new DatosTipoPrueba("Densitometría", true, null)));
        assertEquals(List.of("Densitometría", true), servicio.recibidos);
    }

    @Test
    @DisplayName("KA-EU-02: rechazo")
    void altaRechazo() {
        servicio.fallo = new DatosParametrosInvalidosException("Ya existe el tipo de prueba TAC.");

        assertEquals(ResultadoConfiguracion.error("Ya existe el tipo de prueba TAC."),
                controlador.darDeAltaTipoPrueba(new DatosTipoPrueba("TAC", true, null)));
    }

    @Test
    @DisplayName("KA-EU-03: fallo de la base de datos")
    void altaFallo() {
        servicio.fallo = new IllegalStateException("detalle interno");

        assertThrows(IllegalStateException.class,
                () -> controlador.darDeAltaTipoPrueba(new DatosTipoPrueba("Densitometría", true, null)));
    }

    @Test
    @DisplayName("KM-EU-01: cambio a disponible con seguimiento")
    void modificarDisponible() {
        assertEquals(new ResultadoConfiguracion(true, "Tipo de prueba TAC actualizado: disponible, admite seguimiento."),
                controlador.modificarTipoPrueba("TAC", new DatosTipoPrueba(null, true, true)));
        assertEquals(List.of("TAC", true, true), servicio.recibidos);
    }

    @Test
    @DisplayName("KM-EU-02: cambio a no disponible sin seguimiento")
    void modificarNoDisponible() {
        assertEquals(new ResultadoConfiguracion(true,
                        "Tipo de prueba TAC actualizado: no disponible, no admite seguimiento."),
                controlador.modificarTipoPrueba("TAC", new DatosTipoPrueba(null, false, false)));
    }

    @Test
    @DisplayName("KM-EU-03: rechazo")
    void modificarRechazo() {
        servicio.fallo = new DatosParametrosInvalidosException("Debe quedar al menos un tipo de prueba disponible.");

        assertEquals(ResultadoConfiguracion.error("Debe quedar al menos un tipo de prueba disponible."),
                controlador.modificarTipoPrueba("TAC", new DatosTipoPrueba(null, false, true)));
    }

    @Test
    @DisplayName("KM-EU-04: no existe")
    void modificarNoExiste() {
        servicio.fallo = new TipoPruebaNoEncontradoException("No existe el tipo de prueba Densitometría.");

        assertThrows(TipoPruebaNoEncontradoException.class,
                () -> controlador.modificarTipoPrueba("Densitometría", new DatosTipoPrueba(null, true, true)));
    }

    @Test
    @DisplayName("KM-EU-05: fallo de la base de datos")
    void modificarFallo() {
        servicio.fallo = new IllegalStateException("detalle interno");

        assertThrows(IllegalStateException.class,
                () -> controlador.modificarTipoPrueba("TAC", new DatosTipoPrueba(null, true, true)));
    }

    @Test
    @DisplayName("KK-EU-01: constructor correcto")
    void constructorCorrecto() {
        assertNotNull(new ControladorConfiguracion(new ServicioFalso()));
    }

    @Test
    @DisplayName("KK-EU-02: el servicio es obligatorio")
    void servicioObligatorio() {
        assertThrows(NullPointerException.class, () -> new ControladorConfiguracion(null));
    }

    /** Devuelve lo esperado, o lanza {@link #fallo} si no es null, y apunta lo que recibe. */
    private static final class ServicioFalso implements ServicioConfiguracion {
        RuntimeException fallo;
        final List<Object> recibidos = new ArrayList<>();

        private void quizaFallar() {
            if (fallo != null) {
                throw fallo;
            }
        }

        @Override
        public HorarioCitacion horario() {
            quizaFallar();
            return HORARIO;
        }

        @Override
        public List<TipoPrueba> tiposPrueba() {
            quizaFallar();
            return TipoPrueba.POR_DEFECTO;
        }

        @Override
        public HorarioCitacion cambiarHorario(LocalTime apertura, LocalTime cierre, Integer duracionMinutos) {
            recibidos.addAll(List.of(apertura, cierre, duracionMinutos));
            quizaFallar();
            return new HorarioCitacion(apertura, cierre, duracionMinutos);
        }

        @Override
        public HorarioCitacion restablecerHorario() {
            quizaFallar();
            return HorarioCitacion.POR_DEFECTO;
        }

        @Override
        public TipoPrueba darDeAltaTipoPrueba(String nombre, Boolean admiteSeguimiento) {
            recibidos.addAll(List.of(nombre, admiteSeguimiento));
            quizaFallar();
            return new TipoPrueba(nombre, admiteSeguimiento, true);
        }

        @Override
        public TipoPrueba modificarTipoPrueba(String nombre, Boolean disponible, Boolean admiteSeguimiento) {
            recibidos.addAll(List.of(nombre, disponible, admiteSeguimiento));
            quizaFallar();
            return new TipoPrueba(nombre, admiteSeguimiento, disponible);
        }
    }
}
