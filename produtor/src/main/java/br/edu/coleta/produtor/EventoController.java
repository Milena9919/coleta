package br.edu.coleta.produtor;

import br.edu.coleta.common.contrato.Evento;
import br.edu.coleta.common.contrato.TiposEvento;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Endpoints para disparar os eventos (dados fictícios).
 * Opcional: mande um JSON no corpo para sobrescrever campos, ex.: {"regiao":"Sul","pesoKg":100}
 */
@RestController
@RequestMapping("/eventos")
public class EventoController {

    private final PublicadorEventos publicador;
    private final DadosFicticios ficticios;

    public EventoController(PublicadorEventos publicador, DadosFicticios ficticios) {
        this.publicador = publicador;
        this.ficticios = ficticios;
    }

    // ---------- os 4 eventos obrigatórios ----------

    @PostMapping("/coleta-concluida")
    public Evento coletaConcluida(@RequestBody(required = false) Map<String, Object> extras) {
        return publicar(TiposEvento.COLETA_CONCLUIDA, ficticios.coletaConcluida(), extras);
    }

    @PostMapping("/coleta-cancelada")
    public Evento coletaCancelada(@RequestBody(required = false) Map<String, Object> extras) {
        return publicar(TiposEvento.COLETA_CANCELADA, ficticios.coletaCancelada(), extras);
    }

    @PostMapping("/triagem-aprovada")
    public Evento triagemAprovada(@RequestBody(required = false) Map<String, Object> extras) {
        return publicar(TiposEvento.TRIAGEM_APROVADA, ficticios.triagemAprovada(), extras);
    }

    @PostMapping("/triagem-reprovada")
    public Evento triagemReprovada(@RequestBody(required = false) Map<String, Object> extras) {
        return publicar(TiposEvento.TRIAGEM_REPROVADA, ficticios.triagemReprovada(), extras);
    }

    // ---------- apoio às demonstrações ----------

    /** Várias coletas concluídas distintas em sequência (demo de trabalho concorrente). */
    @PostMapping("/coletas-concluidas/lote")
    public List<Evento> lote(@RequestParam(defaultValue = "10") int quantidade) {
        List<Evento> eventos = new ArrayList<>();
        for (int i = 0; i < quantidade; i++) {
            eventos.add(publicar(TiposEvento.COLETA_CONCLUIDA, ficticios.coletaConcluida(), null));
        }
        return eventos;
    }

    /** Republica um evento já publicado com o MESMO eventId (demo de duplicidade). */
    @PostMapping("/{eventId}/republicar")
    public Evento republicar(@PathVariable String eventId) {
        return publicador.republicar(eventId);
    }

    /**
     * Publica um evento de tipo livre (para responder perguntas da banca), ex.:
     * {"tipo":"triagem.em-analise","dados":{"loteId":"LOTE-1"}}  -> Triagem + Auditoria recebem
     * {"tipo":"coleta.agendada","dados":{}}                       -> só Auditoria recebe
     */
    @SuppressWarnings("unchecked")
    @PostMapping("/personalizado")
    public Evento personalizado(@RequestBody Map<String, Object> corpo) {
        String tipo = (String) corpo.get("tipo");
        Map<String, Object> dados = (Map<String, Object>) corpo.getOrDefault("dados", new HashMap<>());
        return publicador.publicar(Evento.novo(tipo, new HashMap<>(dados)));
    }

    @GetMapping
    public List<Evento> listar() {
        return publicador.listar();
    }

    private Evento publicar(String tipo, Map<String, Object> dados, Map<String, Object> extras) {
        if (extras != null) {
            dados.putAll(extras);
        }
        return publicador.publicar(Evento.novo(tipo, dados));
    }
}
