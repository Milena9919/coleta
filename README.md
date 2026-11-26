# Coleta Seletiva Municipal - Mensageria com RabbitMQ

## 1. Identificacao do Grupo
- **Disciplina:** Sistemas Distribuidos e Cloud Computing (Tema 10)
- **Integrantes:**
  - Gabriel Cordeiro
  - Jose Gabriel
  - Lais de Oliveira
  - Milena Romano
  - Thiago Machado

## 2. Descricao do Projeto
Solucao baseada em arquitetura orientada a eventos utilizando RabbitMQ para gerenciar os eventos da coleta seletiva municipal. Quando um fato ocorre (coleta concluida, cancelada ou lote triado), uma API produtora publica um evento JSON e cinco setores consumidores reagem de forma desacoplada, tolerante a falhas e escalavel.

## 3. Tecnologias Utilizadas
- **Broker de Mensageria:** RabbitMQ 3.13
- **Linguagem e Framework:** Java 17 + Spring Boot 3.3.5 (Spring AMQP e JdbcTemplate)
- **Banco de Dados:** PostgreSQL 16
- **Infraestrutura:** Docker e Docker Compose

## 4. Estrutura do Projeto
- `definitions.json`: Configuracoes exportadas do RabbitMQ (exchange, filas e bindings).
- `docs/`: Documentacao da arquitetura, contrato JSON, matriz de roteamento, decisoes tecnicas e roteiro de testes.
- `common/`: Codigo compartilhado (contrato do evento, topologia RabbitMQ e controle de idempotencia).
- `produtor/`: API REST produtora de eventos (porta 8080).
- `consumidor-operacao/`: Registra encerramento de coletas (porta 8081).
- `consumidor-comunicacao/`: Registra avisos a populacao (porta 8082).
- `consumidor-triagem/`: Registra resultados de triagem por lote (porta 8083).
- `consumidor-auditoria/`: Historico completo de todos os eventos (porta 8084).
- `consumidor-indicadores/`: Soma peso por regiao em 2 instancias concorrentes (portas 8085 e 8086).
- `demo/`: Scripts PowerShell automatizados para demonstracao dos testes.

## 5. Preparacao e Execucao do Ambiente
Certifique-se de ter o **Docker Desktop** em execucao. Na raiz do projeto, execute:
```bash
docker compose up -d --build
```
Aguarde cerca de 30 segundos ate os 9 containers iniciarem. O painel web do RabbitMQ estara disponivel em `http://localhost:15672` (usuario: `guest` / senha: `guest`).

## 6. Configuracao do RabbitMQ (`definitions.json`)
A topologia e criada automaticamente pelas aplicacoes via `TopologiaRabbit.java`. Caso deseje importar manualmente em uma instancia limpa do RabbitMQ:
1. Acesse `http://localhost:15672`.
2. Na aba **Overview**, role ate **Import definitions**.
3. Selecione o arquivo `definitions.json` da raiz deste repositorio e clique em **Upload broker definitions**.

## 7. Documentacao da Solucao
- [Diagrama da Arquitetura](docs/arquitetura.png)
- [Exemplo de Contrato JSON](docs/exemplo-evento.json)
- [Matriz Evento x Consumidor](docs/matriz-eventos-consumidores.md)
- [Decisoes de Roteamento e Comparacao de Exchanges](docs/decisoes-roteamento.md)
- [Roteiro Completo de Testes](docs/roteiro-testes.md)

## 8. Resumo dos Testes
Libere a execucao de scripts no terminal PowerShell com `Set-ExecutionPolicy -Scope Process Bypass` e execute na ordem:
1. `.\demo\1-contrato.ps1` (Publicacao e contrato JSON)
2. `.\demo\2-roteamento.ps1` (Validacao dos 4 eventos e bindings)
3. `.\demo\3-concorrencia.ps1` (Divisao de carga entre 2 instancias de Indicadores)
4. `.\demo\4-interrupcao.ps1` (Queda e recuperacao da Comunicacao com fila duravel)
5. `.\demo\5-duplicidade.ps1` (Republicacao de evento e garantia de idempotencia no banco)
