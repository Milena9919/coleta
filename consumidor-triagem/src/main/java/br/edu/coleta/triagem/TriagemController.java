package br.edu.coleta.triagem;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** Consulta do efeito: resultados de triagem (opcionalmente de um lote). */
@RestController
public class TriagemController {

    private final JdbcTemplate jdbc;

    public TriagemController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/triagem/lotes")
    public List<Map<String, Object>> lotes(@RequestParam(required = false) String loteId) {
        if (loteId != null) {
            return jdbc.queryForList("SELECT * FROM triagem_resultados WHERE lote_id = ? ORDER BY id DESC", loteId);
        }
        return jdbc.queryForList("SELECT * FROM triagem_resultados ORDER BY id DESC");
    }
}
