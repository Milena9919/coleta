package br.edu.coleta.auditoria;

import br.edu.coleta.common.consumo.Idempotencia;
import br.edu.coleta.common.contrato.Evento;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;

/** EFEITO: histórico de TODOS os eventos, consultável por identificador, tipo e horário. */
@Service
public class AuditoriaServico {

    private static final Logger log = LoggerFactory.getLogger(AuditoriaServico.class);

    private final JdbcTemplate jdbc;
    private final Idempotencia idempotencia;
    private final ObjectMapper json;

    public AuditoriaServico(JdbcTemplate jdbc, Idempotencia idempotencia, ObjectMapper json) {
        this.jdbc = jdbc;
        this.idempotencia = idempotencia;
        this.json = json;
    }

    @Transactional
    public void processar(Evento evento) throws JsonProcessingException {
        if (!idempotencia.registrarPrimeiraVez(evento.eventId())) {
            log.warn("DUPLICADO ignorado eventId={}", evento.eventId());
            return;
        }
        jdbc.update("""
                INSERT INTO auditoria_eventos (event_id, tipo, ocorrido_em, payload)
                VALUES (?, ?, ?, ?::jsonb)
                """,
                evento.eventId(), evento.tipo(), Timestamp.from(evento.ocorridoEm()),
                json.writeValueAsString(evento));
        log.info("Auditado tipo={} eventId={}", evento.tipo(), evento.eventId());
    }
}
