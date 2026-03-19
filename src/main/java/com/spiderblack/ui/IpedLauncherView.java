package com.spiderblack.ui;

import com.spiderblack.dao.CaseDAO;
import com.spiderblack.dao.IpedJobDAO;
import com.spiderblack.model.Case;
import com.spiderblack.model.IpedJob;
import com.spiderblack.service.IpedService;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;

import java.io.File;
import java.util.List;
import java.util.prefs.Preferences;

/**
 * SpiderBlack — View do Lançador IPED
 */
public class IpedLauncherView {

    private final MainWindow  mainWindow;
    private final CaseDAO     caseDAO    = new CaseDAO();
    private final IpedJobDAO  jobDAO     = new IpedJobDAO();
    private final IpedService ipedService = new IpedService();
    private final Preferences prefs       = Preferences.userNodeForPackage(IpedLauncherView.class);

    private VBox            root;
    private ComboBox<Case>  caseSelector;
    private TextField       ipedJarField;
    private TextField       evidenceField;
    private TextField       outputField;
    private TextField       extraArgsField;
    private TextArea        logArea;
    private Button          launchBtn;
    private Label           statusLabel;
    private TableView<IpedJob> jobHistoryTable;
    private int             selectedCaseId = -1;

    public IpedLauncherView(MainWindow mainWindow) {
        this.mainWindow = mainWindow;
        build();
    }

    public Node getView() { return root; }

    public void setSelectedCaseId(int caseId) { this.selectedCaseId = caseId; }

    public void refresh() {
        List<Case> cases = caseDAO.findAll();
        caseSelector.setItems(FXCollections.observableArrayList(cases));
        if (selectedCaseId > 0) {
            cases.stream().filter(c -> c.getId() == selectedCaseId).findFirst()
                .ifPresent(caseSelector::setValue);
        } else if (!cases.isEmpty()) {
            caseSelector.setValue(cases.get(0));
        }
        loadJobHistory();
    }

    private void build() {
        root = new VBox(16);
        root.setPadding(new Insets(28, 32, 28, 32));

        Label title = new Label("⚙  Lançador IPED");
        title.getStyleClass().add("page-title");
        Label subtitle = new Label("Configure e execute o IPED para processar evidências digitais");
        subtitle.getStyleClass().add("page-subtitle");

        // Formulário de configuração
        GridPane form = buildForm();

        // Área de log
        Label logTitle = new Label("📋  Log de Execução");
        logTitle.getStyleClass().add("section-title");

        logArea = new TextArea();
        logArea.getStyleClass().add("log-area");
        logArea.setEditable(false);
        logArea.setPrefRowCount(10);
        logArea.setWrapText(true);

        // Botão de lançamento
        HBox btnRow = new HBox(12);
        btnRow.setAlignment(Pos.CENTER_LEFT);
        launchBtn = new Button("🚀  Processar com IPED");
        launchBtn.getStyleClass().add("btn-launch");
        launchBtn.setOnAction(e -> launchIped());

        statusLabel = new Label("");
        statusLabel.getStyleClass().add("status-label");
        btnRow.getChildren().addAll(launchBtn, statusLabel);

        // Histórico de Jobs
        Label histTitle = new Label("📜  Histórico de Execuções");
        histTitle.getStyleClass().add("section-title");
        jobHistoryTable = buildJobHistoryTable();

        root.getChildren().addAll(
            title, subtitle, new Separator(),
            form,
            btnRow,
            logTitle, logArea,
            new Separator(),
            histTitle, jobHistoryTable
        );
    }

    private GridPane buildForm() {
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.getStyleClass().add("form-grid");

        // Caso
        caseSelector = new ComboBox<>();
        caseSelector.setPrefWidth(320);
        caseSelector.getStyleClass().add("combo-box");
        caseSelector.setPromptText("Selecione o caso...");
        caseSelector.valueProperty().addListener((obs, o, n) -> {
            if (n != null) { selectedCaseId = n.getId(); loadJobHistory(); }
        });

        // JAR do IPED
        ipedJarField = new TextField(prefs.get("iped_jar", ""));
        ipedJarField.setPromptText("/caminho/para/iped.jar");
        ipedJarField.getStyleClass().add("text-field");
        ipedJarField.setPrefWidth(360);
        Button browseJarBtn = new Button("📂");
        browseJarBtn.getStyleClass().add("btn-outline-small");
        browseJarBtn.setOnAction(e -> browseJar());

        // Evidência
        evidenceField = new TextField();
        evidenceField.setPromptText("/caminho/para/evidencia.dd");
        evidenceField.getStyleClass().add("text-field");
        evidenceField.setPrefWidth(360);
        Button browseEvidBtn = new Button("📂");
        browseEvidBtn.getStyleClass().add("btn-outline-small");
        browseEvidBtn.setOnAction(e -> browseEvidence());

        // Saída
        outputField = new TextField();
        outputField.setPromptText("/caminho/para/saida");
        outputField.getStyleClass().add("text-field");
        outputField.setPrefWidth(360);
        Button browseOutBtn = new Button("📂");
        browseOutBtn.getStyleClass().add("btn-outline-small");
        browseOutBtn.setOnAction(e -> browseOutput());

        // Args extras
        extraArgsField = new TextField();
        extraArgsField.setPromptText("Ex: --nologfile -profile forensics");
        extraArgsField.getStyleClass().add("text-field");
        extraArgsField.setPrefWidth(400);

        grid.addRow(0, formLabel("Caso *"),            caseSelector);
        grid.addRow(1, formLabel("IPED JAR *"),        row(ipedJarField, browseJarBtn));
        grid.addRow(2, formLabel("Evidência *"),       row(evidenceField, browseEvidBtn));
        grid.addRow(3, formLabel("Pasta de Saída *"),  row(outputField, browseOutBtn));
        grid.addRow(4, formLabel("Args Extras"),       extraArgsField);

        return grid;
    }

