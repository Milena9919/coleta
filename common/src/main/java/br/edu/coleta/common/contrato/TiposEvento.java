package br.edu.coleta.common.contrato;

/**
 * Tipos de evento = routing keys.
 * Padrão:  <família>.<fato>
 *   família "coleta"  -> processo principal
 *   família "triagem" -> processo especializado
 */
public final class TiposEvento {
    public static final String COLETA_CONCLUIDA  = "coleta.concluida";
    public static final String COLETA_CANCELADA  = "coleta.cancelada";
    public static final String TRIAGEM_APROVADA  = "triagem.aprovada";
    public static final String TRIAGEM_REPROVADA = "triagem.reprovada";

    private TiposEvento() {}
}
