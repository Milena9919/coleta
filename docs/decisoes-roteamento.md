# Decisoes de Roteamento e Escolha da Exchange

## Exchange Escolhida: `topic` (`coleta.events`)
Permite rotear mensagens comparando a routing key (`familia.fato`) com curingas:
- `*` (asterisco): substitui exatamente uma palavra.
- `#` (jogo da velha): substitui zero ou mais palavras.

## Comparacao com Alternativas

| Necessidade | Direct | Fanout | Topic (Escolhida) |
| :--- | :--- | :--- | :--- |
| **Selecao exata** (Operacao e Indicadores) | Funciona (nome exato) | Nao funciona (envia tudo) | Funciona (nome exato) |
| **Familia de eventos** (`triagem.*`) | Parcial (exige 1 binding por tipo) | Nao funciona | Funciona (aceita tipos novos) |
| **Recebimento total** (Auditoria `#`) | Parcial (exige binding para tudo) | Funciona naturalmente | Funciona (`#`) |
| **Tudo em uma unica exchange** | Nao | Nao | **Sim** |

## Casos Especiais
- **Evento novo na familia (`triagem.em-analise`):** Casa com `triagem.*` e `#`. Triagem e Auditoria recebem sem alterar codigo ou topologia.
- **Evento sem regra especifica (`coleta.agendada`):** Casa apenas com `#`, sendo registrado exclusivamente pela Auditoria.