    private HBox row(Node... nodes) {
        HBox hbox = new HBox(6);
        hbox.setAlignment(Pos.CENTER_LEFT);
        hbox.getChildren().addAll(nodes);
        return hbox;
    }

    private Label formLabel(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("form-label");
        l.setMinWidth(130);
        return l;
    }

    private void browseJar() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Selecionar IPED JAR");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("JAR", "*.jar"));
        File f = fc.showOpenDialog(mainWindow.getStage());
        if (f != null) { ipedJarField.setText(f.getAbsolutePath()); prefs.put("iped_jar", f.getAbsolutePath()); }
    }

    private void browseEvidence() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Selecionar Evidência");
        fc.getExtensionFilters().addAll(
            new FileChooser.ExtensionFilter("Imagens Forenses", "*.dd", "*.img", "*.E01", "*.raw", "*.aff"),
            new FileChooser.ExtensionFilter("Todos", "*.*")
        );
        File f = fc.showOpenDialog(mainWindow.getStage());
        if (f != null) evidenceField.setText(f.getAbsolutePath());
    }

    private void browseOutput() {
        DirectoryChooser dc = new DirectoryChooser();
        dc.setTitle("Selecionar Pasta de Saída");
        File f = dc.showDialog(mainWindow.getStage());
        if (f != null) outputField.setText(f.getAbsolutePath());
    }

    private void launchIped() {
        // Validações
        if (caseSelector.getValue() == null) { alert("Selecione um caso."); return; }
        if (ipedJarField.getText().isBlank()) { alert("Informe o caminho do IPED JAR."); return; }
        if (evidenceField.getText().isBlank()) { alert("Informe o arquivo de evidência."); return; }
        if (outputField.getText().isBlank()) { alert("Informe a pasta de saída."); return; }

        if (!ipedService.validateIpedJar(ipedJarField.getText())) {
            alert("Arquivo IPED JAR não encontrado ou inválido:\n" + ipedJarField.getText());
            return;
        }

        IpedJob job = new IpedJob(
            caseSelector.getValue().getId(),
            ipedJarField.getText().trim(),
            evidenceField.getText().trim(),
            outputField.getText().trim()
        );
        if (!extraArgsField.getText().isBlank()) job.setExtraArgs(extraArgsField.getText().trim());

        logArea.clear();
        logArea.appendText("=== SpiderBlack — Iniciando IPED ===\n");
        logArea.appendText("Caso: " + caseSelector.getValue().getName() + "\n");
        logArea.appendText("Evidência: " + job.getEvidencePath() + "\n");
        logArea.appendText("Saída: " + job.getOutputPath() + "\n\n");

        launchBtn.setDisable(true);
        setStatus("⏳ Processando...");

        ipedService.execute(job,
            line -> Platform.runLater(() -> {
                logArea.appendText(line);
                logArea.setScrollTop(Double.MAX_VALUE);
            }),
            success -> Platform.runLater(() -> {
                launchBtn.setDisable(false);
                if (success) {
                    setStatus("✅ IPED concluído com sucesso!");
                    logArea.appendText("\n🕷 Te peguei! Processamento concluído.\n");
                } else {
                    setStatus("❌ Erro no processamento. Verifique o log.");
                }
                loadJobHistory();
            })
        );
    }

    @SuppressWarnings("unchecked")
    private TableView<IpedJob> buildJobHistoryTable() {
        TableView<IpedJob> tv = new TableView<>();
        tv.getStyleClass().add("data-table");
        tv.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tv.setPrefHeight(180);
        tv.setPlaceholder(new Label("Nenhuma execução registrada"));

        tv.getColumns().addAll(
            jobCol("ID",        50,  j -> String.valueOf(j.getId())),
            jobCol("Evidência", 220, j -> new File(j.getEvidencePath()).getName()),
            jobCol("Status",    100, j -> j.getStatus().toString()),
            jobCol("Duração",   80,  IpedJob::getDurationFormatted),
            jobCol("Saída",     280, IpedJob::getOutputPath)
        );
        return tv;
    }

    private <T> TableColumn<IpedJob, T> jobCol(String title, int width,
            java.util.function.Function<IpedJob, T> getter) {
        TableColumn<IpedJob, T> col = new TableColumn<>(title);
        col.setPrefWidth(width);
        col.setCellValueFactory(d -> new javafx.beans.property.SimpleObjectProperty<>(getter.apply(d.getValue())));
        return col;
    }

    private void loadJobHistory() {
        if (selectedCaseId <= 0) { jobHistoryTable.setItems(FXCollections.emptyObservableList()); return; }
        jobHistoryTable.setItems(FXCollections.observableArrayList(jobDAO.findByCaseId(selectedCaseId)));
    }

    private void setStatus(String msg) { statusLabel.setText(msg); }

    private void alert(String msg) {
        new Alert(Alert.AlertType.WARNING, msg).showAndWait();
    }
}
