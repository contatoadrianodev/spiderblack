package com.spiderblack.dao;

import com.spiderblack.db.Database;
import com.spiderblack.model.Case;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * SpiderBlack — DAO para operações com Casos
 */
public class CaseDAO {

    private static final Logger log = LoggerFactory.getLogger(CaseDAO.class);
    private final Connection conn;

    public CaseDAO() {
        this.conn = Database.getInstance().getConnection();
    }

    public Case save(Case c) {
        String sql = """
            INSERT INTO cases (number, name, description, status, responsible, iped_output_path, notes)
            VALUES (?, ?, ?, ?, ?, ?, ?)
        """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, c.getNumber());
            ps.setString(2, c.getName());
            ps.setString(3, c.getDescription());
            ps.setString(4, c.getStatus() != null ? c.getStatus().name() : Case.Status.ABERTO.name());
            ps.setString(5, c.getResponsible());
            ps.setString(6, c.getIpedOutputPath());
            ps.setString(7, c.getNotes());
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) c.setId(keys.getInt(1));
            log.info("Caso salvo: {} - {}", c.getNumber(), c.getName());
            return c;
        } catch (SQLException e) {
            log.error("Erro ao salvar caso", e);
            throw new RuntimeException("Erro ao salvar caso: " + e.getMessage(), e);
        }
    }

    public void update(Case c) {
        String sql = """
            UPDATE cases SET
                name = ?, description = ?, status = ?, responsible = ?,
                iped_output_path = ?, notes = ?, updated_at = CURRENT_TIMESTAMP
            WHERE id = ?
        """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, c.getName());
            ps.setString(2, c.getDescription());
            ps.setString(3, c.getStatus() != null ? c.getStatus().name() : Case.Status.ABERTO.name());
            ps.setString(4, c.getResponsible());
            ps.setString(5, c.getIpedOutputPath());
            ps.setString(6, c.getNotes());
            ps.setInt(7, c.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("Erro ao atualizar caso", e);
            throw new RuntimeException("Erro ao atualizar caso: " + e.getMessage(), e);
        }
    }

    public void delete(int id) {
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM cases WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("Erro ao excluir caso", e);
            throw new RuntimeException("Erro ao excluir caso: " + e.getMessage(), e);
        }
    }

    public Optional<Case> findById(int id) {
        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM cases WHERE id = ?")) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return Optional.of(map(rs));
        } catch (SQLException e) {
            log.error("Erro ao buscar caso por id", e);
        }
        return Optional.empty();
    }

    public List<Case> findAll() {
        List<Case> list = new ArrayList<>();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM cases ORDER BY created_at DESC")) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) {
            log.error("Erro ao listar casos", e);
        }
        return list;
    }

    public List<Case> search(String query) {
        String sql = "SELECT * FROM cases WHERE name LIKE ? OR number LIKE ? OR responsible LIKE ? ORDER BY created_at DESC";
        List<Case> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            String q = "%" + query + "%";
            ps.setString(1, q);
            ps.setString(2, q);
            ps.setString(3, q);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) {
            log.error("Erro ao buscar casos", e);
        }
        return list;
    }

    public int count() {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM cases")) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            log.error("Erro ao contar casos", e);
        }
        return 0;
    }

    public int countByStatus(Case.Status status) {
        try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM cases WHERE status = ?")) {
            ps.setString(1, status.name());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            log.error("Erro ao contar casos por status", e);
        }
        return 0;
    }

    private Case map(ResultSet rs) throws SQLException {
        Case c = new Case();
        c.setId(rs.getInt("id"));
        c.setNumber(rs.getString("number"));
        c.setName(rs.getString("name"));
        c.setDescription(rs.getString("description"));
        c.setStatus(Case.Status.fromString(rs.getString("status")));
        c.setResponsible(rs.getString("responsible"));
        c.setIpedOutputPath(rs.getString("iped_output_path"));
        c.setNotes(rs.getString("notes"));
        String createdAt = rs.getString("created_at");
        if (createdAt != null) c.setCreatedAt(LocalDateTime.parse(createdAt.replace(" ", "T")));
        String updatedAt = rs.getString("updated_at");
        if (updatedAt != null) c.setUpdatedAt(LocalDateTime.parse(updatedAt.replace(" ", "T")));
        return c;
    }
}
