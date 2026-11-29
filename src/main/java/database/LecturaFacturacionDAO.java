package database;

import lecturafacturacionyrepartoderecibos.*;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;

public class LecturaFacturacionDAO {

    public static class OrdenLecturaDTO {
        public String idOrden;
        public String idPeriodo;
        public LocalDate fechaInicioPeriodo;
        public LocalDate fechaFinPeriodo;
        public LocalDate fechaProgramada;
        public String ruta;
        public String bloque;
        public String codigoContratista;
        public String contratista;
        public String estado;

        @Override
        public String toString() {
            return idOrden + " · " + idPeriodo + " (" + ruta + " - " + bloque + ") [" + estado + "]";
        }
    }

    public static class SuministroActivoDTO {
        public String numeroSuministro;
        public String titular;
        public String direccion;
        public String numeroMedidor;
        public double lecturaAnterior;

        @Override
        public String toString() {
            return numeroSuministro + " - " + titular + " (Med: " + numeroMedidor + ", Ant: " + lecturaAnterior + ")";
        }
    }

    public static class CicloLecturaFila {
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

    // 1. Listar órdenes de lectura programadas
    public List<OrdenLecturaDTO> listarOrdenesLectura() {
        List<OrdenLecturaDTO> lista = new ArrayList<>();
        String sql = "SELECT o.id_orden, o.id_periodo, p.fecha_inicio, p.fecha_fin, o.fecha_programada, "
                   + "o.ruta, o.bloque, o.codigo_contratista, "
                   + "LTRIM(RTRIM(CONCAT(per.nombres, ' ', ISNULL(per.apellidos, '')))) AS nombre_contratista, o.estado "
                   + "FROM ordenes_lectura o "
                   + "JOIN periodos_facturacion p ON p.id_periodo = o.id_periodo "
                   + "LEFT JOIN trabajadores t ON t.codigo_trabajador = o.codigo_contratista "
                   + "LEFT JOIN personas per ON per.id_persona = t.id_persona "
                   + "ORDER BY p.fecha_inicio DESC, o.id_orden ASC";
        try (Connection con = ConexionDB.getInstancia().getConexion();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                OrdenLecturaDTO dto = new OrdenLecturaDTO();
                dto.idOrden = rs.getString("id_orden");
                dto.idPeriodo = rs.getString("id_periodo");
                dto.fechaInicioPeriodo = rs.getDate("fecha_inicio").toLocalDate();
                dto.fechaFinPeriodo = rs.getDate("fecha_fin").toLocalDate();
                dto.fechaProgramada = rs.getDate("fecha_programada").toLocalDate();
                dto.ruta = rs.getString("ruta");
                dto.bloque = rs.getString("bloque");
                dto.codigoContratista = rs.getString("codigo_contratista");
                String nom = rs.getString("nombre_contratista");
                dto.contratista = (nom != null && !nom.isBlank()) ? nom : dto.codigoContratista;
                dto.estado = rs.getString("estado");
                lista.add(dto);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }

    // 2. Listar suministros activos y su última lectura registrada
    public List<SuministroActivoDTO> listarSuministrosActivos() {
        List<SuministroActivoDTO> lista = new ArrayList<>();
        String sql = "SELECT s.numero_suministro, "
                   + "LTRIM(RTRIM(CONCAT(per.nombres, ' ', ISNULL(per.apellidos, '')))) AS titular, "
                   + "pr.direccion, s.numero_medidor, "
                   + "COALESCE((SELECT TOP 1 lm.valor_registrado FROM lecturas_medidor lm "
                   + "          WHERE lm.numero_suministro = s.numero_suministro "
                   + "          ORDER BY lm.fecha_toma DESC, lm.id_lectura DESC), m.lectura_anterior) AS ultima_lectura "
                   + "FROM suministros s "
                   + "JOIN clientes c ON c.id_persona = s.id_cliente_titular "
                   + "JOIN personas per ON per.id_persona = c.id_persona "
                   + "JOIN predios pr ON pr.codigo_predio = s.codigo_predio "
                   + "JOIN medidores m ON m.numero_medidor = s.numero_medidor "
                   + "WHERE s.estado_suministro = 'ACTIVO' "
                   + "ORDER BY s.numero_suministro";
        try (Connection con = ConexionDB.getInstancia().getConexion();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                SuministroActivoDTO dto = new SuministroActivoDTO();
                dto.numeroSuministro = rs.getString("numero_suministro");
                dto.titular = rs.getString("titular");
                dto.direccion = rs.getString("direccion");
                dto.numeroMedidor = rs.getString("numero_medidor");
                dto.lecturaAnterior = rs.getDouble("ultima_lectura");
                lista.add(dto);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }

    private String resolverCodigoContratistaPorRol(Connection con, String nombreRol, String fallback) {
        String sql = "SELECT TOP 1 t.codigo_trabajador "
                   + "FROM trabajadores t "
                   + "JOIN personas p ON p.id_persona = t.id_persona "
                   + "JOIN roles r ON r.id_rol = p.id_rol "
                   + "WHERE r.nombre_rol = ? "
                   + "ORDER BY t.codigo_trabajador";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, nombreRol);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString(1);
                }
            }
        } catch (SQLException ignored) {
        }
        return fallback;
    }

    // 3. Asistente de Facturación: Programar periodo (~30 días) y generar órdenes por ruta/bloque
    public PeriodoFacturacion programarPeriodoYOrdenes(LocalDate inicio, LocalDate fin) throws SQLException {
        if (inicio == null || fin == null) {
            throw new SQLException("Debe indicar fecha de inicio y fecha de fin del periodo.");
        }
        String idPeriodo = "PER-" + inicio.getYear() + String.format("%02d", inicio.getMonthValue())
                + "-" + String.format("%03d", new Random().nextInt(900) + 100);
        PeriodoFacturacion periodo = new PeriodoFacturacion(idPeriodo, inicio, fin);
        if (!periodo.esPeriodoValidoAproximado30Dias()) {
            throw new SQLException("El periodo debe tener una duración aproximada de 30 días (entre 27 y 33 días). Actual: "
                    + periodo.getDiasPeriodo() + " días.");
        }

        periodo.generarRutasYBloques();
        AsistenteFacturacion asistente = new AsistenteFacturacion();
        List<OrdenLectura> ordenesDominio = asistente.programarCronogramaYOrdenes(periodo);

        String sqlPeriodo = "INSERT INTO periodos_facturacion (id_periodo, fecha_inicio, fecha_fin, dias_periodo, estado) VALUES (?, ?, ?, ?, ?)";
        String sqlOrden = "INSERT INTO ordenes_lectura (id_orden, fecha_programada, estado, ruta, bloque, id_periodo, codigo_contratista) "
                        + "VALUES (?, ?, 'PROGRAMADA', ?, ?, ?, ?)";

        String contratistaDefecto = "Contratista Lectura Norte S.A.C.";

        try (Connection con = ConexionDB.getInstancia().getConexion()) {
            String codContratista = resolverCodigoContratistaPorRol(con, "Contratista de Lectura", "ADM-001");
            con.setAutoCommit(false);
            try {
                try (PreparedStatement psP = con.prepareStatement(sqlPeriodo)) {
                    psP.setString(1, periodo.getIdPeriodo());
                    psP.setDate(2, java.sql.Date.valueOf(inicio));
                    psP.setDate(3, java.sql.Date.valueOf(fin));
                    psP.setInt(4, periodo.getDiasPeriodo());
                    psP.setString(5, periodo.getEstado() != null ? periodo.getEstado().name() : EstadoPeriodo.PROGRAMADO.name());
                    psP.executeUpdate();
                }

                int idx = 1;
                for (OrdenLectura ord : ordenesDominio) {
                    String idOrd = "ORD-" + periodo.getIdPeriodo().substring(4) + "-" + idx++;
                    try (PreparedStatement psO = con.prepareStatement(sqlOrden)) {
                        psO.setString(1, idOrd);
                        psO.setDate(2, java.sql.Date.valueOf(inicio));
                        psO.setString(3, ord.getRuta());
                        psO.setString(4, ord.getBloque());
                        psO.setString(5, periodo.getIdPeriodo());
                        psO.setString(6, codContratista);
                        psO.executeUpdate();
                    }
                }
                con.commit();
                return periodo;
            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    // 4. Contratista de Lectura: Registrar lectura en campo o incidencia
    public LecturaMedidor registrarTomaLecturaEnCampo(
            String idPeriodo,
            String idOrden,
            String numeroSuministro,
            String medidorLeido,
            double lecturaActual,
            LocalDate fechaToma,
            TipoIncidencia tipoIncidencia,
            String justificacionIncidencia
    ) throws SQLException {
        String sqlInsertLec = "INSERT INTO lecturas_medidor (id_lectura, numero_suministro, id_periodo, "
                          + "numero_medidor_leido, valor_registrado, fecha_toma, es_estimada, es_corregida) "
                          + "VALUES (?, ?, ?, ?, ?, ?, 0, 0)";
        String sqlInsertInc = "INSERT INTO incidencias_lectura (id_incidencia, id_lectura, tipo, descripcion_justificacion) "
                          + "VALUES (?, ?, ?, ?)";
        String sqlUpdOrden = "UPDATE ordenes_lectura SET estado = 'EJECUTADA' WHERE id_orden = ?";

        try (Connection con = ConexionDB.getInstancia().getConexion()) {
            con.setAutoCommit(false);
            try {
                String idLectura = "LEC-" + System.currentTimeMillis() % 10000000;
                LecturaMedidor toma = new LecturaMedidor(medidorLeido, lecturaActual, fechaToma);
                toma.setIdLectura(idLectura);

                ContratistaLectura contratista = new ContratistaLectura();
                if (tipoIncidencia != null) {
                    IncidenciaLectura inc = new IncidenciaLectura(tipoIncidencia, justificacionIncidencia);
                    contratista.registrarIncidencia(inc);
                }

                try (PreparedStatement psL = con.prepareStatement(sqlInsertLec)) {
                    psL.setString(1, toma.getIdLectura());
                    psL.setString(2, numeroSuministro);
                    psL.setString(3, idPeriodo);
                    psL.setString(4, medidorLeido);
                    psL.setDouble(5, lecturaActual);
                    psL.setDate(6, java.sql.Date.valueOf(fechaToma != null ? fechaToma : LocalDate.now()));
                    psL.executeUpdate();
                }

                if (tipoIncidencia != null) {
                    String idInc = "INC-" + System.currentTimeMillis() % 10000000;
                    try (PreparedStatement psI = con.prepareStatement(sqlInsertInc)) {
                        psI.setString(1, idInc);
                        psI.setString(2, toma.getIdLectura());
                        psI.setString(3, tipoIncidencia.name());
                        psI.setString(4, justificacionIncidencia);
                        psI.executeUpdate();
                    }
                }

                if (idOrden != null) {
                    try (PreparedStatement psO = con.prepareStatement(sqlUpdOrden)) {
                        psO.setString(1, idOrden);
                        psO.executeUpdate();
                    }
                }

                con.commit();
                return toma;
            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    // 4B. Contratista de Lectura: Reevaluar visita y reenviar lectura corregida
    public void reenviarLecturaCorregida(String idLectura, String idPeriodo, String medidorCorrecto, double nuevaLectura) throws SQLException {
        LecturaMedidor corregida = new LecturaMedidor();
        corregida.setIdLectura(idLectura);
        corregida.setNumeroMedidorEsperado(medidorCorrecto);
        corregida.setNumeroMedidorLeido(medidorCorrecto);
        try {
            corregida.marcarComoCorregida(nuevaLectura);
        } catch (IllegalArgumentException ex) {
            throw new SQLException(ex.getMessage());
        }

        String sqlUpdLec = "UPDATE lecturas_medidor SET numero_medidor_leido = ?, valor_registrado = ?, fecha_toma = ?, "
                       + "es_estimada = 0, es_corregida = 1, justificacion_estimacion = NULL WHERE id_lectura = ?";
        String sqlDelInc = "DELETE FROM incidencias_lectura WHERE id_lectura = ?";
        String sqlDelCalc = "DELETE FROM calculos_consumo WHERE id_lectura = ?";

        try (Connection con = ConexionDB.getInstancia().getConexion()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement psDelC = con.prepareStatement(sqlDelCalc)) {
                    psDelC.setString(1, idLectura);
                    psDelC.executeUpdate();
                }
                try (PreparedStatement psDelI = con.prepareStatement(sqlDelInc)) {
                    psDelI.setString(1, idLectura);
                    psDelI.executeUpdate();
                }
                try (PreparedStatement psUpd = con.prepareStatement(sqlUpdLec)) {
                    psUpd.setString(1, corregida.getNumeroMedidorLeido());
                    psUpd.setDouble(2, corregida.getValorRegistrado());
                    psUpd.setDate(3, java.sql.Date.valueOf(corregida.getFechaToma()));
                    psUpd.setString(4, idLectura);
                    psUpd.executeUpdate();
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

    // 5. Técnico Supervisor de Mediciones: Verificar lectura, detectar incidencias/anomalías y pre-calcular consumo
    public String verificarLecturaYPrecalcular(CicloLecturaFila fila) throws SQLException {
        LecturaMedidor toma = new LecturaMedidor(fila.medidorLeido, fila.lecturaActual, fila.fechaToma);
        toma.setIdLectura(fila.idLectura);
        toma.setNumeroMedidorEsperado(fila.medidorSistema);

        try (Connection con = ConexionDB.getInstancia().getConexion()) {
            con.setAutoCommit(false);
            try {
                if (!toma.validarCoincidenciaMedidor()) {
                    registrarIncidenciaEnTransaccion(con, fila.idLectura, TipoIncidencia.LECTURA_DUDOSA,
                            "Medidor leído (" + fila.medidorLeido + ") no coincide con el sistema (" + fila.medidorSistema + ")");
                    con.commit();
                    return "INCIDENCIA_MEDIDOR";
                }

                if (fila.lecturaActual < fila.lecturaAnterior) {
                    registrarIncidenciaEnTransaccion(con, fila.idLectura, TipoIncidencia.LECTURA_DUDOSA,
                            "Lectura actual (" + fila.lecturaActual + ") menor a lectura anterior (" + fila.lecturaAnterior + ")");
                    con.commit();
                    return "INCIDENCIA_MENOR";
                }

                double factor = fila.factorMedidor > 0 ? fila.factorMedidor : 1.0;
                CalculoConsumo calc = new CalculoConsumo(fila.lecturaAnterior, fila.lecturaActual, factor);
                double consumo = calc.calcularConsumoNeto(fila.lecturaAnterior, fila.lecturaActual, factor);
                calc.calcularTotalFactura();

                String sqlCalc = "INSERT INTO calculos_consumo (id_lectura, lectura_anterior, lectura_actual, "
                               + "factor_medidor, consumo_neto_kwh, cargo_fijo, mantenimiento_repocicion, "
                               + "alumbrado_publico, igv, descuento_fose, es_consumo_anomalo) "
                               + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement psC = con.prepareStatement(sqlCalc)) {
                    psC.setString(1, fila.idLectura);
                    psC.setDouble(2, fila.lecturaAnterior);
                    psC.setDouble(3, fila.lecturaActual);
                    psC.setDouble(4, calc.getFactorMedidor());
                    psC.setDouble(5, consumo);
                    psC.setDouble(6, calc.getCargoFijo());
                    psC.setDouble(7, calc.getMantenimientoRepocicion());
                    psC.setDouble(8, calc.getAlumbradoPublico());
                    psC.setDouble(9, calc.getIgv());
                    psC.setDouble(10, calc.getDescuentoFose());
                    psC.setBoolean(11, calc.isEsConsumoAnomalo());
                    psC.executeUpdate();
                }

                con.commit();
                return calc.isEsConsumoAnomalo() ? "ANOMALA" : "CALCULADA";
            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    // 5B. Técnico / Supervisor: Solicitar nueva lectura o corrección al contratista
    public void solicitarNuevaLecturaContratista(CicloLecturaFila fila, String motivo) throws SQLException {
        try (Connection con = ConexionDB.getInstancia().getConexion()) {
            con.setAutoCommit(false);
            try {
                registrarIncidenciaEnTransaccion(con, fila.idLectura, TipoIncidencia.LECTURA_DUDOSA,
                        "Solicitud de nueva visita / corrección: " + motivo);
                con.commit();
            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    private void registrarIncidenciaEnTransaccion(Connection con, String idLectura, TipoIncidencia tipo, String desc) throws SQLException {
        String idInc = "INC-" + System.currentTimeMillis() % 10000000;
        try (PreparedStatement psI = con.prepareStatement(
                "INSERT INTO incidencias_lectura (id_incidencia, id_lectura, tipo, descripcion_justificacion) VALUES (?, ?, ?, ?)")) {
            psI.setString(1, idInc);
            psI.setString(2, idLectura);
            psI.setString(3, tipo.name());
            psI.setString(4, desc);
            psI.executeUpdate();
        }
    }

    // 6. Supervisor de Control de Mediciones: Registrar lectura estimada con justificación documentada
    public void registrarLecturaEstimada(CicloLecturaFila fila, double lecturaEstimada, String justificacion) throws SQLException {
        LecturaMedidor toma = new LecturaMedidor(fila.medidorLeido, fila.lecturaActual, fila.fechaToma);
        toma.setIdLectura(fila.idLectura);
        toma.setNumeroMedidorEsperado(fila.medidorSistema);
        try {
            toma.registrarEstimacion(lecturaEstimada, justificacion);
        } catch (IllegalArgumentException ex) {
            throw new SQLException(ex.getMessage());
        }

        try (Connection con = ConexionDB.getInstancia().getConexion()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement psL = con.prepareStatement(
                        "UPDATE lecturas_medidor SET valor_registrado = ?, es_estimada = 1, justificacion_estimacion = ? WHERE id_lectura = ?")) {
                    psL.setDouble(1, toma.getValorRegistrado());
                    psL.setString(2, toma.getJustificacionEstimacion());
                    psL.setString(3, fila.idLectura);
                    psL.executeUpdate();
                }

                try (PreparedStatement psDelInc = con.prepareStatement("DELETE FROM incidencias_lectura WHERE id_lectura = ?")) {
                    psDelInc.setString(1, fila.idLectura);
                    psDelInc.executeUpdate();
                }

                double factor = fila.factorMedidor > 0 ? fila.factorMedidor : 1.0;
                CalculoConsumo calc = new CalculoConsumo(fila.lecturaAnterior, toma.getValorRegistrado(), factor);
                double consumo = calc.calcularConsumoNeto(fila.lecturaAnterior, toma.getValorRegistrado(), factor);
                calc.calcularTotalFactura();

                try (PreparedStatement psDelC = con.prepareStatement("DELETE FROM calculos_consumo WHERE id_lectura = ?")) {
                    psDelC.setString(1, fila.idLectura);
                    psDelC.executeUpdate();
                }

                String sqlCalc = "INSERT INTO calculos_consumo (id_lectura, lectura_anterior, lectura_actual, "
                               + "factor_medidor, consumo_neto_kwh, cargo_fijo, mantenimiento_repocicion, "
                               + "alumbrado_publico, igv, descuento_fose, es_consumo_anomalo) "
                               + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement psC = con.prepareStatement(sqlCalc)) {
                    psC.setString(1, fila.idLectura);
                    psC.setDouble(2, fila.lecturaAnterior);
                    psC.setDouble(3, toma.getValorRegistrado());
                    psC.setDouble(4, calc.getFactorMedidor());
                    psC.setDouble(5, consumo);
                    psC.setDouble(6, calc.getCargoFijo());
                    psC.setDouble(7, calc.getMantenimientoRepocicion());
                    psC.setDouble(8, calc.getAlumbradoPublico());
                    psC.setDouble(9, calc.getIgv());
                    psC.setDouble(10, calc.getDescuentoFose());
                    psC.setBoolean(11, calc.isEsConsumoAnomalo());
                    psC.executeUpdate();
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

    // 6B. Supervisor de Control de Mediciones: Autorizar cálculo especial por cambio de medidor o vuelta de dial
    public void autorizarCalculoEspecialTransicion(CicloLecturaFila fila) throws SQLException {
        double factor = fila.factorMedidor > 0 ? fila.factorMedidor : 1.0;
        CalculoConsumo calc = new CalculoConsumo(fila.lecturaAnterior, fila.lecturaActual, factor);
        calc.setCambioMedidorAutorizado(true);
        double consumoEspecial = calc.calcularConsumoNeto(fila.lecturaAnterior, fila.lecturaActual, factor);
        calc.calcularTotalFactura();

        try (Connection con = ConexionDB.getInstancia().getConexion()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement psDelInc = con.prepareStatement("DELETE FROM incidencias_lectura WHERE id_lectura = ?")) {
                    psDelInc.setString(1, fila.idLectura);
                    psDelInc.executeUpdate();
                }
                try (PreparedStatement psDelC = con.prepareStatement("DELETE FROM calculos_consumo WHERE id_lectura = ?")) {
                    psDelC.setString(1, fila.idLectura);
                    psDelC.executeUpdate();
                }
                String sqlCalc = "INSERT INTO calculos_consumo (id_lectura, lectura_anterior, lectura_actual, "
                               + "factor_medidor, consumo_neto_kwh, cargo_fijo, mantenimiento_repocicion, "
                               + "alumbrado_publico, igv, descuento_fose, es_consumo_anomalo) "
                               + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0)";
                try (PreparedStatement psC = con.prepareStatement(sqlCalc)) {
                    psC.setString(1, fila.idLectura);
                    psC.setDouble(2, fila.lecturaAnterior);
                    psC.setDouble(3, fila.lecturaActual);
                    psC.setDouble(4, calc.getFactorMedidor());
                    psC.setDouble(5, consumoEspecial);
                    psC.setDouble(6, calc.getCargoFijo());
                    psC.setDouble(7, calc.getMantenimientoRepocicion());
                    psC.setDouble(8, calc.getAlumbradoPublico());
                    psC.setDouble(9, calc.getIgv());
                    psC.setDouble(10, calc.getDescuentoFose());
                    psC.executeUpdate();
                }
                try (PreparedStatement psL = con.prepareStatement(
                        "UPDATE lecturas_medidor SET es_estimada = 1, justificacion_estimacion = 'Transición autorizada por cambio de medidor o vuelta de dial' WHERE id_lectura = ?")) {
                    psL.setString(1, fila.idLectura);
                    psL.executeUpdate();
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

    // 7. Analista de Facturación: Derivar observación a Supervisor de Control de Mediciones
    public void derivarObservacionASupervisor(CicloLecturaFila fila, String motivo) throws SQLException {
        CalculoConsumo calc = new CalculoConsumo(fila.lecturaAnterior, fila.lecturaActual,
                fila.factorMedidor > 0 ? fila.factorMedidor : 1.0);
        AnalistaFacturacion analista = new AnalistaFacturacion(calc);
        analista.derivarObservacionASupervisor(calc);

        try (Connection con = ConexionDB.getInstancia().getConexion()) {
            con.setAutoCommit(false);
            try {
                registrarIncidenciaEnTransaccion(con, fila.idLectura, TipoIncidencia.LECTURA_DUDOSA,
                        "Observación de Facturación: " + motivo);
                try (PreparedStatement psDelC = con.prepareStatement("DELETE FROM calculos_consumo WHERE id_lectura = ?")) {
                    psDelC.setString(1, fila.idLectura);
                    psDelC.executeUpdate();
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

    // 8. Analista de Facturación: Emitir recibo oficial con desglose tarifario, IGV, FOSE y vencimiento
    public Recibo emitirReciboOficial(CicloLecturaFila fila) throws SQLException {
        if (fila.idIncidencia != null) {
            throw new SQLException("No se puede emitir recibo: la lectura tiene una incidencia pendiente.");
        }
        if (fila.esConsumoAnomalo) {
            throw new SQLException("No se puede emitir recibo: el consumo está marcado como anómalo y requiere revisión.");
        }
        if (fila.idCalculo == null) {
            throw new SQLException("No se puede emitir recibo: aún no existe cálculo de consumo verificado.");
        }

        CalculoConsumo calculo = new CalculoConsumo(
                fila.lecturaAnterior,
                fila.lecturaActual,
                fila.factorMedidor > 0 ? fila.factorMedidor : 1.0
        );
        if (fila.lecturaActual < fila.lecturaAnterior) {
            calculo.setCambioMedidorAutorizado(true);
        }
        calculo.calcularConsumoNeto(fila.lecturaAnterior, fila.lecturaActual, calculo.getFactorMedidor());
        double importeTotal = calculo.calcularTotalFactura();

        AnalistaFacturacion analista = new AnalistaFacturacion(calculo);
        if (!analista.controlarPreFacturacion()) {
            throw new SQLException(analista.generarReporteErrores());
        }

        Recibo recibo = new Recibo();
        recibo.setPromedioConsumo6Meses(fila.promedio6Meses);
        recibo.setImportesHistoricos2Meses(fila.historicos2Meses);
        recibo.generarEstructuraRecibo(calculo);

        if (recibo.getEstado() == EstadoRecibo.ANULADO) {
            throw new SQLException("No se puede emitir recibo: " + recibo.getMotivoBloqueo());
        }

        String sqlRec = "INSERT INTO recibos (nro_recibo, numero_suministro, id_calculo, fecha_emision, fecha_vencimiento, "
                      + "consumo_kwh, promedio_consumo_6_meses, importes_historicos_2_meses, importe_total, "
                      + "estado, interes_moratorio, recargo_corte, es_cargo_fijo) "
                      + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection con = ConexionDB.getInstancia().getConexion();
             PreparedStatement ps = con.prepareStatement(sqlRec)) {
            ps.setString(1, recibo.getNroRecibo());
            ps.setString(2, fila.numeroSuministro);
            ps.setInt(3, fila.idCalculo);
            ps.setDate(4, java.sql.Date.valueOf(recibo.getFechaEmision()));
            ps.setDate(5, java.sql.Date.valueOf(recibo.getFechaVencimiento()));
            ps.setDouble(6, recibo.getConsumoKwh());
            ps.setDouble(7, recibo.getPromedioConsumo6Meses());
            ps.setString(8, recibo.getImportesHistoricos2Meses());
            ps.setDouble(9, importeTotal);
            ps.setString(10, recibo.getEstado() != null ? recibo.getEstado().name() : EstadoRecibo.EMITIDO.name());
            ps.setDouble(11, recibo.getInteresMoratorio());
            ps.setDouble(12, recibo.getRecargoCorte());
            ps.setBoolean(13, recibo.esCargoFijo);
            ps.executeUpdate();
            return recibo;
        }
    }

    // 9. Asistente de Facturación: Asignar recibo a orden de reparto
    public OrdenReparto asignarAReparto(CicloLecturaFila fila, String ruta) throws SQLException {
        if (fila.nroRecibo == null) {
            throw new SQLException("Debe emitir el recibo antes de asignarlo a reparto.");
        }
        OrdenReparto orden = new OrdenReparto(ruta, fila.requiereCargoFirmado);

        String sql = "INSERT INTO ordenes_reparto (id_reparto, nro_recibo, codigo_contratista, ruta, "
                   + "resultado, requiere_cargo_firmado, cargo_firmado_registrado, direccion_verificada) "
                   + "VALUES (?, ?, ?, ?, 'PENDIENTE', ?, 0, 0)";

        try (Connection con = ConexionDB.getInstancia().getConexion()) {
            String codContratista = resolverCodigoContratistaPorRol(con, "Contratista de Reparto", "ADM-001");
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, orden.getIdReparto());
                ps.setString(2, fila.nroRecibo);
                ps.setString(3, codContratista);
                ps.setString(4, orden.getRuta());
                ps.setBoolean(5, orden.isRequiereCargoFirmado());
                ps.executeUpdate();
                return orden;
            }
        }
    }

    // 10. Contratista de Reparto: Registrar entrega del recibo
    public void registrarEntregaReparto(CicloLecturaFila fila, boolean cargoFirmado) throws SQLException {
        if (fila.idReparto == null) {
            throw new SQLException("El recibo aún no tiene una orden de reparto asignada.");
        }
        OrdenReparto orden = new OrdenReparto(fila.rutaReparto, fila.requiereCargoFirmado);
        orden.setIdReparto(fila.idReparto);
        orden.setCargoFirmadoRegistrado(fila.requiereCargoFirmado ? true : cargoFirmado);

        try {
            orden.registrarEntrega();
        } catch (IllegalStateException ex) {
            throw new SQLException(ex.getMessage());
        }

        try (Connection con = ConexionDB.getInstancia().getConexion()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement psR = con.prepareStatement(
                        "UPDATE ordenes_reparto SET cargo_firmado_registrado = ?, resultado = 'EXITOSO' WHERE id_reparto = ?")) {
                    psR.setBoolean(1, orden.isCargoFirmadoRegistrado());
                    psR.setString(2, fila.idReparto);
                    psR.executeUpdate();
                }
                try (PreparedStatement psRec = con.prepareStatement(
                        "UPDATE recibos SET estado = 'ENTREGADO' WHERE nro_recibo = ?")) {
                    psRec.setString(1, fila.nroRecibo);
                    psRec.executeUpdate();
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

    // 10B. Reprogramar reparto ante fallo de entrega
    public void registrarFalloYReprogramarReparto(CicloLecturaFila fila, String direccionVerificada) throws SQLException {
        if (fila.idReparto == null) {
            throw new SQLException("El recibo aún no tiene una orden de reparto asignada.");
        }
        String dirFinal = (direccionVerificada == null || direccionVerificada.isBlank())
                ? fila.direccion : direccionVerificada.trim();

        OrdenReparto orden = new OrdenReparto(fila.rutaReparto, fila.requiereCargoFirmado);
        orden.setIdReparto(fila.idReparto);
        orden.programarRepartoPosterior(dirFinal);

        try (Connection con = ConexionDB.getInstancia().getConexion()) {
            String codContratista = fila.codigoContratistaReparto != null
                    ? fila.codigoContratistaReparto
                    : resolverCodigoContratistaPorRol(con, "Contratista de Reparto", "ADM-001");
            con.setAutoCommit(false);
            try {
                try (PreparedStatement psF = con.prepareStatement(
                        "UPDATE ordenes_reparto SET resultado = 'FALLIDO', direccion_verificada = ? WHERE id_reparto = ?")) {
                    psF.setBoolean(1, orden.isDireccionVerificada());
                    psF.setString(2, fila.idReparto);
                    psF.executeUpdate();
                }
                try (PreparedStatement psP = con.prepareStatement(
                        "UPDATE predios SET direccion = ? "
                        + "WHERE codigo_predio = (SELECT codigo_predio FROM suministros WHERE numero_suministro = ?)")) {
                    psP.setString(1, dirFinal);
                    psP.setString(2, fila.numeroSuministro);
                    psP.executeUpdate();
                }
                OrdenReparto nuevaRep = new OrdenReparto(fila.rutaReparto, fila.requiereCargoFirmado);
                try (PreparedStatement psN = con.prepareStatement(
                        "INSERT INTO ordenes_reparto (id_reparto, nro_recibo, codigo_contratista, ruta, "
                        + "resultado, requiere_cargo_firmado, cargo_firmado_registrado, direccion_verificada) "
                        + "VALUES (?, ?, ?, ?, 'PENDIENTE', ?, 0, ?)")) {
                    psN.setString(1, nuevaRep.getIdReparto());
                    psN.setString(2, fila.nroRecibo);
                    psN.setString(3, codContratista);
                    psN.setString(4, fila.rutaReparto);
                    psN.setBoolean(5, fila.requiereCargoFirmado);
                    psN.setBoolean(6, orden.isDireccionVerificada());
                    psN.executeUpdate();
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

    // 10C. Cliente: Registrar pago del recibo entregado
    public void registrarPagoRecibo(String nroRecibo) throws SQLException {
        if (nroRecibo == null || nroRecibo.isBlank()) {
            throw new SQLException("Seleccione un recibo válido para registrar el pago.");
        }
        String sql = "UPDATE recibos SET estado = ? WHERE nro_recibo = ?";
        try (Connection con = ConexionDB.getInstancia().getConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, EstadoRecibo.PAGADO.name());
            ps.setString(2, nroRecibo);
            int filas = ps.executeUpdate();
            if (filas == 0) {
                throw new SQLException("No se encontró el recibo N° " + nroRecibo + " para actualizar el pago.");
            }
        }
    }

    // 11. Consultar ciclo completo de lecturas, cálculos, recibos e incidencias
    public List<CicloLecturaFila> listarCicloLecturasFacturacion(String filtroSuministro) {
        List<CicloLecturaFila> lista = new ArrayList<>();
        StringBuilder sb = new StringBuilder(
                "SELECT lm.id_lectura, lm.id_periodo, lm.numero_suministro, "
                + "LTRIM(RTRIM(CONCAT(per.nombres, ' ', ISNULL(per.apellidos, '')))) AS titular, "
                + "pr.direccion, cl.tipo_cliente, m.numero_medidor AS medidor_sistema, m.factor_medidor, "
                + "lm.numero_medidor_leido, "
                + "COALESCE(c.lectura_anterior, "
                + "  (SELECT TOP 1 lm2.valor_registrado FROM lecturas_medidor lm2 "
                + "   WHERE lm2.numero_suministro = lm.numero_suministro "
                + "     AND (lm2.fecha_toma < lm.fecha_toma OR (lm2.fecha_toma = lm.fecha_toma AND lm2.id_lectura < lm.id_lectura)) "
                + "   ORDER BY lm2.fecha_toma DESC, lm2.id_lectura DESC), m.lectura_anterior) AS lectura_anterior, "
                + "lm.valor_registrado AS lectura_actual, lm.fecha_toma, "
                + "lm.es_estimada, lm.es_corregida, lm.justificacion_estimacion, "
                + "i.id_incidencia, i.tipo AS tipo_incidencia, i.descripcion_justificacion AS desc_incidencia, "
                + "c.id_calculo, c.consumo_neto_kwh, c.cargo_fijo, c.mantenimiento_repocicion, "
                + "c.alumbrado_publico, c.descuento_fose, c.igv, c.es_consumo_anomalo, "
                + "r.nro_recibo, r.importe_total, r.fecha_emision, r.fecha_vencimiento, r.estado AS estado_recibo, "
                + "r.promedio_consumo_6_meses, r.importes_historicos_2_meses, "
                + "rep.id_reparto, rep.codigo_contratista AS cod_contratista_rep, "
                + "rep.ruta AS ruta_reparto, rep.resultado AS resultado_reparto "
                + "FROM lecturas_medidor lm "
                + "JOIN suministros s ON s.numero_suministro = lm.numero_suministro "
                + "JOIN clientes cl ON cl.id_persona = s.id_cliente_titular "
                + "JOIN personas per ON per.id_persona = cl.id_persona "
                + "JOIN predios pr ON pr.codigo_predio = s.codigo_predio "
                + "JOIN medidores m ON m.numero_medidor = s.numero_medidor "
                + "OUTER APPLY (SELECT TOP 1 * FROM incidencias_lectura i2 WHERE i2.id_lectura = lm.id_lectura ORDER BY i2.fecha_registro DESC, i2.id_incidencia DESC) i "
                + "OUTER APPLY (SELECT TOP 1 * FROM calculos_consumo c2 WHERE c2.id_lectura = lm.id_lectura ORDER BY c2.id_calculo DESC) c "
                + "OUTER APPLY (SELECT TOP 1 * FROM recibos r2 WHERE r2.id_calculo = c.id_calculo ORDER BY r2.nro_recibo DESC) r "
                + "OUTER APPLY (SELECT TOP 1 * FROM ordenes_reparto rep2 WHERE rep2.nro_recibo = r.nro_recibo ORDER BY rep2.id_reparto DESC) rep ");

        if (filtroSuministro != null && !filtroSuministro.isBlank()) {
            sb.append("WHERE lm.numero_suministro = ? ");
        }
        sb.append("ORDER BY lm.fecha_toma DESC, lm.id_lectura DESC");

        try (Connection con = ConexionDB.getInstancia().getConexion();
             PreparedStatement ps = con.prepareStatement(sb.toString())) {
            if (filtroSuministro != null && !filtroSuministro.isBlank()) {
                ps.setString(1, filtroSuministro.trim());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    CicloLecturaFila f = new CicloLecturaFila();
                    f.idLectura = rs.getString("id_lectura");
                    f.idPeriodo = rs.getString("id_periodo");
                    f.numeroSuministro = rs.getString("numero_suministro");
                    f.titular = rs.getString("titular");
                    f.direccion = rs.getString("direccion");
                    f.tipoCliente = rs.getString("tipo_cliente");
                    f.requiereCargoFirmado = "ENTIDAD_PUBLICA".equalsIgnoreCase(f.tipoCliente)
                            || "BANCARIA".equalsIgnoreCase(f.tipoCliente);
                    f.medidorSistema = rs.getString("medidor_sistema");
                    f.factorMedidor = rs.getDouble("factor_medidor");
                    f.medidorLeido = rs.getString("numero_medidor_leido");
                    f.lecturaAnterior = rs.getDouble("lectura_anterior");
                    f.lecturaActual = rs.getDouble("lectura_actual");
                    f.fechaToma = rs.getDate("fecha_toma").toLocalDate();

                    f.esEstimada = rs.getBoolean("es_estimada");
                    f.esCorregida = rs.getBoolean("es_corregida");
                    f.justificacionEstimacion = rs.getString("justificacion_estimacion");

                    f.idIncidencia = rs.getString("id_incidencia");
                    f.tipoIncidencia = rs.getString("tipo_incidencia");
                    f.descIncidencia = rs.getString("desc_incidencia");

                    int idCalcVal = rs.getInt("id_calculo");
                    f.idCalculo = rs.wasNull() ? null : idCalcVal;
                    if (f.idCalculo != null) {
                        double facCalc = rs.getDouble("factor_medidor");
                        if (facCalc > 0) f.factorMedidor = facCalc;
                    }
                    f.consumoNetoKwh = rs.getDouble("consumo_neto_kwh");
                    f.cargoFijo = rs.getDouble("cargo_fijo");
                    f.mantenimiento = rs.getDouble("mantenimiento_repocicion");
                    f.alumbrado = rs.getDouble("alumbrado_publico");
                    f.descuentoFose = rs.getDouble("descuento_fose");
                    f.igv = rs.getDouble("igv");
                    f.esConsumoAnomalo = rs.getBoolean("es_consumo_anomalo");

                    f.nroRecibo = rs.getString("nro_recibo");
                    f.importeTotal = rs.getDouble("importe_total");
                    java.sql.Date fEm = rs.getDate("fecha_emision");
                    java.sql.Date fVe = rs.getDate("fecha_vencimiento");
                    f.fechaEmision = fEm != null ? fEm.toLocalDate() : null;
                    f.fechaVencimiento = fVe != null ? fVe.toLocalDate() : null;
                    f.estadoRecibo = rs.getString("estado_recibo");
                    f.promedio6Meses = rs.getDouble("promedio_consumo_6_meses");
                    f.historicos2Meses = rs.getString("importes_historicos_2_meses");

                    f.idReparto = rs.getString("id_reparto");
                    f.codigoContratistaReparto = rs.getString("cod_contratista_rep");
                    f.rutaReparto = rs.getString("ruta_reparto");
                    f.resultadoReparto = rs.getString("resultado_reparto");

                    if (f.nroRecibo != null) {
                        if (f.promedio6Meses <= 0) {
                            f.promedio6Meses = obtenerPromedioConsumo6Meses(con, f.numeroSuministro, f.consumoNetoKwh);
                        }
                        if (f.historicos2Meses == null || f.historicos2Meses.isBlank()) {
                            f.historicos2Meses = obtenerImportesHistoricos2Meses(con, f.numeroSuministro, f.nroRecibo);
                        }
                    }

                    lista.add(f);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }

    private double obtenerPromedioConsumo6Meses(Connection con, String numeroSuministro, double consumoActual) {
        String sql = "SELECT TOP 6 consumo_kwh FROM recibos WHERE numero_suministro = ? ORDER BY fecha_emision DESC, nro_recibo DESC";
        double suma = 0.0;
        int count = 0;
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, numeroSuministro);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    suma += rs.getDouble("consumo_kwh");
                    count++;
                }
            }
        } catch (SQLException ignored) {
        }
        if (count == 0) return Math.round(consumoActual * 100.0) / 100.0;
        return Math.round((suma / count) * 100.0) / 100.0;
    }

    private String obtenerImportesHistoricos2Meses(Connection con, String numeroSuministro, String nroReciboActual) {
        String sql = "SELECT TOP 2 nro_recibo, importe_total FROM recibos "
                   + "WHERE numero_suministro = ? AND nro_recibo <> ? "
                   + "ORDER BY fecha_emision DESC, nro_recibo DESC";
        List<Double> importes = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, numeroSuministro);
            ps.setString(2, nroReciboActual);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    importes.add(rs.getDouble("importe_total"));
                }
            }
        } catch (SQLException ignored) {
        }
        double m1 = importes.size() > 0 ? importes.get(0) : 0.0;
        double m2 = importes.size() > 1 ? importes.get(1) : 0.0;
        return String.format("Mes -1: S/ %.2f | Mes -2: S/ %.2f", m1, m2);
    }
}