package aplication;

import database.UsuarioDAO.UsuarioDTO;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.shape.SVGPath;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.ArrayList;
import java.util.List;

public class DashboardView {

    private final MainApp app;
    private final BorderPane layoutPrincipal = new BorderPane();
    private final List<Button> botonesMenu = new ArrayList<>();
    private Button botonActivo = null;

    private static final String ESTILO_OPCION_NORMAL =
            "-fx-background-color: transparent;" +
            "-fx-text-fill: #334155;" +
            "-fx-font-size: 13px;" +
            "-fx-font-weight: normal;" +
            "-fx-padding: 9 12 9 12;" +
            "-fx-background-radius: 6;" +
            "-fx-border-color: transparent;" +
            "-fx-border-width: 0 0 0 3;" +
            "-fx-cursor: hand;";

    private static final String ESTILO_OPCION_HOVER =
            "-fx-background-color: #E2E8F0;" +
            "-fx-text-fill: #0F172A;" +
            "-fx-font-size: 13px;" +
            "-fx-font-weight: normal;" +
            "-fx-padding: 9 12 9 12;" +
            "-fx-background-radius: 6;" +
            "-fx-border-color: transparent;" +
            "-fx-border-width: 0 0 0 3;" +
            "-fx-cursor: hand;";

    private static final String ESTILO_OPCION_ACTIVA =
            "-fx-background-color: #E0F2FE;" +
            "-fx-text-fill: #0369A1;" +
            "-fx-font-size: 13px;" +
            "-fx-font-weight: bold;" +
            "-fx-padding: 9 12 9 12;" +
            "-fx-background-radius: 0 6 6 0;" +
            "-fx-border-color: #0284C7;" +
            "-fx-border-width: 0 0 0 3.5;" +
            "-fx-cursor: hand;";

    public DashboardView(MainApp app) {
        this.app = app;
    }

