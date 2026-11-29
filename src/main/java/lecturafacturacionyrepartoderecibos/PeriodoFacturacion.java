package lecturafacturacionyrepartoderecibos;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class PeriodoFacturacion {

    private String idPeriodo;
    private LocalDate fechaInicio;
    private LocalDate fechaFin;
    private int diasPeriodo;
    private EstadoPeriodo estado;

    private final List<String> rutasGeneradas = new ArrayList<>();

    public PeriodoFacturacion() {
        this.estado = EstadoPeriodo.PROGRAMADO;
    }

    public PeriodoFacturacion(String idPeriodo, LocalDate fechaInicio, LocalDate fechaFin) {
        this();
        this.idPeriodo = idPeriodo;
        this.fechaInicio = fechaInicio;
        this.fechaFin = fechaFin;
        actualizarDiasPeriodo();
    }

    public void generarRutasYBloques() {
        rutasGeneradas.clear();
        rutasGeneradas.add("RUTA-01 | BLOQUE-A (Centro Chimbote)");
        rutasGeneradas.add("RUTA-02 | BLOQUE-B (Nuevo Chimbote)");

        if (estado == null) {
            estado = EstadoPeriodo.PROGRAMADO;
        }
    }

    private void actualizarDiasPeriodo() {
        if (fechaInicio == null || fechaFin == null || !fechaFin.isAfter(fechaInicio)) {
            diasPeriodo = 0;
            return;
        }
        diasPeriodo = (int) ChronoUnit.DAYS.between(fechaInicio, fechaFin);
    }

    public boolean esPeriodoValidoAproximado30Dias() {
        actualizarDiasPeriodo();
        return diasPeriodo >= 27 && diasPeriodo <= 33;
    }

    public String getIdPeriodo() {
        return idPeriodo;
    }

    public void setIdPeriodo(String idPeriodo) {
        this.idPeriodo = idPeriodo;
    }

    public LocalDate getFechaInicio() {
        return fechaInicio;
    }

    public void setFechaInicio(LocalDate fechaInicio) {
        this.fechaInicio = fechaInicio;
        actualizarDiasPeriodo();
    }

    public LocalDate getFechaFin() {
        return fechaFin;
    }

    public void setFechaFin(LocalDate fechaFin) {
        this.fechaFin = fechaFin;
        actualizarDiasPeriodo();
    }

    public int getDiasPeriodo() {
        return diasPeriodo;
    }

    public void setDiasPeriodo(int diasPeriodo) {
        this.diasPeriodo = diasPeriodo;
    }

    public EstadoPeriodo getEstado() {
        return estado;
    }

    public void setEstado(EstadoPeriodo estado) {
        this.estado = estado;
    }

    public List<String> getRutasGeneradas() {
        return Collections.unmodifiableList(rutasGeneradas);
    }
}