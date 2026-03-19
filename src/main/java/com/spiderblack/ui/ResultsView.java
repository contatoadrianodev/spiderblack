package com.spiderblack.ui;

import com.spiderblack.dao.CaseDAO;
import com.spiderblack.dao.IpedJobDAO;
import com.spiderblack.model.Case;
import com.spiderblack.model.IpedJob;
import com.spiderblack.service.IpedService;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.awt.Desktop;
import java.io.File;
import java.nio.file.*;
import java.util.List;

/**
 * SpiderBlack — View de Resultados do IPED
 */
public class ResultsView {

    private final MainWindow  mainWindow;
    private final CaseDAO     caseDAO    = new CaseDAO();
    private final IpedJobDAO  jobDAO     = new IpedJobDAO();
    private final IpedService ipedService = new IpedService();

    private VBox             root;
    private ComboBox<Case>   caseSelector;
    private ComboBox<IpedJob> jobSelector;
    private VBox             summaryBox;
    private TreeView<String> fileTree;
    private TextArea         logViewer;

    public ResultsView(MainWindow mainWindow) {
        this.mainWindow = mainWindow;
        build();
    }

    public Node getView() { return root; }

    public void refresh() {
        List<Case> cases = caseDAO.findAll();
        caseSelector.setItems(FXCollections.observableArrayList(cases));
        if (!cases.isEmpty()) caseSelector.setValue(cases.get(0));
    }

    private void build() {
        root = new VBox(16);
        root.setPadding(new Insets(28, 32, 28, 32));

        Label title = new Label("📊  Resultados IPED");
        title.getStyleClass().add("page-title");
        Label subtitle = new Label("Visualize e explore os resultados do processamento forense");
        subtitle.getStyleClass().add("page-subtitle");

        // Seletores
        HBox selectors = new HBox(12);
        selectors.setAlignment(Pos.CENTER_LEFT);

        caseSelector = new ComboBox<>();
        caseSelector.setPrefWidth(280);
        caseSelector.getStyleClass().add("combo-box");
        caseSelector.setPromptText("Selecione o caso...");
        caseSelector.valueProperty().addListener((obs, o, n) -> {
            if (n != null) loadJobs(n.getId());
        });

        jobSelector = new ComboBox<>();
        jobSelector.setPrefWidth(220);
        jobSelector.getStyleClass().add("combo-box");
        jobSelector.setPromptText("Selecione execução...");
        jobSelector.valueProperty().addListener((obs, o, n) -> {
            if (n != null) showResults(n);
        });

        Button openDirBtn = new Button("📂 Abrir Pasta");
        openDirBtn.getStyleClass().add("btn-outline");
        openDirBtn.setOnAction(e -> openOutputDirectory());

        selectors.getChildren().addAll(
            formLabel("Caso:"), caseSelector,
            formLabel("Execução:"), jobSelector,
            openDirBtn
        );

        // Painel de summary
        summaryBox = new VBox(8);
        summaryBox.getStyleClass().add("summary-box");
        summaryBox.setPadding(new Insets(16));
        showEmptySummary();

        // Tabs para Árvore de Arquivos e Log
        TabPane tabs = new TabPane();
        tabs.getStyleClass().add("result-tabs");
        VBox.setVgrow(tabs, Priority.ALWAYS);

        fileTree = new TreeView<>();
        fileTree.getStyleClass().add("file-tree");
        fileTree.setPlaceholder(new Label("Selecione uma execução para ver os arquivos"));

        logViewer = new TextArea();
        logViewer.getStyleClass().add("log-area");
        logViewer.setEditable(false);
        logViewer.setWrapText(false);
        logViewer.setPromptText("Log de execução aparecerá aqui...");

        Tab fileTab = new Tab("📁  Arquivos de Saída", fileTree);
        fileTab.setClosable(false);
        Tab logTab = new Tab("📋  Log Completo", logViewer);
        logTab.setClosable(false);

        tabs.getTabs().addAll(fileTab, logTab);

        root.getChildren().addAll(
            title, subtitle, new Separator(),
            selectors,
            summaryBox,
            tabs
        );
    }

