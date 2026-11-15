# ETAPA 5 - Duplicidade: republica o MESMO evento (mesmo eventId) e prova que o peso foi somado uma vez só.
param([int]$Vezes = 3)
. "$PSScriptRoot\_comum.ps1"
Push-Location "$PSScriptRoot\.."
try {
    Titulo 'ETAPA 5 - Teste de duplicidade'
    Mostrar-Regioes
    Pausa "Publicar uma coleta concluida de 100 kg na regiao 'Sul'?"
    $evento = Publicar 'coleta-concluida' @{ regiao = 'Sul'; pesoKg = 100 }
    Aguardar
    Mostrar-Regioes
    Write-Host 'Sul aumentou 100 kg e 1 coleta.' -ForegroundColor Magenta

    Pausa "Republicar o MESMO evento $Vezes vezes (eventId=$($evento.eventId))?"
    for ($i = 0; $i -lt $Vezes; $i++) { Republicar $evento.eventId | Out-Null }
    Aguardar 3
    Mostrar-Regioes
    Write-Host 'O total de Sul NAO mudou: o peso foi contabilizado uma unica vez.' -ForegroundColor Green

    Write-Host "`nLogs das instancias de Indicadores (as copias repetidas foram recebidas, confirmadas e ignoradas):" -ForegroundColor Magenta
    Compose logs --tail 200 indicadores-1 indicadores-2 | Select-String $evento.eventId | ForEach-Object { $_.Line } | Out-Host
}
finally { Pop-Location }
