package br.edu.coleta.indicadores;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** Consultas do efeito. As 2 instâncias leem o mesmo banco, então respondem igual. */
@RestController
public class IndicadoresController {

    private final JdbcTemplate jdbc;

    public IndicadoresController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Peso acumulado por região. */
    @GetMapping("/indicadores/regioes")
    public List<Map<String, Object>> regioes() {
        return jdbc.queryForList("SELECT * FROM indicadores_peso_regiao ORDER BY regiao");
    }

    /** Qual instância processou cada evento (demo de trabalho concorrente). */
    @GetMapping("/indicadores/processamentos")
    public List<Map<String, Object>> processamentos() {
        return jdbc.queryForList("""
                SELECT event_id, instancia, processado_em
                FROM eventos_processados
                WHERE consumidor = 'indicadores'
                ORDER BY processado_em DESC
                """);
    }
}
