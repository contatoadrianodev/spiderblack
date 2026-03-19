package com.spiderblack.ui;

import com.spiderblack.SpiderBlackApp;
import com.spiderblack.dao.CaseDAO;
import com.spiderblack.dao.EvidenceDAO;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.*;
import javafx.stage.Stage;

/**
 * SpiderBlack — Janela Principal com Navegação Lateral
 *
 * Layout:
 *  ┌─────────────────────────────────────────────────┐
 *  │  HEADER: Logo + Título "SpiderBlack" + Tagline  │
 *  ├──────────┬──────────────────────────────────────┤
 *  │ SIDEBAR  │  CONTENT AREA (views dinâmicas)       │
 *  │ • Dashboard                                      │
 *  │ • Casos                                          │
 *  │ • Evidências                                     │
 *  │ • IPED                                           │
 *  │ • Resultados                                     │
 *  └──────────┴──────────────────────────────────────┘
 */
public class MainWindow {

    private final Stage      stage;
    private BorderPane       root;
    private VBox             sidebar;
    private StackPane        contentArea;

    // Views
    private DashboardView    dashboardView;
    private CasesView        casesView;
    private EvidenceView     evidenceView;
    private IpedLauncherView ipedView;
    private ResultsView      resultsView;

    private ToggleGroup      navGroup;

    public MainWindow(Stage stage) {
        this.stage = stage;
    }

    public Scene createScene() {
        root = new BorderPane();
        root.getStyleClass().add("root-pane");

        root.setTop(buildHeader());
        root.setLeft(buildSidebar());
        root.setCenter(buildContentArea());

        Scene scene = new Scene(root, 1280, 800);
        scene.getStylesheets().add(
            getClass().getResource("/styles/dark-theme.css").toExternalForm()
        );

        // Mostra o Dashboard por padrão
        showDashboard();
        return scene;
    }

    // ── Header ─────────────────────────────────────────────────────────────────
    private HBox buildHeader() {
        HBox header = new HBox(12);
        header.getStyleClass().add("header");
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(12, 20, 12, 20));

        // Spider logo (texto estilizado)
        Label spiderIcon = new Label("🕷");
        spiderIcon.setStyle("-fx-font-size: 28px;");

        VBox titleBox = new VBox(0);
        Label titleLabel = new Label("SpiderBlack");
        titleLabel.getStyleClass().add("header-title");
        Label taglineLabel = new Label("Te peguei!");
        taglineLabel.getStyleClass().add("header-tagline");
        titleBox.getChildren().addAll(titleLabel, taglineLabel);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label versionLabel = new Label("v" + SpiderBlackApp.VERSION);
        versionLabel.getStyleClass().add("version-label");

        header.getChildren().addAll(spiderIcon, titleBox, spacer, versionLabel);
        return header;
    }

    // ── Sidebar ────────────────────────────────────────────────────────────────
    private VBox buildSidebar() {
        sidebar = new VBox(4);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPadding(new Insets(16, 8, 16, 8));
        sidebar.setPrefWidth(200);

        navGroup = new ToggleGroup();

        Label menuLabel = new Label("MENU");
        menuLabel.getStyleClass().add("sidebar-section-label");

        ToggleButton btnDashboard  = navButton("🏠  Dashboard",    navGroup);
        ToggleButton btnCases      = navButton("📁  Casos",         navGroup);
        ToggleButton btnEvidence   = navButton("🔍  Evidências",    navGroup);
        ToggleButton btnIped       = navButton("⚙  IPED",          navGroup);
        ToggleButton btnResults    = navButton("📊  Resultados",    navGroup);

        btnDashboard.setOnAction(e -> showDashboard());
        btnCases.setOnAction(e -> showCases());
        btnEvidence.setOnAction(e -> showEvidence());
        btnIped.setOnAction(e -> showIped());
        btnResults.setOnAction(e -> showResults());

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Label dbLabel = new Label("DB: " + com.spiderblack.db.Database.getInstance().getDbPath()
            .replace(System.getProperty("user.home"), "~"));
        dbLabel.getStyleClass().add("db-path-label");
        dbLabel.setWrapText(true);
        dbLabel.setMaxWidth(184);

        sidebar.getChildren().addAll(
            menuLabel,
            new Separator(),
            btnDashboard, btnCases, btnEvidence, btnIped, btnResults,
            spacer,
            new Separator(),
            dbLabel
        );

        btnDashboard.setSelected(true);
        return sidebar;
    }

    private ToggleButton navButton(String text, ToggleGroup group) {
        ToggleButton btn = new ToggleButton(text);
        btn.setToggleGroup(group);
        btn.getStyleClass().add("nav-button");
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setAlignment(Pos.CENTER_LEFT);
        return btn;
    }

    // ── Content Area ──────────────────────────────────────────────────────────
    private StackPane buildContentArea() {
        contentArea = new StackPane();
        contentArea.getStyleClass().add("content-area");
        return contentArea;
    }

    // ── Navigation ────────────────────────────────────────────────────────────
    private void showDashboard() {
        if (dashboardView == null) dashboardView = new DashboardView(this);
        setContent(dashboardView.getView());
    }

    private void showCases() {
        if (casesView == null) casesView = new CasesView(this);
        casesView.refresh();
        setContent(casesView.getView());
    }

    private void showEvidence() {
        if (evidenceView == null) evidenceView = new EvidenceView(this);
        evidenceView.refresh();
        setContent(evidenceView.getView());
    }

    private void showIped() {
        if (ipedView == null) ipedView = new IpedLauncherView(this);
        ipedView.refresh();
        setContent(ipedView.getView());
    }

    private void showResults() {
        if (resultsView == null) resultsView = new ResultsView(this);
        resultsView.refresh();
        setContent(resultsView.getView());
    }

    private void setContent(javafx.scene.Node node) {
        contentArea.getChildren().setAll(node);
    }

    // ── Public helpers para as views filhas ───────────────────────────────────
    public void navigateToEvidence(int caseId) {
        if (evidenceView == null) evidenceView = new EvidenceView(this);
        evidenceView.setSelectedCaseId(caseId);
        evidenceView.refresh();
        setContent(evidenceView.getView());
        // Marca o botão correto no sidebar
        sidebar.getChildren().stream()
            .filter(n -> n instanceof ToggleButton tb && tb.getText().contains("Evidências"))
            .findFirst()
            .ifPresent(n -> ((ToggleButton) n).setSelected(true));
    }

    public void navigateToIped(int caseId) {
        if (ipedView == null) ipedView = new IpedLauncherView(this);
        ipedView.setSelectedCaseId(caseId);
        ipedView.refresh();
        setContent(ipedView.getView());
        sidebar.getChildren().stream()
            .filter(n -> n instanceof ToggleButton tb && tb.getText().contains("IPED"))
            .findFirst()
            .ifPresent(n -> ((ToggleButton) n).setSelected(true));
    }

    public Stage getStage() { return stage; }
}
