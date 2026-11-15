package br.edu.coleta.comunicacao;

import br.edu.coleta.common.consumo.Idempotencia;
import br.edu.coleta.common.contrato.Evento;
import br.edu.coleta.common.contrato.TiposEvento;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * EFEITO: registra avisos de conclusão, cancelamento ou reprovação na triagem.
 * O envio real (SMS, app da prefeitura) é SIMULADO: gravamos o aviso no banco e no log.
 */
@Service
public class ComunicacaoServico {

    private static final Logger log = LoggerFactory.getLogger(ComunicacaoServico.class);

    private final JdbcTemplate jdbc;
    private final Idempotencia idempotencia;

    public ComunicacaoServico(JdbcTemplate jdbc, Idempotencia idempotencia) {
        this.jdbc = jdbc;
        this.idempotencia = idempotencia;
    }

    @Transactional
    public void processar(Evento evento) {
        if (!idempotencia.registrarPrimeiraVez(evento.eventId())) {
            log.warn("DUPLICADO ignorado eventId={}", evento.eventId());
            return;
        }
        String mensagem = montarMensagem(evento);
        jdbc.update("INSERT INTO comunicacao_avisos (event_id, tipo, mensagem) VALUES (?, ?, ?)",
                evento.eventId(), evento.tipo(), mensagem);
        log.info("[SIMULAÇÃO] Aviso enviado à população: {}", mensagem);
    }

    private String montarMensagem(Evento e) {
        return switch (e.tipo()) {
            case TiposEvento.COLETA_CONCLUIDA -> "Coleta " + e.texto("coletaId") + " concluída na região "
                    + e.texto("regiao") + " (rota " + e.texto("rota") + "). Obrigado por separar seus recicláveis!";
            case TiposEvento.COLETA_CANCELADA -> "Coleta " + e.texto("coletaId") + " da rota " + e.texto("rota")
                    + " (região " + e.texto("regiao") + ") foi cancelada. Motivo: " + e.texto("motivo");
            case TiposEvento.TRIAGEM_REPROVADA -> "Lote " + e.texto("loteId") + " reprovado na triagem. Motivo: "
                    + e.texto("motivo");
            default -> "Aviso sobre o evento " + e.tipo();
        };
    }
}
