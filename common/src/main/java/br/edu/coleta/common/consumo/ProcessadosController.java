package br.edu.coleta.common.consumo;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Endpoint comum a todos os consumidores: "este consumidor processou o evento X?"
 * Usado pelos scripts da demonstração para montar a tabela evento x consumidor.
 */
@RestController
public class ProcessadosController {

    private final JdbcTemplate jdbc;
    private final String consumidor;
    private final String instancia;

    public ProcessadosController(JdbcTemplate jdbc,
                                 @Value("${app.consumidor}") String consumidor,
                                 @Value("${app.instancia:unica}") String instancia) {
        this.jdbc = jdbc;
        this.consumidor = consumidor;
        this.instancia = instancia;
    }

    @GetMapping("/processados/{eventId}")
    public Map<String, Object> processado(@PathVariable String eventId) {
        List<Map<String, Object>> linhas = jdbc.queryForList(
                "SELECT instancia, processado_em FROM eventos_processados WHERE consumidor = ? AND event_id = ?",
                consumidor, eventId);
        Map<String, Object> resposta = new LinkedHashMap<>();
        resposta.put("consumidor", consumidor);
        resposta.put("instanciaRespondendo", instancia);
        resposta.put("eventId", eventId);
        resposta.put("processado", !linhas.isEmpty());
        if (!linhas.isEmpty()) {
            resposta.put("processadoPor", linhas.get(0).get("instancia"));
            resposta.put("processadoEm", linhas.get(0).get("processado_em"));
        }
        return resposta;
    }
}
