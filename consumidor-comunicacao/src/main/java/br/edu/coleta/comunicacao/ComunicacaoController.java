package br.edu.coleta.comunicacao;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** Consulta do efeito: avisos registrados. */
@RestController
public class ComunicacaoController {

    private final JdbcTemplate jdbc;

    public ComunicacaoController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/comunicacao/avisos")
    public List<Map<String, Object>> avisos() {
        return jdbc.queryForList("SELECT * FROM comunicacao_avisos ORDER BY id DESC");
    }
}
