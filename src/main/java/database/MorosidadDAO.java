package database;

import aplication.GeneradorCodigo;
import lecturafacturacionyrepartoderecibos.EstadoRecibo;
import lecturafacturacionyrepartoderecibos.Recibo;
import morosidadcorteyreconexion.*;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class MorosidadDAO {

    public static class EntidadRecaudadoraDTO {
        public String ruc;
        public String nombre;

        @Override
        public String toString() {
            return nombre + " (RUC: " + ruc + ")";
        }
    }

    public static class SuministroMorosidadFila {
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
                return "BAJA DEFINITIVA POR MOROSIDAD IRRECUPERABLE (RN-22)";
            }
            if ("PROGRAMADA".equalsIgnoreCase(estadoOrdenReconexion)) {
                return "RECONEXIÓN PROGRAMADA (" + idOrdenReconexion + ") - PENDIENTE CAMPO";
            }
            if ("EJECUTADA".equalsIgnoreCase(estadoOrdenReconexion)) {
                return "RECONEXIÓN EJECUTADA - PENDIENTE INSPECCIÓN TÉCNICA (HU-21)";
            }
            if ("CORTADO".equalsIgnoreCase(estadoSuministro)) {
                if (convenioVigente) {
                    return "CORTADO CON CONVENIO VIGENTE (" + idConvenio + ") - APTO RECONEXIÓN (RN-21)";
                }
                if (totalExigible <= 0.0) {
                    return "CORTADO CON DEUDA REGULARIZADA - APTO RECONEXIÓN (RN-21)";
                }
                if ("EJECUTADA".equalsIgnoreCase(estadoOrdenCorte)) {
                    return "CORTADO (" + tipoCorte + ") - PENDIENTE AUDITORÍA TÉCNICA (HU-17)";
                }
                return "SERVICIO CORTADO (" + tipoCorte + ") - DEUDA PENDIENTE S/ " + String.format("%.2f", totalExigible);
            }
            if ("PROGRAMADA".equalsIgnoreCase(estadoOrdenCorte)) {
                return "ORDEN DE CORTE PROGRAMADA (" + tipoCorte + ") - PENDIENTE EJECUCIÓN";
            }
            if (cantidadRecibosVencidos >= 2) {
                return "MOROSO CRÍTICO (" + cantidadRecibosVencidos + " RECIBOS VENCIDOS) - CANDIDATO A CORTE (HU-16)";
            }
            if (cantidadRecibosVencidos == 1) {
                return "EN SEGUIMIENTO (1 RECIBO VENCIDO - SIN CORTE, HU-15)";
            }
            if (cantidadRecibosPendientes > 0) {
                return "CON RECIBO POR VENCER (" + cantidadRecibosPendientes + ")";
            }
            return "AL DÍA - SIN DEUDA VENCIDA (RN-15)";
        }
    }

    public static class ReciboPagoFila {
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
                return "REPORTADO POR CAR (" + entidadCar + ") - PENDIENTE CONCILIACIÓN (HU-19)";
            }
            if (reversado) {
                return "PAGO REVERSADO (CHEQUE SIN FONDOS) - DEUDA ACTIVA (HU-19)";
            }
            if (diasVencidos > 0) {
                return "VENCIDO (" + diasVencidos + " DÍAS) - EXIGIBLE S/ " + String.format("%.2f", totalExigible);
            }
            return "PENDIENTE DE PAGO (" + estadoRecibo + ")";
        }
    }

    // 0. Asegurar entidades recaudadoras iniciales (CAR) si la tabla está vacía
    public List<EntidadRecaudadoraDTO> listarEntidadesRecaudadoras() {
        List<EntidadRecaudadoraDTO> lista = new ArrayList<>();
        try (Connection con = ConexionDB.getInstancia().getConexion()) {
            try (PreparedStatement psCount = con.prepareStatement("SELECT COUNT(*) FROM entidades_recaudadoras");
                 ResultSet rsC = psCount.executeQuery()) {
                if (rsC.next() && rsC.getInt(1) == 0) {
                    try (PreparedStatement psIns = con.prepareStatement(
                            "INSERT INTO entidades_recaudadoras (ruc, nombre) VALUES (?, ?)")) {
                        psIns.setString(1, "20100047218");
                        psIns.setString(2, "Banco de Crédito del Perú (BCP)");
                        psIns.executeUpdate();

                        psIns.setString(1, "20100053455");
                        psIns.setString(2, "Banco BBVA Perú");
                        psIns.executeUpdate();

                        psIns.setString(1, "20101267467");
                        psIns.setString(2, "Caja Municipal Trujillo - CAR Chimbote");
                        psIns.executeUpdate();
                    }
                }
            }

            try (PreparedStatement ps = con.prepareStatement("SELECT ruc, nombre FROM entidades_recaudadoras ORDER BY nombre");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    EntidadRecaudadoraDTO dto = new EntidadRecaudadoraDTO();
                    dto.ruc = rs.getString("ruc");
                    dto.nombre = rs.getString("nombre");
                    lista.add(dto);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }

    // 1. Recalcular intereses moratorios (RN-18 / HU-15), estados de recibos vencidos y cerrar convenios sin deuda
    public void sincronizarCarteraMorosidad() {
        String sqlRecibos = "SELECT nro_recibo, numero_suministro, fecha_vencimiento, importe_total, recargo_corte, estado "
                          + "FROM recibos WHERE estado NOT IN ('PAGADO', 'ANULADO')";
        String sqlUpdRec = "UPDATE recibos SET interes_moratorio = ?, estado = ? WHERE nro_recibo = ?";
        String sqlUpdSum = "UPDATE s SET "
                         + "acumulado_deuda_vencida = COALESCE((SELECT SUM(r.importe_total + r.interes_moratorio + r.recargo_corte) "
                         + "    FROM recibos r WHERE r.numero_suministro = s.numero_suministro "
                         + "    AND r.estado = 'VENCIDO'), 0), "
                         + "estado_suministro = CASE "
                         + "    WHEN s.estado_suministro IN ('CORTADO', 'BAJA_DEFINITIVA') THEN s.estado_suministro "
                         + "    WHEN EXISTS (SELECT 1 FROM recibos r2 WHERE r2.numero_suministro = s.numero_suministro AND r2.estado = 'VENCIDO') THEN 'CON_DEUDA' "
                         + "    ELSE 'ACTIVO' END "
                         + "FROM suministros s";
        String sqlCerrarConvSinDeuda = "UPDATE cp SET vigente = 0 "
                                     + "FROM convenios_pago cp "
                                     + "WHERE cp.vigente = 1 "
                                     + "AND NOT EXISTS (SELECT 1 FROM recibos r "
                                     + "    WHERE r.numero_suministro = cp.numero_suministro "
                                     + "    AND r.estado NOT IN ('PAGADO', 'ANULADO'))";

        try (Connection con = ConexionDB.getInstancia().getConexion()) {
            try (PreparedStatement ps = con.prepareStatement(sqlRecibos);
                 ResultSet rs = ps.executeQuery();
                 PreparedStatement psUpd = con.prepareStatement(sqlUpdRec)) {
                while (rs.next()) {
                    String nro = rs.getString("nro_recibo");
                    LocalDate fVenc = rs.getDate("fecha_vencimiento").toLocalDate();
                    double imp = rs.getDouble("importe_total");
                    String estActual = rs.getString("estado");

                    double interes = calcularInteresMoraDominio(imp, fVenc);
                    String nuevoEstado = LocalDate.now().isAfter(fVenc) ? EstadoRecibo.VENCIDO.name() : estActual;

                    psUpd.setDouble(1, interes);
                    psUpd.setString(2, nuevoEstado);
                    psUpd.setString(3, nro);
                    psUpd.addBatch();
                }
                psUpd.executeBatch();
            }
            try (PreparedStatement psSum = con.prepareStatement(sqlUpdSum)) {
                psSum.executeUpdate();
            }
            try (PreparedStatement psConv = con.prepareStatement(sqlCerrarConvSinDeuda)) {
                psConv.executeUpdate();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private double calcularInteresMoraDominio(double importeTotal, LocalDate fechaVencimiento) {
        if (fechaVencimiento == null || !LocalDate.now().isAfter(fechaVencimiento)) {
            return 0.0;
        }
        long diasVencidos = java.time.temporal.ChronoUnit.DAYS.between(fechaVencimiento, LocalDate.now());
        double interesCompensatorio = importeTotal * 0.0005 * diasVencidos;
        double mora = diasVencidos >= 10 ? importeTotal * 0.15 : 0.0;
        return Math.round((interesCompensatorio + mora) * 100.0) / 100.0;
    }

    // 2. Listar cartera: si es cliente (idClienteTitular != null) muestra TODOS sus suministros;
    //    si es trabajador (idClienteTitular == null) muestra SOLO cuentas dentro del proceso de morosidad/corte/reconexión
    public List<SuministroMorosidadFila> listarCarteraMorosidad(Integer idClienteTitular) {
        sincronizarCarteraMorosidad();
        List<SuministroMorosidadFila> lista = new ArrayList<>();

        StringBuilder sb = new StringBuilder(
                "SELECT s.numero_suministro, "
                + "LTRIM(RTRIM(CONCAT(per.nombres, ' ', ISNULL(per.apellidos, '')))) AS titular, "
                + "cl.tipo_cliente AS condicion_cliente, pr.direccion, s.numero_medidor, "
                + "COALESCE((SELECT TOP 1 lm.valor_registrado FROM lecturas_medidor lm "
                + "          WHERE lm.numero_suministro = s.numero_suministro "
                + "          ORDER BY lm.fecha_toma DESC, lm.id_lectura DESC), m.lectura_actual) AS lectura_medidor, "
                + "s.estado_suministro, s.acumulado_deuda_vencida, "
                + "(SELECT COUNT(*) FROM recibos r WHERE r.numero_suministro = s.numero_suministro AND r.estado NOT IN ('PAGADO', 'ANULADO')) AS cant_pendientes, "
                + "(SELECT COUNT(*) FROM recibos r WHERE r.numero_suministro = s.numero_suministro AND r.estado = 'VENCIDO') AS cant_vencidos, "
                + "COALESCE((SELECT SUM(r.importe_total) FROM recibos r WHERE r.numero_suministro = s.numero_suministro AND r.estado NOT IN ('PAGADO', 'ANULADO')), 0) AS sum_capital, "
                + "COALESCE((SELECT SUM(r.interes_moratorio) FROM recibos r WHERE r.numero_suministro = s.numero_suministro AND r.estado NOT IN ('PAGADO', 'ANULADO')), 0) AS sum_mora, "
                + "COALESCE((SELECT SUM(r.recargo_corte) FROM recibos r WHERE r.numero_suministro = s.numero_suministro AND r.estado NOT IN ('PAGADO', 'ANULADO')), 0) AS sum_recargo, "
                + "oc.id_orden AS id_corte, oc.fecha_programada AS f_prog_corte, oc.estado AS est_corte, "
                + "oc.tipo_corte, oc.lectura_ejecucion AS lec_corte, oc.fecha_ejecucion AS f_ejec_corte, "
                + "cp.id_convenio, cp.cuotas_totales, cp.cuotas_pagadas, cp.monto_financiado, cp.monto_cuota, cp.vigente AS conv_vigente, "
                + "orx.id_orden AS id_reconexion, orx.fecha_programada AS f_prog_reconexion, orx.estado AS est_reconexion "
                + "FROM suministros s "
                + "JOIN clientes cl ON cl.id_persona = s.id_cliente_titular "
                + "JOIN personas per ON per.id_persona = cl.id_persona "
                + "JOIN predios pr ON pr.codigo_predio = s.codigo_predio "
                + "JOIN medidores m ON m.numero_medidor = s.numero_medidor "
                + "OUTER APPLY (SELECT TOP 1 * FROM ordenes_corte oc2 WHERE oc2.numero_suministro = s.numero_suministro ORDER BY oc2.fecha_programada DESC, oc2.id_orden DESC) oc "
                + "OUTER APPLY (SELECT TOP 1 * FROM convenios_pago cp2 WHERE cp2.numero_suministro = s.numero_suministro ORDER BY cp2.vigente DESC, cp2.id_convenio DESC) cp "
                + "OUTER APPLY (SELECT TOP 1 * FROM ordenes_reconexion orx2 WHERE orx2.numero_suministro = s.numero_suministro ORDER BY orx2.fecha_programada DESC, orx2.id_orden DESC) orx ");

        if (idClienteTitular != null) {
            sb.append("WHERE s.id_cliente_titular = ? ");
        } else {
            sb.append("WHERE (s.estado_suministro <> 'ACTIVO' "
                    + "OR EXISTS (SELECT 1 FROM recibos r WHERE r.numero_suministro = s.numero_suministro AND r.estado = 'VENCIDO') "
                    + "OR EXISTS (SELECT 1 FROM ordenes_corte oc3 WHERE oc3.numero_suministro = s.numero_suministro AND oc3.estado IN ('PROGRAMADA','EJECUTADA')) "
                    + "OR EXISTS (SELECT 1 FROM convenios_pago cp3 WHERE cp3.numero_suministro = s.numero_suministro AND cp3.vigente = 1) "
                    + "OR EXISTS (SELECT 1 FROM ordenes_reconexion orx3 WHERE orx3.numero_suministro = s.numero_suministro AND orx3.estado IN ('PROGRAMADA','EJECUTADA'))) ");
        }
        sb.append("ORDER BY cant_vencidos DESC, s.acumulado_deuda_vencida DESC, s.numero_suministro ASC");

        try (Connection con = ConexionDB.getInstancia().getConexion();
             PreparedStatement ps = con.prepareStatement(sb.toString())) {
            if (idClienteTitular != null) {
                ps.setInt(1, idClienteTitular);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    SuministroMorosidadFila f = new SuministroMorosidadFila();
                    f.numeroSuministro = rs.getString("numero_suministro");
                    f.titular = rs.getString("titular");
                    f.condicionCliente = rs.getString("condicion_cliente");
                    f.direccion = rs.getString("direccion");
                    f.numeroMedidor = rs.getString("numero_medidor");
                    f.lecturaActualMedidor = rs.getDouble("lectura_medidor");
                    f.estadoSuministro = rs.getString("estado_suministro");
                    f.acumuladoDeudaVencida = rs.getDouble("acumulado_deuda_vencida");

                    f.cantidadRecibosPendientes = rs.getInt("cant_pendientes");
                    f.cantidadRecibosVencidos = rs.getInt("cant_vencidos");
                    f.totalCapitalPendiente = rs.getDouble("sum_capital");
                    f.totalInteresMora = rs.getDouble("sum_mora");
                    f.totalRecargoCorte = rs.getDouble("sum_recargo");
                    f.totalExigible = Math.round((f.totalCapitalPendiente + f.totalInteresMora + f.totalRecargoCorte) * 100.0) / 100.0;

                    f.idOrdenCorte = rs.getString("id_corte");
                    java.sql.Date fpc = rs.getDate("f_prog_corte");
                    f.fechaProgCorte = fpc != null ? fpc.toLocalDate() : null;
                    f.estadoOrdenCorte = rs.getString("est_corte");
                    f.tipoCorte = rs.getString("tipo_corte");
                    double lecC = rs.getDouble("lec_corte");
                    f.lecturaEjecucionCorte = rs.wasNull() ? null : lecC;
                    java.sql.Date fec = rs.getDate("f_ejec_corte");
                    f.fechaEjecucionCorte = fec != null ? fec.toLocalDate() : null;

                    f.idConvenio = rs.getString("id_convenio");
                    f.cuotasTotales = rs.getInt("cuotas_totales");
                    f.cuotasPagadas = rs.getInt("cuotas_pagadas");
                    f.montoFinanciado = rs.getDouble("monto_financiado");
                    f.montoCuota = rs.getDouble("monto_cuota");
                    f.convenioVigente = rs.getBoolean("conv_vigente");

                    f.idOrdenReconexion = rs.getString("id_reconexion");
                    java.sql.Date fpr = rs.getDate("f_prog_reconexion");
                    f.fechaProgReconexion = fpr != null ? fpr.toLocalDate() : null;
                    f.estadoOrdenReconexion = rs.getString("est_reconexion");

                    lista.add(f);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }

    // 3. Listar recibos: si es cliente (idClienteTitular != null) muestra los de todos sus suministros;
    //    si es trabajador muestra SOLO pendientes, vencidos o pendientes de conciliar
    public List<ReciboPagoFila> listarRecibosYRecaudacion(Integer idClienteTitular, boolean sincronizar) {
        if (sincronizar) {
            sincronizarCarteraMorosidad();
        }
        List<ReciboPagoFila> lista = new ArrayList<>();

        StringBuilder sb = new StringBuilder(
                "SELECT r.nro_recibo, r.numero_suministro, "
                + "LTRIM(RTRIM(CONCAT(per.nombres, ' ', ISNULL(per.apellidos, '')))) AS titular, "
                + "s.estado_suministro, r.fecha_emision, r.fecha_vencimiento, "
                + "r.importe_total, r.interes_moratorio, r.recargo_corte, r.estado AS estado_recibo, "
                + "pr.id_pago, er.nombre AS nombre_car, pr.monto_pagado, pr.conciliado, pr.reversado "
                + "FROM recibos r "
                + "JOIN suministros s ON s.numero_suministro = r.numero_suministro "
                + "JOIN clientes cl ON cl.id_persona = s.id_cliente_titular "
                + "JOIN personas per ON per.id_persona = cl.id_persona "
                + "OUTER APPLY (SELECT TOP 1 * FROM pagos_recaudacion pr2 WHERE pr2.nro_recibo = r.nro_recibo ORDER BY pr2.id_pago DESC) pr "
                + "LEFT JOIN entidades_recaudadoras er ON er.ruc = pr.ruc_entidad ");

        if (idClienteTitular != null) {
            sb.append("WHERE s.id_cliente_titular = ? ");
        } else {
            sb.append("WHERE (r.estado NOT IN ('PAGADO', 'ANULADO') OR (pr.id_pago IS NOT NULL AND pr.conciliado = 0 AND pr.reversado = 0)) ");
        }
        sb.append("ORDER BY r.fecha_vencimiento ASC, r.nro_recibo DESC");

        try (Connection con = ConexionDB.getInstancia().getConexion();
             PreparedStatement ps = con.prepareStatement(sb.toString())) {
            if (idClienteTitular != null) {
                ps.setInt(1, idClienteTitular);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ReciboPagoFila f = new ReciboPagoFila();
                    f.nroRecibo = rs.getString("nro_recibo");
                    f.numeroSuministro = rs.getString("numero_suministro");
                    f.titular = rs.getString("titular");
                    f.estadoSuministro = rs.getString("estado_suministro");
                    f.fechaEmision = rs.getDate("fecha_emision").toLocalDate();
                    f.fechaVencimiento = rs.getDate("fecha_vencimiento").toLocalDate();
                    f.diasVencidos = LocalDate.now().isAfter(f.fechaVencimiento)
                            ? java.time.temporal.ChronoUnit.DAYS.between(f.fechaVencimiento, LocalDate.now())
                            : 0;
                    f.importeCapital = rs.getDouble("importe_total");
                    f.interesMoratorio = rs.getDouble("interes_moratorio");
                    f.recargoCorte = rs.getDouble("recargo_corte");
                    f.totalExigible = Math.round((f.importeCapital + f.interesMoratorio + f.recargoCorte) * 100.0) / 100.0;
                    f.estadoRecibo = rs.getString("estado_recibo");

                    int idP = rs.getInt("id_pago");
                    f.idPagoCar = rs.wasNull() ? null : idP;
                    f.entidadCar = rs.getString("nombre_car");
                    f.montoPagadoCar = rs.getDouble("monto_pagado");
                    f.conciliado = rs.getBoolean("conciliado");
                    f.reversado = rs.getBoolean("reversado");

                    lista.add(f);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }

    // 4. HU-15 / HU-16: Supervisor de Cobranzas programa orden de corte (requiere >= 2 recibos vencidos y no estar cortado)
    public OrdenCorte programarOrdenCorte(SuministroMorosidadFila fila) throws SQLException {
        if (fila == null) {
            throw new SQLException("Seleccione un suministro de la tabla.");
        }
        if ("BAJA_DEFINITIVA".equalsIgnoreCase(fila.estadoSuministro)) {
            throw new SQLException("El suministro ya se encuentra con BAJA DEFINITIVA.");
        }
        if ("CORTADO".equalsIgnoreCase(fila.estadoSuministro)) {
            throw new SQLException("HU-16: El suministro ya se encuentra CORTADO. No se programa un nuevo corte; verifique pagos o convenios.");
        }
        if ("PROGRAMADA".equalsIgnoreCase(fila.estadoOrdenCorte)) {
            throw new SQLException("Ya existe una orden de corte PROGRAMADA (" + fila.idOrdenCorte + ") pendiente de ejecución.");
        }
        if (fila.cantidadRecibosVencidos < 2) {
            throw new SQLException("RN-15 / HU-15: El suministro tiene " + fila.cantidadRecibosVencidos
                    + " recibo(s) vencido(s). Se requieren al menos 2 facturaciones vencidas para programar corte.");
        }

        TipoCorte tipoAsignado = calcularSiguienteTipoCorte(fila.numeroSuministro);
        OrdenCorte orden = new OrdenCorte(null, tipoAsignado);
        String idOrden = GeneradorCodigo.generarSiguiente("ordenes_corte", "id_orden", "COR", 4);

        String sql = "INSERT INTO ordenes_corte (id_orden, numero_suministro, fecha_programada, estado, tipo_corte) "
                   + "VALUES (?, ?, ?, ?, ?)";
        try (Connection con = ConexionDB.getInstancia().getConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, idOrden);
            ps.setString(2, fila.numeroSuministro);
            ps.setDate(3, java.sql.Date.valueOf(LocalDate.now()));
            ps.setString(4, EstadoOrden.PROGRAMADA.name());
            ps.setString(5, tipoAsignado.name());
            ps.executeUpdate();
            return orden;
        }
    }

    private TipoCorte calcularSiguienteTipoCorte(String numeroSuministro) {
        String sql = "SELECT TOP 1 tipo_corte FROM ordenes_corte "
                   + "WHERE numero_suministro = ? AND estado IN ('EJECUTADA', 'VERIFICADA') "
                   + "ORDER BY fecha_programada DESC, id_orden DESC";
        try (Connection con = ConexionDB.getInstancia().getConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, numeroSuministro);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String prev = rs.getString("tipo_corte");
                    TipoCorte tPrev = TipoCorte.valueOf(prev);
                    OrdenCorte temp = new OrdenCorte(null, tPrev);
                    temp.escalarSiguienteTipoCorte();
                    return temp.getTipoCorte();
                }
            }
        } catch (Exception ignored) {
        }
        return OrdenCorte.resolverTipoCorte(0);
    }

    // 5. RN-16: Verificación obligatoria de pagos/convenios justo antes del corte
    public boolean verificarPagosAntesDeCorteYAnularSiCorresponde(SuministroMorosidadFila fila) throws SQLException {
        if (fila == null || fila.idOrdenCorte == null || !"PROGRAMADA".equalsIgnoreCase(fila.estadoOrdenCorte)) {
            throw new SQLException("No hay una orden de corte PROGRAMADA para verificar.");
        }
        sincronizarCarteraMorosidad();

        try (Connection con = ConexionDB.getInstancia().getConexion()) {
            int vencidosActuales = 0;
            try (PreparedStatement psV = con.prepareStatement(
                    "SELECT COUNT(*) FROM recibos WHERE numero_suministro = ? AND estado = 'VENCIDO'")) {
                psV.setString(1, fila.numeroSuministro);
                try (ResultSet rs = psV.executeQuery()) {
                    if (rs.next()) vencidosActuales = rs.getInt(1);
                }
            }

            boolean tieneConvenioVigente = false;
            try (PreparedStatement psC = con.prepareStatement(
                    "SELECT COUNT(*) FROM convenios_pago WHERE numero_suministro = ? AND vigente = 1")) {
                psC.setString(1, fila.numeroSuministro);
                try (ResultSet rs = psC.executeQuery()) {
                    if (rs.next()) tieneConvenioVigente = rs.getInt(1) > 0;
                }
            }

            if (vencidosActuales < 2 || tieneConvenioVigente) {
                try (PreparedStatement psAnu = con.prepareStatement(
                        "UPDATE ordenes_corte SET estado = ? WHERE id_orden = ?")) {
                    psAnu.setString(1, EstadoOrden.ANULADA.name());
                    psAnu.setString(2, fila.idOrdenCorte);
                    psAnu.executeUpdate();
                }
                return false;
            }
            return true;
        }
    }

    // 6. HU-17: Contratista ejecutor realiza el corte en campo (previa verificación RN-16)
    public void ejecutarCorteEnCampo(SuministroMorosidadFila fila, double lecturaEjecucion, String codContratista) throws SQLException {
        if (fila == null || fila.idOrdenCorte == null || !"PROGRAMADA".equalsIgnoreCase(fila.estadoOrdenCorte)) {
            throw new SQLException("Debe existir una orden de corte PROGRAMADA para ejecutar.");
        }
        if (lecturaEjecucion < 0 || !Double.isFinite(lecturaEjecucion)) {
            throw new SQLException("Ingrese una lectura de ejecución válida (>= 0).");
        }

        if (!verificarPagosAntesDeCorteYAnularSiCorresponde(fila)) {
            throw new SQLException("RN-16: El cliente regularizó su deuda o firmó convenio antes del corte. La orden "
                    + fila.idOrdenCorte + " fue ANULADA automáticamente.");
        }

        TipoCorte tipo = fila.tipoCorte != null ? TipoCorte.valueOf(fila.tipoCorte) : TipoCorte.TIPO_I_FUSIBLE;
        OrdenCorte orden = new OrdenCorte(null, tipo);
        orden.setLecturaEjecucion(lecturaEjecucion);

        ContratistaEjecutorCorteReconexion ejecutor = new ContratistaEjecutorCorteReconexion(
                codContratista != null ? codContratista : "ADM-001", "Contratista ejecutor de corte y reconexión");
        if (!ejecutor.realizarCorte(orden)) {
            throw new SQLException("No se pudo validar la ejecución del corte en campo.");
        }

        try (Connection con = ConexionDB.getInstancia().getConexion()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement psO = con.prepareStatement(
                        "UPDATE ordenes_corte SET estado = ?, lectura_ejecucion = ?, fecha_ejecucion = ? WHERE id_orden = ?")) {
                    psO.setString(1, EstadoOrden.EJECUTADA.name());
                    psO.setDouble(2, lecturaEjecucion);
                    psO.setDate(3, java.sql.Date.valueOf(LocalDate.now()));
                    psO.setString(4, fila.idOrdenCorte);
                    psO.executeUpdate();
                }
                try (PreparedStatement psS = con.prepareStatement(
                        "UPDATE suministros SET estado_suministro = ? WHERE numero_suministro = ?")) {
                    psS.setString(1, EstadoSuministro.CORTADO.name());
                    psS.setString(2, fila.numeroSuministro);
                    psS.executeUpdate();
                }
                con.commit();
            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    // 7. HU-17 / RN-18: Técnico Supervisor Comercial audita el corte y carga penalidad administrativa al recibo vencido
    public double auditarCorteYAplicarCargo(SuministroMorosidadFila fila, String codTecnico) throws SQLException {
        if (fila == null || fila.idOrdenCorte == null || !"EJECUTADA".equalsIgnoreCase(fila.estadoOrdenCorte)) {
            throw new SQLException("Seleccione un suministro con orden de corte EJECUTADA para auditar.");
        }

        TipoCorte tipo = fila.tipoCorte != null ? TipoCorte.valueOf(fila.tipoCorte) : TipoCorte.TIPO_I_FUSIBLE;
        OrdenCorte orden = new OrdenCorte(null, tipo);
        orden.setEjecutada(true);
        orden.setFechaEjecucion(fila.fechaEjecucionCorte != null ? fila.fechaEjecucionCorte : LocalDate.now());
        orden.setLecturaEjecucion(fila.lecturaEjecucionCorte != null ? fila.lecturaEjecucionCorte : fila.lecturaActualMedidor);

        TecnicoSupervisorComercial tecnico = new TecnicoSupervisorComercial(
                codTecnico != null ? codTecnico : "ADM-001", "Técnico Supervisor Comercial");
        if (!tecnico.inspeccionarCorteEnCampo(orden)) {
            throw new SQLException("La auditoría técnica del corte no superó la validación.");
        }

        double cargo = orden.getCargoAdministrativo();

        try (Connection con = ConexionDB.getInstancia().getConexion()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement psO = con.prepareStatement(
                        "UPDATE ordenes_corte SET estado = ? WHERE id_orden = ?")) {
                    psO.setString(1, EstadoOrden.VERIFICADA.name());
                    psO.setString(2, fila.idOrdenCorte);
                    psO.executeUpdate();
                }
                try (PreparedStatement psR = con.prepareStatement(
                        "UPDATE recibos SET recargo_corte = recargo_corte + ? "
                        + "WHERE nro_recibo = (SELECT TOP 1 nro_recibo FROM recibos "
                        + "WHERE numero_suministro = ? AND estado = 'VENCIDO' ORDER BY fecha_vencimiento DESC)")) {
                    psR.setDouble(1, cargo);
                    psR.setString(2, fila.numeroSuministro);
                    psR.executeUpdate();
                }
                con.commit();
            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(true);
            }
        }
        sincronizarCarteraMorosidad();
        return cargo;
    }

    // 8. HU-21 / RN-17: Técnico Supervisor Comercial detecta reconexión clandestina en suministro cortado -> escala corte
    public TipoCorte detectarReconexionNoAutorizadaYEscalar(SuministroMorosidadFila fila, double lecturaInspeccion) throws SQLException {
        if (fila == null || !"CORTADO".equalsIgnoreCase(fila.estadoSuministro)) {
            throw new SQLException("HU-21: La detección de reconexión no autorizada aplica sobre suministros en estado CORTADO.");
        }
        double lecPrev = fila.lecturaEjecucionCorte != null ? fila.lecturaEjecucionCorte : fila.lecturaActualMedidor;
        if (lecturaInspeccion <= lecPrev) {
            throw new SQLException("Para registrar reconexión clandestina, la lectura inspeccionada (" + lecturaInspeccion
                    + ") debe ser mayor a la lectura del corte (" + lecPrev + ").");
        }

        TipoCorte tipoActual = fila.tipoCorte != null ? TipoCorte.valueOf(fila.tipoCorte) : TipoCorte.TIPO_I_FUSIBLE;
        OrdenCorte ordenEscalada = new OrdenCorte(null, tipoActual);
        ordenEscalada.escalarSiguienteTipoCorte();
        TipoCorte nuevoTipo = ordenEscalada.getTipoCorte();

        String idNuevaOrden = GeneradorCodigo.generarSiguiente("ordenes_corte", "id_orden", "COR", 4);
        String sql = "INSERT INTO ordenes_corte (id_orden, numero_suministro, fecha_programada, estado, tipo_corte) "
                   + "VALUES (?, ?, ?, ?, ?)";
        try (Connection con = ConexionDB.getInstancia().getConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, idNuevaOrden);
            ps.setString(2, fila.numeroSuministro);
            ps.setDate(3, java.sql.Date.valueOf(LocalDate.now()));
            ps.setString(4, EstadoOrden.PROGRAMADA.name());
            ps.setString(5, nuevoTipo.name());
            ps.executeUpdate();
        }
        return nuevoTipo;
    }

    // 9. HU-18 / RN-20: Entidad Recaudadora (CAR) recibe pago completo (rechaza abonos parciales en recibos vencidos)
    public void registrarPagoEnCAR(ReciboPagoFila reciboFila, String rucEntidad, double montoPagado) throws SQLException {
        if (reciboFila == null) {
            throw new SQLException("Seleccione un recibo para registrar el pago.");
        }
        if ("PAGADO".equalsIgnoreCase(reciboFila.estadoRecibo)) {
            throw new SQLException("Este recibo ya figura como PAGADO.");
        }
        if (rucEntidad == null || rucEntidad.isBlank()) {
            throw new SQLException("Seleccione una Entidad Recaudadora / CAR.");
        }

        if (Math.round(montoPagado * 100.0) < Math.round(reciboFila.totalExigible * 100.0)) {
            throw new SQLException("RN-20 / HU-18: La Entidad Recaudadora (CAR) rechaza abonos parciales. "
                    + "Monto exigible completo: S/ " + String.format("%.2f", reciboFila.totalExigible));
        }

        String sql = "INSERT INTO pagos_recaudacion (nro_recibo, ruc_entidad, monto_pagado, conciliado, reversado) "
                   + "VALUES (?, ?, ?, 0, 0)";
        try (Connection con = ConexionDB.getInstancia().getConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, reciboFila.nroRecibo);
            ps.setString(2, rucEntidad);
            ps.setDouble(3, montoPagado);
            ps.executeUpdate();
        }
    }

    // 10. HU-19 / RN-20: Asistente de Recaudación concilia pago comunicado por CAR y actualiza saldo en tiempo real
    public void conciliarPagoCAR(ReciboPagoFila reciboFila) throws SQLException {
        if (reciboFila == null || reciboFila.idPagoCar == null) {
            throw new SQLException("No existe una operación de pago reportada por el CAR para este recibo.");
        }
        if (reciboFila.conciliado && !reciboFila.reversado) {
            throw new SQLException("Esta operación ya se encuentra conciliada.");
        }

        Recibo rDom = new Recibo();
        rDom.setNroRecibo(reciboFila.nroRecibo);
        AsistenteRecaudacion asistente = new AsistenteRecaudacion();
        asistente.registrarPago(rDom);

        try (Connection con = ConexionDB.getInstancia().getConexion()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement psP = con.prepareStatement(
                        "UPDATE pagos_recaudacion SET conciliado = 1, reversado = 0 WHERE id_pago = ?")) {
                    psP.setInt(1, reciboFila.idPagoCar);
                    psP.executeUpdate();
                }
                try (PreparedStatement psR = con.prepareStatement(
                        "UPDATE recibos SET estado = ? WHERE nro_recibo = ?")) {
                    psR.setString(1, EstadoRecibo.PAGADO.name());
                    psR.setString(2, reciboFila.nroRecibo);
                    psR.executeUpdate();
                }
                try (PreparedStatement psConv = con.prepareStatement(
                        "UPDATE convenios_pago SET vigente = 0 "
                        + "WHERE numero_suministro = ? AND vigente = 1 "
                        + "AND NOT EXISTS (SELECT 1 FROM recibos r "
                        + "    WHERE r.numero_suministro = ? AND r.estado NOT IN ('PAGADO', 'ANULADO'))")) {
                    psConv.setString(1, reciboFila.numeroSuministro);
                    psConv.setString(2, reciboFila.numeroSuministro);
                    psConv.executeUpdate();
                }
                con.commit();
            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(true);
            }
        }
        sincronizarCarteraMorosidad();
    }

    // 11. HU-19: Asistente de Recaudación reversa pago por cheque rebotado / sin fondos
    public void reversarPagoPorChequeRebotado(ReciboPagoFila reciboFila, String motivo) throws SQLException {
        if (reciboFila == null || reciboFila.idPagoCar == null) {
            throw new SQLException("No hay operación bancaria registrada en este recibo para reversar.");
        }
        if (reciboFila.reversado) {
            throw new SQLException("El pago ya fue reversado anteriormente.");
        }

        Recibo rDom = new Recibo();
        rDom.setNroRecibo(reciboFila.nroRecibo);
        rDom.setFechaVencimiento(reciboFila.fechaVencimiento);
        AsistenteRecaudacion asistente = new AsistenteRecaudacion();
        asistente.reversarPago(rDom, motivo);

        String nuevoEstadoRec = LocalDate.now().isAfter(reciboFila.fechaVencimiento)
                ? EstadoRecibo.VENCIDO.name()
                : EstadoRecibo.EMITIDO.name();

        try (Connection con = ConexionDB.getInstancia().getConexion()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement psP = con.prepareStatement(
                        "UPDATE pagos_recaudacion SET conciliado = 0, reversado = 1 WHERE id_pago = ?")) {
                    psP.setInt(1, reciboFila.idPagoCar);
                    psP.executeUpdate();
                }
                try (PreparedStatement psR = con.prepareStatement(
                        "UPDATE recibos SET estado = ? WHERE nro_recibo = ?")) {
                    psR.setString(1, nuevoEstadoRec);
                    psR.setString(2, reciboFila.nroRecibo);
                    psR.executeUpdate();
                }
                con.commit();
            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(true);
            }
        }
        sincronizarCarteraMorosidad();
    }

    // 12. HU-18: Supervisor de Cobranzas evalúa y aprueba Convenio de Pago
    public ConvenioPago aprobarConvenioPago(SuministroMorosidadFila fila, int cuotas, boolean tieneCartaPoderSiInquilino) throws SQLException {
        if (fila == null) {
            throw new SQLException("Seleccione un suministro para suscribir convenio.");
        }
        if (fila.totalExigible <= 0) {
            throw new SQLException("El suministro no tiene deuda pendiente para fraccionar en convenio.");
        }
        if ("INQUILINO".equalsIgnoreCase(fila.condicionCliente) && !tieneCartaPoderSiInquilino) {
            throw new SQLException("HU-18: Para titulares en condición de INQUILINO se requiere carta poder legalizada del propietario.");
        }
        if (cuotas < 2 || cuotas > 24) {
            throw new SQLException("El convenio debe fraccionarse entre 2 y 24 cuotas mensuales.");
        }

        ConvenioPago convenio = new ConvenioPago(fila.totalExigible, cuotas);
        SupervisorCobranzas sup = new SupervisorCobranzas("SUP-COB", "Supervisor de Cobranzas");
        if (!sup.aprobarConvenio(convenio)) {
            throw new SQLException("No se pudo aprobar el convenio de pago.");
        }

        String idConv = GeneradorCodigo.generarSiguiente("convenios_pago", "id_convenio", "CONV", 4);
        convenio.setIdConvenio(idConv);

        try (Connection con = ConexionDB.getInstancia().getConexion()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement psDes = con.prepareStatement(
                        "UPDATE convenios_pago SET vigente = 0 WHERE numero_suministro = ?")) {
                    psDes.setString(1, fila.numeroSuministro);
                    psDes.executeUpdate();
                }
                try (PreparedStatement psIns = con.prepareStatement(
                        "INSERT INTO convenios_pago (id_convenio, numero_suministro, cuotas_totales, monto_financiado, vigente, cuotas_pagadas, monto_cuota) "
                        + "VALUES (?, ?, ?, ?, 1, 0, ?)")) {
                    psIns.setString(1, idConv);
                    psIns.setString(2, fila.numeroSuministro);
                    psIns.setInt(3, cuotas);
                    psIns.setDouble(4, convenio.getMontoFinanciado());
                    psIns.setDouble(5, convenio.getMontoCuota());
                    psIns.executeUpdate();
                }
                try (PreparedStatement psAnu = con.prepareStatement(
                        "UPDATE ordenes_corte SET estado = ? WHERE numero_suministro = ? AND estado = 'PROGRAMADA'")) {
                    psAnu.setString(1, EstadoOrden.ANULADA.name());
                    psAnu.setString(2, fila.numeroSuministro);
                    psAnu.executeUpdate();
                }
                con.commit();
                return convenio;
            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    // 13. HU-20: Registrar pago de cuota de convenio o marcar incumplimiento
    public void registrarPagoCuotaConvenio(SuministroMorosidadFila fila) throws SQLException {
        if (fila == null || fila.idConvenio == null || !fila.convenioVigente) {
            throw new SQLException("El suministro no cuenta con un convenio de pago vigente.");
        }
        ConvenioPago conv = new ConvenioPago(fila.montoFinanciado, fila.cuotasTotales);
        conv.setIdConvenio(fila.idConvenio);
        conv.setCuotasPagadas(fila.cuotasPagadas);
        conv.setVigente(fila.convenioVigente);
        conv.registrarPagoCuota();

        try (Connection con = ConexionDB.getInstancia().getConexion();
             PreparedStatement ps = con.prepareStatement(
                     "UPDATE convenios_pago SET cuotas_pagadas = ?, vigente = ? WHERE id_convenio = ?")) {
            ps.setInt(1, conv.getCuotasPagadas());
            ps.setBoolean(2, conv.isVigente());
            ps.setString(3, fila.idConvenio);
            ps.executeUpdate();
        }
    }

    public void marcarConvenioIncumplido(SuministroMorosidadFila fila) throws SQLException {
        if (fila == null || fila.idConvenio == null || !fila.convenioVigente) {
            throw new SQLException("No hay convenio vigente para marcar como incumplido.");
        }
        try (Connection con = ConexionDB.getInstancia().getConexion();
             PreparedStatement ps = con.prepareStatement(
                     "UPDATE convenios_pago SET vigente = 0 WHERE id_convenio = ?")) {
            ps.setString(1, fila.idConvenio);
            ps.executeUpdate();
        }
    }

    // 14. HU-20 / RN-21: Supervisor de Cobranzas genera Orden de Reconexión solo si pagó todo o tiene convenio vigente
    public String generarOrdenReconexion(SuministroMorosidadFila fila) throws SQLException {
        if (fila == null) {
            throw new SQLException("Seleccione un suministro.");
        }
        if (!"CORTADO".equalsIgnoreCase(fila.estadoSuministro)) {
            throw new SQLException("El suministro no se encuentra en estado CORTADO (actual: " + fila.estadoSuministro + ").");
        }
        if ("PROGRAMADA".equalsIgnoreCase(fila.estadoOrdenReconexion)) {
            throw new SQLException("Ya existe una orden de reconexión PROGRAMADA (" + fila.idOrdenReconexion + ").");
        }

        sincronizarCarteraMorosidad();
        boolean deudaRegularizada = fila.totalExigible <= 0.0;
        boolean tieneConvenioValido = fila.convenioVigente && fila.idConvenio != null;

        if (!deudaRegularizada && !tieneConvenioValido) {
            throw new SQLException("RN-21 / HU-20: No procede orden de reconexión. El cliente aún mantiene deuda exigible (S/ "
                    + String.format("%.2f", fila.totalExigible) + ") y no tiene convenio de pago vigente.");
        }

        String idRecx = GeneradorCodigo.generarSiguiente("ordenes_reconexion", "id_orden", "REX", 4);
        String sql = "INSERT INTO ordenes_reconexion (id_orden, numero_suministro, fecha_programada, estado) "
                   + "VALUES (?, ?, ?, ?)";
        try (Connection con = ConexionDB.getInstancia().getConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, idRecx);
            ps.setString(2, fila.numeroSuministro);
            ps.setDate(3, java.sql.Date.valueOf(LocalDate.now()));
            ps.setString(4, EstadoOrden.PROGRAMADA.name());
            ps.executeUpdate();
            return idRecx;
        }
    }

    // 15. HU-21: Contratista ejecutor restablece el servicio en campo
    public void ejecutarReconexionEnCampo(SuministroMorosidadFila fila, String codContratista) throws SQLException {
        if (fila == null || fila.idOrdenReconexion == null || !"PROGRAMADA".equalsIgnoreCase(fila.estadoOrdenReconexion)) {
            throw new SQLException("No existe una orden de reconexión PROGRAMADA para ejecutar.");
        }

        OrdenReconexion orden = new OrdenReconexion(null, true);
        ContratistaEjecutorCorteReconexion ejecutor = new ContratistaEjecutorCorteReconexion(
                codContratista != null ? codContratista : "ADM-001", "Contratista ejecutor de corte y reconexión");
        if (!ejecutor.realizarReconexion(orden)) {
            throw new SQLException("No se pudo validar la ejecución de la reconexión.");
        }

        try (Connection con = ConexionDB.getInstancia().getConexion();
             PreparedStatement ps = con.prepareStatement(
                     "UPDATE ordenes_reconexion SET estado = ? WHERE id_orden = ?")) {
            ps.setString(1, EstadoOrden.EJECUTADA.name());
            ps.setString(2, fila.idOrdenReconexion);
            ps.executeUpdate();
        }
    }

    // 16. HU-21 / RN-18: Técnico Supervisor Comercial inspecciona reconexión, activa suministro y agenda cargo S/ 25.00
    public double auditarReconexionYActivarSuministro(SuministroMorosidadFila fila, String codTecnico) throws SQLException {
        if (fila == null || fila.idOrdenReconexion == null || !"EJECUTADA".equalsIgnoreCase(fila.estadoOrdenReconexion)) {
            throw new SQLException("Seleccione un suministro con orden de reconexión EJECUTADA para auditar.");
        }

        OrdenReconexion orden = new OrdenReconexion(null, true);
        orden.setEjecutada(true);
        orden.setFechaEjecucion(LocalDate.now());

        TecnicoSupervisorComercial tecnico = new TecnicoSupervisorComercial(
                codTecnico != null ? codTecnico : "ADM-001", "Técnico Supervisor Comercial");
        if (!tecnico.inspeccionarReconexionEnCampo(orden)) {
            throw new SQLException("La auditoría de reconexión no es conforme.");
        }

        double cargoReconexion = orden.getCargoReconexion();

        try (Connection con = ConexionDB.getInstancia().getConexion()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement psO = con.prepareStatement(
                        "UPDATE ordenes_corte SET estado = ? WHERE numero_suministro = ? AND estado = 'PROGRAMADA'")) {
                    psO.setString(1, EstadoOrden.ANULADA.name());
                    psO.setString(2, fila.numeroSuministro);
                    psO.executeUpdate();
                }
                try (PreparedStatement psRx = con.prepareStatement(
                        "UPDATE ordenes_reconexion SET estado = ? WHERE id_orden = ?")) {
                    psRx.setString(1, EstadoOrden.VERIFICADA.name());
                    psRx.setString(2, fila.idOrdenReconexion);
                    psRx.executeUpdate();
                }
                try (PreparedStatement psS = con.prepareStatement(
                        "UPDATE suministros SET estado_suministro = ? WHERE numero_suministro = ?")) {
                    psS.setString(1, EstadoSuministro.ACTIVO.name());
                    psS.setString(2, fila.numeroSuministro);
                    psS.executeUpdate();
                }
                try (PreparedStatement psR = con.prepareStatement(
                        "UPDATE recibos SET recargo_corte = recargo_corte + ? "
                        + "WHERE nro_recibo = (SELECT TOP 1 nro_recibo FROM recibos "
                        + "WHERE numero_suministro = ? ORDER BY fecha_emision DESC, nro_recibo DESC)")) {
                    psR.setDouble(1, cargoReconexion);
                    psR.setString(2, fila.numeroSuministro);
                    psR.executeUpdate();
                }
                con.commit();
            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(true);
            }
        }
        sincronizarCarteraMorosidad();
        return cargoReconexion;
    }

    // 17. RN-22 / HU-20: Dar de baja definitiva por morosidad prolongada irrecuperable
    public void darDeBajaDefinitivaPorMorosidad(SuministroMorosidadFila fila) throws SQLException {
        if (fila == null) {
            throw new SQLException("Seleccione un suministro.");
        }
        if (!"CORTADO".equalsIgnoreCase(fila.estadoSuministro)) {
            throw new SQLException("RN-22: La baja definitiva por morosidad aplica únicamente a suministros CORTADOS sin regularizar.");
        }
        if (fila.totalExigible <= 0 || fila.convenioVigente) {
            throw new SQLException("RN-22: El suministro no presenta morosidad irrecuperable (deuda saldada o convenio vigente).");
        }

        try (Connection con = ConexionDB.getInstancia().getConexion();
             PreparedStatement ps = con.prepareStatement(
                     "UPDATE suministros SET estado_suministro = ? WHERE numero_suministro = ?")) {
            ps.setString(1, EstadoSuministro.BAJA_DEFINITIVA.name());
            ps.setString(2, fila.numeroSuministro);
            ps.executeUpdate();
        }
    }
}