package com.spiderblack.model;

import java.time.LocalDateTime;

/**
 * SpiderBlack — Modelo de Job de Processamento IPED
 */
public class IpedJob {

    public enum Status {
        PENDENTE, EXECUTANDO, CONCLUIDO, ERRO;

        @Override
        public String toString() {
            return switch (this) {
                case PENDENTE   -> "Pendente";
                case EXECUTANDO -> "Executando";
                case CONCLUIDO  -> "Concluído";
                case ERRO       -> "Erro";
            };
        }

        public static Status fromString(String s) {
            if (s == null) return PENDENTE;
            return switch (s.toUpperCase()) {
                case "EXECUTANDO" -> EXECUTANDO;
                case "CONCLUIDO"  -> CONCLUIDO;
                case "ERRO"       -> ERRO;
                default           -> PENDENTE;
            };
        }
    }

    private int           id;
    private int           caseId;
    private Integer       evidenceId;
    private String        ipedJarPath;
    private String        evidencePath;
    private String        outputPath;
    private String        extraArgs;
    private Status        status;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
    private String        log;
    private Integer       exitCode;

    public IpedJob() {}

    public IpedJob(int caseId, String ipedJarPath, String evidencePath, String outputPath) {
        this.caseId      = caseId;
        this.ipedJarPath = ipedJarPath;
        this.evidencePath = evidencePath;
        this.outputPath  = outputPath;
        this.status      = Status.PENDENTE;
    }

    // Retorna duração formatada
    public String getDurationFormatted() {
        if (startedAt == null) return "—";
        LocalDateTime end = (finishedAt != null) ? finishedAt : LocalDateTime.now();
        long seconds = java.time.Duration.between(startedAt, end).getSeconds();
        if (seconds < 60)   return seconds + "s";
        if (seconds < 3600) return String.format("%dm %ds", seconds / 60, seconds % 60);
        return String.format("%dh %dm", seconds / 3600, (seconds % 3600) / 60);
    }

    // ── Getters & Setters ──────────────────────────────────────────────────────
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getCaseId() { return caseId; }
    public void setCaseId(int caseId) { this.caseId = caseId; }

    public Integer getEvidenceId() { return evidenceId; }
    public void setEvidenceId(Integer evidenceId) { this.evidenceId = evidenceId; }

    public String getIpedJarPath() { return ipedJarPath; }
    public void setIpedJarPath(String ipedJarPath) { this.ipedJarPath = ipedJarPath; }

    public String getEvidencePath() { return evidencePath; }
    public void setEvidencePath(String evidencePath) { this.evidencePath = evidencePath; }

    public String getOutputPath() { return outputPath; }
    public void setOutputPath(String outputPath) { this.outputPath = outputPath; }

    public String getExtraArgs() { return extraArgs; }
    public void setExtraArgs(String extraArgs) { this.extraArgs = extraArgs; }

    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    public LocalDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(LocalDateTime startedAt) { this.startedAt = startedAt; }

    public LocalDateTime getFinishedAt() { return finishedAt; }
    public void setFinishedAt(LocalDateTime finishedAt) { this.finishedAt = finishedAt; }

    public String getLog() { return log; }
    public void setLog(String log) { this.log = log; }

    public Integer getExitCode() { return exitCode; }
    public void setExitCode(Integer exitCode) { this.exitCode = exitCode; }
}
