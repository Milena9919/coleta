# ETAPA 3 - Trabalho concorrente: 2 instâncias de Indicadores dividindo a mesma fila.
param([int]$Quantidade = 10)
. "$PSScriptRoot\_comum.ps1"

Titulo 'ETAPA 3 - Duas instancias de Indicadores (competing consumers)'
Mostrar-Fila 'coleta.indicadores'
Write-Host '(consumidores conectados deve ser 2)'

Pausa "Publicar $Quantidade coletas concluidas distintas?"
$eventos = Invoke-RestMethod -Method Post -Uri "$PRODUTOR/eventos/coletas-concluidas/lote?quantidade=$Quantidade"
Write-Host "$($eventos.Count) eventos publicados." -ForegroundColor Green
Aguardar 3

Write-Host "`nQual instancia processou cada evento:" -ForegroundColor Magenta
$ids = $eventos.eventId
$proc = (Invoke-RestMethod 'http://localhost:8085/indicadores/processamentos') | Where-Object { $ids -contains $_.event_id }
$proc | Select-Object event_id, instancia | Format-Table -AutoSize | Out-Host
$proc | Group-Object instancia | Select-Object @{n='Instancia';e={$_.Name}}, @{n='Eventos';e={$_.Count}} | Format-Table -AutoSize | Out-Host
Write-Host "Total processado: $($proc.Count) de $($eventos.Count)  (cada evento em UMA instancia so)"

Write-Host "`nAs outras responsabilidades interessadas tambem receberam (ex.: ultimo evento):" -ForegroundColor Magenta
Mostrar-Quem-Processou $eventos[-1].eventId 'coleta.concluida'
Mostrar-Regioes