    public Parent getView() {
        UsuarioDTO u = SesionUsuario.getUsuario();

        // --- BARRA SUPERIOR ---
        HBox topBar = new HBox(12);
        topBar.setPadding(new Insets(10, 18, 10, 18));
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setStyle("-fx-background-color: rgb(16, 59, 96);");

        Label lblMarca = new Label("HIDRANDINA S.A.");
        lblMarca.setFont(Font.font("System", FontWeight.BOLD, 14));
        lblMarca.setStyle("-fx-text-fill: #FFFFFF;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label lblUsuarioInfo = new Label(u.getNombreCompleto() + "  (" + u.nombreRol + ")");
        lblUsuarioInfo.setStyle("-fx-text-fill: #E2E8F0;");

        // Botón Cerrar Sesión (Solo ícono circular + Tooltip)
        SVGPath iconoPower = IconosUI.crearIcono(IconosUI.POWER, "#FFFFFF", 0.75);
        Button btnSalir = new Button();
        btnSalir.setGraphic(iconoPower);
        btnSalir.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        btnSalir.setMinSize(34, 34);
        btnSalir.setPrefSize(34, 34);
        btnSalir.setMaxSize(34, 34);

        String estiloSalirNormal = "-fx-background-color: #DC2626; -fx-background-radius: 50%; -fx-padding: 0; -fx-cursor: hand;";
        String estiloSalirHover  = "-fx-background-color: #B91C1C; -fx-background-radius: 50%; -fx-padding: 0; -fx-cursor: hand;";
        btnSalir.setStyle(estiloSalirNormal);
        btnSalir.setOnMouseEntered(e -> btnSalir.setStyle(estiloSalirHover));
        btnSalir.setOnMouseExited(e -> btnSalir.setStyle(estiloSalirNormal));
        IconosUI.asignarTooltip(btnSalir, "Cerrar Sesión");

        btnSalir.setOnAction(e -> {
            SesionUsuario.cerrarSesion();
            app.mostrarLogin();
        });

        topBar.getChildren().addAll(lblMarca, spacer, lblUsuarioInfo);

        if (u.tienePerfilTrabajador && u.tienePerfilCliente) {
            boolean estaEnCliente = "Cliente".equalsIgnoreCase(u.categoriaRol);
            String textoModo = estaEnCliente ? "Vista Trabajador" : "Vista Cliente";
            String tipModo = estaEnCliente ? "Cambiar a Vista Trabajador" : "Cambiar a Vista Cliente";

            Button btnCambiarPerfil = IconosUI.botonConIconoColor(textoModo, IconosUI.SWAP, "#FFFFFF", "#0284C7");
            IconosUI.asignarTooltip(btnCambiarPerfil, tipModo);
            btnCambiarPerfil.setOnAction(e -> {
                if (estaEnCliente) u.activarModoTrabajador();
                else u.activarModoCliente();
                app.mostrarDashboard();
            });
            topBar.getChildren().add(btnCambiarPerfil);
        }

        topBar.getChildren().add(btnSalir);

        VBox contenedorSuperior = new VBox(topBar, new Separator());
        layoutPrincipal.setTop(contenedorSuperior);

        // --- PANEL LATERAL IZQUIERDO COMPACTO ---
        VBox sidebar = new VBox();
        sidebar.setPrefWidth(250);
        sidebar.setMinWidth(250);
        sidebar.setMaxWidth(250);
        sidebar.setStyle(
                "-fx-background-color: #F8FAFC;" +
                "-fx-border-color: #CBD5E1;" +
                "-fx-border-width: 0 1 0 0;"
        );

        VBox menuLateral = new VBox(4);
        menuLateral.setPadding(new Insets(14, 10, 14, 10));

        construirMenuPorRol(menuLateral, u);

        Region empujadorInferior = new Region();
        VBox.setVgrow(empujadorInferior, Priority.ALWAYS);

        VBox cardPerfil = crearTarjetaSesionLateral(u);

        sidebar.getChildren().addAll(menuLateral, empujadorInferior, cardPerfil);
        layoutPrincipal.setLeft(sidebar);

        return layoutPrincipal;
    }

    private void construirMenuPorRol(VBox menu, UsuarioDTO u) {
        botonesMenu.clear();
        botonActivo = null;

        String rol = u.nombreRol != null ? u.nombreRol : "";
        boolean esCliente = "Cliente".equalsIgnoreCase(u.categoriaRol);
        boolean esAdmin = "Administrador".equalsIgnoreCase(rol);

        if (esAdmin) {
            agregarSeccion(menu, "ADMINISTRACIÓN");
            Button btnUsuarios = crearOpcionMenu("👥  Gestión de Trabajadores",
                    () -> layoutPrincipal.setCenter(new VistaAdminUsuarios().vistaGestionTrabajadores()));
            menu.getChildren().add(btnUsuarios);
            seleccionarOpcionInicial(btnUsuarios);
            return;
        }

        VistaProcesoAlta vistaAlta = new VistaProcesoAlta();
        VistaProcesoFacturacion vistaFact = new VistaProcesoFacturacion();
        VistaProcesoMorosidad vistaMor = new VistaProcesoMorosidad();

        if (esCliente) {
            agregarSeccion(menu, "PORTAL DEL CLIENTE");
            Button btnSol = crearOpcionMenu("⚡  Solicitar Nuevo Suministro",
                    () -> layoutPrincipal.setCenter(vistaAlta.vistaPresentarSolicitud()));
            Button btnEst = crearOpcionMenu("📋  Estado de Mis Solicitudes",
                    () -> layoutPrincipal.setCenter(vistaAlta.vistaBandejaAlta()));
            Button btnRec = crearOpcionMenu("🧾  Mis Recibos Eléctricos",
                    () -> layoutPrincipal.setCenter(vistaFact.vistaPreFacturacionYReparto()));
            Button btnPag = crearOpcionMenu("💳  Pagos y Convenios",
                    () -> layoutPrincipal.setCenter(vistaMor.vistaPagosYReconexion()));

            Separator sep = new Separator();
            VBox.setMargin(sep, new Insets(8, 4, 4, 4));

            Button btnPer = crearOpcionMenu("👤  Mi Perfil y Contacto",
                    () -> layoutPrincipal.setCenter(new VistaPerfilCliente().vistaActualizarDatos()));

            menu.getChildren().addAll(btnSol, btnEst, btnRec, btnPag, sep);
            agregarSeccion(menu, "CUENTA");
            menu.getChildren().add(btnPer);

            seleccionarOpcionInicial(btnSol);
            return;
        }

        if (rol.equals("Auxiliar Comercial") || rol.equals("Supervisor de Control Comercial")
                || rol.equals("Supervisor de Control de Mediciones") || rol.equals("Contratista de instalación")
                || rol.equals("Técnico Supervisor de Mediciones")) {
            agregarSeccion(menu, "ALTA DE SUMINISTRO");
            Button btnBandejaAlta = crearOpcionMenu("📥  Bandeja de Alta Suministro",
                    () -> layoutPrincipal.setCenter(vistaAlta.vistaBandejaAlta()));
            menu.getChildren().add(btnBandejaAlta);
            if (botonActivo == null) seleccionarOpcionInicial(btnBandejaAlta);
        }

        boolean tieneLectura = rol.equals("Asistente de Facturación") || rol.equals("Contratista de Lectura")
                || rol.equals("Técnico Supervisor de Mediciones") || rol.equals("Supervisor de Control de Mediciones")
                || rol.equals("Analista de Facturación");

        boolean tienePrefact = rol.equals("Analista de Facturación") || rol.equals("Asistente de Facturación")
                || rol.equals("Contratista de Reparto");

        if (tieneLectura || tienePrefact) {
            if (!menu.getChildren().isEmpty()) {
                Separator sep = new Separator();
                VBox.setMargin(sep, new Insets(6, 4, 2, 4));
                menu.getChildren().add(sep);
            }
            agregarSeccion(menu, "LECTURA Y FACTURACIÓN");

            if (tieneLectura) {
                Button btnLectura = crearOpcionMenu("📅  Cronograma y Lecturas",
                        () -> layoutPrincipal.setCenter(vistaFact.vistaTomaLectura()));
                menu.getChildren().add(btnLectura);
                if (botonActivo == null) seleccionarOpcionInicial(btnLectura);
            }

            if (tienePrefact) {
                Button btnPrefact = crearOpcionMenu("🧾  Pre-Facturación y Reparto",
                        () -> layoutPrincipal.setCenter(vistaFact.vistaPreFacturacionYReparto()));
                menu.getChildren().add(btnPrefact);
                if (botonActivo == null) seleccionarOpcionInicial(btnPrefact);
            }
        }

        boolean tieneCortes = rol.equals("Supervisor de Cobranzas") || rol.equals("Supervisor de Control Comercial")
                || rol.equals("Contratista ejecutor de corte y reconexión") || rol.equals("Técnico Supervisor Comercial");

        boolean tieneRecaudacion = rol.equals("Supervisor de Cobranzas") || rol.equals("Entidad Recaudadora / CAR")
                || rol.equals("Asistente de Recaudación");

        if (tieneCortes || tieneRecaudacion) {
            if (!menu.getChildren().isEmpty()) {
                Separator sep = new Separator();
                VBox.setMargin(sep, new Insets(6, 4, 2, 4));
                menu.getChildren().add(sep);
            }
            agregarSeccion(menu, "MOROSIDAD Y CORTES");

            if (tieneCortes) {
                Button btnCortes = crearOpcionMenu("⚠  Monitor Morosidad y Cortes",
                        () -> layoutPrincipal.setCenter(vistaMor.vistaMonitorMorosidadYCortes()));
                menu.getChildren().add(btnCortes);
                if (botonActivo == null) seleccionarOpcionInicial(btnCortes);
            }

            if (tieneRecaudacion) {
                Button btnReconexion = crearOpcionMenu("💰  Recaudación y Reconexión",
                        () -> layoutPrincipal.setCenter(vistaMor.vistaPagosYReconexion()));
                menu.getChildren().add(btnReconexion);
                if (botonActivo == null) seleccionarOpcionInicial(btnReconexion);
            }
        }
    }

    private void agregarSeccion(VBox menu, String titulo) {
        Label lbl = new Label(titulo);
        lbl.setStyle(
                "-fx-text-fill: #64748B;" +
                "-fx-font-size: 10.5px;" +
                "-fx-font-weight: bold;" +
                "-fx-padding: 6 8 4 10;"
        );
        menu.getChildren().add(lbl);
    }

    private Button crearOpcionMenu(String texto, Runnable accion) {
        Button btn = new Button(texto);
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setMinHeight(38);
        btn.setPrefHeight(38);
        btn.setAlignment(Pos.CENTER_LEFT);
        btn.setStyle(ESTILO_OPCION_NORMAL);

        btn.setOnMouseEntered(e -> {
            if (btn != botonActivo) {
                btn.setStyle(ESTILO_OPCION_HOVER);
            }
        });

        btn.setOnMouseExited(e -> {
            if (btn != botonActivo) {
                btn.setStyle(ESTILO_OPCION_NORMAL);
            }
        });

        btn.setOnAction(e -> {
            activarOpcion(btn);
            accion.run();
        });

        botonesMenu.add(btn);
        return btn;
    }

    private void seleccionarOpcionInicial(Button btn) {
        activarOpcion(btn);
        btn.fire();
    }

    private void activarOpcion(Button seleccionado) {
        for (Button b : botonesMenu) {
            b.setStyle(ESTILO_OPCION_NORMAL);
        }
        botonActivo = seleccionado;
        botonActivo.setStyle(ESTILO_OPCION_ACTIVA);
    }

    private VBox crearTarjetaSesionLateral(UsuarioDTO u) {
        VBox card = new VBox(3);
        card.setPadding(new Insets(12, 14, 12, 14));
        card.setStyle(
                "-fx-background-color: #FFFFFF;" +
                "-fx-border-color: #E2E8F0;" +
                "-fx-border-width: 1 0 0 0;"
        );

        HBox filaEstado = new HBox(6);
        filaEstado.setAlignment(Pos.CENTER_LEFT);

        Label puntoActivo = new Label("●");
        puntoActivo.setStyle("-fx-text-fill: #16A34A; -fx-font-size: 10px;");

        Label lblRolTag = new Label(u.nombreRol != null ? u.nombreRol.toUpperCase() : "SESIÓN ACTIVA");
        lblRolTag.setStyle("-fx-text-fill: #0284C7; -fx-font-size: 10px; -fx-font-weight: bold;");

        filaEstado.getChildren().addAll(puntoActivo, lblRolTag);

        Label lblHola = new Label("Hola, ");
        lblHola.setStyle("-fx-text-fill: #0F172A; -fx-font-size: 12.5px; -fx-font-weight: normal;");

        Label lblNombre = new Label(u.getNombreCompleto());
        lblNombre.setStyle("-fx-text-fill: #0F172A; -fx-font-size: 12.5px; -fx-font-weight: bold;");

        HBox filaSaludo = new HBox(0, lblHola, lblNombre);
        filaSaludo.setAlignment(Pos.CENTER_LEFT);

        String identificador = "Cliente".equalsIgnoreCase(u.categoriaRol)
                ? (u.codigoSuministro != null && !u.codigoSuministro.isBlank()
                    ? "Suministro: " + u.codigoSuministro
                    : u.tipoDocumento + ": " + u.numeroDocumentoIdentidad)
                : "Código: " + (u.codigoUsuario != null ? u.codigoUsuario : u.numeroDocumentoIdentidad);

        Label lblId = new Label(identificador);
        lblId.setStyle("-fx-text-fill: #64748B; -fx-font-size: 11px;");

        card.getChildren().addAll(filaEstado, filaSaludo, lblId);
        return card;
    }
}