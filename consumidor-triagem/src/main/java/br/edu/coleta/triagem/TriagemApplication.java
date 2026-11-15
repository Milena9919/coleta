package br.edu.coleta.triagem;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Consumidor 3 - Central de triagem. Fila: coleta.triagem (binding: triagem.*). */
@SpringBootApplication(scanBasePackages = "br.edu.coleta")
public class TriagemApplication {
    public static void main(String[] args) {
        SpringApplication.run(TriagemApplication.class, args);
    }
}