    private void loadJobs(int caseId) {
        List<IpedJob> jobs = jobDAO.findByCaseId(caseId);
        jobSelector.setItems(FXCollections.observableArrayList(jobs));
        if (!jobs.isEmpty()) jobSelector.setValue(jobs.get(0));
        else { showEmptySummary(); fileTree.setRoot(null); logViewer.clear(); }
    }

    private void showResults(IpedJob job) {
        // Summary
        IpedService.IpedResultSummary summary = ipedService.readResults(job.getOutputPath());
        summaryBox.getChildren().clear();

        HBox statusRow = new HBox(16);
        statusRow.setAlignment(Pos.CENTER_LEFT);
        statusRow.getChildren().addAll(
            summaryCard("Status",         job.getStatus().toString()),
            summaryCard("Duração",        job.getDurationFormatted()),
            summaryCard("Arquivos",       String.valueOf(summary.getTotalFiles())),
            summaryCard("Índice IPED",    summary.isHasIndex() ? "✅ Sim" : "❌ Não"),
            summaryCard("SearchApp",      summary.isHasSearchApp() ? "✅ Sim" : "❌ Não")
        );
        summaryBox.getChildren().add(statusRow);

        if (!summary.getCategories().isEmpty()) {
            Label catLabel = new Label("Categorias: " + String.join(", ", summary.getCategories()));
            catLabel.getStyleClass().add("page-subtitle");
            summaryBox.getChildren().add(catLabel);
        }

        // Árvore de arquivos
        if (summary.isValid()) {
            TreeItem<String> rootItem = buildFileTree(new File(job.getOutputPath()), 3);
            fileTree.setRoot(rootItem);
            if (rootItem != null) rootItem.setExpanded(true);
        }

        // Log
        if (job.getLog() != null) logViewer.setText(job.getLog());
        else logViewer.setText("Log não disponível.");
    }

    private TreeItem<String> buildFileTree(File dir, int maxDepth) {
        if (maxDepth == 0 || dir == null || !dir.exists()) return null;
        TreeItem<String> item = new TreeItem<>(dir.getName() + "/");
        item.getStyleClass().add("tree-folder");
        File[] files = dir.listFiles();
        if (files == null) return item;
        java.util.Arrays.sort(files, (a, b) -> {
            if (a.isDirectory() == b.isDirectory()) return a.getName().compareToIgnoreCase(b.getName());
            return a.isDirectory() ? -1 : 1;
        });
        for (File f : files) {
            if (f.isDirectory()) {
                TreeItem<String> child = buildFileTree(f, maxDepth - 1);
                if (child != null) item.getChildren().add(child);
            } else {
                item.getChildren().add(new TreeItem<>(f.getName() + "  (" + formatSize(f.length()) + ")"));
            }
        }
        return item;
    }

    private String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        return String.format("%.1f MB", bytes / (1024.0 * 1024));
    }

    private void showEmptySummary() {
        summaryBox.getChildren().clear();
        Label l = new Label("Selecione um caso e uma execução para ver os resultados.");
        l.getStyleClass().add("empty-label");
        summaryBox.getChildren().add(l);
    }

    private VBox summaryCard(String label, String value) {
        VBox card = new VBox(2);
        card.getStyleClass().add("summary-card");
        card.setPadding(new Insets(10, 16, 10, 16));
        card.setMinWidth(110);
        Label v = new Label(value);
        v.getStyleClass().add("stat-value");
        v.setStyle("-fx-font-size: 14px;");
        Label l = new Label(label);
        l.getStyleClass().add("stat-label");
        card.getChildren().addAll(v, l);
        return card;
    }

    private void openOutputDirectory() {
        IpedJob job = jobSelector.getValue();
        if (job == null) return;
        File dir = new File(job.getOutputPath());
        if (!dir.exists()) {
            new Alert(Alert.AlertType.WARNING, "Diretório não encontrado:\n" + job.getOutputPath()).showAndWait();
            return;
        }
        try {
            Desktop.getDesktop().open(dir);
        } catch (Exception e) {
            new Alert(Alert.AlertType.ERROR, "Não foi possível abrir o diretório: " + e.getMessage()).showAndWait();
        }
    }

    private Label formLabel(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("form-label");
        return l;
    }
}
