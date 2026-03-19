package com.spiderblack.model;

import java.time.LocalDateTime;

/**
 * SpiderBlack — Modelo de Caso de Investigação
 */
public class Case {

    public enum Status {
        ABERTO, EM_ANDAMENTO, CONCLUIDO, ARQUIVADO;

        @Override
        public String toString() {
            return switch (this) {
                case ABERTO        -> "Aberto";
                case EM_ANDAMENTO  -> "Em Andamento";
                case CONCLUIDO     -> "Concluído";
                case ARQUIVADO     -> "Arquivado";
            };
        }

        public static Status fromString(String s) {
            return switch (s.toUpperCase()) {
                case "ABERTO"       -> ABERTO;
                case "EM_ANDAMENTO" -> EM_ANDAMENTO;
                case "CONCLUIDO"    -> CONCLUIDO;
                case "ARQUIVADO"    -> ARQUIVADO;
                default             -> ABERTO;
            };
        }
    }

    private int           id;
    private String        number;
    private String        name;
    private String        description;
    private Status        status;
    private String        responsible;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String        ipedOutputPath;
    private String        notes;

    public Case() {}

    public Case(String number, String name, String description, String responsible) {
        this.number      = number;
        this.name        = name;
        this.description = description;
        this.responsible = responsible;
        this.status      = Status.ABERTO;
        this.createdAt   = LocalDateTime.now();
        this.updatedAt   = LocalDateTime.now();
    }

    // ── Getters & Setters ──────────────────────────────────────────────────────
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getNumber() { return number; }
    public void setNumber(String number) { this.number = number; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    public String getResponsible() { return responsible; }
    public void setResponsible(String responsible) { this.responsible = responsible; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public String getIpedOutputPath() { return ipedOutputPath; }
    public void setIpedOutputPath(String ipedOutputPath) { this.ipedOutputPath = ipedOutputPath; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    @Override
    public String toString() {
        return "[" + number + "] " + name;
    }
}
