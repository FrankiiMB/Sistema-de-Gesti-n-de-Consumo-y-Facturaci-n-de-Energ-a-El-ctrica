package dto;

import java.time.LocalDate;

public class CicloLecturaFila {

    public String idLectura;
    public String idPeriodo;
    public String numeroSuministro;
    public String titular;
    public String direccion;
    public String tipoCliente;
    public boolean requiereCargoFirmado;
    public String medidorSistema;
    public String medidorLeido;
    public double lecturaAnterior;
    public double lecturaActual;
    public LocalDate fechaToma;
    public boolean esEstimada;
    public boolean esCorregida;
    public String justificacionEstimacion;

    public String idIncidencia;
    public String tipoIncidencia;
    public String descIncidencia;

    public Integer idCalculo;
    public double factorMedidor;
    public double consumoNetoKwh;
    public boolean esConsumoAnomalo;

    public String nroRecibo;
    public double cargoFijo;
    public double mantenimiento;
    public double alumbrado;
    public double descuentoFose;
    public double igv;
    public double importeTotal;
    public LocalDate fechaEmision;
    public LocalDate fechaVencimiento;
    public String estadoRecibo;
    public double promedio6Meses;
    public String historicos2Meses;

    public String idReparto;
    public String codigoContratistaReparto;
    public String rutaReparto;
    public String resultadoReparto;

    public String obtenerEstadoFlujo() {
        if ("PAGADO".equalsIgnoreCase(estadoRecibo)) {
            return "PAGADO";
        }
        if (nroRecibo != null) {
            if ("EXITOSO".equalsIgnoreCase(resultadoReparto) || "ENTREGADO".equalsIgnoreCase(resultadoReparto)) {
                return "ENTREGADO AL CLIENTE";
            }
            if (idReparto != null) {
                return "ASIGNADO A REPARTO (" + rutaReparto + ")";
            }
            return "RECIBO EMITIDO (" + estadoRecibo + ")";
        }
        if (idIncidencia != null) {
            return "INCIDENCIA (" + tipoIncidencia + ") - DEVOLUCIÓN A CAMPO/SUP.";
        }
        if (idCalculo != null) {
            if (esConsumoAnomalo) {
                return "CONSUMO ANÓMALO - REVISIÓN SUPERVISOR";
            }
            return esEstimada
                    ? "PRE-FACTURACIÓN (ESTIMADA) - LISTO PARA EMITIR"
                    : "PRE-FACTURACIÓN - LISTO PARA EMITIR";
        }
        return esCorregida
                ? "LECTURA CORREGIDA - PENDIENTE VERIFICACIÓN"
                : "LECTURA ENVIADA - PENDIENTE VERIFICACIÓN";
    }
}
