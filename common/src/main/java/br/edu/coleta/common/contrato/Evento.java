package br.edu.coleta.common.contrato;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * CONTRATO DO EVENTO (o JSON que trafega no RabbitMQ).
 *
 * Exemplo:
 * {
 *   "eventId":    "6f1c...-uuid",          <- identificador ÚNICO (usado na idempotência)
 *   "tipo":       "coleta.concluida",      <- também é a ROUTING KEY
 *   "ocorridoEm": "2026-11-15T13:00:00Z",  <- momento em que o fato aconteceu
 *   "dados":      { "coletaId": "COL-1234", "regiao": "Sul", "pesoKg": 320.5, ... }
 * }
 *
 * "dados" é um mapa flexível: cada tipo de evento leva os campos que seus consumidores precisam.
 * Assim, um tipo novo de evento não exige mudar esta classe.
 */
public record Evento(String eventId, String tipo, Instant ocorridoEm, Map<String, Object> dados) {

    /** Cria um evento novo com ID aleatório e horário atual. */
    public static Evento novo(String tipo, Map<String, Object> dados) {
        return new Evento(UUID.randomUUID().toString(), tipo, Instant.now(), dados);
    }

    /** Lê um campo de "dados" como texto (ou null). */
    public String texto(String campo) {
        Object valor = dados == null ? null : dados.get(campo);
        return valor == null ? null : valor.toString();
    }

    /** Lê um campo de "dados" como número (ou null). */
    public BigDecimal numero(String campo) {
        String valor = texto(campo);
        return valor == null ? null : new BigDecimal(valor);
    }
}
