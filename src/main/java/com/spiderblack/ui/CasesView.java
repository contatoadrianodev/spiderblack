package com.spiderblack.ui;

import com.spiderblack.dao.CaseDAO;
import com.spiderblack.model.Case;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

/**
 * SpiderBlack — View de Gestão de Casos
 */
public class CasesView {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final MainWindow mainWindow;
    private final CaseDAO    caseDAO = new CaseDAO();
    private VBox             root;
    private TableView<Case>  table;
    private TextField        searchField;

    public CasesView(MainWindow mainWindow) {
        this.mainWindow = mainWindow;
        build();
    }

    public Node getView() { return root; }

    public void refresh() {
        loadCases(searchField != null ? searchField.getText() : "");
    }

    private void build() {
        root = new VBox(16);
        root.setPadding(new Insets(28, 32, 28, 32));

        // Cabeçalho
        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label("📁  Gestão de Casos");
        title.getStyleClass().add("page-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button newBtn = new Button("＋  Novo Caso");
        newBtn.getStyleClass().add("btn-primary");
        newBtn.setOnAction(e -> openCaseDialog(null));
        header.getChildren().addAll(title, spacer, newBtn);

        // Barra de busca
        HBox searchBar = new HBox(8);
        searchBar.setAlignment(Pos.CENTER_LEFT);
        searchField = new TextField();
        searchField.setPromptText("🔍  Buscar por número, nome ou responsável...");
        searchField.getStyleClass().add("search-field");
        HBox.setHgrow(searchField, Priority.ALWAYS);
        searchField.textProperty().addListener((obs, o, n) -> loadCases(n));
        searchBar.getChildren().add(searchField);

        // Tabela
        table = buildTable();
        VBox.setVgrow(table, Priority.ALWAYS);

        root.getChildren().addAll(header, new Separator(), searchBar, table);
        loadCases("");
    }

    @SuppressWarnings("unchecked")
    private TableView<Case> buildTable() {
        TableView<Case> tv = new TableView<>();
        tv.getStyleClass().add("data-table");
        tv.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tv.setPlaceholder(new Label("Nenhum caso encontrado"));

        TableColumn<Case, String> colNum = col("Número", 100,
            c -> c.getNumber() != null ? c.getNumber() : "");
        TableColumn<Case, String> colName = col("Nome", 220,
            c -> c.getName() != null ? c.getName() : "");
        TableColumn<Case, String> colResp = col("Responsável", 140,
            c -> c.getResponsible() != null ? c.getResponsible() : "—");
        TableColumn<Case, String> colStatus = col("Status", 120,
            c -> c.getStatus() != null ? c.getStatus().toString() : "");
        TableColumn<Case, String> colDate = col("Criado em", 130,
            c -> c.getCreatedAt() != null ? c.getCreatedAt().format(FMT) : "");

        // Coluna de ações
        TableColumn<Case, Void> colActions = new TableColumn<>("Ações");
        colActions.setPrefWidth(180);
        colActions.setCellFactory(tc -> new TableCell<>() {
            private final Button editBtn    = new Button("✏ Editar");
            private final Button evidBtn    = new Button("🔍 Evidências");
            private final Button deleteBtn  = new Button("🗑");
            private final HBox box = new HBox(4, editBtn, evidBtn, deleteBtn);
            {
                editBtn.getStyleClass().add("btn-outline-small");
                evidBtn.getStyleClass().add("btn-outline-small");
                deleteBtn.getStyleClass().add("btn-danger-small");
                editBtn.setOnAction(e -> {
                    Case c = getTableView().getItems().get(getIndex());
                    openCaseDialog(c);
                });
                evidBtn.setOnAction(e -> {
                    Case c = getTableView().getItems().get(getIndex());
                    mainWindow.navigateToEvidence(c.getId());
                });
                deleteBtn.setOnAction(e -> {
                    Case c = getTableView().getItems().get(getIndex());
                    confirmDelete(c);
                });
            }
            @Override protected void updateItem(Void v, boolean empty) {
                super.updateItem(v, empty);
                setGraphic(empty ? null : box);
            }
        });

        tv.getColumns().addAll(colNum, colName, colResp, colStatus, colDate, colActions);
        return tv;
    }

    private <T> TableColumn<Case, T> col(String title, int width,
            java.util.function.Function<Case, T> getter) {
        TableColumn<Case, T> col = new TableColumn<>(title);
        col.setPrefWidth(width);
        col.setCellValueFactory(data ->
            new javafx.beans.property.SimpleObjectProperty<>(getter.apply(data.getValue())));
        return col;
    }

    private void loadCases(String query) {
        List<Case> cases = query == null || query.isBlank()
            ? caseDAO.findAll()
            : caseDAO.search(query);
        table.setItems(FXCollections.observableArrayList(cases));
    }

    private void openCaseDialog(Case existing) {
        Dialog<Case> dialog = new Dialog<>();
        dialog.setTitle(existing == null ? "Novo Caso" : "Editar Caso");
        dialog.getDialogPane().getStylesheets().add(
            getClass().getResource("/styles/dark-theme.css").toExternalForm());
        dialog.getDialogPane().getStyleClass().add("dialog-pane");

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(new Insets(20));

        TextField numField  = field("Ex: 2024/001",       existing != null ? existing.getNumber()      : "");
        TextField nameField = field("Nome do caso",        existing != null ? existing.getName()        : "");
        TextField respField = field("Nome do perito",      existing != null ? existing.getResponsible() : "");
        TextArea  descArea  = new TextArea(existing != null && existing.getDescription() != null ? existing.getDescription() : "");
        descArea.setPrefRowCount(3);
        descArea.setPromptText("Descrição detalhada...");
        descArea.getStyleClass().add("text-field");

        ComboBox<Case.Status> statusBox = new ComboBox<>();
        statusBox.getItems().addAll(Case.Status.values());
        statusBox.setValue(existing != null ? existing.getStatus() : Case.Status.ABERTO);
        statusBox.getStyleClass().add("combo-box");

        grid.addRow(0, label("Número *"), numField);
        grid.addRow(1, label("Nome *"),   nameField);
        grid.addRow(2, label("Responsável"), respField);
        grid.addRow(3, label("Status"),   statusBox);
        grid.addRow(4, label("Descrição"), descArea);
        GridPane.setColumnSpan(descArea, 1);

        dialog.getDialogPane().setContent(grid);
        ButtonType saveType = new ButtonType("Salvar", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);

        dialog.setResultConverter(bt -> {
            if (bt != saveType) return null;
            if (numField.getText().isBlank() || nameField.getText().isBlank()) {
                new Alert(Alert.AlertType.WARNING, "Número e Nome são obrigatórios.").showAndWait();
                return null;
            }
            Case c = existing != null ? existing : new Case();
            c.setNumber(numField.getText().trim());
            c.setName(nameField.getText().trim());
            c.setResponsible(respField.getText().trim());
            c.setStatus(statusBox.getValue());
            c.setDescription(descArea.getText().trim());
            return c;
        });

        Optional<Case> result = dialog.showAndWait();
        result.ifPresent(c -> {
            if (existing == null) caseDAO.save(c);
            else caseDAO.update(c);
            loadCases(searchField.getText());
        });
    }

    private void confirmDelete(Case c) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
            "Excluir o caso \"" + c.getName() + "\" e todas as suas evidências?",
            ButtonType.YES, ButtonType.NO);
        alert.setTitle("Confirmar Exclusão");
        alert.showAndWait().ifPresent(bt -> {
            if (bt == ButtonType.YES) {
                caseDAO.delete(c.getId());
                loadCases(searchField.getText());
            }
        });
    }

    private TextField field(String prompt, String value) {
        TextField tf = new TextField(value);
        tf.setPromptText(prompt);
        tf.getStyleClass().add("text-field");
        tf.setPrefWidth(260);
        return tf;
    }

    private Label label(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("form-label");
        return l;
    }
}
