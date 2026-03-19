package com.spiderblack.ui;

import com.spiderblack.dao.CaseDAO;
import com.spiderblack.dao.EvidenceDAO;
import com.spiderblack.dao.IpedJobDAO;
import com.spiderblack.db.Database;
import com.spiderblack.model.Case;
import com.spiderblack.model.IpedJob;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.*;

import java.sql.*;
import java.util.List;

/**
 * SpiderBlack — Dashboard Principal
 */
public class DashboardView {

    private final MainWindow mainWindow;
    private final CaseDAO    caseDAO     = new CaseDAO();
    private final EvidenceDAO evidenceDAO = new EvidenceDAO();

    public DashboardView(MainWindow mainWindow) {
        this.mainWindow = mainWindow;
    }

    public Node getView() {
        ScrollPane scroll = new ScrollPane(buildContent());
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("content-scroll");
        return scroll;
    }

    private VBox buildContent() {
        VBox root = new VBox(24);
        root.setPadding(new Insets(28, 32, 28, 32));
        root.getStyleClass().add("dashboard-root");

        // Título da página
        Label pageTitle = new Label("🕸  Dashboard");
        pageTitle.getStyleClass().add("page-title");

        Label pageSubtitle = new Label("Visão geral do sistema forense");
        pageSubtitle.getStyleClass().add("page-subtitle");

        // Cards de estatísticas
        HBox statsRow = new HBox(16);
        statsRow.setAlignment(Pos.CENTER_LEFT);

        int totalCases    = caseDAO.count();
        int openCases     = caseDAO.countByStatus(Case.Status.ABERTO);
        int activeCases   = caseDAO.countByStatus(Case.Status.EM_ANDAMENTO);
        int closedCases   = caseDAO.countByStatus(Case.Status.CONCLUIDO);

        statsRow.getChildren().addAll(
            statCard("📁", "Total de Casos",     String.valueOf(totalCases),  "stat-card"),
            statCard("🔓", "Abertos",            String.valueOf(openCases),   "stat-card-green"),
            statCard("⚡", "Em Andamento",        String.valueOf(activeCases), "stat-card-yellow"),
            statCard("✅", "Concluídos",          String.valueOf(closedCases), "stat-card-blue")
        );

        // Casos recentes
        Label recentTitle = new Label("Casos Recentes");
        recentTitle.getStyleClass().add("section-title");

        List<Case> recentCases = caseDAO.findAll().stream().limit(5).toList();
        VBox casesList = new VBox(8);
        if (recentCases.isEmpty()) {
            Label empty = new Label("Nenhum caso cadastrado ainda. Crie seu primeiro caso em 'Casos'.");
            empty.getStyleClass().add("empty-label");
            casesList.getChildren().add(empty);
        } else {
            for (Case c : recentCases) {
                casesList.getChildren().add(caseRowCard(c));
            }
        }

        // Dica rápida
        VBox tipBox = new VBox(6);
        tipBox.getStyleClass().add("tip-box");
        Label tipTitle = new Label("💡  Como começar");
        tipTitle.getStyleClass().add("tip-title");
        Label tipText = new Label(
            "1. Crie um caso em 'Casos'\n" +
            "2. Adicione evidências em 'Evidências'\n" +
            "3. Processe com o IPED em 'IPED'\n" +
            "4. Visualize os resultados em 'Resultados'"
        );
        tipText.getStyleClass().add("tip-text");
        tipBox.getChildren().addAll(tipTitle, tipText);

        root.getChildren().addAll(
            pageTitle, pageSubtitle,
            new Separator(),
            statsRow,
            new Separator(),
            recentTitle, casesList,
            tipBox
        );
        return root;
    }

    private VBox statCard(String icon, String label, String value, String styleClass) {
        VBox card = new VBox(4);
        card.getStyleClass().addAll("stat-card-base", styleClass);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(16, 24, 16, 24));
        card.setMinWidth(140);

        Label iconLabel  = new Label(icon);
        iconLabel.setStyle("-fx-font-size: 22px;");
        Label valueLabel = new Label(value);
        valueLabel.getStyleClass().add("stat-value");
        Label nameLabel  = new Label(label);
        nameLabel.getStyleClass().add("stat-label");

        card.getChildren().addAll(iconLabel, valueLabel, nameLabel);
        return card;
    }

    private HBox caseRowCard(Case c) {
        HBox row = new HBox(12);
        row.getStyleClass().add("case-row-card");
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(10, 16, 10, 16));

        Label statusDot = new Label("●");
        statusDot.getStyleClass().add(switch (c.getStatus()) {
            case ABERTO        -> "dot-green";
            case EM_ANDAMENTO  -> "dot-yellow";
            case CONCLUIDO     -> "dot-blue";
            case ARQUIVADO     -> "dot-gray";
        });

        VBox info = new VBox(2);
        Label caseNum = new Label("[" + c.getNumber() + "] " + c.getName());
        caseNum.getStyleClass().add("case-row-title");
        Label caseSub = new Label(c.getStatus() + (c.getResponsible() != null ? "  •  " + c.getResponsible() : ""));
        caseSub.getStyleClass().add("case-row-sub");
        info.getChildren().addAll(caseNum, caseSub);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button viewBtn = new Button("Ver");
        viewBtn.getStyleClass().add("btn-outline-small");
        viewBtn.setOnAction(e -> mainWindow.navigateToEvidence(c.getId()));

        row.getChildren().addAll(statusDot, info, spacer, viewBtn);
        return row;
    }
}
