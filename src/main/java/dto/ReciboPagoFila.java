package dto;

import java.time.LocalDate;

public class ReciboPagoFila {

    public String nroRecibo;
    public String numeroSuministro;
    public String titular;
    public String estadoSuministro;
    public LocalDate fechaEmision;
    public LocalDate fechaVencimiento;
    public long diasVencidos;
    public double importeCapital;
    public double interesMoratorio;
    public double recargoCorte;
    public double totalExigible;
    public String estadoRecibo; // EMITIDO, ENTREGADO, VENCIDO, PAGADO, ANULADO

    public Integer idPagoCar;
    public String entidadCar;
    public double montoPagadoCar;
    public boolean conciliado;
    public boolean reversado;

    public String obtenerEstadoRecaudacion() {
        boolean tuvoMoraOCorte = (interesMoratorio + recargoCorte) > 0.0;
        if ("PAGADO".equalsIgnoreCase(estadoRecibo)) {
            if (conciliado && !reversado && entidadCar != null) {
                return tuvoMoraOCorte
                        ? "PAGADO Y CONCILIADO - MORA REGULARIZADA (" + entidadCar + ")"
                        : "PAGADO EN FECHA Y CONCILIADO (" + entidadCar + ")";
            }
            return tuvoMoraOCorte
                    ? "PAGADO (MORA REGULARIZADA)"
                    : "PAGADO (EN FECHA / PUNTUAL)";
        }
        if (idPagoCar != null && !conciliado && !reversado) {
            return "REPORTADO POR CAR (" + entidadCar + ") - PENDIENTE CONCILIACIÓN";
        }
        if (reversado) {
            return "PAGO REVERSADO (CHEQUE SIN FONDOS) - DEUDA ACTIVA";
        }
        if (diasVencidos > 0) {
            return "VENCIDO (" + diasVencidos + " DÍAS) - EXIGIBLE S/ " + String.format("%.2f", totalExigible);
        }
        return "PENDIENTE DE PAGO (" + estadoRecibo + ")";
    }
}
