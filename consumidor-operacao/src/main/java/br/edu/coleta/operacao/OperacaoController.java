package br.edu.coleta.operacao;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** Consulta do efeito: coletas encerradas. */
@RestController
public class OperacaoController {

    private final JdbcTemplate jdbc;

    public OperacaoController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/operacao/coletas")
    public List<Map<String, Object>> coletas() {
        return jdbc.queryForList("SELECT * FROM operacao_coletas_encerradas ORDER BY registrado_em DESC");
    }
}
