package es.uclm.esi.iso2.radiodiagnostico.informeoperativo;

import java.time.LocalDate;

/** CdU32 · Generar informes operativos: lo que el cliente pide al servidor. */
public interface ClienteInformesOperativos {

    /** Pide el informe entre dos fechas, ambas incluidas. */
    ResultadoInformeOperativo generar(LocalDate desde, LocalDate hasta);
}
