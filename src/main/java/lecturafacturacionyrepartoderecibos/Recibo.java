package lecturafacturacionyrepartoderecibos;

import aplication.GeneradorCodigo;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Locale;

public class Recibo {

    private String nroRecibo;
    private LocalDate fechaEmision;
    private LocalDate fechaVencimiento;
    private double consumoKwh;
    private double promedioConsumo6Meses;
    private String importesHistoricos2Meses;
    private double importeTotal;
    private EstadoRecibo estado;
    private double interesMoratorio;
    private double recargoCorte;

    public boolean esCargoFijo;

    private CalculoConsumo calculoConsumo;
    private String motivoBloqueo;

    public Recibo() {
        this.nroRecibo = GeneradorCodigo.generarSiguiente("recibos", "numero_recibo", "REC", 6);
        this.fechaEmision = LocalDate.now();
        this.fechaVencimiento = fechaEmision.plusDays(15);
        this.estado = EstadoRecibo.EMITIDO;
    }

    public void generarEstructuraRecibo(CalculoConsumo calculo) {
        if (calculo == null) {
            throw new IllegalArgumentException("Se requiere un cálculo de consumo para generar el recibo.");
        }

        this.calculoConsumo = calculo;

        if (!calculo.validar()) {
            bloquearPorObservacion("Inconsistencia detectada en la pre-facturación.");
            return;
        }

        this.importeTotal = calculo.calcularTotalFactura();
        this.consumoKwh = calculo.getConsumoNetoKwh();
        this.esCargoFijo = consumoKwh == 0.0;
        this.fechaEmision = LocalDate.now();
        this.fechaVencimiento = fechaEmision.plusDays(15);

        if (importesHistoricos2Meses == null || importesHistoricos2Meses.isBlank()) {
            importesHistoricos2Meses = "Mes -1: S/ 0.00 | Mes -2: S/ 0.00";
        }
        this.motivoBloqueo = null;
        this.estado = EstadoRecibo.EMITIDO;
    }

    public void bloquearPorObservacion(String motivo) {
        this.motivoBloqueo = (motivo != null && !motivo.isBlank())
                ? motivo
                : "Observación pendiente de revisión";
        this.estado = EstadoRecibo.ANULADO;
    }

    public boolean estaAptoParaReparto() {
        return estado != EstadoRecibo.ANULADO
                && importeTotal > 0
                && calculoConsumo != null
                && calculoConsumo.validar();
    }

    public String obtenerDetalleFactura() {
        double fose = calculoConsumo != null ? calculoConsumo.getDescuentoFose() : 0.0;
        double igv = calculoConsumo != null ? calculoConsumo.getIgv() : 0.0;

        return String.format(Locale.ROOT,
                "Recibo N° %s | Emisión: %s | Vencimiento: %s "
                + "| Consumo: %.2f kWh | Prom. 6M: %.2f kWh "
                + "| Hist. 2M: [%s] | FOSE: -S/ %.2f "
                + "| IGV (18%%): S/ %.2f | Total: S/ %.2f | Estado: %s",
                nroRecibo,
                fechaEmision,
                fechaVencimiento,
                consumoKwh,
                promedioConsumo6Meses,
                importesHistoricos2Meses,
                fose,
                igv,
                importeTotal,
                estado);
    }

    public double calcularInteresesYMoras() {
        if (fechaVencimiento == null || !LocalDate.now().isAfter(fechaVencimiento)) {
            this.interesMoratorio = 0.0;
            return 0.0;
        }

        long diasVencidos = ChronoUnit.DAYS.between(fechaVencimiento, LocalDate.now());
        double interesCompensatorio = importeTotal * 0.0005 * diasVencidos;
        double mora = diasVencidos >= 10 ? importeTotal * 0.15 : 0.0;

        this.interesMoratorio = Math.round((interesCompensatorio + mora) * 100.0) / 100.0;
        return this.interesMoratorio;
    }

    public void cambiarEstadoPago(String nuevoEstado) {
        if (nuevoEstado == null || nuevoEstado.isBlank()) {
            return;
        }

        Arrays.stream(EstadoRecibo.values())
                .filter(e -> e.name().equalsIgnoreCase(nuevoEstado.trim()))
                .findFirst()
                .ifPresent(e -> this.estado = e);
    }

    public String getNroRecibo() {
        return nroRecibo;
    }

    public void setNroRecibo(String nroRecibo) {
        this.nroRecibo = nroRecibo;
    }

    public LocalDate getFechaEmision() {
        return fechaEmision;
    }

    public LocalDate getFechaVencimiento() {
        return fechaVencimiento;
    }

    public void setFechaVencimiento(LocalDate fechaVencimiento) {
        this.fechaVencimiento = fechaVencimiento;
    }

    public double getConsumoKwh() {
        return consumoKwh;
    }

    public double getPromedioConsumo6Meses() {
        return promedioConsumo6Meses;
    }

    public void setPromedioConsumo6Meses(double promedioConsumo6Meses) {
        this.promedioConsumo6Meses = promedioConsumo6Meses;
    }

    public String getImportesHistoricos2Meses() {
        return importesHistoricos2Meses;
    }

    public void setImportesHistoricos2Meses(String importesHistoricos2Meses) {
        this.importesHistoricos2Meses = importesHistoricos2Meses;
    }

    public double getImporteTotal() {
        return importeTotal;
    }

    public EstadoRecibo getEstado() {
        return estado;
    }

    public double getInteresMoratorio() {
        return interesMoratorio;
    }

    public double getRecargoCorte() {
        return recargoCorte;
    }

    public void setRecargoCorte(double recargoCorte) {
        this.recargoCorte = recargoCorte;
    }

    public CalculoConsumo getCalculoConsumo() {
        return calculoConsumo;
    }

    public String getMotivoBloqueo() {
        return motivoBloqueo;
    }
}