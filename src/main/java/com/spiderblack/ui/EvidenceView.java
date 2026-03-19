package com.spiderblack.ui;

import com.spiderblack.dao.CaseDAO;
import com.spiderblack.dao.EvidenceDAO;
import com.spiderblack.model.Case;
import com.spiderblack.model.Evidence;
import com.spiderblack.service.HashService;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;

import java.io.File;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * SpiderBlack — View de Gerenciamento de Evidências
 */
public class EvidenceView {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final MainWindow      mainWindow;
    private final CaseDAO         caseDAO     = new CaseDAO();
    private final EvidenceDAO     evidenceDAO = new EvidenceDAO();
    private final HashService     hashService = new HashService();
    private final ExecutorService executor    = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "hash-worker"); t.setDaemon(true); return t;
    });

    private VBox                 root;
    private ComboBox<Case>       caseSelector;
    private TableView<Evidence>  table;
    private Label                statusLabel;
    private int                  selectedCaseId = -1;

    public EvidenceView(MainWindow mainWindow) {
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
                .ifPresent(c -> caseSelector.setValue(c));
        } else if (!cases.isEmpty()) {
            caseSelector.setValue(cases.get(0));
        }
        loadEvidences();
    }

    private void build() {
        root = new VBox(16);
        root.setPadding(new Insets(28, 32, 28, 32));

        // Cabeçalho
        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label("🔍  Gerenciador de Evidências");
        title.getStyleClass().add("page-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button addBtn = new Button("＋  Adicionar Evidência");
        addBtn.getStyleClass().add("btn-primary");
        addBtn.setOnAction(e -> openAddEvidenceDialog());
        header.getChildren().addAll(title, spacer, addBtn);

        // Seletor de caso
        HBox caseRow = new HBox(12);
        caseRow.setAlignment(Pos.CENTER_LEFT);
        Label caseLabel = new Label("Caso:");
        caseLabel.getStyleClass().add("form-label");
        caseSelector = new ComboBox<>();
        caseSelector.setPrefWidth(320);
        caseSelector.getStyleClass().add("combo-box");
        caseSelector.setPromptText("Selecione um caso...");
        caseSelector.valueProperty().addListener((obs, o, n) -> {
            if (n != null) { selectedCaseId = n.getId(); loadEvidences(); }
        });

        Button ipedBtn = new Button("⚙  Processar com IPED");
        ipedBtn.getStyleClass().add("btn-outline");
        ipedBtn.setOnAction(e -> {
            if (caseSelector.getValue() != null)
                mainWindow.navigateToIped(caseSelector.getValue().getId());
        });
        caseRow.getChildren().addAll(caseLabel, caseSelector, ipedBtn);

        // Status
        statusLabel = new Label("");
        statusLabel.getStyleClass().add("status-label");

        // Tabela
        table = buildTable();
        VBox.setVgrow(table, Priority.ALWAYS);

        root.getChildren().addAll(header, new Separator(), caseRow, statusLabel, table);
    }

    @SuppressWarnings("unchecked")
    private TableView<Evidence> buildTable() {
        TableView<Evidence> tv = new TableView<>();
        tv.getStyleClass().add("data-table");
        tv.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tv.setPlaceholder(new Label("Nenhuma evidência. Adicione arquivos acima."));

        TableColumn<Evidence, String> colName = col("Arquivo", 180,
            e -> e.getFileName() != null ? e.getFileName() : "");
        TableColumn<Evidence, String> colType = col("Tipo", 120,
            e -> e.getType() != null ? e.getType().toString() : "");
        TableColumn<Evidence, String> colSize = col("Tamanho", 90,
            Evidence::getFileSizeFormatted);
        TableColumn<Evidence, String> colMd5 = col("MD5", 240,
            e -> e.getMd5Hash() != null ? e.getMd5Hash() : "calculando...");
        TableColumn<Evidence, String> colIped = col("IPED", 80,
            e -> e.isIpedProcessed() ? "✅ Sim" : "⏳ Não");
        TableColumn<Evidence, String> colDate = col("Adicionado", 120,
            e -> e.getAddedAt() != null ? e.getAddedAt().format(FMT) : "");

        // Ações
        TableColumn<Evidence, Void> colActions = new TableColumn<>("Ações");
        colActions.setPrefWidth(120);
        colActions.setCellFactory(tc -> new TableCell<>() {
            private final Button hashBtn   = new Button("🔑 Hash");
            private final Button deleteBtn = new Button("🗑");
            private final HBox   box       = new HBox(4, hashBtn, deleteBtn);
            {
                hashBtn.getStyleClass().add("btn-outline-small");
                deleteBtn.getStyleClass().add("btn-danger-small");
                hashBtn.setOnAction(e -> {
                    Evidence ev = getTableView().getItems().get(getIndex());
                    recalcHash(ev);
                });
                deleteBtn.setOnAction(e -> {
                    Evidence ev = getTableView().getItems().get(getIndex());
                    confirmDelete(ev);
                });
            }
            @Override protected void updateItem(Void v, boolean empty) {
                super.updateItem(v, empty);
                setGraphic(empty ? null : box);
            }
        });

        tv.getColumns().addAll(colName, colType, colSize, colMd5, colIped, colDate, colActions);
        return tv;
    }

    private <T> TableColumn<Evidence, T> col(String title, int width,
            java.util.function.Function<Evidence, T> getter) {
        TableColumn<Evidence, T> col = new TableColumn<>(title);
        col.setPrefWidth(width);
        col.setCellValueFactory(data ->
            new javafx.beans.property.SimpleObjectProperty<>(getter.apply(data.getValue())));
        return col;
    }

    private void loadEvidences() {
        if (selectedCaseId <= 0) { table.setItems(FXCollections.emptyObservableList()); return; }
        List<Evidence> list = evidenceDAO.findByCaseId(selectedCaseId);
        table.setItems(FXCollections.observableArrayList(list));
        statusLabel.setText(list.size() + " evidência(s) neste caso");
    }

    private void openAddEvidenceDialog() {
        if (caseSelector.getValue() == null) {
            new Alert(Alert.AlertType.WARNING, "Selecione um caso primeiro.").showAndWait();
            return;
        }

        FileChooser fc = new FileChooser();
        fc.setTitle("Selecionar arquivo de evidência");
        fc.getExtensionFilters().addAll(
            new FileChooser.ExtensionFilter("Imagens de Disco", "*.dd", "*.img", "*.E01", "*.raw"),
            new FileChooser.ExtensionFilter("Todos os Arquivos", "*.*")
        );
        File file = fc.showOpenDialog(mainWindow.getStage());
        if (file == null) return;

        // Dialog de detalhes
        Dialog<Evidence> dlg = new Dialog<>();
        dlg.setTitle("Detalhes da Evidência");
        dlg.getDialogPane().getStylesheets().add(
            getClass().getResource("/styles/dark-theme.css").toExternalForm());
        dlg.getDialogPane().getStyleClass().add("dialog-pane");

        GridPane grid = new GridPane();
        grid.setHgap(12); grid.setVgap(12);
        grid.setPadding(new Insets(20));

        Label fileLabel = new Label("Arquivo: " + file.getName());
        fileLabel.getStyleClass().add("form-label");

        ComboBox<Evidence.Type> typeBox = new ComboBox<>();
        typeBox.getItems().addAll(Evidence.Type.values());
        typeBox.setValue(Evidence.Type.ARQUIVO);
        typeBox.getStyleClass().add("combo-box");

        TextField descField = new TextField();
        descField.setPromptText("Descrição opcional...");
        descField.getStyleClass().add("text-field");
        descField.setPrefWidth(280);

        CheckBox calcHashBox = new CheckBox("Calcular MD5/SHA-256 automaticamente");
        calcHashBox.setSelected(true);
        calcHashBox.setStyle("-fx-text-fill: #c9d1d9;");

        grid.addRow(0, new Label("Arquivo:"), fileLabel);
        grid.addRow(1, new Label("Tipo:"), typeBox);
        grid.addRow(2, new Label("Descrição:"), descField);
        grid.addRow(3, calcHashBox);
        GridPane.setColumnSpan(calcHashBox, 2);

        dlg.getDialogPane().setContent(grid);
        ButtonType saveType = new ButtonType("Adicionar", ButtonBar.ButtonData.OK_DONE);
        dlg.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);

        dlg.setResultConverter(bt -> {
            if (bt != saveType) return null;
            Evidence ev = new Evidence(caseSelector.getValue().getId(), file.getName(), file.getAbsolutePath(), typeBox.getValue());
            ev.setFileSize(file.length());
            ev.setDescription(descField.getText());
            return ev;
        });

        dlg.showAndWait().ifPresent(ev -> {
            evidenceDAO.save(ev);
            loadEvidences();
            // Calcula hash em background
            setStatus("Calculando hashes para: " + ev.getFileName() + "...");
            executor.submit(() -> {
                try {
                    HashService.HashResult hr = hashService.calculate(file,
                        p -> Platform.runLater(() -> setStatus(String.format("Hash %.0f%%  %s", p * 100, ev.getFileName()))));
                    ev.setMd5Hash(hr.md5());
                    ev.setSha256Hash(hr.sha256());
                    evidenceDAO.update(ev);
                    Platform.runLater(() -> { loadEvidences(); setStatus("✅ Hash calculado para: " + ev.getFileName()); });
                } catch (Exception ex) {
                    Platform.runLater(() -> setStatus("⚠ Erro ao calcular hash: " + ex.getMessage()));
                }
            });
        });
    }

    private void recalcHash(Evidence ev) {
        File file = new File(ev.getFilePath());
        if (!file.exists()) {
            new Alert(Alert.AlertType.WARNING, "Arquivo não encontrado:\n" + ev.getFilePath()).showAndWait();
            return;
        }
        setStatus("Recalculando hash para: " + ev.getFileName() + "...");
        executor.submit(() -> {
            try {
                HashService.HashResult hr = hashService.calculate(file,
                    p -> Platform.runLater(() -> setStatus(String.format("Hash %.0f%%  %s", p * 100, ev.getFileName()))));
                ev.setMd5Hash(hr.md5());
                ev.setSha256Hash(hr.sha256());
                evidenceDAO.update(ev);
                Platform.runLater(() -> { loadEvidences(); setStatus("✅ Hash atualizado: " + ev.getMd5Hash()); });
            } catch (Exception ex) {
                Platform.runLater(() -> setStatus("⚠ Erro: " + ex.getMessage()));
            }
        });
    }

    private void confirmDelete(Evidence ev) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
            "Remover evidência \"" + ev.getFileName() + "\" do registro?\n(O arquivo original não será deletado)",
            ButtonType.YES, ButtonType.NO);
        alert.showAndWait().ifPresent(bt -> {
            if (bt == ButtonType.YES) { evidenceDAO.delete(ev.getId()); loadEvidences(); }
        });
    }

    private void setStatus(String msg) { statusLabel.setText(msg); }
}
