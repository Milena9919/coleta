# Matriz de Roteamento (Evento x Consumidor)

| Evento | Operacao | Comunicacao | Triagem | Auditoria | Indicadores |
| :--- | :---: | :---: | :---: | :---: | :---: |
| `coleta.concluida` | SIM | SIM | nao | SIM | SIM (1 instancia) |
| `coleta.cancelada` | nao | SIM | nao | SIM | nao |
| `triagem.aprovada` | nao | nao | SIM | SIM | nao |
| `triagem.reprovada` | nao | SIM | SIM | SIM | nao |
