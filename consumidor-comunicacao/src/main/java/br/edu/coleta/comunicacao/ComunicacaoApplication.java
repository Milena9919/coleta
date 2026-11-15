package br.edu.coleta.comunicacao;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Consumidor 2 - Comunicação municipal. Fila: coleta.comunicacao (bindings: coleta.concluida, coleta.cancelada, triagem.reprovada). */
@SpringBootApplication(scanBasePackages = "br.edu.coleta")
public class ComunicacaoApplication {
    public static void main(String[] args) {
        SpringApplication.run(ComunicacaoApplication.class, args);
    }
}
