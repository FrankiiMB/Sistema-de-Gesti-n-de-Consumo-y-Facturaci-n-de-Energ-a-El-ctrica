package dto;

import java.time.LocalDate;

public class SuministroMorosidadFila {
    public String numeroSuministro;
    public String titular;
    public String condicionCliente;
    public String direccion;
    public String numeroMedidor;
    public double lecturaActualMedidor;
    public String estadoSuministro; // ACTIVO, CON_DEUDA, CORTADO, BAJA_DEFINITIVA
    public double acumuladoDeudaVencida;

    public int cantidadRecibosPendientes;
    public int cantidadRecibosVencidos;
    public double totalCapitalPendiente;
    public double totalInteresMora;
    public double totalRecargoCorte;
    public double totalExigible;

    public String idOrdenCorte;
    public LocalDate fechaProgCorte;
    public String estadoOrdenCorte; // PROGRAMADA, EJECUTADA, ANULADA, VERIFICADA
    public String tipoCorte;        // TIPO_I_FUSIBLE, TIPO_II_CAJA_MEDICION, TIPO_III_ACOMETIDA
    public Double lecturaEjecucionCorte;
    public LocalDate fechaEjecucionCorte;

    public String idConvenio;
    public int cuotasTotales;
    public int cuotasPagadas;
    public double montoFinanciado;
    public double montoCuota;
    public boolean convenioVigente;

    public String idOrdenReconexion;
    public LocalDate fechaProgReconexion;
    public String estadoOrdenReconexion; // PROGRAMADA, EJECUTADA, ANULADA, VERIFICADA

    public String obtenerDiagnosticoFlujo() {
        if ("BAJA_DEFINITIVA".equalsIgnoreCase(estadoSuministro)) {
            return "BAJA DEFINITIVA POR MOROSIDAD IRRECUPERABLE";
        }
        if ("PROGRAMADA".equalsIgnoreCase(estadoOrdenReconexion)) {
            return "RECONEXIÓN PROGRAMADA (" + idOrdenReconexion + ") - PENDIENTE CAMPO";
        }
        if ("EJECUTADA".equalsIgnoreCase(estadoOrdenReconexion)) {
            return "RECONEXIÓN EJECUTADA - PENDIENTE INSPECCIÓN TÉCNICA";
        }
        if ("CORTADO".equalsIgnoreCase(estadoSuministro)) {
            if (convenioVigente) {
                return "CORTADO CON CONVENIO VIGENTE (" + idConvenio + ") - APTO RECONEXIÓN";
            }
            if (totalExigible <= 0.0) {
                return "CORTADO CON DEUDA REGULARIZADA - APTO RECONEXIÓN";
            }
            if ("EJECUTADA".equalsIgnoreCase(estadoOrdenCorte)) {
                return "CORTADO (" + tipoCorte + ") - PENDIENTE AUDITORÍA TÉCNICA";
            }
            return "SERVICIO CORTADO (" + tipoCorte + ") - DEUDA PENDIENTE S/ " + String.format("%.2f", totalExigible);
        }
        if ("PROGRAMADA".equalsIgnoreCase(estadoOrdenCorte)) {
            return "ORDEN DE CORTE PROGRAMADA (" + tipoCorte + ") - PENDIENTE EJECUCIÓN";
        }
        if (cantidadRecibosVencidos >= 2) {
            return "MOROSO CRÍTICO (" + cantidadRecibosVencidos + " RECIBOS VENCIDOS) - CANDIDATO A CORTE";
        }
        if (cantidadRecibosVencidos == 1) {
            return "EN SEGUIMIENTO (1 RECIBO VENCIDO - SIN CORTE)";
        }
        if (cantidadRecibosPendientes > 0) {
            return "CON RECIBO POR VENCER (" + cantidadRecibosPendientes + ")";
        }
        return "AL DÍA - SIN DEUDA VENCIDA";
    }
}