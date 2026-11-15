package br.edu.coleta.indicadores;

import br.edu.coleta.common.consumo.Idempotencia;
import br.edu.coleta.common.contrato.Evento;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * EFEITO: acumula o peso das coletas concluídas por região.
 *
 * Este é o efeito do TESTE DE DUPLICIDADE: o peso deve ser somado UMA única vez,
 * mesmo que o mesmo evento seja publicado de novo - e mesmo que a cópia repetida
 * caia na OUTRA instância. Quem garante isso é a Idempotencia + a transação:
 *   - a marcação (consumidor, eventId) e a soma do peso são commitadas juntas;
 *   - a chave primária no banco impede a segunda marcação, então a segunda soma não acontece.
 */
@Service
public class IndicadoresServico {

    private static final Logger log = LoggerFactory.getLogger(IndicadoresServico.class);

    private final JdbcTemplate jdbc;
    private final Idempotencia idempotencia;

    public IndicadoresServico(JdbcTemplate jdbc, Idempotencia idempotencia) {
        this.jdbc = jdbc;
        this.idempotencia = idempotencia;
    }

    @Transactional
    public void processar(Evento evento) {
        String instancia = idempotencia.instancia();
        if (!idempotencia.registrarPrimeiraVez(evento.eventId())) {
            log.warn("[{}] DUPLICADO ignorado eventId={} - peso NÃO somado de novo", instancia, evento.eventId());
            return;
        }
        // Soma atômica no banco (upsert): cria a região na 1ª vez, depois só acumula.
        jdbc.update("""
                INSERT INTO indicadores_peso_regiao (regiao, peso_total_kg, quantidade_coletas)
                VALUES (?, ?, 1)
                ON CONFLICT (regiao) DO UPDATE SET
                    peso_total_kg      = indicadores_peso_regiao.peso_total_kg + EXCLUDED.peso_total_kg,
                    quantidade_coletas = indicadores_peso_regiao.quantidade_coletas + 1,
                    atualizado_em      = now()
                """, evento.texto("regiao"), evento.numero("pesoKg"));
        log.info("[{}] +{} kg na região {} (eventId={})",
                instancia, evento.numero("pesoKg"), evento.texto("regiao"), evento.eventId());
    }
}
