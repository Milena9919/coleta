package br.edu.coleta.produtor;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/** Gera dados fictícios para cada tipo de evento. */
@Component
public class DadosFicticios {

    private static final List<String> REGIOES = List.of("Norte", "Sul", "Leste", "Oeste", "Centro");
    private static final List<String> PONTOS = List.of(
            "Ecoponto Vila Nova", "PEV Praça Central", "Ecoponto Jardim América",
            "PEV Escola Municipal", "Ecoponto Parque das Árvores");
    private static final List<String> MATERIAIS = List.of("Papel", "Plástico", "Vidro", "Metal");
    private static final List<String> MOTIVOS_CANCELAMENTO = List.of(
            "Caminhão em manutenção", "Via bloqueada", "Chuva forte");
    private static final List<String> MOTIVOS_REPROVACAO = List.of(
            "Contaminação por resíduo orgânico", "Materiais misturados", "Umidade acima do limite");

    public Map<String, Object> coletaConcluida() {
        Map<String, Object> d = coletaBase();
        d.put("pontoRecolhimento", sortear(PONTOS));
        d.put("pesoKg", BigDecimal.valueOf(ThreadLocalRandom.current().nextDouble(50, 800))
                .setScale(1, RoundingMode.HALF_UP));
        return d;
    }

    public Map<String, Object> coletaCancelada() {
        Map<String, Object> d = coletaBase();
        d.put("motivo", sortear(MOTIVOS_CANCELAMENTO));
        return d;
    }

    public Map<String, Object> triagemAprovada() {
        return triagemBase();
    }

    public Map<String, Object> triagemReprovada() {
        Map<String, Object> d = triagemBase();
        d.put("motivo", sortear(MOTIVOS_REPROVACAO));
        return d;
    }

    private Map<String, Object> coletaBase() {
        Map<String, Object> d = new LinkedHashMap<>();
        d.put("coletaId", "COL-" + numero());
        d.put("rota", "R-" + String.format("%02d", ThreadLocalRandom.current().nextInt(1, 20)));
        d.put("regiao", sortear(REGIOES));
        return d;
    }

    private Map<String, Object> triagemBase() {
        Map<String, Object> d = new LinkedHashMap<>();
        d.put("loteId", "LOTE-" + numero());
        d.put("coletaId", "COL-" + numero());
        d.put("material", sortear(MATERIAIS));
        return d;
    }

    private static int numero() {
        return ThreadLocalRandom.current().nextInt(1000, 9999);
    }

    private static String sortear(List<String> lista) {
        return lista.get(ThreadLocalRandom.current().nextInt(lista.size()));
    }
}
