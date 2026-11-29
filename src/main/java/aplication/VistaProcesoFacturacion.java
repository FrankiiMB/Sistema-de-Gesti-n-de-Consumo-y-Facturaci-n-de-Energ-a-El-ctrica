package aplication;

import database.LecturaFacturacionDAO;
import database.LecturaFacturacionDAO.CicloLecturaFila;
import database.LecturaFacturacionDAO.OrdenLecturaDTO;
import database.LecturaFacturacionDAO.SuministroActivoDTO;
import database.UsuarioDAO.UsuarioDTO;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import lecturafacturacionyrepartoderecibos.*;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Optional;

public class VistaProcesoFacturacion {

    private final LecturaFacturacionDAO dao = new LecturaFacturacionDAO();

    // =========================================================================
    // VISTA 2A: CRONOGRAMA, TOMA DE LECTURA EN CAMPO Y SUPERVISIÓN DE MEDICIONES
    // =========================================================================
    public Parent vistaTomaLectura() {
        UsuarioDTO u = ContextoSistema.getUsuario();
        String rol = (u != null && u.nombreRol != null) ? u.nombreRol : "";
        boolean esAdmin = "Administrador".equalsIgnoreCase(rol);

        VBox root = new VBox(12);
        root.setPadding(new Insets(18, 28, 18, 28));

        Label lblTitulo = new Label("Cronograma, Toma de Lectura y Supervisión de Mediciones");
        lblTitulo.setFont(Font.font("System", FontWeight.BOLD, 18));
        root.getChildren().add(lblTitulo);

        // ---------------------------------------------------------------------
        // TABLA DE ÓRDENES Y CRONOGRAMA PROGRAMADO
        // ---------------------------------------------------------------------
        TitledPane panelOrdenes = new TitledPane();
        panelOrdenes.setText("Órdenes de Lectura Programadas y Asignadas al Contratista");
        panelOrdenes.setCollapsible(false);

        TableView<OrdenLecturaDTO> tablaOrdenes = new TableView<>();
        tablaOrdenes.setPrefHeight(125);

        TableColumn<OrdenLecturaDTO, String> colOrdId = new TableColumn<>("ID Orden");
        colOrdId.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().idOrden));

        TableColumn<OrdenLecturaDTO, String> colOrdPer = new TableColumn<>("Periodo");
        colOrdPer.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().idPeriodo));

        TableColumn<OrdenLecturaDTO, String> colOrdVig = new TableColumn<>("Vigencia del Periodo");
        colOrdVig.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().fechaInicioPeriodo + " al " + d.getValue().fechaFinPeriodo));

        TableColumn<OrdenLecturaDTO, String> colOrdRuta = new TableColumn<>("Ruta / Bloque");
        colOrdRuta.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().ruta + " · " + d.getValue().bloque));

        TableColumn<OrdenLecturaDTO, String> colOrdCont = new TableColumn<>("Contratista Asignado");
        colOrdCont.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().contratista));

        TableColumn<OrdenLecturaDTO, String> colOrdEst = new TableColumn<>("Estado de Atención");
        colOrdEst.setCellValueFactory(d -> {
            String est = d.getValue().estado;
            String texto = "PROGRAMADA".equalsIgnoreCase(est)
                    ? "PROGRAMADA (Pendiente en Bandeja Contratista)"
                    : "EJECUTADA (Lectura Enviada)";
            return new SimpleStringProperty(texto);
        });

        tablaOrdenes.getColumns().addAll(colOrdId, colOrdPer, colOrdVig, colOrdRuta, colOrdCont, colOrdEst);
        tablaOrdenes.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        panelOrdenes.setContent(tablaOrdenes);

        // ---------------------------------------------------------------------
        // TABLA CENTRAL DE LECTURAS TOMADAS EN CAMPO
        // ---------------------------------------------------------------------
        TableView<CicloLecturaFila> tabla = new TableView<>();
        tabla.setPrefHeight(200);

        TableColumn<CicloLecturaFila, String> colLec = new TableColumn<>("Lectura");
        colLec.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().idLectura));

        TableColumn<CicloLecturaFila, String> colPer = new TableColumn<>("Periodo");
        colPer.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().idPeriodo));

        TableColumn<CicloLecturaFila, String> colSum = new TableColumn<>("Suministro");
        colSum.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().numeroSuministro));

        TableColumn<CicloLecturaFila, String> colTit = new TableColumn<>("Titular");
        colTit.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().titular));

        TableColumn<CicloLecturaFila, String> colMed = new TableColumn<>("Medidor (Sis / Leído)");
        colMed.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().medidorSistema + " / " + d.getValue().medidorLeido));

        TableColumn<CicloLecturaFila, String> colVal = new TableColumn<>("Lect. Ant -> Act");
        colVal.setCellValueFactory(d -> new SimpleStringProperty(
                String.format("%.2f -> %.2f", d.getValue().lecturaAnterior, d.getValue().lecturaActual)));

        TableColumn<CicloLecturaFila, String> colEstado = new TableColumn<>("Estado / Incidencia");
        colEstado.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().obtenerEstadoFlujo()));

        tabla.getColumns().addAll(colLec, colPer, colSum, colTit, colMed, colVal, colEstado);
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        tabla.setRowFactory(tv -> {
            TableRow<CicloLecturaFila> row = new TableRow<>();
            row.addEventFilter(MouseEvent.MOUSE_PRESSED, event -> {
                final int idx = row.getIndex();
                if (!row.isEmpty() && idx >= 0 && idx < tabla.getItems().size()
                        && tabla.getSelectionModel().isSelected(idx)) {
                    tabla.getSelectionModel().clearSelection();
                    event.consume();
                }
            });
            return row;
        });

        // ---------------------------------------------------------------------
        // PANEL DE DETALLE ESTRUCTURADO DE LECTURA E INCIDENCIA
        // ---------------------------------------------------------------------
        TitledPane panelDetalle = new TitledPane();
        panelDetalle.setText("Detalle de Lectura e Incidencia");
        panelDetalle.setCollapsible(false);
        panelDetalle.setVisible(false);
        panelDetalle.setManaged(false);

        VBox boxDetalleCard = new VBox(10);
        boxDetalleCard.setPadding(new Insets(12));
        boxDetalleCard.setStyle("-fx-background-color: #F8FAFC; -fx-border-color: #E2E8F0; -fx-border-radius: 6; -fx-background-radius: 6;");
        panelDetalle.setContent(boxDetalleCard);

        ComboBox<OrdenLecturaDTO> cmbOrdenes = new ComboBox<>();
        ComboBox<SuministroActivoDTO> cmbSuministros = new ComboBox<>();

        Runnable refrescarOrdenes = () -> {
            var ordenes = FXCollections.observableArrayList(dao.listarOrdenesLectura());
            tablaOrdenes.setItems(ordenes);
            cmbOrdenes.setItems(ordenes);
            if (!ordenes.isEmpty()) {
                cmbOrdenes.getSelectionModel().selectFirst();
            }
        };

        // ---------------------------------------------------------------------
        // PANEL 1: ASISTENTE DE FACTURACIÓN - PROGRAMAR CRONOGRAMA
        // ---------------------------------------------------------------------
        if (esAdmin || "Asistente de Facturación".equalsIgnoreCase(rol)) {
            TitledPane panelAsistente = new TitledPane();
            panelAsistente.setText("Programación de Periodo (~30 días) y Órdenes de Lectura");
            panelAsistente.setCollapsible(false);

            GridPane gridAsis = new GridPane();
            gridAsis.setHgap(15);
            gridAsis.setVgap(10);
            gridAsis.setPadding(new Insets(12));

            DatePicker dpInicio = new DatePicker(LocalDate.now());
            DatePicker dpFin = new DatePicker(LocalDate.now().plusDays(30));
            Label lblDias = new Label("Duración: 30 días (Periodo válido)");
            lblDias.setStyle("-fx-text-fill: #16A34A; -fx-font-weight: bold;");

            Runnable actualizarDias = () -> {
                if (dpInicio.getValue() != null && dpFin.getValue() != null) {
                    PeriodoFacturacion tmp = new PeriodoFacturacion("TMP", dpInicio.getValue(), dpFin.getValue());
                    boolean ok = tmp.esPeriodoValidoAproximado30Dias();
                    lblDias.setText("Duración: " + tmp.getDiasPeriodo() + " días " + (ok ? "(Periodo válido)" : "(Debe ser entre 27 y 33 días)"));
                    lblDias.setStyle(ok ? "-fx-text-fill: #16A34A; -fx-font-weight: bold;" : "-fx-text-fill: #DC2626; -fx-font-weight: bold;");
                }
            };
            dpInicio.valueProperty().addListener((o, a, n) -> actualizarDias.run());
            dpFin.valueProperty().addListener((o, a, n) -> actualizarDias.run());

            Button btnProgramar = new Button("Programar Cronograma y Enviar Órdenes");

            gridAsis.add(new Label("Fecha Inicio Periodo:"), 0, 0); gridAsis.add(dpInicio, 1, 0);
            gridAsis.add(new Label("Fecha Fin Periodo:"), 2, 0);    gridAsis.add(dpFin, 3, 0);
            gridAsis.add(lblDias, 1, 1, 2, 1);                      gridAsis.add(btnProgramar, 3, 1);

            btnProgramar.setOnAction(e -> {
                try {
                    PeriodoFacturacion p = dao.programarPeriodoYOrdenes(dpInicio.getValue(), dpFin.getValue());
                    refrescarOrdenes.run();
                    mostrarMensaje(Alert.AlertType.INFORMATION, "Cronograma programado",
                            "Periodo " + p.getIdPeriodo() + " (" + p.getDiasPeriodo() + " días) creado con rutas y bloques.\n\nÓrdenes enviadas y visibles en la bandeja del Contratista de Lectura.");
                } catch (SQLException ex) {
                    mostrarMensaje(Alert.AlertType.WARNING, "Error de programación", ex.getMessage());
                }
            });

            panelAsistente.setContent(gridAsis);
            root.getChildren().add(panelAsistente);
        }

        root.getChildren().add(panelOrdenes);

        // ---------------------------------------------------------------------
        // PANEL 2: CONTRATISTA DE LECTURA - TOMA EN CAMPO E INCIDENCIAS
        // ---------------------------------------------------------------------
        Button btnReenviarCorregida = new Button("Reevaluar Visita y Reenviar Corrección");
        btnReenviarCorregida.setDisable(true);

        if (esAdmin || "Contratista de Lectura".equalsIgnoreCase(rol)) {
            TitledPane panelContratista = new TitledPane();
            panelContratista.setText("Registro de Lectura en Campo / Incidencias");
            panelContratista.setCollapsible(false);

            GridPane gridCampo = new GridPane();
            gridCampo.setHgap(15);
            gridCampo.setVgap(10);
            gridCampo.setPadding(new Insets(12));

            ColumnConstraints colLbl1 = new ColumnConstraints();
            colLbl1.setMinWidth(155);
            ColumnConstraints colField1 = new ColumnConstraints();
            colField1.setHgrow(Priority.ALWAYS);
            ColumnConstraints colLbl2 = new ColumnConstraints();
            colLbl2.setMinWidth(145);
            ColumnConstraints colField2 = new ColumnConstraints();
            colField2.setHgrow(Priority.ALWAYS);
            gridCampo.getColumnConstraints().addAll(colLbl1, colField1, colLbl2, colField2);

            cmbOrdenes.setMaxWidth(Double.MAX_VALUE);
            cmbOrdenes.setPromptText("Seleccione orden / ruta...");

            cmbSuministros.setMaxWidth(Double.MAX_VALUE);
            cmbSuministros.setPromptText("Seleccione suministro activo...");

            TextField txtMedidorLeido = new TextField();
            txtMedidorLeido.setPromptText("N° de medidor observado en campo");

            TextField txtLecturaAnterior = new TextField();
            txtLecturaAnterior.setEditable(false);
            txtLecturaAnterior.setPromptText("0.0");

            TextField txtLecturaActual = new TextField();
            txtLecturaActual.setPromptText("Lectura actual (kWh)");

            DatePicker dpFechaToma = new DatePicker(LocalDate.now());

            ComboBox<String> cmbTipoIncidencia = new ComboBox<>(FXCollections.observableArrayList(
                    "NINGUNA (Lectura Normal)",
                    "INACCESIBLE",
                    "DEFECTUOSO",
                    "MANIPULADO",
                    "LECTURA_DUDOSA"
            ));
            cmbTipoIncidencia.setValue("NINGUNA (Lectura Normal)");
            cmbTipoIncidencia.setMaxWidth(Double.MAX_VALUE);

            TextField txtJustificacionInc = new TextField();
            txtJustificacionInc.setPromptText("Detalle obligatorio si reporta incidencia");
            txtJustificacionInc.setDisable(true);

            cmbTipoIncidencia.valueProperty().addListener((o, a, nue) -> {
                boolean hayInc = nue != null && !nue.startsWith("NINGUNA");
                txtJustificacionInc.setDisable(!hayInc);
                if (!hayInc) txtJustificacionInc.clear();
            });

            cmbSuministros.valueProperty().addListener((o, a, sel) -> {
                if (sel != null) {
                    txtMedidorLeido.setText(sel.numeroMedidor);
                    txtLecturaAnterior.setText(String.valueOf(sel.lecturaAnterior));
                } else {
                    txtMedidorLeido.clear();
                    txtLecturaAnterior.clear();
                }
            });

            Button btnRegistrarToma = new Button("Enviar Lectura / Incidencia");

            gridCampo.add(new Label("Orden / Ruta Programada:"), 0, 0); gridCampo.add(cmbOrdenes, 1, 0);
            gridCampo.add(new Label("Suministro Activo:"), 2, 0);       gridCampo.add(cmbSuministros, 3, 0);
            gridCampo.add(new Label("N° Medidor Leído:"), 0, 1);        gridCampo.add(txtMedidorLeido, 1, 1);
            gridCampo.add(new Label("Lectura Anterior (kWh):"), 2, 1);  gridCampo.add(txtLecturaAnterior, 3, 1);
            gridCampo.add(new Label("Lectura Actual (kWh):"), 0, 2);    gridCampo.add(txtLecturaActual, 1, 2);
            gridCampo.add(new Label("Fecha de Toma:"), 2, 2);           gridCampo.add(dpFechaToma, 3, 2);
            gridCampo.add(new Label("Estado / Incidencia:"), 0, 3);     gridCampo.add(cmbTipoIncidencia, 1, 3);
            gridCampo.add(new Label("Detalle Incidencia:"), 2, 3);      gridCampo.add(txtJustificacionInc, 3, 3);

            HBox boxBtnCampo = new HBox(10, btnRegistrarToma, btnReenviarCorregida);
            gridCampo.add(boxBtnCampo, 0, 4, 4, 1);

            btnRegistrarToma.setOnAction(e -> {
                OrdenLecturaDTO ord = cmbOrdenes.getValue();
                SuministroActivoDTO sum = cmbSuministros.getValue();
                if (ord == null || sum == null) {
                    mostrarMensaje(Alert.AlertType.WARNING, "Datos faltantes", "Seleccione una orden de ruta y un suministro activo.");
                    return;
                }
                if (txtMedidorLeido.getText().isBlank() || dpFechaToma.getValue() == null) {
                    mostrarMensaje(Alert.AlertType.WARNING, "Datos faltantes", "Ingrese el número de medidor leído y la fecha de toma.");
                    return;
                }
                boolean esIncidencia = !cmbTipoIncidencia.getValue().startsWith("NINGUNA");
                if (esIncidencia && txtJustificacionInc.getText().isBlank()) {
                    mostrarMensaje(Alert.AlertType.WARNING, "Justificación requerida", "Toda incidencia exige una descripción documentada.");
                    return;
                }

                try {
                    double valor = txtLecturaActual.getText().isBlank()
                            ? sum.lecturaAnterior
                            : Double.parseDouble(txtLecturaActual.getText().trim());

                    TipoIncidencia tipoInc = esIncidencia ? TipoIncidencia.valueOf(cmbTipoIncidencia.getValue()) : null;

                    dao.registrarTomaLecturaEnCampo(
                            ord.idPeriodo,
                            ord.idOrden,
                            sum.numeroSuministro,
                            txtMedidorLeido.getText().trim(),
                            valor,
                            dpFechaToma.getValue(),
                            tipoInc,
                            txtJustificacionInc.getText().trim()
                    );

                    cmbSuministros.getSelectionModel().clearSelection();
                    txtLecturaActual.clear();
                    txtJustificacionInc.clear();
                    cmbTipoIncidencia.setValue("NINGUNA (Lectura Normal)");
                    refrescarOrdenes.run();
                    tabla.setItems(FXCollections.observableArrayList(dao.listarCicloLecturasFacturacion(null)));

                    mostrarMensaje(Alert.AlertType.INFORMATION, "Registro completado",
                            esIncidencia
                                    ? "Incidencia reportada al Supervisor de Control de Mediciones."
                                    : "Lectura enviada al Técnico Supervisor de Mediciones para verificación.");
                } catch (NumberFormatException ex) {
                    mostrarMensaje(Alert.AlertType.ERROR, "Formato inválido", "Ingrese un valor numérico válido para la lectura.");
                } catch (SQLException ex) {
                    mostrarMensaje(Alert.AlertType.ERROR, "Error de base de datos", ex.getMessage());
                }
            });

            btnReenviarCorregida.setOnAction(e -> {
                CicloLecturaFila sel = tabla.getSelectionModel().getSelectedItem();
                if (sel == null || sel.idIncidencia == null) {
                    mostrarMensaje(Alert.AlertType.WARNING, "Sin solicitud de corrección",
                            "Solo puede reenviar lecturas que tengan una incidencia o solicitud de nueva visita pendiente.");
                    return;
                }
                TextInputDialog dlg = new TextInputDialog(String.valueOf(sel.lecturaActual));
                dlg.setTitle("Reevaluar Visita y Corregir Lectura");
                dlg.setHeaderText("Suministro: " + sel.numeroSuministro + "  |  Medidor esperado: " + sel.medidorSistema);
                dlg.setContentText("Nuevo valor de lectura corregida (kWh):");

                Optional<String> res = dlg.showAndWait();
                if (res.isPresent() && !res.get().isBlank()) {
                    try {
                        double nuevoVal = Double.parseDouble(res.get().trim());
                        dao.reenviarLecturaCorregida(sel.idLectura, sel.idPeriodo, sel.medidorSistema, nuevoVal);
                        refrescarOrdenes.run();
                        tabla.setItems(FXCollections.observableArrayList(dao.listarCicloLecturasFacturacion(null)));
                        mostrarMensaje(Alert.AlertType.INFORMATION, "Corrección reenviada",
                                "Lectura corregida enviada nuevamente a verificación del Técnico Supervisor.");
                    } catch (NumberFormatException ex) {
                        mostrarMensaje(Alert.AlertType.ERROR, "Valor inválido", "Ingrese un número válido.");
                    } catch (SQLException ex) {
                        mostrarMensaje(Alert.AlertType.ERROR, "Error", ex.getMessage());
                    }
                }
            });

            panelContratista.setContent(gridCampo);
            root.getChildren().add(panelContratista);
        }

        // ---------------------------------------------------------------------
        // PANEL 3: ACCIONES DE SUPERVISIÓN
        // ---------------------------------------------------------------------
        FlowPane accionesSupervision = new FlowPane(10, 8);
        Button btnVerificarTecnico = new Button("Verificar Lectura y Pre-calcular");
        Button btnSolicitarNuevaLectura = new Button("Solicitar Nueva Lectura / Corrección al Contratista");
        Button btnEstimarSupervisor = new Button("Registrar Lectura Estimada con Justificación");
        Button btnCambioMedidor = new Button("Autorizar Cálculo Especial (Cambio Medidor / Dial)");

        if (esAdmin || "Técnico Supervisor de Mediciones".equalsIgnoreCase(rol)) {
            btnVerificarTecnico.setOnAction(e -> {
                CicloLecturaFila sel = tabla.getSelectionModel().getSelectedItem();
                if (sel == null) return;
                try {
                    String resultado = dao.verificarLecturaYPrecalcular(sel);
                    refrescarOrdenes.run();
                    tabla.setItems(FXCollections.observableArrayList(dao.listarCicloLecturasFacturacion(null)));

                    switch (resultado) {
                        case "INCIDENCIA_MEDIDOR" -> mostrarMensaje(Alert.AlertType.WARNING, "Incidencia detectada",
                                "El medidor leído no coincide con el registrado en el sistema.\nSe detuvo el cálculo y se solicitó corrección al contratista.");
                        case "INCIDENCIA_MENOR" -> mostrarMensaje(Alert.AlertType.WARNING, "Lectura menor a la anterior",
                                "La lectura actual es menor a la anterior sin cambio documentado.\nSe devolvió al contratista y al supervisor.");
                        case "ANOMALA" -> mostrarMensaje(Alert.AlertType.WARNING, "Consumo anómalo detectado",
                                "El consumo supera el umbral normal (> 1500 kWh). Derivado a revisión del Supervisor.");
                        default -> mostrarMensaje(Alert.AlertType.INFORMATION, "Lectura verificada",
                                "Lectura conforme. Consumo pre-calculado y enviado al Analista de Facturación.");
                    }
                } catch (SQLException ex) {
                    mostrarMensaje(Alert.AlertType.ERROR, "Error de verificación", ex.getMessage());
                }
            });
            accionesSupervision.getChildren().add(btnVerificarTecnico);
        }

        if (esAdmin || "Técnico Supervisor de Mediciones".equalsIgnoreCase(rol)
                || "Supervisor de Control de Mediciones".equalsIgnoreCase(rol)) {
            btnSolicitarNuevaLectura.setOnAction(e -> {
                CicloLecturaFila sel = tabla.getSelectionModel().getSelectedItem();
                if (sel == null) return;
                TextInputDialog dlg = new TextInputDialog("Verificar lectura real en campo");
                dlg.setTitle("Solicitar Nueva Lectura al Contratista");
                dlg.setHeaderText("Suministro: " + sel.numeroSuministro + "  |  Lectura: " + sel.idLectura);
                dlg.setContentText("Indicación para nueva visita:");
                dlg.showAndWait().ifPresent(motivo -> {
                    if (!motivo.isBlank()) {
                        try {
                            dao.solicitarNuevaLecturaContratista(sel, motivo.trim());
                            refrescarOrdenes.run();
                            tabla.setItems(FXCollections.observableArrayList(dao.listarCicloLecturasFacturacion(null)));
                            mostrarMensaje(Alert.AlertType.INFORMATION, "Solicitud enviada al Contratista",
                                    "Se envió la solicitud de nueva visita y corrección al Contratista de Lectura.");
                        } catch (SQLException ex) {
                            mostrarMensaje(Alert.AlertType.ERROR, "Error", ex.getMessage());
                        }
                    }
                });
            });
            accionesSupervision.getChildren().add(btnSolicitarNuevaLectura);
        }

        if (esAdmin || "Supervisor de Control de Mediciones".equalsIgnoreCase(rol)) {
            btnEstimarSupervisor.setOnAction(e -> {
                CicloLecturaFila sel = tabla.getSelectionModel().getSelectedItem();
                if (sel == null) return;

                Dialog<ButtonType> dlg = new Dialog<>();
                dlg.setTitle("Estimación de Lectura Documentada");
                dlg.setHeaderText("Suministro: " + sel.numeroSuministro + "  |  Lectura anterior: " + sel.lecturaAnterior + " kWh");

                TextField txtValEst = new TextField();
                txtValEst.setPromptText("Valor estimado (kWh)");
                TextField txtJust = new TextField();
                txtJust.setPromptText("Justificación documentada obligatoria");

                VBox box = new VBox(8, new Label("Lectura Estimada (kWh):"), txtValEst,
                        new Label("Justificación Documentada:"), txtJust);
                dlg.getDialogPane().setContent(box);
                dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

                if (dlg.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
                    try {
                        double val = Double.parseDouble(txtValEst.getText().trim());
                        dao.registrarLecturaEstimada(sel, val, txtJust.getText());
                        tabla.setItems(FXCollections.observableArrayList(dao.listarCicloLecturasFacturacion(null)));
                        mostrarMensaje(Alert.AlertType.INFORMATION, "Lectura estimada registrada",
                                "Estimación documentada registrada y enviada a pre-facturación.");
                    } catch (NumberFormatException ex) {
                        mostrarMensaje(Alert.AlertType.ERROR, "Valor inválido", "Ingrese un valor numérico válido.");
                    } catch (Exception ex) {
                        mostrarMensaje(Alert.AlertType.WARNING, "Validación de estimación", ex.getMessage());
                    }
                }
            });

            btnCambioMedidor.setOnAction(e -> {
                CicloLecturaFila sel = tabla.getSelectionModel().getSelectedItem();
                if (sel == null) return;
                try {
                    dao.autorizarCalculoEspecialTransicion(sel);
                    tabla.setItems(FXCollections.observableArrayList(dao.listarCicloLecturasFacturacion(null)));
                    mostrarMensaje(Alert.AlertType.INFORMATION, "Cálculo especial autorizado",
                            "Se autorizó la transición por cambio de medidor / vuelta de dial y se calculó el consumo.");
                } catch (SQLException ex) {
                    mostrarMensaje(Alert.AlertType.ERROR, "Error", ex.getMessage());
                }
            });

            accionesSupervision.getChildren().addAll(btnEstimarSupervisor, btnCambioMedidor);
        }

        Runnable actualizarControles = () -> {
            CicloLecturaFila sel = tabla.getSelectionModel().getSelectedItem();
            if (sel == null) {
                panelDetalle.setVisible(false);
                panelDetalle.setManaged(false);
                btnReenviarCorregida.setDisable(true);
                btnVerificarTecnico.setDisable(true);
                btnSolicitarNuevaLectura.setDisable(true);
                btnEstimarSupervisor.setDisable(true);
                btnCambioMedidor.setDisable(true);
                return;
            }

            boxDetalleCard.getChildren().clear();

            GridPane gridDet = new GridPane();
            gridDet.setHgap(24);
            gridDet.setVgap(8);
            ColumnConstraints c1 = new ColumnConstraints(); c1.setPercentWidth(25);
            ColumnConstraints c2 = new ColumnConstraints(); c2.setPercentWidth(25);
            ColumnConstraints c3 = new ColumnConstraints(); c3.setPercentWidth(25);
            ColumnConstraints c4 = new ColumnConstraints(); c4.setPercentWidth(25);
            gridDet.getColumnConstraints().addAll(c1, c2, c3, c4);

            gridDet.add(crearCampoDetalle("ID Lectura", sel.idLectura), 0, 0);
            gridDet.add(crearCampoDetalle("Suministro", sel.numeroSuministro), 1, 0);
            gridDet.add(crearCampoDetalle("Titular", sel.titular), 2, 0);
            gridDet.add(crearCampoDetalle("Fecha de Toma", sel.fechaToma.toString()), 3, 0);

            gridDet.add(crearCampoDetalle("Medidor Sistema", sel.medidorSistema), 0, 1);
            gridDet.add(crearCampoDetalle("Medidor Leído", sel.medidorLeido), 1, 1);
            gridDet.add(crearCampoDetalle("Lectura Anterior", String.format("%.2f kWh", sel.lecturaAnterior)), 2, 1);
            gridDet.add(crearCampoDetalle("Lectura Actual", String.format("%.2f kWh", sel.lecturaActual)), 3, 1);

            if (sel.idCalculo != null) {
                gridDet.add(crearCampoDetalle("Factor de Medidor", String.format("%.2f", sel.factorMedidor)), 0, 2);
                gridDet.add(crearCampoDetalle("Consumo Neto Calculado", String.format("%.2f kWh", sel.consumoNetoKwh)), 1, 2);
                gridDet.add(crearCampoDetalle("Estado de Validación", sel.esConsumoAnomalo ? "Consumo Anómalo" : "Validado Conforme"), 2, 2);
            }

            boxDetalleCard.getChildren().add(gridDet);

            if (sel.esEstimada) {
                boxDetalleCard.getChildren().add(crearBannerEstado(
                        "LECTURA ESTIMADA DOCUMENTADA: " + sel.justificacionEstimacion,
                        "#EFF6FF", "#2563EB", "#1E40AF"));
            }
            if (sel.idIncidencia != null) {
                boxDetalleCard.getChildren().add(crearBannerEstado(
                        "INCIDENCIA (" + sel.tipoIncidencia + "): " + sel.descIncidencia,
                        "#FEF2F2", "#DC2626", "#991B1B"));
            }

            panelDetalle.setVisible(true);
            panelDetalle.setManaged(true);

            boolean sinRecibo = sel.nroRecibo == null;
            boolean tieneIncidenciaPendiente = sinRecibo && sel.idIncidencia != null;

            btnReenviarCorregida.setDisable(!tieneIncidenciaPendiente);
            btnVerificarTecnico.setDisable(!sinRecibo || sel.idIncidencia != null);
            btnSolicitarNuevaLectura.setDisable(!sinRecibo);
            btnEstimarSupervisor.setDisable(!sinRecibo);
            btnCambioMedidor.setDisable(!sinRecibo || sel.lecturaActual >= sel.lecturaAnterior);
        };

        tabla.getSelectionModel().selectedItemProperty().addListener((o, a, n) -> actualizarControles.run());

        refrescarOrdenes.run();
        cmbSuministros.setItems(FXCollections.observableArrayList(dao.listarSuministrosActivos()));
        cmbSuministros.getSelectionModel().clearSelection();

        tabla.setItems(FXCollections.observableArrayList(dao.listarCicloLecturasFacturacion(null)));
        actualizarControles.run();

        root.getChildren().addAll(tabla, panelDetalle);
        if (!accionesSupervision.getChildren().isEmpty()) {
            root.getChildren().add(accionesSupervision);
        }
        return root;
    }

    // =========================================================================
    // VISTA 2B: PRE-FACTURACIÓN, EMISIÓN DE RECIBOS Y REPARTO
    // =========================================================================
    public Parent vistaPreFacturacionYReparto() {
        UsuarioDTO u = ContextoSistema.getUsuario();
        String rol = (u != null && u.nombreRol != null) ? u.nombreRol : "";
        boolean esCliente = "Cliente".equalsIgnoreCase(u != null ? u.categoriaRol : "");
        boolean esAdmin = "Administrador".equalsIgnoreCase(rol);

        VBox root = new VBox(12);
        root.setPadding(new Insets(18, 28, 18, 28));

        Label lblTitulo = new Label(esCliente
                ? "Mis Recibos de Consumo Eléctrico"
                : "Pre-Facturación, Emisión de Recibos y Reparto");
        lblTitulo.setFont(Font.font("System", FontWeight.BOLD, 18));
        root.getChildren().add(lblTitulo);

        TableView<CicloLecturaFila> tabla = new TableView<>();
        tabla.setPrefHeight(235);

        TableColumn<CicloLecturaFila, String> colRec = new TableColumn<>("N° Recibo");
        colRec.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().nroRecibo != null ? d.getValue().nroRecibo : "(Pre-facturación)"));

        TableColumn<CicloLecturaFila, String> colSum = new TableColumn<>("Suministro");
        colSum.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().numeroSuministro));

        TableColumn<CicloLecturaFila, String> colTit = new TableColumn<>("Titular");
        colTit.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().titular));

        TableColumn<CicloLecturaFila, String> colCon = new TableColumn<>("Consumo");
        colCon.setCellValueFactory(d -> new SimpleStringProperty(
                String.format("%.2f kWh", d.getValue().consumoNetoKwh)));

        TableColumn<CicloLecturaFila, String> colTot = new TableColumn<>("Total (inc. IGV/FOSE)");
        colTot.setCellValueFactory(d -> {
            double totalMostrar = d.getValue().nroRecibo != null
                    ? d.getValue().importeTotal
                    : calcularTotalPreliminar(d.getValue());
            return new SimpleStringProperty(String.format("S/ %.2f", totalMostrar));
        });

        TableColumn<CicloLecturaFila, String> colVenc = new TableColumn<>("Vencimiento");
        colVenc.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().fechaVencimiento != null ? d.getValue().fechaVencimiento.toString() : "-"));

        TableColumn<CicloLecturaFila, String> colEst = new TableColumn<>("Estado Facturación / Reparto");
        colEst.setCellValueFactory(d -> new SimpleStringProperty(obtenerEstadoVisible(d.getValue())));

        tabla.getColumns().addAll(colRec, colSum, colTit, colCon, colTot, colVenc, colEst);
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        tabla.setRowFactory(tv -> {
            TableRow<CicloLecturaFila> row = new TableRow<>();
            row.addEventFilter(MouseEvent.MOUSE_PRESSED, event -> {
                final int idx = row.getIndex();
                if (!row.isEmpty() && idx >= 0 && idx < tabla.getItems().size()
                        && tabla.getSelectionModel().isSelected(idx)) {
                    tabla.getSelectionModel().clearSelection();
                    event.consume();
                }
            });
            return row;
        });

        // ---------------------------------------------------------------------
        // PANEL DE DESGLOSE TARIFARIO E HISTÓRICO EN TARJETA PROFESIONAL
        // ---------------------------------------------------------------------
        TitledPane panelDesglose = new TitledPane();
        panelDesglose.setText("Detalle Tarifario e Histórico del Recibo");
        panelDesglose.setCollapsible(false);
        panelDesglose.setVisible(false);
        panelDesglose.setManaged(false);

        VBox boxDesgloseCard = new VBox(12);
        boxDesgloseCard.setPadding(new Insets(14));
        boxDesgloseCard.setStyle("-fx-background-color: #F8FAFC; -fx-border-color: #CBD5E1; -fx-border-radius: 6; -fx-background-radius: 6;");
        panelDesglose.setContent(boxDesgloseCard);

        FlowPane acciones = new FlowPane(10, 8);

        Button btnDerivarObs = new Button("Derivar Observación a Mediciones");
        Button btnEmitirRecibo = new Button("Emitir Recibo Oficial");
        ComboBox<String> cmbRutaReparto = new ComboBox<>(FXCollections.observableArrayList(
                "RUTA-01 (Centro Chimbote)",
                "RUTA-02 (Nuevo Chimbote)"
        ));
        cmbRutaReparto.setValue("RUTA-01 (Centro Chimbote)");
        Button btnAsignarReparto = new Button("Asignar a Orden de Reparto");
        Button btnEntregarRecibo = new Button("Registrar Entrega en Ruta");
        Button btnPagarRecibo = new Button("Pagar Recibo");

        // ANALISTA DE FACTURACIÓN
        if (esAdmin || "Analista de Facturación".equalsIgnoreCase(rol)) {
            btnDerivarObs.setOnAction(e -> {
                CicloLecturaFila sel = tabla.getSelectionModel().getSelectedItem();
                if (sel == null) return;
                TextInputDialog dlg = new TextInputDialog("Consumo atípico respecto al historial");
                dlg.setTitle("Derivar Observación a Mediciones");
                dlg.setHeaderText("Devolver lectura " + sel.idLectura + " al Supervisor de Control de Mediciones");
                dlg.setContentText("Motivo de la observación:");
                dlg.showAndWait().ifPresent(motivo -> {
                    if (!motivo.isBlank()) {
                        try {
                            dao.derivarObservacionASupervisor(sel, motivo.trim());
                            recargarTablaFacturacion(tabla, esCliente, u);
                            mostrarMensaje(Alert.AlertType.INFORMATION, "Observación derivada",
                                    "Se bloqueó la emisión y se devolvió al Supervisor de Control de Mediciones.");
                        } catch (SQLException ex) {
                            mostrarMensaje(Alert.AlertType.ERROR, "Error", ex.getMessage());
                        }
                    }
                });
            });

            btnEmitirRecibo.setOnAction(e -> {
                CicloLecturaFila sel = tabla.getSelectionModel().getSelectedItem();
                if (sel == null) return;
                try {
                    Recibo rec = dao.emitirReciboOficial(sel);
                    recargarTablaFacturacion(tabla, esCliente, u);
                    mostrarMensaje(Alert.AlertType.INFORMATION, "Recibo emitido",
                            "Recibo N° " + rec.getNroRecibo() + " emitido correctamente.\n"
                            + "Consumo: " + rec.getConsumoKwh() + " kWh  |  Total: S/ " + String.format("%.2f", rec.getImporteTotal())
                            + "\nFecha de Vencimiento: " + rec.getFechaVencimiento());
                } catch (SQLException ex) {
                    mostrarMensaje(Alert.AlertType.ERROR, "Emisión bloqueada", ex.getMessage());
                }
            });

            acciones.getChildren().addAll(btnDerivarObs, btnEmitirRecibo);
        }

        // ASISTENTE DE FACTURACIÓN: Agrupar en Reparto
        if (esAdmin || "Asistente de Facturación".equalsIgnoreCase(rol)) {
            btnAsignarReparto.setOnAction(e -> {
                CicloLecturaFila sel = tabla.getSelectionModel().getSelectedItem();
                if (sel == null) return;
                try {
                    OrdenReparto rep = dao.asignarAReparto(sel, cmbRutaReparto.getValue());
                    recargarTablaFacturacion(tabla, esCliente, u);
                    mostrarMensaje(Alert.AlertType.INFORMATION, "Orden de reparto generada",
                            "Orden " + rep.getIdReparto() + " asignada a " + rep.getRuta() + ".");
                } catch (SQLException ex) {
                    mostrarMensaje(Alert.AlertType.WARNING, "No se pudo asignar", ex.getMessage());
                }
            });

            acciones.getChildren().addAll(cmbRutaReparto, btnAsignarReparto);
        }

        // CONTRATISTA DE REPARTO: Registrar Entrega y Resultado del Reparto
        if (esAdmin || "Contratista de Reparto".equalsIgnoreCase(rol)) {
            btnEntregarRecibo.setOnAction(e -> {
                CicloLecturaFila sel = tabla.getSelectionModel().getSelectedItem();
                if (sel == null) return;

                Dialog<ButtonType> dlg = new Dialog<>();
                dlg.setTitle("Registrar Resultado de Reparto");
                dlg.setHeaderText("Recibo N° " + sel.nroRecibo + "  |  Suministro: " + sel.numeroSuministro);

                ComboBox<String> cmbResultado = new ComboBox<>(FXCollections.observableArrayList(
                        "EXITOSO (Recibido por el cliente)",
                        "FALLIDO (Reprogramar reparto)"
                ));
                cmbResultado.setValue("EXITOSO (Recibido por el cliente)");

                TextField txtDetalle = new TextField(sel.direccion);
                txtDetalle.setPromptText("Dirección verificada u observación del reparto");

                VBox contenido = new VBox(8,
                        new Label("Resultado del reparto:"), cmbResultado,
                        new Label("Dirección / Observación:"), txtDetalle);
                dlg.getDialogPane().setContent(contenido);
                dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

                if (dlg.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
                    try {
                        boolean esExitoso = cmbResultado.getValue().startsWith("EXITOSO");
                        if (esExitoso) {
                            dao.registrarEntregaReparto(sel, sel.requiereCargoFirmado);
                            recargarTablaFacturacion(tabla, esCliente, u);
                            mostrarMensaje(Alert.AlertType.INFORMATION, "Entrega registrada",
                                    "Reparto registrado como EXITOSO. El recibo ya está disponible para el cliente.");
                        } else {
                            dao.registrarFalloYReprogramarReparto(sel, txtDetalle.getText().trim());
                            recargarTablaFacturacion(tabla, esCliente, u);
                            mostrarMensaje(Alert.AlertType.INFORMATION, "Fallo registrado",
                                    "Reparto marcado como FALLIDO y reprogramado con dirección verificada.");
                        }
                    } catch (SQLException ex) {
                        mostrarMensaje(Alert.AlertType.WARNING, "No se pudo registrar", ex.getMessage());
                    }
                }
            });

            acciones.getChildren().add(btnEntregarRecibo);
        }

        // CLIENTE: Pagar Recibo Entregado
        if (esCliente || esAdmin) {
            btnPagarRecibo.setOnAction(e -> {
                CicloLecturaFila sel = tabla.getSelectionModel().getSelectedItem();
                if (sel == null) return;
                try {
                    dao.registrarPagoRecibo(sel.nroRecibo);
                    recargarTablaFacturacion(tabla, esCliente, u);
                    mostrarMensaje(Alert.AlertType.INFORMATION, "Pago registrado",
                            "El recibo N° " + sel.nroRecibo + " por S/ " + String.format("%.2f", sel.importeTotal)
                            + " ha sido PAGADO correctamente.");
                } catch (SQLException ex) {
                    mostrarMensaje(Alert.AlertType.ERROR, "Error al registrar pago", ex.getMessage());
                }
            });
            if (esCliente) {
                acciones.getChildren().add(btnPagarRecibo);
            }
        }

        Runnable actualizarControles = () -> {
            CicloLecturaFila sel = tabla.getSelectionModel().getSelectedItem();
            if (sel == null) {
                panelDesglose.setVisible(false);
                panelDesglose.setManaged(false);
                btnDerivarObs.setDisable(true);
                btnEmitirRecibo.setDisable(true);
                cmbRutaReparto.setDisable(true);
                btnAsignarReparto.setDisable(true);
                btnEntregarRecibo.setDisable(true);
                btnPagarRecibo.setDisable(true);
                return;
            }

            double totalMostrar = sel.nroRecibo != null ? sel.importeTotal : calcularTotalPreliminar(sel);
            boxDesgloseCard.getChildren().clear();

            GridPane gridDatos = new GridPane();
            gridDatos.setHgap(20);
            gridDatos.setVgap(8);
            ColumnConstraints col1 = new ColumnConstraints(); col1.setPercentWidth(25);
            ColumnConstraints col2 = new ColumnConstraints(); col2.setPercentWidth(25);
            ColumnConstraints col3 = new ColumnConstraints(); col3.setPercentWidth(25);
            ColumnConstraints col4 = new ColumnConstraints(); col4.setPercentWidth(25);
            gridDatos.getColumnConstraints().addAll(col1, col2, col3, col4);

            gridDatos.add(crearCampoDetalle("Suministro", sel.numeroSuministro), 0, 0);
            gridDatos.add(crearCampoDetalle("Titular", sel.titular), 1, 0);
            gridDatos.add(crearCampoDetalle("Dirección del Predio", sel.direccion), 2, 0, 2, 1);

            gridDatos.add(crearCampoDetalle("Lectura Anterior", String.format("%.2f kWh", sel.lecturaAnterior)), 0, 1);
            gridDatos.add(crearCampoDetalle("Lectura Actual", String.format("%.2f kWh", sel.lecturaActual)), 1, 1);
            gridDatos.add(crearCampoDetalle("Factor de Medidor", String.format("%.2f", sel.factorMedidor)), 2, 1);
            gridDatos.add(crearCampoDetalle("Consumo Neto", String.format("%.2f kWh", sel.consumoNetoKwh)), 3, 1);

            if (sel.nroRecibo != null) {
                gridDatos.add(crearCampoDetalle("Promedio Consumo (6 Meses)", String.format("%.2f kWh", sel.promedio6Meses)), 0, 2);
                gridDatos.add(crearCampoDetalle("Histórico (Últimos 2 Meses)", sel.historicos2Meses), 1, 2);
                gridDatos.add(crearCampoDetalle("Fecha de Emisión", sel.fechaEmision != null ? sel.fechaEmision.toString() : "-"), 2, 2);
                gridDatos.add(crearCampoDetalle("Fecha de Vencimiento", sel.fechaVencimiento != null ? sel.fechaVencimiento.toString() : "-"), 3, 2);
            }

            HBox barraTarifas = new HBox(14);
            barraTarifas.setAlignment(Pos.CENTER_LEFT);
            barraTarifas.setPadding(new Insets(10, 12, 10, 12));
            barraTarifas.setStyle("-fx-background-color: #FFFFFF; -fx-border-color: #E2E8F0; -fx-border-radius: 5; -fx-background-radius: 5;");

            barraTarifas.getChildren().addAll(
                    crearPillConcepto("Cargo Fijo", String.format("S/ %.2f", sel.cargoFijo), "#334155"),
                    crearPillConcepto("Mantenimiento", String.format("S/ %.2f", sel.mantenimiento), "#334155"),
                    crearPillConcepto("Alumbrado Público", String.format("S/ %.2f", sel.alumbrado), "#334155"),
                    crearPillConcepto("Descuento FOSE", String.format("- S/ %.2f", sel.descuentoFose), "#16A34A"),
                    crearPillConcepto("IGV (18%)", String.format("S/ %.2f", sel.igv), "#334155")
            );

            Region spacerTotal = new Region();
            HBox.setHgrow(spacerTotal, Priority.ALWAYS);

            VBox boxTotal = new VBox(2);
            boxTotal.setAlignment(Pos.CENTER_RIGHT);
            boxTotal.setPadding(new Insets(6, 14, 6, 14));
            boxTotal.setStyle("-fx-background-color: rgb(16, 59, 96); -fx-background-radius: 5;");

            Label lblTotalTit = new Label("IMPORTE TOTAL");
            lblTotalTit.setStyle("-fx-text-fill: #CBD5E1; -fx-font-size: 10px; -fx-font-weight: bold;");
            Label lblTotalVal = new Label(String.format("S/ %.2f", totalMostrar));
            lblTotalVal.setStyle("-fx-text-fill: #FFFFFF; -fx-font-size: 16px; -fx-font-weight: bold;");
            boxTotal.getChildren().addAll(lblTotalTit, lblTotalVal);

            barraTarifas.getChildren().addAll(spacerTotal, boxTotal);
            boxDesgloseCard.getChildren().addAll(gridDatos, barraTarifas);

            if ("PAGADO".equalsIgnoreCase(sel.estadoRecibo)) {
                boxDesgloseCard.getChildren().add(crearBannerEstado(
                        "RECIBO PAGADO: Este recibo ya fue cancelado en su totalidad.",
                        "#F0FDF4", "#16A34A", "#166534"));
            }

            panelDesglose.setVisible(true);
            panelDesglose.setManaged(true);

            boolean sinRecibo = sel.nroRecibo == null;
            boolean tieneCalculoValido = sel.idCalculo != null && !sel.esConsumoAnomalo && sel.idIncidencia == null;
            boolean listoParaReparto = sel.nroRecibo != null && !"ANULADO".equalsIgnoreCase(sel.estadoRecibo) && sel.idReparto == null;
            boolean enRutaReparto = sel.idReparto != null && !"EXITOSO".equalsIgnoreCase(sel.resultadoReparto);
            boolean recibidoPorCliente = sel.nroRecibo != null
                    && ("ENTREGADO".equalsIgnoreCase(sel.estadoRecibo)
                    || "EXITOSO".equalsIgnoreCase(sel.resultadoReparto)
                    || "PAGADO".equalsIgnoreCase(sel.estadoRecibo));

            btnDerivarObs.setDisable(!sinRecibo || sel.idCalculo == null);
            btnEmitirRecibo.setDisable(!sinRecibo || !tieneCalculoValido);

            cmbRutaReparto.setDisable(!listoParaReparto);
            btnAsignarReparto.setDisable(!listoParaReparto);

            btnEntregarRecibo.setDisable(!enRutaReparto);
            btnPagarRecibo.setDisable(!recibidoPorCliente || "PAGADO".equalsIgnoreCase(sel.estadoRecibo));
        };

        tabla.getSelectionModel().selectedItemProperty().addListener((o, a, n) -> actualizarControles.run());

        recargarTablaFacturacion(tabla, esCliente, u);
        actualizarControles.run();

        root.getChildren().addAll(tabla, panelDesglose);
        if (!acciones.getChildren().isEmpty()) {
            root.getChildren().add(acciones);
        }
        return root;
    }

    private String obtenerEstadoVisible(CicloLecturaFila fila) {
        if ("PAGADO".equalsIgnoreCase(fila.estadoRecibo)) {
            return "PAGADO";
        }
        return fila.obtenerEstadoFlujo();
    }

    private VBox crearCampoDetalle(String etiqueta, String valor) {
        VBox box = new VBox(2);
        Label lblKey = new Label(etiqueta.toUpperCase());
        lblKey.setStyle("-fx-text-fill: #64748B; -fx-font-size: 10px; -fx-font-weight: bold;");

        Label lblVal = new Label(valor != null && !valor.isBlank() ? valor : "-");
        lblVal.setStyle("-fx-text-fill: #0F172A; -fx-font-size: 12.5px; -fx-font-weight: bold;");
        lblVal.setWrapText(true);

        box.getChildren().addAll(lblKey, lblVal);
        return box;
    }

    private VBox crearPillConcepto(String titulo, String monto, String colorHex) {
        VBox box = new VBox(2);
        Label lblT = new Label(titulo);
        lblT.setStyle("-fx-text-fill: #64748B; -fx-font-size: 11px;");
        Label lblM = new Label(monto);
        lblM.setStyle("-fx-text-fill: " + colorHex + "; -fx-font-size: 13px; -fx-font-weight: bold;");
        box.getChildren().addAll(lblT, lblM);
        return box;
    }

    private HBox crearBannerEstado(String mensaje, String bgColor, String borderColor, String textColor) {
        HBox banner = new HBox();
        banner.setPadding(new Insets(8, 12, 8, 12));
        banner.setStyle("-fx-background-color: " + bgColor + "; -fx-border-color: " + borderColor
                + "; -fx-border-width: 0 0 0 4; -fx-background-radius: 4;");
        Label lbl = new Label(mensaje);
        lbl.setStyle("-fx-text-fill: " + textColor + "; -fx-font-weight: bold; -fx-font-size: 12px;");
        lbl.setWrapText(true);
        banner.getChildren().add(lbl);
        return banner;
    }

    private void recargarTablaFacturacion(TableView<CicloLecturaFila> tabla, boolean esCliente, UsuarioDTO u) {
        String filtroSum = (esCliente && u != null && u.codigoSuministro != null) ? u.codigoSuministro : null;
        var lista = dao.listarCicloLecturasFacturacion(filtroSum);
        if (esCliente) {
            lista = lista.stream()
                    .filter(f -> f.nroRecibo != null
                            && ("ENTREGADO".equalsIgnoreCase(f.estadoRecibo)
                            || "EXITOSO".equalsIgnoreCase(f.resultadoReparto)
                            || "PAGADO".equalsIgnoreCase(f.estadoRecibo)))
                    .toList();
        }
        tabla.setItems(FXCollections.observableArrayList(lista));
        tabla.getSelectionModel().clearSelection();
    }

    private double calcularTotalPreliminar(CicloLecturaFila f) {
        if (f.idCalculo == null) return 0.0;
        double subtotal = (f.consumoNetoKwh * 0.72 - f.descuentoFose) + f.cargoFijo + f.mantenimiento + f.alumbrado;
        return Math.round((subtotal + f.igv) * 100.0) / 100.0;
    }

    private void mostrarMensaje(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}