package aplication;

import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;
import javafx.util.Duration;

public class MainApp extends Application {

    private Stage primaryStage;

    @Override
    public void start(Stage primaryStage) {
        this.primaryStage = primaryStage;
        this.primaryStage.setTitle("Hidrandina S.A. - Gestión de Consumo y Facturación Eléctrica");

        var iconStream = getClass().getResourceAsStream("/logo.png");
        if (iconStream != null) {
            this.primaryStage.getIcons().add(new Image(iconStream));
        }

        mostrarSplash();
        this.primaryStage.show();
    }

    public void mostrarSplash() {
        StackPane splashRoot = new StackPane();
        splashRoot.setStyle("-fx-background-color: rgb(16, 59, 96);");

        VBox centro = new VBox(14);
        centro.setAlignment(Pos.CENTER);
        centro.setPadding(new Insets(30));

        ImageView imgLogo = new ImageView();
        var stream = getClass().getResourceAsStream("/logo.png");
        if (stream != null) {
            imgLogo.setImage(new Image(stream));
            imgLogo.setFitWidth(160);
            imgLogo.setPreserveRatio(true);
        }

        Label lblMarca = new Label("Hidrandina S.A.");
        lblMarca.setFont(Font.font("System", FontWeight.BOLD, 32));
        lblMarca.setStyle("-fx-text-fill: #FFFFFF;");

        //Label lblSub = new Label("By Grupo 04");
        //lblSub.setStyle("-fx-text-fill: #CBD5E1; -fx-font-size: 14px;");

        centro.getChildren().addAll(imgLogo, lblMarca);
        splashRoot.getChildren().add(centro);

        Scene scene = new Scene(splashRoot, 1050, 680);
        primaryStage.setScene(scene);

        FadeTransition fadeIn = new FadeTransition(Duration.millis(250), centro);
        fadeIn.setFromValue(0.0);
        fadeIn.setToValue(1.0);

        PauseTransition espera = new PauseTransition(Duration.millis(1000));

        FadeTransition fadeOut = new FadeTransition(Duration.millis(300), splashRoot);
        fadeOut.setFromValue(1.0);
        fadeOut.setToValue(0.0);
        fadeOut.setOnFinished(e -> mostrarLoginConEntradaSuave());

        SequentialTransition secuencia = new SequentialTransition(fadeIn, espera, fadeOut);
        secuencia.play();
    }

    private void mostrarLoginConEntradaSuave() {
        LoginView loginView = new LoginView(this);
        var rootLogin = loginView.getView();
        rootLogin.setOpacity(0.0);

        if (primaryStage.getScene() == null) {
            primaryStage.setScene(new Scene(rootLogin, 1050, 680));
        } else {
            primaryStage.getScene().setRoot(rootLogin);
        }

        FadeTransition entradaLogin = new FadeTransition(Duration.millis(200), rootLogin);
        entradaLogin.setFromValue(0.0);
        entradaLogin.setToValue(1.0);
        entradaLogin.play();
    }

    public void mostrarLogin() {
        LoginView loginView = new LoginView(this);
        if (primaryStage.getScene() == null) {
            primaryStage.setScene(new Scene(loginView.getView(), 1050, 680));
        } else {
            primaryStage.getScene().setRoot(loginView.getView());
        }
    }

    public void mostrarDashboard() {
        DashboardView dashboardView = new DashboardView(this);
        primaryStage.getScene().setRoot(dashboardView.getView());
    }
    
    public static void main(String[] args) {
        launch(args);
    }
}