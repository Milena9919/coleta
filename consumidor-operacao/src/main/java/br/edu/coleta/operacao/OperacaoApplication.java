package br.edu.coleta.operacao;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Consumidor 1 - Operação de coleta. Fila: coleta.operacao (binding: coleta.concluida). */
@SpringBootApplication(scanBasePackages = "br.edu.coleta")
public class OperacaoApplication {
    public static void main(String[] args) {
        SpringApplication.run(OperacaoApplication.class, args);
    }
}
