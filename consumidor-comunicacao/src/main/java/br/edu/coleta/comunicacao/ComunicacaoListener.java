package br.edu.coleta.comunicacao;

import br.edu.coleta.common.contrato.Evento;
import br.edu.coleta.common.mensageria.TopologiaRabbit;
import com.rabbitmq.client.Channel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Escuta a fila coleta.comunicacao.
 *
 * CONFIRMAÇÃO (ACK) MANUAL - o mesmo padrão em todos os consumidores:
 *   1. recebe a mensagem (o RabbitMQ a marca como "unacked", ainda não apaga);
 *   2. processa: grava no banco dentro de uma transação;
 *   3. SÓ SE deu certo -> basicAck  -> o RabbitMQ apaga a mensagem da fila;
 *      se deu erro     -> basicNack -> a mensagem vai para a DLQ (coleta.dlq).
 *   Se o processo morrer antes do ACK, o RabbitMQ reentrega a mensagem (por isso a idempotência).
 */
@Component
public class ComunicacaoListener {

    private static final Logger log = LoggerFactory.getLogger(ComunicacaoListener.class);

    private final ComunicacaoServico servico;

    public ComunicacaoListener(ComunicacaoServico servico) {
        this.servico = servico;
    }

    @RabbitListener(queues = TopologiaRabbit.FILA_COMUNICACAO)
    public void aoReceber(Evento evento, Channel canal,
                          @Header(AmqpHeaders.DELIVERY_TAG) long tag) throws IOException {
        log.info("RECEBIDO tipo={} eventId={}", evento.tipo(), evento.eventId());
        try {
            servico.processar(evento);      // transação já foi confirmada (commit) ao voltar daqui
            canal.basicAck(tag, false);     // agora sim, confirma o consumo
            log.info("ACK eventId={}", evento.eventId());
        } catch (Exception erro) {
            log.error("FALHA eventId={} -> NACK (vai para a DLQ)", evento.eventId(), erro);
            canal.basicNack(tag, false, false);
        }
    }
}
