# Imagem da API para a produção. Dois estágios: compila com Maven e roda só com o JRE.
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q -DskipTests package

FROM eclipse-temurin:25-jre
WORKDIR /app
RUN useradd --system --uid 10001 api \
    && mkdir arquivos && chown api arquivos
COPY --from=build /app/target/*.jar app.jar
USER api
ENV TZ=America/Sao_Paulo \
    ARTE_VIDROS_ARQUIVOS=/app/arquivos \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
