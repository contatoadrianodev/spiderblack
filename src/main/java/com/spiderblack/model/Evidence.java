package com.spiderblack.model;

import java.time.LocalDateTime;

/**
 * SpiderBlack — Modelo de Evidência Digital
 */
public class Evidence {

    public enum Type {
        IMAGEM_DISCO, ARQUIVO, PASTA, MEMORIA_RAM, CELULAR, OUTRO;

        @Override
        public String toString() {
            return switch (this) {
                case IMAGEM_DISCO -> "Imagem de Disco";
                case ARQUIVO      -> "Arquivo";
                case PASTA        -> "Pasta";
                case MEMORIA_RAM  -> "Memória RAM";
                case CELULAR      -> "Celular / Mobile";
                case OUTRO        -> "Outro";
            };
        }

        public static Type fromString(String s) {
            if (s == null) return ARQUIVO;
            return switch (s.toUpperCase()) {
                case "IMAGEM_DISCO" -> IMAGEM_DISCO;
                case "ARQUIVO"      -> ARQUIVO;
                case "PASTA"        -> PASTA;
                case "MEMORIA_RAM"  -> MEMORIA_RAM;
                case "CELULAR"      -> CELULAR;
                default             -> OUTRO;
            };
        }
    }

    private int           id;
    private int           caseId;
    private String        fileName;
    private String        filePath;
    private long          fileSize;
    private String        md5Hash;
    private String        sha256Hash;
    private Type          type;
    private String        description;
    private LocalDateTime addedAt;
    private boolean       ipedProcessed;

    public Evidence() {}

    public Evidence(int caseId, String fileName, String filePath, Type type) {
        this.caseId    = caseId;
        this.fileName  = fileName;
        this.filePath  = filePath;
        this.type      = type;
        this.addedAt   = LocalDateTime.now();
    }

    // Formata o tamanho do arquivo para exibição
    public String getFileSizeFormatted() {
        if (fileSize <= 0) return "—";
        if (fileSize < 1024)             return fileSize + " B";
        if (fileSize < 1024 * 1024)      return String.format("%.1f KB", fileSize / 1024.0);
        if (fileSize < 1024 * 1024 * 1024) return String.format("%.1f MB", fileSize / (1024.0 * 1024));
        return String.format("%.2f GB", fileSize / (1024.0 * 1024 * 1024));
    }

    // ── Getters & Setters ──────────────────────────────────────────────────────
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getCaseId() { return caseId; }
    public void setCaseId(int caseId) { this.caseId = caseId; }

    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }

    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }

    public long getFileSize() { return fileSize; }
    public void setFileSize(long fileSize) { this.fileSize = fileSize; }

    public String getMd5Hash() { return md5Hash; }
    public void setMd5Hash(String md5Hash) { this.md5Hash = md5Hash; }

    public String getSha256Hash() { return sha256Hash; }
    public void setSha256Hash(String sha256Hash) { this.sha256Hash = sha256Hash; }

    public Type getType() { return type; }
    public void setType(Type type) { this.type = type; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public LocalDateTime getAddedAt() { return addedAt; }
    public void setAddedAt(LocalDateTime addedAt) { this.addedAt = addedAt; }

    public boolean isIpedProcessed() { return ipedProcessed; }
    public void setIpedProcessed(boolean ipedProcessed) { this.ipedProcessed = ipedProcessed; }

    @Override
    public String toString() {
        return fileName + " [" + (type != null ? type : "?") + "]";
    }
}
