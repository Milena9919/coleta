# ETAPA 2 - Roteamento: para cada um dos 4 eventos, mostra a PREVISAO, publica e compara com o REAL.
. "$PSScriptRoot\_comum.ps1"

$eventos = @(
    @{ rota = 'coleta-concluida';  tipo = 'coleta.concluida'  },
    @{ rota = 'coleta-cancelada';  tipo = 'coleta.cancelada'  },
    @{ rota = 'triagem-aprovada';  tipo = 'triagem.aprovada'  },
    @{ rota = 'triagem-reprovada'; tipo = 'triagem.reprovada' }
)

foreach ($e in $eventos) {
    Titulo "ETAPA 2 - Evento: $($e.tipo)"
    Mostrar-Previsao $e.tipo
    Pausa "Publicar '$($e.tipo)'?"
    $evento = Publicar $e.rota
    Aguardar
    Mostrar-Quem-Processou $evento.eventId $e.tipo
    Pausa 'Proximo evento'
}

Titulo 'Efeitos registrados'
Write-Host 'Operacao (coletas encerradas):' -ForegroundColor Magenta
(Invoke-RestMethod 'http://localhost:8081/operacao/coletas') | Select-Object -First 3 coleta_id, rota, ponto_recolhimento, peso_kg | Format-Table | Out-Host
Write-Host 'Comunicacao (avisos):' -ForegroundColor Magenta
(Invoke-RestMethod 'http://localhost:8082/comunicacao/avisos') | Select-Object -First 3 tipo, mensagem | Format-Table -Wrap | Out-Host
Write-Host 'Triagem (resultados por lote):' -ForegroundColor Magenta
(Invoke-RestMethod 'http://localhost:8083/triagem/lotes') | Select-Object -First 3 lote_id, resultado, motivo | Format-Table | Out-Host
Mostrar-Regioes
