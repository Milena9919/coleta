package br.edu.coleta.operacao;

import br.edu.coleta.common.consumo.Idempotencia;
import br.edu.coleta.common.contrato.Evento;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;

/** EFEITO: registra o encerramento da coleta com rota, ponto de recolhimento e peso. */
@Service
public class OperacaoServico {

    private static final Logger log = LoggerFactory.getLogger(OperacaoServico.class);

    private final JdbcTemplate jdbc;
    private final Idempotencia idempotencia;

    public OperacaoServico(JdbcTemplate jdbc, Idempotencia idempotencia) {
        this.jdbc = jdbc;
        this.idempotencia = idempotencia;
    }

    @Transactional
    public void processar(Evento evento) {
        if (!idempotencia.registrarPrimeiraVez(evento.eventId())) {
            log.warn("DUPLICADO ignorado eventId={}", evento.eventId());
            return;
        }
        jdbc.update("""
                INSERT INTO operacao_coletas_encerradas
                    (event_id, coleta_id, rota, ponto_recolhimento, regiao, peso_kg, encerrada_em)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """,
                evento.eventId(), evento.texto("coletaId"), evento.texto("rota"),
                evento.texto("pontoRecolhimento"), evento.texto("regiao"),
                evento.numero("pesoKg"), Timestamp.from(evento.ocorridoEm()));
        log.info("Coleta {} encerrada: rota={} ponto={} peso={}kg",
                evento.texto("coletaId"), evento.texto("rota"),
                evento.texto("pontoRecolhimento"), evento.numero("pesoKg"));
    }
}
