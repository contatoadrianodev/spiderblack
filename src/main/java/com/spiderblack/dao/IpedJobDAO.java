package com.spiderblack.dao;

import com.spiderblack.db.Database;
import com.spiderblack.model.IpedJob;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * SpiderBlack — DAO para operações com Jobs IPED
 */
public class IpedJobDAO {

    private static final Logger log = LoggerFactory.getLogger(IpedJobDAO.class);
    private final Connection conn;

    public IpedJobDAO() {
        this.conn = Database.getInstance().getConnection();
    }

    public IpedJob save(IpedJob job) {
        String sql = """
            INSERT INTO iped_jobs
                (case_id, evidence_id, iped_jar_path, evidence_path, output_path, extra_args, status)
            VALUES (?, ?, ?, ?, ?, ?, ?)
        """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, job.getCaseId());
            if (job.getEvidenceId() != null) ps.setInt(2, job.getEvidenceId());
            else ps.setNull(2, Types.INTEGER);
            ps.setString(3, job.getIpedJarPath());
            ps.setString(4, job.getEvidencePath());
            ps.setString(5, job.getOutputPath());
            ps.setString(6, job.getExtraArgs());
            ps.setString(7, job.getStatus().name());
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) job.setId(keys.getInt(1));
            return job;
        } catch (SQLException e) {
            log.error("Erro ao salvar job IPED", e);
            throw new RuntimeException("Erro ao salvar job IPED: " + e.getMessage(), e);
        }
    }

    public void updateStatus(int id, IpedJob.Status status, String logAppend, Integer exitCode) {
        String sql = """
            UPDATE iped_jobs SET status = ?,
                log = COALESCE(log,'') || ?,
                exit_code = ?,
                started_at  = CASE WHEN ? = 'EXECUTANDO' AND started_at IS NULL THEN CURRENT_TIMESTAMP ELSE started_at END,
                finished_at = CASE WHEN ? IN ('CONCLUIDO','ERRO') THEN CURRENT_TIMESTAMP ELSE finished_at END
            WHERE id = ?
        """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setString(2, logAppend != null ? logAppend : "");
            if (exitCode != null) ps.setInt(3, exitCode); else ps.setNull(3, Types.INTEGER);
            ps.setString(4, status.name());
            ps.setString(5, status.name());
            ps.setInt(6, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("Erro ao atualizar status do job IPED", e);
        }
    }

    public List<IpedJob> findByCaseId(int caseId) {
        List<IpedJob> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT * FROM iped_jobs WHERE case_id = ? ORDER BY id DESC")) {
            ps.setInt(1, caseId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) {
            log.error("Erro ao listar jobs IPED", e);
        }
        return list;
    }

    public Optional<IpedJob> findById(int id) {
        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM iped_jobs WHERE id = ?")) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return Optional.of(map(rs));
        } catch (SQLException e) {
            log.error("Erro ao buscar job IPED", e);
        }
        return Optional.empty();
    }

    private IpedJob map(ResultSet rs) throws SQLException {
        IpedJob j = new IpedJob();
        j.setId(rs.getInt("id"));
        j.setCaseId(rs.getInt("case_id"));
        int evId = rs.getInt("evidence_id");
        if (!rs.wasNull()) j.setEvidenceId(evId);
        j.setIpedJarPath(rs.getString("iped_jar_path"));
        j.setEvidencePath(rs.getString("evidence_path"));
        j.setOutputPath(rs.getString("output_path"));
        j.setExtraArgs(rs.getString("extra_args"));
        j.setStatus(IpedJob.Status.fromString(rs.getString("status")));
        j.setLog(rs.getString("log"));
        int exitCode = rs.getInt("exit_code");
        if (!rs.wasNull()) j.setExitCode(exitCode);
        String startedAt = rs.getString("started_at");
        if (startedAt != null) j.setStartedAt(LocalDateTime.parse(startedAt.replace(" ", "T")));
        String finishedAt = rs.getString("finished_at");
        if (finishedAt != null) j.setFinishedAt(LocalDateTime.parse(finishedAt.replace(" ", "T")));
        return j;
    }
}
