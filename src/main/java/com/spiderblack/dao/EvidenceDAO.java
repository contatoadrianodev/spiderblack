package com.spiderblack.dao;

import com.spiderblack.db.Database;
import com.spiderblack.model.Evidence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * SpiderBlack — DAO para operações com Evidências
 */
public class EvidenceDAO {

    private static final Logger log = LoggerFactory.getLogger(EvidenceDAO.class);
    private final Connection conn;

    public EvidenceDAO() {
        this.conn = Database.getInstance().getConnection();
    }

    public Evidence save(Evidence e) {
        String sql = """
            INSERT INTO evidences
                (case_id, file_name, file_path, file_size, md5_hash, sha256_hash, type, description, iped_processed)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
        """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, e.getCaseId());
            ps.setString(2, e.getFileName());
            ps.setString(3, e.getFilePath());
            ps.setLong(4, e.getFileSize());
            ps.setString(5, e.getMd5Hash());
            ps.setString(6, e.getSha256Hash());
            ps.setString(7, e.getType() != null ? e.getType().name() : Evidence.Type.ARQUIVO.name());
            ps.setString(8, e.getDescription());
            ps.setInt(9, e.isIpedProcessed() ? 1 : 0);
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) e.setId(keys.getInt(1));
            log.info("Evidência salva: {}", e.getFileName());
            return e;
        } catch (SQLException ex) {
            log.error("Erro ao salvar evidência", ex);
            throw new RuntimeException("Erro ao salvar evidência: " + ex.getMessage(), ex);
        }
    }

    public void update(Evidence e) {
        String sql = """
            UPDATE evidences SET
                md5_hash = ?, sha256_hash = ?, description = ?, type = ?, iped_processed = ?
            WHERE id = ?
        """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, e.getMd5Hash());
            ps.setString(2, e.getSha256Hash());
            ps.setString(3, e.getDescription());
            ps.setString(4, e.getType() != null ? e.getType().name() : Evidence.Type.ARQUIVO.name());
            ps.setInt(5, e.isIpedProcessed() ? 1 : 0);
            ps.setInt(6, e.getId());
            ps.executeUpdate();
        } catch (SQLException ex) {
            log.error("Erro ao atualizar evidência", ex);
            throw new RuntimeException("Erro ao atualizar evidência: " + ex.getMessage(), ex);
        }
    }

    public void delete(int id) {
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM evidences WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException ex) {
            log.error("Erro ao excluir evidência", ex);
            throw new RuntimeException("Erro ao excluir evidência: " + ex.getMessage(), ex);
        }
    }

    public List<Evidence> findByCaseId(int caseId) {
        List<Evidence> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT * FROM evidences WHERE case_id = ? ORDER BY added_at DESC")) {
            ps.setInt(1, caseId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(map(rs));
        } catch (SQLException ex) {
            log.error("Erro ao listar evidências", ex);
        }
        return list;
    }

    public Optional<Evidence> findById(int id) {
        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM evidences WHERE id = ?")) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return Optional.of(map(rs));
        } catch (SQLException ex) {
            log.error("Erro ao buscar evidência por id", ex);
        }
        return Optional.empty();
    }

    public int countByCaseId(int caseId) {
        try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM evidences WHERE case_id = ?")) {
            ps.setInt(1, caseId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException ex) {
            log.error("Erro ao contar evidências", ex);
        }
        return 0;
    }

    private Evidence map(ResultSet rs) throws SQLException {
        Evidence e = new Evidence();
        e.setId(rs.getInt("id"));
        e.setCaseId(rs.getInt("case_id"));
        e.setFileName(rs.getString("file_name"));
        e.setFilePath(rs.getString("file_path"));
        e.setFileSize(rs.getLong("file_size"));
        e.setMd5Hash(rs.getString("md5_hash"));
        e.setSha256Hash(rs.getString("sha256_hash"));
        e.setType(Evidence.Type.fromString(rs.getString("type")));
        e.setDescription(rs.getString("description"));
        e.setIpedProcessed(rs.getInt("iped_processed") == 1);
        String addedAt = rs.getString("added_at");
        if (addedAt != null) e.setAddedAt(LocalDateTime.parse(addedAt.replace(" ", "T")));
        return e;
    }
}
