package br.edu.coleta.produtor;

import br.edu.coleta.common.contrato.Evento;
import br.edu.coleta.common.mensageria.TopologiaRabbit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Publica eventos no RabbitMQ.
 *
 *  - exchange    = coleta.events
 *  - routing key = tipo do evento (ex.: "coleta.concluida")
 *
 * A exchange TOPIC compara a routing key com os bindings e copia a mensagem
 * para cada fila interessada. O produtor NÃO sabe quem são os consumidores.
 */
@Service
public class PublicadorEventos {

    private static final Logger log = LoggerFactory.getLogger(PublicadorEventos.class);

    private final RabbitTemplate rabbitTemplate;

    /** Guarda os eventos publicados (em memória) para permitir republicar o MESMO evento. */
    private final Map<String, Evento> publicados = new ConcurrentHashMap<>();

    public PublicadorEventos(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
        // Se nenhuma fila tiver binding para a routing key, o broker devolve a mensagem (mandatory=true).
        this.rabbitTemplate.setReturnsCallback(retorno -> log.warn(
                "Evento NÃO roteado para nenhuma fila! routingKey={} motivo={}",
                retorno.getRoutingKey(), retorno.getReplyText()));
    }

    public Evento publicar(Evento evento) {
        // invoke + waitForConfirmsOrDie: só retornamos depois que o RabbitMQ CONFIRMOU (publisher confirm)
        // que recebeu e guardou a mensagem. Se ele não confirmar, lança exceção e a API responde erro.
        rabbitTemplate.invoke(operacoes -> {
            operacoes.convertAndSend(TopologiaRabbit.EXCHANGE, evento.tipo(), evento);
            operacoes.waitForConfirmsOrDie(5_000);
            return null;
        });
        publicados.put(evento.eventId(), evento);
        log.info("PUBLICADO tipo={} eventId={} dados={}", evento.tipo(), evento.eventId(), evento.dados());
        return evento;
    }

    /** Publica de novo o mesmo evento (MESMO eventId) - usado no teste de duplicidade. */
    public Evento republicar(String eventId) {
        Evento original = publicados.get(eventId);
        if (original == null) {
            throw new IllegalArgumentException("Evento não encontrado no produtor: " + eventId);
        }
        log.info("REPUBLICANDO (duplicidade intencional) eventId={}", eventId);
        return publicar(original);
    }

    public List<Evento> listar() {
        return new ArrayList<>(publicados.values());
    }
}
