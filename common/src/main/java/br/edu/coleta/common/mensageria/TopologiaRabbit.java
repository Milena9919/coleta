package br.edu.coleta.common.mensageria;

import br.edu.coleta.common.contrato.TiposEvento;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * TOPOLOGIA DO RABBITMQ (exchange, filas e bindings) - fica num lugar só.
 *
 * Todas as aplicações (produtor e consumidores) carregam esta classe. Quem conectar primeiro
 * no RabbitMQ cria tudo; as outras apenas confirmam que já existe (declaração idempotente).
 * Por isso a configuração é reproduzível: basta subir qualquer aplicação.
 *
 *                     +--- coleta.concluida ------------------------> coleta.operacao
 *                     +--- coleta.concluida | coleta.cancelada
 *  coleta.events -----+    | triagem.reprovada ---------------------> coleta.comunicacao
 *  (TOPIC exchange)   +--- triagem.* ------------------------------> coleta.triagem
 *                     +--- # ---------------------------------------> coleta.auditoria
 *                     +--- coleta.concluida ------------------------> coleta.indicadores (2 instâncias)
 *
 *  Curingas do TOPIC:   *  = exatamente uma palavra      #  = zero ou mais palavras
 */
@Configuration
public class TopologiaRabbit {

    public static final String EXCHANGE = "coleta.events";

    public static final String FILA_OPERACAO    = "coleta.operacao";
    public static final String FILA_COMUNICACAO = "coleta.comunicacao";
    public static final String FILA_TRIAGEM     = "coleta.triagem";
    public static final String FILA_AUDITORIA   = "coleta.auditoria";
    public static final String FILA_INDICADORES = "coleta.indicadores";

    /** Mensagens que falharam no processamento (NACK) vão para cá, em vez de se perderem ou ficarem em loop. */
    public static final String DLX = "coleta.events.dlx";
    public static final String DLQ = "coleta.dlq";

    @Bean
    public Declarables topologia() {
        TopicExchange exchange = new TopicExchange(EXCHANGE, true, false); // durável, não se apaga sozinha
        FanoutExchange dlx = new FanoutExchange(DLX, true, false);
        Queue dlq = QueueBuilder.durable(DLQ).build();

        Queue operacao    = fila(FILA_OPERACAO);
        Queue comunicacao = fila(FILA_COMUNICACAO);
        Queue triagem     = fila(FILA_TRIAGEM);
        Queue auditoria   = fila(FILA_AUDITORIA);
        Queue indicadores = fila(FILA_INDICADORES);

        return new Declarables(
                exchange, dlx, dlq, BindingBuilder.bind(dlq).to(dlx),
                operacao, comunicacao, triagem, auditoria, indicadores,

                // 1. Operação: SOMENTE coleta concluída (seleção por evento)
                BindingBuilder.bind(operacao).to(exchange).with(TiposEvento.COLETA_CONCLUIDA),

                // 2. Comunicação: três eventos específicos -> três bindings na mesma fila
                BindingBuilder.bind(comunicacao).to(exchange).with(TiposEvento.COLETA_CONCLUIDA),
                BindingBuilder.bind(comunicacao).to(exchange).with(TiposEvento.COLETA_CANCELADA),
                BindingBuilder.bind(comunicacao).to(exchange).with(TiposEvento.TRIAGEM_REPROVADA),

                // 3. Triagem: a FAMÍLIA inteira (inclui fatos novos, ex.: triagem.em-analise)
                BindingBuilder.bind(triagem).to(exchange).with("triagem.*"),

                // 4. Auditoria: TUDO (recebimento abrangente)
                BindingBuilder.bind(auditoria).to(exchange).with("#"),

                // 5. Indicadores: SOMENTE coleta concluída. Uma fila só, com duas instâncias
                //    consumindo dela (competing consumers): cada mensagem vai para UMA instância.
                BindingBuilder.bind(indicadores).to(exchange).with(TiposEvento.COLETA_CONCLUIDA)
        );
    }

    /** Fila durável que manda as mensagens rejeitadas (NACK) para a DLX. */
    private static Queue fila(String nome) {
        return QueueBuilder.durable(nome)
                .deadLetterExchange(DLX)
                .build();
    }

    /** Converte o objeto Evento <-> JSON automaticamente ao publicar/consumir. */
    @Bean
    public MessageConverter conversorJson(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}
