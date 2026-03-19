package com.spiderblack.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.function.Consumer;

/**
 * SpiderBlack — Serviço de Cálculo de Hash (MD5 / SHA-256)
 */
public class HashService {

    private static final Logger log = LoggerFactory.getLogger(HashService.class);
    private static final int BUFFER_SIZE = 8192;

    public record HashResult(String md5, String sha256) {}

    /**
     * Calcula MD5 e SHA-256 de um arquivo simultaneamente.
     * @param file     Arquivo a ser analisado
     * @param progress Callback com progresso 0.0–1.0 (pode ser null)
     */
    public HashResult calculate(File file, Consumer<Double> progress) throws IOException {
        try {
            MessageDigest md5    = MessageDigest.getInstance("MD5");
            MessageDigest sha256 = MessageDigest.getInstance("SHA-256");

            long totalBytes = file.length();
            long readBytes  = 0;
            byte[] buffer   = new byte[BUFFER_SIZE];

            try (FileInputStream fis = new FileInputStream(file)) {
                int bytesRead;
                while ((bytesRead = fis.read(buffer)) != -1) {
                    md5.update(buffer, 0, bytesRead);
                    sha256.update(buffer, 0, bytesRead);
                    readBytes += bytesRead;
                    if (progress != null && totalBytes > 0) {
                        progress.accept((double) readBytes / totalBytes);
                    }
                }
            }

            HexFormat hex = HexFormat.of();
            return new HashResult(
                hex.formatHex(md5.digest()),
                hex.formatHex(sha256.digest())
            );
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Algoritmo de hash não disponível", e);
        }
    }

    /**
     * Versão simplificada sem callback de progresso.
     */
    public HashResult calculate(File file) throws IOException {
        return calculate(file, null);
    }

    /**
     * Verifica se um hash MD5 confere com um arquivo.
     */
    public boolean verifyMd5(File file, String expectedMd5) {
        try {
            HashResult result = calculate(file);
            return result.md5().equalsIgnoreCase(expectedMd5);
        } catch (IOException e) {
            log.error("Erro ao verificar MD5", e);
            return false;
        }
    }
}
