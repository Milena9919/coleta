package br.edu.coleta.produtor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * API PRODUTORA. Recebe pedidos HTTP, cria o evento JSON e publica na exchange coleta.events.
 * Não tem banco de dados: ela só registra o fato e publica.
 */
@SpringBootApplication(scanBasePackages = {"br.edu.coleta.produtor", "br.edu.coleta.common.mensageria"})
public class ProdutorApplication {
    public static void main(String[] args) {
        SpringApplication.run(ProdutorApplication.class, args);
    }
}
