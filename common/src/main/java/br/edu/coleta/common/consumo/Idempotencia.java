package br.edu.coleta.common.consumo;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * IDEMPOTÊNCIA: garante que o EFEITO de um evento aconteça uma única vez por consumidor,
 * mesmo que a mensagem chegue duas vezes (republicação com o mesmo eventId, ou reentrega
 * do RabbitMQ porque o consumidor caiu antes do ACK).
 *
 * Como funciona: a tabela eventos_processados tem chave primária (consumidor, event_id).
 *   - 1ª vez:   o INSERT grava 1 linha -> retorna true  -> o consumidor aplica o efeito.
 *   - repetido: o INSERT não grava nada (ON CONFLICT DO NOTHING) -> retorna false -> ignora.
 *
 * IMPORTANTE: deve ser chamado DENTRO da mesma transação do efeito (@Transactional no serviço).
 * Assim "marcar como processado" e "aplicar o efeito" acontecem juntos, ou nenhum dos dois.
 * Funciona inclusive entre as 2 instâncias de Indicadores, porque o banco é compartilhado.
 */
@Component
public class Idempotencia {

    private final JdbcTemplate jdbc;
    private final String consumidor;
    private final String instancia;

    public Idempotencia(JdbcTemplate jdbc,
                        @Value("${app.consumidor}") String consumidor,
                        @Value("${app.instancia:unica}") String instancia) {
        this.jdbc = jdbc;
        this.consumidor = consumidor;
        this.instancia = instancia;
    }

    /** @return true se é a primeira vez que este consumidor vê o evento. */
    public boolean registrarPrimeiraVez(String eventId) {
        int linhasInseridas = jdbc.update(
                "INSERT INTO eventos_processados (consumidor, event_id, instancia) VALUES (?, ?, ?) "
                        + "ON CONFLICT (consumidor, event_id) DO NOTHING",
                consumidor, eventId, instancia);
        return linhasInseridas == 1;
    }

    public String instancia() {
        return instancia;
    }
}
