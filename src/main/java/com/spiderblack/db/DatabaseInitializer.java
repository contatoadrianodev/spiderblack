package com.spiderblack.db;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * SpiderBlack — Inicializa o schema do banco de dados SQLite
 */
public class DatabaseInitializer {

    private static final Logger log = LoggerFactory.getLogger(DatabaseInitializer.class);

    public static void init(Connection conn) {
        try (Statement stmt = conn.createStatement()) {

            // Tabela de Casos
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS cases (
                    id              INTEGER PRIMARY KEY AUTOINCREMENT,
                    number          TEXT    UNIQUE NOT NULL,
                    name            TEXT    NOT NULL,
                    description     TEXT,
                    status          TEXT    DEFAULT 'ABERTO',
                    responsible     TEXT,
                    created_at      DATETIME DEFAULT CURRENT_TIMESTAMP,
                    updated_at      DATETIME DEFAULT CURRENT_TIMESTAMP,
                    iped_output_path TEXT,
                    notes           TEXT
                )
            """);

            // Tabela de Evidências
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS evidences (
                    id              INTEGER PRIMARY KEY AUTOINCREMENT,
                    case_id         INTEGER NOT NULL REFERENCES cases(id) ON DELETE CASCADE,
                    file_name       TEXT    NOT NULL,
                    file_path       TEXT    NOT NULL,
                    file_size       INTEGER,
                    md5_hash        TEXT,
                    sha256_hash     TEXT,
                    type            TEXT    DEFAULT 'ARQUIVO',
                    description     TEXT,
                    added_at        DATETIME DEFAULT CURRENT_TIMESTAMP,
                    iped_processed  INTEGER DEFAULT 0
                )
            """);

            // Tabela de Jobs do IPED
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS iped_jobs (
                    id              INTEGER PRIMARY KEY AUTOINCREMENT,
                    case_id         INTEGER NOT NULL REFERENCES cases(id) ON DELETE CASCADE,
                    evidence_id     INTEGER REFERENCES evidences(id),
                    iped_jar_path   TEXT    NOT NULL,
                    evidence_path   TEXT    NOT NULL,
                    output_path     TEXT    NOT NULL,
                    extra_args      TEXT,
                    status          TEXT    DEFAULT 'PENDENTE',
                    started_at      DATETIME,
                    finished_at     DATETIME,
                    log             TEXT,
                    exit_code       INTEGER
                )
            """);

            // Índices
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_evidences_case ON evidences(case_id)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_jobs_case ON iped_jobs(case_id)");

            log.info("Schema do banco de dados inicializado com sucesso");
        } catch (SQLException e) {
            log.error("Erro ao inicializar schema", e);
            throw new RuntimeException("Falha ao inicializar banco de dados", e);
        }
    }
}
