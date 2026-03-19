package com.spiderblack.db;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * SpiderBlack — Gerenciador de conexão SQLite
 */
public class Database {

    private static final Logger log = LoggerFactory.getLogger(Database.class);
    private static final String DB_DIR  = System.getProperty("user.home") + File.separator + ".spiderblack";
    private static final String DB_PATH = DB_DIR + File.separator + "spiderblack.db";
    private static final String URL     = "jdbc:sqlite:" + DB_PATH;

    private static Database instance;
    private Connection connection;

    private Database() {
        new File(DB_DIR).mkdirs();
        connect();
        DatabaseInitializer.init(connection);
    }

    public static synchronized Database getInstance() {
        if (instance == null) {
            instance = new Database();
        }
        return instance;
    }

    private void connect() {
        try {
            connection = DriverManager.getConnection(URL);
            connection.createStatement().execute("PRAGMA journal_mode=WAL");
            connection.createStatement().execute("PRAGMA foreign_keys=ON");
            log.info("Banco de dados conectado: {}", DB_PATH);
        } catch (SQLException e) {
            log.error("Erro ao conectar banco de dados", e);
            throw new RuntimeException("Falha ao conectar banco de dados", e);
        }
    }

    public Connection getConnection() {
        try {
            if (connection == null || connection.isClosed()) {
                connect();
            }
        } catch (SQLException e) {
            connect();
        }
        return connection;
    }

    public String getDbPath() {
        return DB_PATH;
    }
}
