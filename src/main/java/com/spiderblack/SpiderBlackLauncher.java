package com.spiderblack;

/**
 * Launcher separado necessário para executar JavaFX a partir de um Fat JAR.
 * Sem esta classe, o classloader não encontra o módulo JavaFX corretamente.
 */
public class SpiderBlackLauncher {
    public static void main(String[] args) {
        SpiderBlackApp.main(args);
    }
}
