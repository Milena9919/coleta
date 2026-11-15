# Uma imagem com todos os .jar. Cada serviço do docker-compose roda um .jar diferente.
# Estágio 1: compila com Maven (ninguém precisa ter Java/Maven instalado na máquina).
FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /src
COPY . .
RUN --mount=type=cache,target=/root/.m2 mvn -q -DskipTests package

# Estágio 2: só o Java runtime + os jars.
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /src/produtor/target/produtor.jar .
COPY --from=build /src/consumidor-operacao/target/consumidor-operacao.jar .
COPY --from=build /src/consumidor-comunicacao/target/consumidor-comunicacao.jar .
COPY --from=build /src/consumidor-triagem/target/consumidor-triagem.jar .
COPY --from=build /src/consumidor-auditoria/target/consumidor-auditoria.jar .
COPY --from=build /src/consumidor-indicadores/target/consumidor-indicadores.jar .
