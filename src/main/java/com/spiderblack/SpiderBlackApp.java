package com.spiderblack;

import com.spiderblack.db.Database;
import com.spiderblack.ui.MainWindow;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * ╔══════════════════════════════════════════╗
 * ║  S P I D E R B L A C K                  ║
 * ║  Sistema Forense Digital                 ║
 * ║  "Te peguei!"                            ║
 * ╚══════════════════════════════════════════╝
 */
public class SpiderBlackApp extends Application {

    private static final Logger log = LoggerFactory.getLogger(SpiderBlackApp.class);

    public static final String VERSION = "1.0.0";
    public static final String TITLE   = "SpiderBlack — Te peguei!";

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) {
        log.info("Iniciando SpiderBlack v{}", VERSION);

        // Inicializa o banco de dados
        Database.getInstance();

        // Janela principal
        MainWindow mainWindow = new MainWindow(primaryStage);
        Scene scene = mainWindow.createScene();

        primaryStage.setTitle(TITLE);
        primaryStage.setScene(scene);
        primaryStage.setWidth(1280);
        primaryStage.setHeight(800);
        primaryStage.setMinWidth(900);
        primaryStage.setMinHeight(600);
        primaryStage.show();

        log.info("SpiderBlack iniciado com sucesso");
    }

    @Override
    public void stop() {
        log.info("Encerrando SpiderBlack...");
    }
}
