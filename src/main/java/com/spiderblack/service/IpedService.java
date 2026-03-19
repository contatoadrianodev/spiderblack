package com.spiderblack.service;

import com.spiderblack.dao.IpedJobDAO;
import com.spiderblack.model.IpedJob;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * SpiderBlack — Serviço de Integração com o IPED
 *
 * Lança o IPED via linha de comando usando ProcessBuilder,
 * captura o log em tempo real e persiste no banco.
 */
public class IpedService {

    private static final Logger log = LoggerFactory.getLogger(IpedService.class);
    private final IpedJobDAO    jobDAO     = new IpedJobDAO();
    private final ExecutorService executor = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "iped-worker");
        t.setDaemon(true);
        return t;
    });

    /**
     * Executa o IPED de forma assíncrona.
     *
     * @param job       Job configurado (sem id ainda)
     * @param onLog     Callback chamado a cada linha de log
     * @param onFinish  Callback chamado ao terminar (true = sucesso)
     * @return o IpedJob salvo com id
     */
    public IpedJob execute(IpedJob job, Consumer<String> onLog, Consumer<Boolean> onFinish) {
        // Cria o diretório de saída se não existir
        try {
            Files.createDirectories(Paths.get(job.getOutputPath()));
        } catch (IOException e) {
            log.warn("Não foi possível criar diretório de saída: {}", job.getOutputPath());
        }

        // Persiste o job
        jobDAO.save(job);

        executor.submit(() -> {
            jobDAO.updateStatus(job.getId(), IpedJob.Status.EXECUTANDO, "=== Iniciando IPED ===\n", null);
            job.setStatus(IpedJob.Status.EXECUTANDO);

            List<String> cmd = buildCommand(job);
            log.info("Executando IPED: {}", String.join(" ", cmd));

            try {
                ProcessBuilder pb = new ProcessBuilder(cmd);
                pb.redirectErrorStream(true);
                pb.environment().put("JAVA_TOOL_OPTIONS", "");

                Process process = pb.start();
                StringBuilder fullLog = new StringBuilder();

                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(process.getInputStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        String logLine = line + "\n";
                        fullLog.append(logLine);
                        if (onLog != null) onLog.accept(logLine);
                        // Persiste o log a cada 50 linhas
                        if (fullLog.length() % 50 == 0) {
                            jobDAO.updateStatus(job.getId(), IpedJob.Status.EXECUTANDO, logLine, null);
                        }
                    }
                }

                int exitCode = process.waitFor();
                boolean success = exitCode == 0;

                IpedJob.Status finalStatus = success ? IpedJob.Status.CONCLUIDO : IpedJob.Status.ERRO;
                String summary = "\n=== IPED finalizado. Código de saída: " + exitCode + " ===\n";
                jobDAO.updateStatus(job.getId(), finalStatus, summary, exitCode);
                job.setStatus(finalStatus);
                job.setExitCode(exitCode);

                if (onLog != null) onLog.accept(summary);
                if (onFinish != null) onFinish.accept(success);

                log.info("IPED concluído com código: {}", exitCode);

            } catch (IOException | InterruptedException e) {
                String errMsg = "ERRO ao executar IPED: " + e.getMessage() + "\n";
                jobDAO.updateStatus(job.getId(), IpedJob.Status.ERRO, errMsg, -1);
                if (onLog != null) onLog.accept(errMsg);
                if (onFinish != null) onFinish.accept(false);
                log.error("Erro ao executar IPED", e);
            }
        });

        return job;
    }

    /**
     * Verifica se um arquivo JAR do IPED é válido.
     */
    public boolean validateIpedJar(String jarPath) {
        File jar = new File(jarPath);
        return jar.exists() && jar.isFile() && jarPath.endsWith(".jar");
    }

    /**
     * Retorna os resultados de uma execução do IPED lendo o diretório de saída.
     */
    public IpedResultSummary readResults(String outputPath) {
        IpedResultSummary summary = new IpedResultSummary();
        summary.setOutputPath(outputPath);

        File outputDir = new File(outputPath);
        if (!outputDir.exists() || !outputDir.isDirectory()) {
            summary.setValid(false);
            return summary;
        }

        summary.setValid(true);

        // Conta arquivos no diretório de saída
        try {
            long count = Files.walk(outputDir.toPath())
                .filter(Files::isRegularFile)
                .count();
            summary.setTotalFiles((int) count);
        } catch (IOException e) {
            log.warn("Erro ao contar arquivos no resultado IPED", e);
        }

        // Verifica se o índice existe
        File indexDir = new File(outputPath, "iped/index");
        summary.setHasIndex(indexDir.exists());

        // Verifica se há arquivo de relatório
        File reportHtml = new File(outputPath, "IPED-SearchApp.exe");
        if (!reportHtml.exists()) reportHtml = new File(outputPath, "IPED-SearchApp.jar");
        summary.setHasSearchApp(reportHtml.exists());

        // Lista subdiretórios (categorias)
        File ipedDir = new File(outputPath, "iped");
        if (ipedDir.exists()) {
            String[] subdirs = ipedDir.list((d, n) -> new File(d, n).isDirectory());
            if (subdirs != null) summary.setCategories(List.of(subdirs));
        }

        return summary;
    }

    private List<String> buildCommand(IpedJob job) {
        List<String> cmd = new ArrayList<>();
        cmd.add("java");
        cmd.add("-jar");
        cmd.add(job.getIpedJarPath());
        cmd.add("-d");
        cmd.add(job.getEvidencePath());
        cmd.add("-o");
        cmd.add(job.getOutputPath());
        if (job.getExtraArgs() != null && !job.getExtraArgs().isBlank()) {
            for (String arg : job.getExtraArgs().trim().split("\\s+")) {
                cmd.add(arg);
            }
        }
        return cmd;
    }

    // ── Inner DTO ──────────────────────────────────────────────────────────────
    public static class IpedResultSummary {
        private String       outputPath;
        private boolean      valid;
        private int          totalFiles;
        private boolean      hasIndex;
        private boolean      hasSearchApp;
        private List<String> categories = new ArrayList<>();

        public String getOutputPath() { return outputPath; }
        public void setOutputPath(String outputPath) { this.outputPath = outputPath; }

        public boolean isValid() { return valid; }
        public void setValid(boolean valid) { this.valid = valid; }

        public int getTotalFiles() { return totalFiles; }
        public void setTotalFiles(int totalFiles) { this.totalFiles = totalFiles; }

        public boolean isHasIndex() { return hasIndex; }
        public void setHasIndex(boolean hasIndex) { this.hasIndex = hasIndex; }

        public boolean isHasSearchApp() { return hasSearchApp; }
        public void setHasSearchApp(boolean hasSearchApp) { this.hasSearchApp = hasSearchApp; }

        public List<String> getCategories() { return categories; }
        public void setCategories(List<String> categories) { this.categories = categories; }
    }
}
