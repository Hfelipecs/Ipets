# Etapa 1: compila o projeto com Maven + JDK 21
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -q -B -Dmaven.test.skip=true package

# Etapa 2: imagem final, só com o JRE e sem rodar como root
FROM eclipse-temurin:21-jre
RUN useradd --system --uid 1001 ifpets \
 && mkdir -p /data/uploads \
 && chown ifpets /data/uploads
USER ifpets
WORKDIR /app
COPY --from=build /app/target/ifpets-*.jar app.jar
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75" \
    UPLOAD_DIR=/data/uploads \
    TZ=America/Bahia
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
