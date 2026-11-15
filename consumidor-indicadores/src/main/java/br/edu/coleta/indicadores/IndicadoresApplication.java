package br.edu.coleta.indicadores;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Consumidor 5 - Indicadores ambientais. Fila: coleta.indicadores (binding: coleta.concluida). Rode 2 instâncias. */
@SpringBootApplication(scanBasePackages = "br.edu.coleta")
public class IndicadoresApplication {
    public static void main(String[] args) {
        SpringApplication.run(IndicadoresApplication.class, args);
    }
}
