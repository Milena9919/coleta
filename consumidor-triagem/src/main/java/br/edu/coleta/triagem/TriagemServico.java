package br.edu.coleta.triagem;

import br.edu.coleta.common.consumo.Idempotencia;
import br.edu.coleta.common.contrato.Evento;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/**
 * EFEITO: registra o resultado da triagem por lote, com motivo quando houver reprovação.
 *
 * O resultado é derivado do próprio tipo: "triagem.aprovada" -> APROVADA.
 * Por isso um fato NOVO da família (ex.: "triagem.em-analise") também é registrado
 * (resultado EM-ANALISE) sem nenhuma mudança de código ou de configuração.
 */
@Service
public class TriagemServico {

    private static final Logger log = LoggerFactory.getLogger(TriagemServico.class);

    private final JdbcTemplate jdbc;
    private final Idempotencia idempotencia;

    public TriagemServico(JdbcTemplate jdbc, Idempotencia idempotencia) {
        this.jdbc = jdbc;
        this.idempotencia = idempotencia;
    }

    @Transactional
    public void processar(Evento evento) {
        if (!idempotencia.registrarPrimeiraVez(evento.eventId())) {
            log.warn("DUPLICADO ignorado eventId={}", evento.eventId());
            return;
        }
        String resultado = evento.tipo().substring(evento.tipo().indexOf('.') + 1).toUpperCase(Locale.ROOT);
        jdbc.update("""
                INSERT INTO triagem_resultados (event_id, lote_id, coleta_id, material, resultado, motivo)
                VALUES (?, ?, ?, ?, ?, ?)
                """,
                evento.eventId(), evento.texto("loteId"), evento.texto("coletaId"),
                evento.texto("material"), resultado, evento.texto("motivo"));
        log.info("Lote {} -> {}{}", evento.texto("loteId"), resultado,
                evento.texto("motivo") == null ? "" : " (motivo: " + evento.texto("motivo") + ")");
    }
}
