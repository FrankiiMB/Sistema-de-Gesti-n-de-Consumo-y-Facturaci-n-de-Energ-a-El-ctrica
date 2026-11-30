package aplication;

import database.MorosidadDAO;
import database.MorosidadDAO.EntidadRecaudadoraDTO;
import database.MorosidadDAO.ReciboPagoFila;
import database.MorosidadDAO.SuministroMorosidadFila;
import database.UsuarioDAO.UsuarioDTO;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public class VistaProcesoMorosidad {

    private final MorosidadDAO dao = new MorosidadDAO();

    // =========================================================================
    // VISTA 1: MONITOR DE MOROSIDAD, CORTES Y RECONEXIÓN EN CAMPO (HU-15 a HU-21)
    // =========================================================================
    public Parent vistaMonitorMorosidadYCortes() {
        UsuarioDTO u = SesionUsuario.getUsuario();
        String rol = u != null && u.nombreRol != null ? u.nombreRol : "";

        VBox root = new VBox(12);
        root.setPadding(new Insets(18, 26, 18, 26));

        Label lblTitulo = new Label("Monitor de Morosidad, Cortes y Reconexión");
        lblTitulo.setFont(Font.font("System", FontWeight.BOLD, 18));

        Label lblSub = new Label("Suministros con deuda vencida, cortes progresivos (Tipo I/II/III), convenios activos o reconexiones pendientes (RN-15).");
        lblSub.setStyle("-fx-text-fill: #475569;");

        TableView<SuministroMorosidadFila> tabla = new TableView<>();
        tabla.setPlaceholder(new Label("Cargando cartera de morosidad..."));
        VBox.setVgrow(tabla, Priority.ALWAYS);

        TableColumn<SuministroMorosidadFila, String> colSum = new TableColumn<>("Suministro");
        colSum.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().numeroSuministro));

        TableColumn<SuministroMorosidadFila, String> colTit = new TableColumn<>("Titular / Condición");
        colTit.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().titular + " (" + d.getValue().condicionCliente + ")"));

        TableColumn<SuministroMorosidadFila, String> colEstSum = new TableColumn<>("Estado Servicio");
        colEstSum.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().estadoSuministro));

        TableColumn<SuministroMorosidadFila, String> colVenc = new TableColumn<>("Rec. Vencidos");
        colVenc.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().cantidadRecibosVencidos)));

        TableColumn<SuministroMorosidadFila, String> colDeuda = new TableColumn<>("Deuda Exigible");
        colDeuda.setCellValueFactory(d -> new SimpleStringProperty(String.format("S/ %.2f", d.getValue().totalExigible)));

        TableColumn<SuministroMorosidadFila, String> colCorte = new TableColumn<>("Orden Corte");
        colCorte.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().idOrdenCorte != null
                        ? d.getValue().idOrdenCorte + " [" + d.getValue().tipoCorte + " · " + d.getValue().estadoOrdenCorte + "]"
                        : "Sin orden"
        ));

        TableColumn<SuministroMorosidadFila, String> colConv = new TableColumn<>("Convenio");
        colConv.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().idConvenio != null
                        ? d.getValue().idConvenio + " (" + d.getValue().cuotasPagadas + "/" + d.getValue().cuotasTotales
                          + (d.getValue().convenioVigente ? " · VIGENTE)" : " · NO VIGENTE)")
                        : "Sin convenio"
        ));

        TableColumn<SuministroMorosidadFila, String> colRecx = new TableColumn<>("Orden Reconexión");
        colRecx.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().idOrdenReconexion != null
                        ? d.getValue().idOrdenReconexion + " [" + d.getValue().estadoOrdenReconexion + "]"
                        : "Sin orden"
        ));

        TableColumn<SuministroMorosidadFila, String> colDiag = new TableColumn<>("Diagnóstico / Flujo");
        colDiag.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().obtenerDiagnosticoFlujo()));

        tabla.getColumns().addAll(colSum, colTit, colEstSum, colVenc, colDeuda, colCorte, colConv, colRecx, colDiag);
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        FlowPane barraBotones = new FlowPane(8, 8);
        barraBotones.setAlignment(Pos.CENTER_LEFT);

        Button btnActualizar = new Button("↻ Actualizar Cartera");
        barraBotones.getChildren().add(btnActualizar);

        boolean esSupCobranzas = "Supervisor de Cobranzas".equalsIgnoreCase(rol);
        boolean esSupComercial = "Supervisor de Control Comercial".equalsIgnoreCase(rol);
        boolean esContratistaCorte = "Contratista ejecutor de corte y reconexión".equalsIgnoreCase(rol);
        boolean esTecnicoComercial = "Técnico Supervisor Comercial".equalsIgnoreCase(rol);

        Button btnProgramarCorte = new Button("Programar Orden de Corte (HU-16)");
        btnProgramarCorte.setStyle("-fx-background-color: #B91C1C; -fx-text-fill: white; -fx-font-weight: bold;");
        btnProgramarCorte.setDisable(true);

        Button btnVerificarPagosCorte = new Button("Verificar Pagos Pre-Corte (RN-16)");
        btnVerificarPagosCorte.setDisable(true);

        Button btnGenerarReconexion = new Button("Autorizar Orden de Reconexión (HU-20)");
        btnGenerarReconexion.setStyle("-fx-background-color: #15803D; -fx-text-fill: white; -fx-font-weight: bold;");
        btnGenerarReconexion.setDisable(true);

        Button btnBajaDefinitiva = new Button("Baja Definitiva por Morosidad (RN-22)");
        btnBajaDefinitiva.setDisable(true);

        Button btnEjecutarCorte = new Button("Ejecutar Corte en Campo + Etiqueta (HU-17)");
        btnEjecutarCorte.setStyle("-fx-background-color: #B91C1C; -fx-text-fill: white; -fx-font-weight: bold;");
        btnEjecutarCorte.setDisable(true);

        Button btnEjecutarReconexion = new Button("Ejecutar Reconexión en Campo (HU-21)");
        btnEjecutarReconexion.setStyle("-fx-background-color: #15803D; -fx-text-fill: white; -fx-font-weight: bold;");
        btnEjecutarReconexion.setDisable(true);

        Button btnAuditarCorte = new Button("Inspeccionar Corte y Aplicar Cargo (HU-17 / RN-18)");
        btnAuditarCorte.setStyle("-fx-background-color: #1D4ED8; -fx-text-fill: white; -fx-font-weight: bold;");
        btnAuditarCorte.setDisable(true);

        Button btnAuditarReconexion = new Button("Inspeccionar Reconexión y Activar (HU-21)");
        btnAuditarReconexion.setStyle("-fx-background-color: #15803D; -fx-text-fill: white; -fx-font-weight: bold;");
        btnAuditarReconexion.setDisable(true);

        Button btnClandestina = new Button("Reportar Reconexión No Autorizada (HU-21 / RN-17)");
        btnClandestina.setStyle("-fx-background-color: #B45309; -fx-text-fill: white; -fx-font-weight: bold;");
        btnClandestina.setDisable(true);

        if (esSupCobranzas || esSupComercial) {
            barraBotones.getChildren().addAll(btnProgramarCorte, btnVerificarPagosCorte);
        }
        if (esSupCobranzas) {
            barraBotones.getChildren().addAll(btnGenerarReconexion, btnBajaDefinitiva);
        }
        if (esContratistaCorte) {
            barraBotones.getChildren().addAll(btnEjecutarCorte, btnEjecutarReconexion);
        }
        if (esTecnicoComercial) {
            barraBotones.getChildren().addAll(btnAuditarCorte, btnAuditarReconexion, btnClandestina);
        }

        // Tarjetas KPI inferiores
        Label lblMonSum = new Label("Sin selección");
        Label lblMonPredio = new Label("Seleccione una fila para ver el predio y medidor");
        Label lblMonBadge = crearBadge("SIN SELECCIÓN", "#E2E8F0", "#475569");
        Label lblMonDiag = new Label("-");
        lblMonDiag.setWrapText(true);
        Label lblMonDesglose = new Label("Capital: S/ 0.00  ·  Mora: S/ 0.00  ·  Cargos: S/ 0.00");
        Label lblMonTotal = new Label("S/ 0.00");

        HBox panelDetalle = construirPanelTarjetasMonitor(
                lblMonSum, lblMonPredio, lblMonBadge, lblMonDiag, lblMonDesglose, lblMonTotal
        );

        Runnable actualizarEstadoBotonesMonitor = () -> {
            SuministroMorosidadFila sel = tabla.getSelectionModel().getSelectedItem();
            if (sel == null) {
                btnProgramarCorte.setDisable(true);
                btnVerificarPagosCorte.setDisable(true);
                btnGenerarReconexion.setDisable(true);
                btnBajaDefinitiva.setDisable(true);
                btnEjecutarCorte.setDisable(true);
                btnEjecutarReconexion.setDisable(true);
                btnAuditarCorte.setDisable(true);
                btnAuditarReconexion.setDisable(true);
                btnClandestina.setDisable(true);

                lblMonSum.setText("Sin selección");
                lblMonPredio.setText("Seleccione una fila para ver el predio y medidor");
                actualizarBadge(lblMonBadge, "SIN SELECCIÓN", "#E2E8F0", "#475569");
                lblMonDiag.setText("-");
                lblMonDesglose.setText("Capital: S/ 0.00  ·  Mora: S/ 0.00  ·  Cargos: S/ 0.00");
                lblMonTotal.setText("S/ 0.00");
                lblMonTotal.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");
                return;
            }

            boolean esCortado = "CORTADO".equalsIgnoreCase(sel.estadoSuministro);
            boolean esBaja = "BAJA_DEFINITIVA".equalsIgnoreCase(sel.estadoSuministro);
            boolean corteProgramado = "PROGRAMADA".equalsIgnoreCase(sel.estadoOrdenCorte);
            boolean corteEjecutado = "EJECUTADA".equalsIgnoreCase(sel.estadoOrdenCorte);
            boolean recxProgramada = "PROGRAMADA".equalsIgnoreCase(sel.estadoOrdenReconexion);
            boolean recxEjecutada = "EJECUTADA".equalsIgnoreCase(sel.estadoOrdenReconexion);
            boolean deudaRegularizadaOConvenio = sel.totalExigible <= 0.0 || sel.convenioVigente;

            btnProgramarCorte.setDisable(esCortado || esBaja || corteProgramado || sel.cantidadRecibosVencidos < 2);
            btnVerificarPagosCorte.setDisable(!corteProgramado);
            btnGenerarReconexion.setDisable(!esCortado || !deudaRegularizadaOConvenio || recxProgramada || recxEjecutada);
            btnBajaDefinitiva.setDisable(!esCortado || deudaRegularizadaOConvenio);

            btnEjecutarCorte.setDisable(!corteProgramado);
            btnEjecutarReconexion.setDisable(!recxProgramada);

            btnAuditarCorte.setDisable(!corteEjecutado);
            btnAuditarReconexion.setDisable(!recxEjecutada);
            btnClandestina.setDisable(!esCortado);

            lblMonSum.setText(sel.numeroSuministro + "  ·  " + sel.titular);
            lblMonPredio.setText("Predio: " + sel.direccion + "  |  Medidor: " + sel.numeroMedidor + " (" + sel.lecturaActualMedidor + " kWh)");
            if (esCortado) {
                actualizarBadge(lblMonBadge, "SERVICIO CORTADO", "#FEE2E2", "#B91C1C");
            } else if (esBaja) {
                actualizarBadge(lblMonBadge, "BAJA DEFINITIVA", "#F1F5F9", "#334155");
            } else if (sel.totalExigible > 0) {
                actualizarBadge(lblMonBadge, "CON DEUDA", "#FEF3C7", "#B45309");
            } else {
                actualizarBadge(lblMonBadge, "SERVICIO ACTIVO", "#DCFCE7", "#15803D");
            }
            lblMonDiag.setText(sel.obtenerDiagnosticoFlujo());
            lblMonDesglose.setText(String.format("Capital: S/ %.2f  ·  Mora: S/ %.2f  ·  Cargos: S/ %.2f",
                    sel.totalCapitalPendiente, sel.totalInteresMora, sel.totalRecargoCorte));
            lblMonTotal.setText(String.format("S/ %.2f", sel.totalExigible));
            lblMonTotal.setStyle(sel.totalExigible > 0
                    ? "-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #B91C1C;"
                    : "-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #15803D;");
        };

        tabla.getSelectionModel().selectedItemProperty().addListener((obs, ant, sel) -> actualizarEstadoBotonesMonitor.run());

        Runnable recargarAsync = () -> {
            String seleccionadoPrevio = tabla.getSelectionModel().getSelectedItem() != null
                    ? tabla.getSelectionModel().getSelectedItem().numeroSuministro : null;
            btnActualizar.setDisable(true);
            Task<List<SuministroMorosidadFila>> task = new Task<>() {
                @Override
                protected List<SuministroMorosidadFila> call() {
                    return dao.listarCarteraMorosidad(null);
                }
            };
            task.setOnSucceeded(ev -> {
                List<SuministroMorosidadFila> datos = task.getValue();
                tabla.setItems(FXCollections.observableArrayList(datos));
                tabla.setPlaceholder(new Label("Sin suministros morosos, cortados ni pendientes de reconexión (RN-15)."));
                if (seleccionadoPrevio != null) {
                    datos.stream()
                            .filter(f -> seleccionadoPrevio.equals(f.numeroSuministro))
                            .findFirst()
                            .ifPresent(f -> tabla.getSelectionModel().select(f));
                }
                actualizarEstadoBotonesMonitor.run();
                btnActualizar.setDisable(false);
            });
            task.setOnFailed(ev -> {
                tabla.setPlaceholder(new Label("Error al cargar datos de morosidad."));
                btnActualizar.setDisable(false);
            });
            Thread th = new Thread(task, "Hilo-Carga-MonitorMorosidad");
            th.setDaemon(true);
            th.start();
        };

        btnActualizar.setOnAction(e -> recargarAsync.run());

        btnProgramarCorte.setOnAction(e -> {
            SuministroMorosidadFila sel = tabla.getSelectionModel().getSelectedItem();
            if (sel == null) return;
            try {
                var orden = dao.programarOrdenCorte(sel);
                recargarAsync.run();
                mostrarAlerta(Alert.AlertType.INFORMATION, "Orden de Corte Programada",
                        "Orden generada correctamente.\nModalidad aplicada: " + orden.getTipoCorte());
            } catch (SQLException ex) {
                mostrarAlerta(Alert.AlertType.WARNING, "Validación de Corte", ex.getMessage());
            }
        });

        btnVerificarPagosCorte.setOnAction(e -> {
            SuministroMorosidadFila sel = tabla.getSelectionModel().getSelectedItem();
            if (sel == null) return;
            try {
                boolean sigueVigente = dao.verificarPagosAntesDeCorteYAnularSiCorresponde(sel);
                recargarAsync.run();
                if (sigueVigente) {
                    mostrarAlerta(Alert.AlertType.INFORMATION, "Orden de Corte Vigente",
                            "El suministro aún mantiene 2 o más facturaciones vencidas sin convenio. La orden "
                            + sel.idOrdenCorte + " continúa habilitada.");
                } else {
                    mostrarAlerta(Alert.AlertType.INFORMATION, "Orden de Corte Anulada (RN-16)",
                            "Se detectó pago previo o convenio vigente. La orden " + sel.idOrdenCorte + " ha sido ANULADA automáticamente.");
                }
            } catch (SQLException ex) {
                mostrarAlerta(Alert.AlertType.WARNING, "Verificación Pre-Corte", ex.getMessage());
            }
        });

        btnGenerarReconexion.setOnAction(e -> {
            SuministroMorosidadFila sel = tabla.getSelectionModel().getSelectedItem();
            if (sel == null) return;
            try {
                String idRex = dao.generarOrdenReconexion(sel);
                recargarAsync.run();
                mostrarAlerta(Alert.AlertType.INFORMATION, "Orden de Reconexión Generada",
                        "Orden " + idRex + " emitida y enviada al Contratista ejecutor (RN-21 verificada).");
            } catch (SQLException ex) {
                mostrarAlerta(Alert.AlertType.WARNING, "Validación de Reconexión", ex.getMessage());
            }
        });

        btnBajaDefinitiva.setOnAction(e -> {
            SuministroMorosidadFila sel = tabla.getSelectionModel().getSelectedItem();
            if (sel == null) return;
            Alert conf = new Alert(Alert.AlertType.CONFIRMATION,
                    "¿Confirmar BAJA DEFINITIVA del contrato para el suministro " + sel.numeroSuministro + "?",
                    ButtonType.YES, ButtonType.NO);
            conf.setHeaderText("Confirmación de Baja Definitiva (RN-22)");
            if (conf.showAndWait().orElse(ButtonType.NO) == ButtonType.YES) {
                try {
                    dao.darDeBajaDefinitivaPorMorosidad(sel);
                    recargarAsync.run();
                    mostrarAlerta(Alert.AlertType.INFORMATION, "Contrato dado de Baja",
                            "El suministro " + sel.numeroSuministro + " pasó a estado BAJA_DEFINITIVA.");
                } catch (SQLException ex) {
                    mostrarAlerta(Alert.AlertType.WARNING, "No procede Baja Definitiva", ex.getMessage());
                }
            }
        });

        btnEjecutarCorte.setOnAction(e -> {
            SuministroMorosidadFila sel = tabla.getSelectionModel().getSelectedItem();
            if (sel == null) return;
            TextInputDialog dlg = new TextInputDialog(String.valueOf(sel.lecturaActualMedidor));
            dlg.setTitle("Ejecución de Corte en Campo");
            dlg.setHeaderText("Suministro: " + sel.numeroSuministro + " | Modalidad: " + sel.tipoCorte);
            dlg.setContentText("Ingrese la lectura exacta del medidor al momento del corte (kWh):");
            Optional<String> res = dlg.showAndWait();
            if (res.isPresent()) {
                try {
                    double lec = Double.parseDouble(res.get().trim());
                    dao.ejecutarCorteEnCampo(sel, lec, u.codigoUsuario);
                    recargarAsync.run();
                    mostrarAlerta(Alert.AlertType.INFORMATION, "Corte Ejecutado",
                            "Corte registrado en campo y etiqueta de identificación dejada en el predio (HU-17).");
                } catch (NumberFormatException nfe) {
                    mostrarAlerta(Alert.AlertType.ERROR, "Dato inválido", "Ingrese un valor numérico válido.");
                } catch (SQLException ex) {
                    recargarAsync.run();
                    mostrarAlerta(Alert.AlertType.WARNING, "Resultado de Ejecución", ex.getMessage());
                }
            }
        });

        btnEjecutarReconexion.setOnAction(e -> {
            SuministroMorosidadFila sel = tabla.getSelectionModel().getSelectedItem();
            if (sel == null) return;
            try {
                dao.ejecutarReconexionEnCampo(sel, u.codigoUsuario);
                recargarAsync.run();
                mostrarAlerta(Alert.AlertType.INFORMATION, "Reconexión Ejecutada",
                        "Servicio eléctrico restablecido en campo. Pendiente inspección del Técnico Supervisor Comercial.");
            } catch (SQLException ex) {
                mostrarAlerta(Alert.AlertType.WARNING, "No se pudo ejecutar reconexión", ex.getMessage());
            }
        });

        btnAuditarCorte.setOnAction(e -> {
            SuministroMorosidadFila sel = tabla.getSelectionModel().getSelectedItem();
            if (sel == null) return;
            try {
                double cargo = dao.auditarCorteYAplicarCargo(sel, u.codigoUsuario);
                recargarAsync.run();
                mostrarAlerta(Alert.AlertType.INFORMATION, "Corte Auditado Conforme",
                        String.format("Inspección aprobada. Se cargó penalidad administrativa de S/ %.2f (%s) a la cuenta.",
                                cargo, sel.tipoCorte));
            } catch (SQLException ex) {
                mostrarAlerta(Alert.AlertType.WARNING, "Auditoría de Corte", ex.getMessage());
            }
        });

        btnAuditarReconexion.setOnAction(e -> {
            SuministroMorosidadFila sel = tabla.getSelectionModel().getSelectedItem();
            if (sel == null) return;
            try {
                double cargoRecx = dao.auditarReconexionYActivarSuministro(sel, u.codigoUsuario);
                recargarAsync.run();
                mostrarAlerta(Alert.AlertType.INFORMATION, "Suministro Activado",
                        String.format("Reconexión auditada conforme. Suministro ACTIVO y cargo de S/ %.2f agendado.", cargoRecx));
            } catch (SQLException ex) {
                mostrarAlerta(Alert.AlertType.WARNING, "Auditoría de Reconexión", ex.getMessage());
            }
        });

        btnClandestina.setOnAction(e -> {
            SuministroMorosidadFila sel = tabla.getSelectionModel().getSelectedItem();
            if (sel == null) return;
            double refLec = sel.lecturaEjecucionCorte != null ? sel.lecturaEjecucionCorte : sel.lecturaActualMedidor;
            TextInputDialog dlg = new TextInputDialog(String.valueOf(refLec + 15));
            dlg.setTitle("Inspección de Suministro Cortado");
            dlg.setHeaderText("Lectura registrada en corte: " + refLec + " kWh");
            dlg.setContentText("Ingrese la lectura detectada en inspección de campo:");
            Optional<String> res = dlg.showAndWait();
            if (res.isPresent()) {
                try {
                    double lecInsp = Double.parseDouble(res.get().trim());
                    var nuevoTipo = dao.detectarReconexionNoAutorizadaYEscalar(sel, lecInsp);
                    recargarAsync.run();
                    mostrarAlerta(Alert.AlertType.WARNING, "Reconexión Clandestina Detectada",
                            "Se detectó incremento de lectura en servicio cortado. Corte escalado a: " + nuevoTipo);
                } catch (NumberFormatException nfe) {
                    mostrarAlerta(Alert.AlertType.ERROR, "Dato inválido", "Ingrese un valor numérico válido.");
                } catch (SQLException ex) {
                    mostrarAlerta(Alert.AlertType.WARNING, "Validación de Inspección", ex.getMessage());
                }
            }
        });

        recargarAsync.run();

        root.getChildren().addAll(lblTitulo, lblSub, barraBotones, tabla, panelDetalle);
        return root;
    }

    // =========================================================================
    // VISTA 2: RECAUDACIÓN CAR, CONCILIACIÓN, CONVENIOS Y RECONEXIÓN (HU-18 a HU-20)
    // =========================================================================
    public Parent vistaPagosYReconexion() {
        UsuarioDTO u = SesionUsuario.getUsuario();
        String rol = u != null && u.nombreRol != null ? u.nombreRol : "";
        boolean esCliente = "Cliente".equalsIgnoreCase(u != null ? u.categoriaRol : "");
        Integer filtroClienteId = (esCliente && u != null) ? u.idPersona : null;

        VBox root = new VBox(10);
        root.setPadding(new Insets(18, 26, 18, 26));

        HBox headerBox = new HBox(12);
        headerBox.setAlignment(Pos.CENTER_LEFT);
        Label lblTitulo = new Label(esCliente
                ? "Portal de Pagos en Entidad Recaudadora (CAR) y Convenios"
                : "Recaudación CAR, Conciliación Bancaria y Convenios de Pago");
        lblTitulo.setFont(Font.font("System", FontWeight.BOLD, 18));

        Region spHead = new Region();
        HBox.setHgrow(spHead, Priority.ALWAYS);

        Button btnRefrescar = new Button("↻ Actualizar");
        headerBox.getChildren().addAll(lblTitulo, spHead, btnRefrescar);

        // --- SECCIÓN A: RECIBOS Y PAGOS EN CAR ---
        TableView<ReciboPagoFila> tablaRecibos = new TableView<>();
        tablaRecibos.setPrefHeight(205);
        tablaRecibos.setPlaceholder(new Label("Cargando recibos..."));

        TableColumn<ReciboPagoFila, String> colNro = new TableColumn<>("N° Recibo");
        colNro.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().nroRecibo));

        TableColumn<ReciboPagoFila, String> colSum = new TableColumn<>("Suministro / Titular");
        colSum.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().numeroSuministro + " - " + d.getValue().titular));

        TableColumn<ReciboPagoFila, String> colVenc = new TableColumn<>("Vencimiento");
        colVenc.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().fechaVencimiento + (d.getValue().diasVencidos > 0 ? " (+" + d.getValue().diasVencidos + "d)" : "")
        ));

        TableColumn<ReciboPagoFila, String> colCap = new TableColumn<>("Capital");
        colCap.setCellValueFactory(d -> new SimpleStringProperty(String.format("S/ %.2f", d.getValue().importeCapital)));

        TableColumn<ReciboPagoFila, String> colMora = new TableColumn<>("Mora + Corte");
        colMora.setCellValueFactory(d -> new SimpleStringProperty(
                String.format("S/ %.2f", d.getValue().interesMoratorio + d.getValue().recargoCorte)
        ));

        TableColumn<ReciboPagoFila, String> colTot = new TableColumn<>("Total Exigible");
        colTot.setCellValueFactory(d -> new SimpleStringProperty(String.format("S/ %.2f", d.getValue().totalExigible)));

        TableColumn<ReciboPagoFila, String> colEst = new TableColumn<>("Estado Recaudación / CAR");
        colEst.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().obtenerEstadoRecaudacion()));

        tablaRecibos.getColumns().addAll(colNro, colSum, colVenc, colCap, colMora, colTot, colEst);
        tablaRecibos.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        // --- SECCIÓN B: RESUMEN POR SUMINISTRO PARA CONVENIOS Y RECONEXIÓN ---
        TableView<SuministroMorosidadFila> tablaCuentas = new TableView<>();
        tablaCuentas.setPrefHeight(170);
        tablaCuentas.setPlaceholder(new Label("Cargando estados de cuenta..."));

        TableColumn<SuministroMorosidadFila, String> colCSum = new TableColumn<>("Suministro");
        colCSum.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().numeroSuministro + " (" + d.getValue().condicionCliente + ")"));

        TableColumn<SuministroMorosidadFila, String> colCEst = new TableColumn<>("Estado Servicio");
        colCEst.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().estadoSuministro));

        TableColumn<SuministroMorosidadFila, String> colCDeuda = new TableColumn<>("Deuda Exigible");
        colCDeuda.setCellValueFactory(d -> new SimpleStringProperty(String.format("S/ %.2f", d.getValue().totalExigible)));

        TableColumn<SuministroMorosidadFila, String> colCConv = new TableColumn<>("Convenio de Pago");
        colCConv.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().idConvenio != null
                        ? String.format("%s · %d/%d cuotas (S/ %.2f/mes) [%s]",
                        d.getValue().idConvenio, d.getValue().cuotasPagadas, d.getValue().cuotasTotales,
                        d.getValue().montoCuota, d.getValue().convenioVigente ? "VIGENTE" : "CERRADO/INCUMPLIDO")
                        : "Sin convenio"
        ));

        TableColumn<SuministroMorosidadFila, String> colCRecx = new TableColumn<>("Estado Reconexión");
        colCRecx.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().obtenerDiagnosticoFlujo()));

        tablaCuentas.getColumns().addAll(colCSum, colCEst, colCDeuda, colCConv, colCRecx);
        tablaCuentas.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        // Controles Sección A
        FlowPane boxPagoCar = new FlowPane(8, 8);
        boxPagoCar.setAlignment(Pos.CENTER_LEFT);

        ComboBox<EntidadRecaudadoraDTO> cmbCar = new ComboBox<>();
        cmbCar.setDisable(true);

        TextField txtMontoPago = new TextField();
        txtMontoPago.setPromptText("Monto (S/)");
        txtMontoPago.setPrefWidth(120);
        txtMontoPago.setDisable(true);

        Button btnPagarCar = new Button("Registrar Pago Completo en CAR (HU-18 / RN-20)");
        btnPagarCar.setStyle("-fx-background-color: #0284C7; -fx-text-fill: white; -fx-font-weight: bold;");
        btnPagarCar.setDisable(true);

        Button btnConciliar = new Button("Conciliar Pago CAR y Actualizar Saldo (HU-19)");
        btnConciliar.setStyle("-fx-background-color: #15803D; -fx-text-fill: white; -fx-font-weight: bold;");
        btnConciliar.setDisable(true);

        Button btnReversar = new Button("Reversar por Cheque Sin Fondos (HU-19)");
        btnReversar.setStyle("-fx-background-color: #DC2626; -fx-text-fill: white; -fx-font-weight: bold;");
        btnReversar.setDisable(true);

        boolean esCar = "Entidad Recaudadora / CAR".equalsIgnoreCase(rol);
        boolean esAsistenteRecaudacion = "Asistente de Recaudación".equalsIgnoreCase(rol);
        boolean esSupCobranzas = "Supervisor de Cobranzas".equalsIgnoreCase(rol);

        if (esCliente || esCar) {
            boxPagoCar.getChildren().addAll(new Label("Entidad CAR:"), cmbCar, new Label("Monto S/:"), txtMontoPago, btnPagarCar);
        }
        if (esAsistenteRecaudacion) {
            boxPagoCar.getChildren().addAll(btnConciliar, btnReversar);
        }

        // Controles Sección B
        FlowPane boxConvenios = new FlowPane(8, 8);
        boxConvenios.setAlignment(Pos.CENTER_LEFT);

        Spinner<Integer> spCuotas = new Spinner<>(2, 24, 6);
        spCuotas.setPrefWidth(72);
        spCuotas.setDisable(true);

        CheckBox chkCartaPoder = new CheckBox("Carta poder legalizada (si es inquilino)");
        chkCartaPoder.setDisable(true);

        Button btnAprobarConvenio = new Button(esSupCobranzas
                ? "Aprobar Convenio de Pago (HU-18)"
                : "Suscribir Convenio de Pago (HU-18)");
        btnAprobarConvenio.setStyle("-fx-background-color: #1D4ED8; -fx-text-fill: white; -fx-font-weight: bold;");
        btnAprobarConvenio.setDisable(true);

        Button btnPagarCuota = new Button("Pagar Cuota Convenio");
        btnPagarCuota.setDisable(true);

        Button btnIncumplirConv = new Button("Marcar Convenio Incumplido (HU-20)");
        btnIncumplirConv.setDisable(true);

        Button btnAutorizarRecx = new Button("Generar Orden Reconexión (RN-21)");
        btnAutorizarRecx.setStyle("-fx-background-color: #15803D; -fx-text-fill: white; -fx-font-weight: bold;");
        btnAutorizarRecx.setDisable(true);

        if (esSupCobranzas || esCliente) {
            boxConvenios.getChildren().addAll(new Label("Cuotas:"), spCuotas, chkCartaPoder, btnAprobarConvenio, btnPagarCuota);
        }
        if (esSupCobranzas) {
            boxConvenios.getChildren().addAll(btnIncumplirConv, btnAutorizarRecx);
        }

        // Tarjetas KPI inferiores
        Label lblRecNro = new Label("Sin recibo seleccionado");
        Label lblRecDesglose = new Label("Capital: S/ 0.00  ·  Mora: S/ 0.00  ·  Corte: S/ 0.00");
        Label lblRecBadge = crearBadge("SIN SELECCIÓN", "#E2E8F0", "#475569");

        Label lblCtaSum = new Label("Sin suministro seleccionado");
        Label lblCtaConv = new Label("Convenio: Sin convenio registrado");
        Label lblCtaBadge = crearBadge("SIN SELECCIÓN", "#E2E8F0", "#475569");

        Label lblCtaDeuda = new Label("S/ 0.00");
        Label lblCtaSubDeuda = new Label("Saldo pendiente de regularización");

        VBox cardRec = crearTarjetaBase("#0284C7");
        HBox.setHgrow(cardRec, Priority.ALWAYS);
        HBox topRec = new HBox(8, crearTituloTarjeta("RECIBO SELECCIONADO"), new Region(), lblRecBadge);
        HBox.setHgrow(topRec.getChildren().get(1), Priority.ALWAYS);
        lblRecNro.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");
        lblRecDesglose.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #475569;");
        lblRecDesglose.setWrapText(true);
        cardRec.getChildren().addAll(topRec, lblRecNro, lblRecDesglose);

        VBox cardCta = crearTarjetaBase("#1D4ED8");
        HBox.setHgrow(cardCta, Priority.ALWAYS);
        HBox topCta = new HBox(8, crearTituloTarjeta("ESTADO DE CUENTA Y CONVENIO"), new Region(), lblCtaBadge);
        HBox.setHgrow(topCta.getChildren().get(1), Priority.ALWAYS);
        lblCtaSum.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");
        lblCtaConv.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #475569;");
        lblCtaConv.setWrapText(true);
        cardCta.getChildren().addAll(topCta, lblCtaSum, lblCtaConv);

        VBox cardDeuda = crearTarjetaBase("#15803D");
        cardDeuda.setMinWidth(210);
        cardDeuda.setAlignment(Pos.CENTER_LEFT);
        lblCtaDeuda.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");
        lblCtaSubDeuda.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748B;");
        cardDeuda.getChildren().addAll(crearTituloTarjeta("DEUDA EXIGIBLE"), lblCtaDeuda, lblCtaSubDeuda);

        HBox panelDetalleRecaudacion = new HBox(12, cardRec, cardCta, cardDeuda);
        panelDetalleRecaudacion.setPadding(new Insets(4, 0, 0, 0));

        Runnable actualizarVisibilidadTarjetas = () -> {
            boolean hayRecibo = tablaRecibos.getSelectionModel().getSelectedItem() != null;
            boolean hayCuenta = tablaCuentas.getSelectionModel().getSelectedItem() != null;

            cardRec.setVisible(hayRecibo);
            cardRec.setManaged(hayRecibo);

            cardCta.setVisible(hayCuenta);
            cardCta.setManaged(hayCuenta);

            cardDeuda.setVisible(hayCuenta);
            cardDeuda.setManaged(hayCuenta);

            boolean mostrarPanel = hayRecibo || hayCuenta;
            panelDetalleRecaudacion.setVisible(mostrarPanel);
            panelDetalleRecaudacion.setManaged(mostrarPanel);
        };

        Runnable actualizarBotonesRecibos = () -> {
            ReciboPagoFila sel = tablaRecibos.getSelectionModel().getSelectedItem();
            if (sel == null) {
                cmbCar.setDisable(true);
                txtMontoPago.setDisable(true);
                txtMontoPago.clear();
                btnPagarCar.setDisable(true);
                btnConciliar.setDisable(true);
                btnReversar.setDisable(true);
                actualizarVisibilidadTarjetas.run();
                return;
            }

            boolean yaPagado = "PAGADO".equalsIgnoreCase(sel.estadoRecibo);
            boolean tieneOperacionCar = sel.idPagoCar != null && !sel.reversado;
            boolean pendienteConciliar = tieneOperacionCar && !sel.conciliado;

            boolean puedePagarEnCar = !yaPagado && !pendienteConciliar;
            cmbCar.setDisable(!puedePagarEnCar);
            txtMontoPago.setDisable(!puedePagarEnCar);
            btnPagarCar.setDisable(!puedePagarEnCar);
            txtMontoPago.setText(puedePagarEnCar ? String.format(Locale.US, "%.2f", sel.totalExigible) : "");

            btnConciliar.setDisable(!pendienteConciliar);
            btnReversar.setDisable(!tieneOperacionCar);

            lblRecNro.setText(sel.nroRecibo + "  ·  " + sel.numeroSuministro + "  (Total: S/ " + String.format("%.2f", sel.totalExigible) + ")");
            lblRecDesglose.setText(String.format("Vence: %s  |  Capital: S/ %.2f  ·  Mora: S/ %.2f  ·  Corte: S/ %.2f",
                    sel.fechaVencimiento, sel.importeCapital, sel.interesMoratorio, sel.recargoCorte));
            if (yaPagado) {
                actualizarBadge(lblRecBadge, sel.obtenerEstadoRecaudacion(), "#DCFCE7", "#15803D");
            } else if (pendienteConciliar) {
                actualizarBadge(lblRecBadge, sel.obtenerEstadoRecaudacion(), "#FEF3C7", "#B45309");
            } else if (sel.diasVencidos > 0 || sel.reversado) {
                actualizarBadge(lblRecBadge, sel.obtenerEstadoRecaudacion(), "#FEE2E2", "#B91C1C");
            } else {
                actualizarBadge(lblRecBadge, sel.obtenerEstadoRecaudacion(), "#E0F2FE", "#0369A1");
            }
            actualizarVisibilidadTarjetas.run();
        };

        Runnable actualizarBotonesCuentas = () -> {
            SuministroMorosidadFila sel = tablaCuentas.getSelectionModel().getSelectedItem();
            if (sel == null) {
                spCuotas.setDisable(true);
                chkCartaPoder.setDisable(true);
                btnAprobarConvenio.setDisable(true);
                btnPagarCuota.setDisable(true);
                btnIncumplirConv.setDisable(true);
                btnAutorizarRecx.setDisable(true);
                actualizarVisibilidadTarjetas.run();
                return;
            }

            boolean tieneDeuda = sel.totalExigible > 0.0;
            boolean tieneCuotasPendientes = sel.cuotasTotales > 0 && sel.cuotasPagadas < sel.cuotasTotales;
            boolean tieneConvenioVigente = sel.convenioVigente
                    && sel.idConvenio != null
                    && tieneDeuda
                    && tieneCuotasPendientes;
            boolean esInquilino = "INQUILINO".equalsIgnoreCase(sel.condicionCliente);
            boolean esCortado = "CORTADO".equalsIgnoreCase(sel.estadoSuministro);
            boolean esBaja = "BAJA_DEFINITIVA".equalsIgnoreCase(sel.estadoSuministro);
            boolean recxEnCurso = "PROGRAMADA".equalsIgnoreCase(sel.estadoOrdenReconexion)
                    || "EJECUTADA".equalsIgnoreCase(sel.estadoOrdenReconexion);

            boolean puedeSuscribirConvenio = tieneDeuda && !tieneConvenioVigente && !esBaja;
            spCuotas.setDisable(!puedeSuscribirConvenio);
            chkCartaPoder.setDisable(!puedeSuscribirConvenio || !esInquilino);
            if (!esInquilino) chkCartaPoder.setSelected(false);
            btnAprobarConvenio.setDisable(!puedeSuscribirConvenio);

            btnPagarCuota.setDisable(!tieneConvenioVigente);
            btnIncumplirConv.setDisable(!tieneConvenioVigente);

            boolean puedeReconexion = esCortado && (!tieneDeuda || tieneConvenioVigente) && !recxEnCurso;
            btnAutorizarRecx.setDisable(!puedeReconexion);

            lblCtaSum.setText(sel.numeroSuministro + "  ·  " + sel.condicionCliente);
            lblCtaConv.setText(sel.idConvenio != null
                    ? String.format("Convenio %s: %d/%d cuotas (S/ %.2f/mes)",
                    sel.idConvenio, sel.cuotasPagadas, sel.cuotasTotales, sel.montoCuota)
                    : "Sin convenio de fraccionamiento");

            if (esCortado) {
                actualizarBadge(lblCtaBadge, "SERVICIO CORTADO", "#FEE2E2", "#B91C1C");
            } else if (tieneDeuda) {
                actualizarBadge(lblCtaBadge, "CON DEUDA PENDIENTE", "#FEF3C7", "#B45309");
            } else {
                actualizarBadge(lblCtaBadge, "CUENTA AL DÍA", "#DCFCE7", "#15803D");
            }

            lblCtaDeuda.setText(String.format("S/ %.2f", sel.totalExigible));
            lblCtaDeuda.setStyle(tieneDeuda
                    ? "-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #B91C1C;"
                    : "-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #15803D;");
            lblCtaSubDeuda.setText(tieneDeuda
                    ? sel.cantidadRecibosVencidos + " recibo(s) vencido(s)"
                    : "Sin deuda exigible pendiente");
            actualizarVisibilidadTarjetas.run();
        };

        tablaRecibos.getSelectionModel().selectedItemProperty().addListener((obs, ant, sel) -> {
            if (sel != null) {
                tablaCuentas.getSelectionModel().clearSelection();
            }
            actualizarBotonesRecibos.run();
        });

        tablaCuentas.getSelectionModel().selectedItemProperty().addListener((obs, ant, sel) -> {
            if (sel != null) {
                tablaRecibos.getSelectionModel().clearSelection();
            }
            actualizarBotonesCuentas.run();
        });

        Runnable recargarTodoAsync = () -> {
            if (esCliente && (filtroClienteId == null || filtroClienteId <= 0)) {
                tablaRecibos.setItems(FXCollections.observableArrayList());
                tablaRecibos.setPlaceholder(new Label("Aún no cuenta con suministros ni recibos registrados."));
                tablaCuentas.setItems(FXCollections.observableArrayList());
                tablaCuentas.setPlaceholder(new Label("Aún no cuenta con suministros registrados."));
                actualizarBotonesRecibos.run();
                actualizarBotonesCuentas.run();
                return;
            }

            String recPrev = tablaRecibos.getSelectionModel().getSelectedItem() != null
                    ? tablaRecibos.getSelectionModel().getSelectedItem().nroRecibo : null;
            String sumPrev = tablaCuentas.getSelectionModel().getSelectedItem() != null
                    ? tablaCuentas.getSelectionModel().getSelectedItem().numeroSuministro : null;

            btnRefrescar.setDisable(true);
            Task<Object[]> task = new Task<>() {
                @Override
                protected Object[] call() {
                    List<SuministroMorosidadFila> cuentas = dao.listarCarteraMorosidad(filtroClienteId);
                    List<ReciboPagoFila> recibos = dao.listarRecibosYRecaudacion(filtroClienteId, false);
                    List<EntidadRecaudadoraDTO> cars = cmbCar.getItems().isEmpty()
                            ? dao.listarEntidadesRecaudadoras() : null;
                    return new Object[]{cuentas, recibos, cars};
                }
            };
            task.setOnSucceeded(ev -> {
                Object[] res = task.getValue();
                @SuppressWarnings("unchecked")
                List<SuministroMorosidadFila> cuentas = (List<SuministroMorosidadFila>) res[0];
                @SuppressWarnings("unchecked")
                List<ReciboPagoFila> recibos = (List<ReciboPagoFila>) res[1];
                @SuppressWarnings("unchecked")
                List<EntidadRecaudadoraDTO> cars = (List<EntidadRecaudadoraDTO>) res[2];

                if (cars != null) {
                    cmbCar.setItems(FXCollections.observableArrayList(cars));
                    if (!cars.isEmpty()) cmbCar.getSelectionModel().selectFirst();
                }

                tablaRecibos.setItems(FXCollections.observableArrayList(recibos));
                tablaRecibos.setPlaceholder(new Label(esCliente
                        ? "No tiene recibos emitidos en sus suministros."
                        : "Sin recibos pendientes de pago ni operaciones CAR por conciliar."));

                tablaCuentas.setItems(FXCollections.observableArrayList(cuentas));
                tablaCuentas.setPlaceholder(new Label(esCliente
                        ? "Aún no cuenta con suministros registrados a su nombre."
                        : "Sin cuentas morosas, con convenio vigente o pendientes de reconexión."));

                if (recPrev != null) {
                    recibos.stream().filter(r -> recPrev.equals(r.nroRecibo)).findFirst()
                            .ifPresent(r -> tablaRecibos.getSelectionModel().select(r));
                } else if (sumPrev != null) {
                    cuentas.stream().filter(c -> sumPrev.equals(c.numeroSuministro)).findFirst()
                            .ifPresent(c -> tablaCuentas.getSelectionModel().select(c));
                }

                actualizarBotonesRecibos.run();
                actualizarBotonesCuentas.run();
                btnRefrescar.setDisable(false);
            });
            task.setOnFailed(ev -> {
                tablaRecibos.setPlaceholder(new Label("Error al cargar recibos."));
                tablaCuentas.setPlaceholder(new Label("Error al cargar cuentas."));
                btnRefrescar.setDisable(false);
            });
            Thread th = new Thread(task, "Hilo-Carga-Recaudacion");
            th.setDaemon(true);
            th.start();
        };

        btnRefrescar.setOnAction(e -> recargarTodoAsync.run());

        btnPagarCar.setOnAction(e -> {
            ReciboPagoFila sel = tablaRecibos.getSelectionModel().getSelectedItem();
            EntidadRecaudadoraDTO carSel = cmbCar.getValue();
            if (sel == null || carSel == null) return;
            try {
                double monto = Double.parseDouble(txtMontoPago.getText().trim());
                dao.registrarPagoEnCAR(sel, carSel.ruc, monto);
                recargarTodoAsync.run();
                mostrarAlerta(Alert.AlertType.INFORMATION, "Operación Reportada por CAR",
                        "Pago completo registrado en " + carSel.nombre + ". Pendiente conciliación por Asistente de Recaudación.");
            } catch (NumberFormatException nfe) {
                mostrarAlerta(Alert.AlertType.ERROR, "Monto inválido", "Ingrese un monto numérico válido.");
            } catch (SQLException ex) {
                mostrarAlerta(Alert.AlertType.WARNING, "Pago Rechazado", ex.getMessage());
            }
        });

        btnConciliar.setOnAction(e -> {
            ReciboPagoFila sel = tablaRecibos.getSelectionModel().getSelectedItem();
            if (sel == null) return;
            try {
                dao.conciliarPagoCAR(sel);
                recargarTodoAsync.run();
                mostrarAlerta(Alert.AlertType.INFORMATION, "Pago Conciliado",
                        "Pago conciliado contablemente. Saldo actualizado en tiempo real para " + sel.numeroSuministro + ".");
            } catch (SQLException ex) {
                mostrarAlerta(Alert.AlertType.WARNING, "Error de Conciliación", ex.getMessage());
            }
        });

        btnReversar.setOnAction(e -> {
            ReciboPagoFila sel = tablaRecibos.getSelectionModel().getSelectedItem();
            if (sel == null) return;
            try {
                dao.reversarPagoPorChequeRebotado(sel, "Cheque devuelto / sin fondos reportado por entidad bancaria");
                recargarTodoAsync.run();
                mostrarAlerta(Alert.AlertType.WARNING, "Pago Reversado",
                        "El pago del recibo " + sel.nroRecibo + " fue reversado y la deuda vuelve a estar activa.");
            } catch (SQLException ex) {
                mostrarAlerta(Alert.AlertType.WARNING, "No se pudo reversar", ex.getMessage());
            }
        });

        btnAprobarConvenio.setOnAction(e -> {
            SuministroMorosidadFila sel = tablaCuentas.getSelectionModel().getSelectedItem();
            if (sel == null) return;
            try {
                var conv = dao.aprobarConvenioPago(sel, spCuotas.getValue(), chkCartaPoder.isSelected());
                recargarTodoAsync.run();
                mostrarAlerta(Alert.AlertType.INFORMATION, "Convenio Vigente",
                        String.format("Convenio %s aprobado: %d cuotas mensuales de S/ %.2f.",
                                conv.getIdConvenio(), conv.getCuotasTotales(), conv.getMontoCuota()));
            } catch (SQLException ex) {
                mostrarAlerta(Alert.AlertType.WARNING, "Validación de Convenio", ex.getMessage());
            }
        });

        btnPagarCuota.setOnAction(e -> {
            SuministroMorosidadFila sel = tablaCuentas.getSelectionModel().getSelectedItem();
            if (sel == null) return;
            try {
                dao.registrarPagoCuotaConvenio(sel);
                recargarTodoAsync.run();
                mostrarAlerta(Alert.AlertType.INFORMATION, "Cuota Registrada", "Se registró el pago de 1 cuota del convenio.");
            } catch (SQLException ex) {
                mostrarAlerta(Alert.AlertType.WARNING, "Error en Cuota", ex.getMessage());
            }
        });

        btnIncumplirConv.setOnAction(e -> {
            SuministroMorosidadFila sel = tablaCuentas.getSelectionModel().getSelectedItem();
            if (sel == null) return;
            try {
                dao.marcarConvenioIncumplido(sel);
                recargarTodoAsync.run();
                mostrarAlerta(Alert.AlertType.WARNING, "Convenio Incumplido",
                        "El convenio pasó a NO VIGENTE. Se mantiene el corte del servicio (HU-20).");
            } catch (SQLException ex) {
                mostrarAlerta(Alert.AlertType.WARNING, "Convenio", ex.getMessage());
            }
        });

        btnAutorizarRecx.setOnAction(e -> {
            SuministroMorosidadFila sel = tablaCuentas.getSelectionModel().getSelectedItem();
            if (sel == null) return;
            try {
                String idRex = dao.generarOrdenReconexion(sel);
                recargarTodoAsync.run();
                mostrarAlerta(Alert.AlertType.INFORMATION, "Orden de Reconexión Emitida",
                        "Orden " + idRex + " generada tras verificar regularización de deuda o convenio vigente.");
            } catch (SQLException ex) {
                mostrarAlerta(Alert.AlertType.WARNING, "Validación RN-21", ex.getMessage());
            }
        });

        recargarTodoAsync.run();

        Label lblSecRecibos = new Label("1. Recibos Pendientes / Vencidos y Operaciones en Entidad Recaudadora (CAR):");
        lblSecRecibos.setFont(Font.font("System", FontWeight.BOLD, 13));

        Label lblSecCuentas = new Label("2. Estado de Cuenta por Suministro, Convenios de Pago y Reconexión:");
        lblSecCuentas.setFont(Font.font("System", FontWeight.BOLD, 13));

        root.getChildren().addAll(
                headerBox,
                lblSecRecibos, boxPagoCar, tablaRecibos,
                lblSecCuentas, boxConvenios, tablaCuentas,
                panelDetalleRecaudacion
        );
        return root;
    }

    // =========================================================================
    // TARJETAS KPI VISUALES (DISEÑO MODERNO CON BORDE LATERAL Y BADGES)
    // =========================================================================
    private HBox construirPanelTarjetasMonitor(
            Label lblSum, Label lblPredio, Label badgeEstado,
            Label lblDiag, Label lblDesglose, Label lblTotal) {

        HBox contenedor = new HBox(12);
        contenedor.setPadding(new Insets(4, 0, 0, 0));

        VBox card1 = crearTarjetaBase("#1D4ED8");
        HBox.setHgrow(card1, Priority.ALWAYS);
        HBox top1 = new HBox(8, crearTituloTarjeta("SUMINISTRO Y MEDIDOR"), new Region(), badgeEstado);
        HBox.setHgrow(top1.getChildren().get(1), Priority.ALWAYS);
        lblSum.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");
        lblPredio.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #64748B;");
        lblPredio.setWrapText(true);
        card1.getChildren().addAll(top1, lblSum, lblPredio);

        VBox card2 = crearTarjetaBase("#0284C7");
        HBox.setHgrow(card2, Priority.ALWAYS);
        lblDiag.setStyle("-fx-font-size: 12.5px; -fx-font-weight: bold; -fx-text-fill: #1E293B;");
        lblDesglose.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #475569;");
        card2.getChildren().addAll(crearTituloTarjeta("DIAGNÓSTICO DE CARTERA"), lblDiag, lblDesglose);

        VBox card3 = crearTarjetaBase("#B91C1C");
        card3.setMinWidth(210);
        card3.setAlignment(Pos.CENTER_LEFT);
        lblTotal.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #0F172A;");
        Label lblSubTot = new Label("Capital + Mora + Penalidades");
        lblSubTot.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748B;");
        card3.getChildren().addAll(crearTituloTarjeta("TOTAL EXIGIBLE"), lblTotal, lblSubTot);

        contenedor.getChildren().addAll(card1, card2, card3);
        return contenedor;
    }

    private VBox crearTarjetaBase(String colorBordeIzquierdo) {
        VBox card = new VBox(5);
        card.setPadding(new Insets(10, 14, 10, 14));
        card.setStyle(
                "-fx-background-color: #FFFFFF;"
                + "-fx-border-color: #E2E8F0 #E2E8F0 #E2E8F0 " + colorBordeIzquierdo + ";"
                + "-fx-border-width: 1 1 1 4;"
                + "-fx-border-radius: 6;"
                + "-fx-background-radius: 6;"
                + "-fx-effect: dropshadow(gaussian, rgba(15,23,42,0.05), 6, 0, 0, 2);"
        );
        return card;
    }

    private Label crearTituloTarjeta(String texto) {
        Label lbl = new Label(texto);
        lbl.setStyle("-fx-font-size: 10.5px; -fx-font-weight: bold; -fx-text-fill: #64748B;");
        return lbl;
    }

    private Label crearBadge(String texto, String bgHex, String textHex) {
        Label badge = new Label(texto);
        actualizarBadge(badge, texto, bgHex, textHex);
        return badge;
    }

    private void actualizarBadge(Label badge, String texto, String bgHex, String textHex) {
        badge.setText(texto);
        badge.setStyle(
                "-fx-background-color: " + bgHex + ";"
                + "-fx-text-fill: " + textHex + ";"
                + "-fx-font-size: 10.5px;"
                + "-fx-font-weight: bold;"
                + "-fx-padding: 2 8 2 8;"
                + "-fx-background-radius: 10;"
        );
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}