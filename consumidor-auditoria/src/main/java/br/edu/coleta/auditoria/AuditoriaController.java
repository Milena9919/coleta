package br.edu.coleta.auditoria;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Consulta do histórico. Todos os filtros são opcionais e combináveis:
 *   GET /auditoria/eventos?eventId=...
 *   GET /auditoria/eventos?tipo=coleta.concluida
 *   GET /auditoria/eventos?de=2026-11-15T00:00:00Z&ate=2026-11-16T00:00:00Z
 */
@RestController
public class AuditoriaController {

    private final JdbcTemplate jdbc;

    public AuditoriaController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/auditoria/eventos")
    public List<Map<String, Object>> eventos(@RequestParam(required = false) String eventId,
                                             @RequestParam(required = false) String tipo,
                                             @RequestParam(required = false) Instant de,
                                             @RequestParam(required = false) Instant ate) {
        StringBuilder sql = new StringBuilder(
                "SELECT event_id, tipo, ocorrido_em, recebido_em, payload::text AS payload FROM auditoria_eventos WHERE 1=1");
        List<Object> parametros = new ArrayList<>();
        if (eventId != null) { sql.append(" AND event_id = ?");     parametros.add(eventId); }
        if (tipo != null)    { sql.append(" AND tipo = ?");         parametros.add(tipo); }
        if (de != null)      { sql.append(" AND ocorrido_em >= ?"); parametros.add(Timestamp.from(de)); }
        if (ate != null)     { sql.append(" AND ocorrido_em <= ?"); parametros.add(Timestamp.from(ate)); }
        sql.append(" ORDER BY ocorrido_em DESC");
        return jdbc.queryForList(sql.toString(), parametros.toArray());
    }
}
