package br.edu.coleta.auditoria;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Consumidor 4 - Auditoria municipal. Fila: coleta.auditoria (binding: #  = todos os eventos). */
@SpringBootApplication(scanBasePackages = "br.edu.coleta")
public class AuditoriaApplication {
    public static void main(String[] args) {
        SpringApplication.run(AuditoriaApplication.class, args);
    }
}
