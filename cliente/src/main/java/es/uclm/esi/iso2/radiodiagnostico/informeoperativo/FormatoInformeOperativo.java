package es.uclm.esi.iso2.radiodiagnostico.informeoperativo;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Convierte el informe del CdU32 en el texto que se muestra en la ventana. Está separado de la vista para
 * poder probarlo sin JavaFX.
 */
public final class FormatoInformeOperativo {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    private FormatoInformeOperativo() {
    }

    public static String texto(InformeOperativo informe) {
        StringBuilder t = new StringBuilder();
        t.append("INFORME OPERATIVO del ").append(FECHA.format(informe.desde()))
                .append(" al ").append(FECHA.format(informe.hasta())).append("\n\n");

        t.append("1. OCUPACIÓN DE LAS AGENDAS\n");
        if (informe.agendas().isEmpty()) {
            t.append("   No hay agendas en el periodo.\n");
        } else {
            for (OcupacionAgenda agenda : informe.agendas()) {
                t.append("   ").append(FECHA.format(agenda.fecha())).append(" · sala ").append(agenda.sala())
                        .append(" · médico ").append(agenda.dniMedico()).append(" · ")
                        .append(HORA.format(agenda.horaInicio())).append("-").append(HORA.format(agenda.horaFin()))
                        .append(": ").append(agenda.ocupados()).append(" de ").append(agenda.huecos())
                        .append(" huecos (").append(porcentaje(agenda.porcentaje())).append(")\n");
            }
            t.append("   Total: ").append(informe.huecosOcupados()).append(" de ").append(informe.huecos())
                    .append(" huecos ocupados (").append(porcentaje(informe.porcentajeOcupacion())).append(")\n");
        }

        t.append("\n2. TIEMPOS DE ESPERA (de la solicitud a la cita)\n");
        TiempoEspera espera = informe.espera();
        if (espera.citas() == 0) {
            t.append("   No hay citas con la fecha de la solicitud conocida.\n");
        } else {
            t.append("   Citas: ").append(espera.citas())
                    .append(" · media: ").append(decimal(espera.mediaDias())).append(" días")
                    .append(" · mínimo: ").append(espera.minimoDias()).append(" días")
                    .append(" · máximo: ").append(espera.maximoDias()).append(" días\n");
        }
        if (espera.sinFecha() > 0) {
            t.append("   Sin fecha de solicitud (no cuentan): ").append(espera.sinFecha()).append("\n");
        }

        t.append("\n3. CANCELACIONES\n");
        t.append("   ").append(informe.cancelaciones()).append(" de ").append(informe.citas())
                .append(" citas canceladas (").append(porcentaje(informe.porcentajeCancelaciones())).append(")\n");
        for (MotivoCancelacion motivo : informe.motivos()) {
            t.append("   - ").append(motivo.motivo()).append(": ").append(motivo.veces()).append("\n");
        }
        return t.toString();
    }

    /** Un decimal con coma, como se escribe en España: 37,5 %. */
    static String porcentaje(double valor) {
        return decimal(valor) + " %";
    }

    static String decimal(double valor) {
        return String.format(Locale.forLanguageTag("es-ES"), "%.1f", valor);
    }
}
