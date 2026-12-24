# Etapa 1: compila o projeto com Maven e gera o .jar da API.
FROM eclipse-temurin:17-jdk AS build
WORKDIR /app
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
COPY src/ src/
RUN ./mvnw -q package -DskipTests

# Etapa 2: imagem final, só com o Java para rodar e o .jar.
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
# Roda sem privilégios de root: se a API for comprometida, o estrago fica contido.
RUN addgroup -S app && adduser -S app -G app
COPY --from=build --chown=app:app /app/target/demo-0.0.1-SNAPSHOT.jar app.jar
USER app
# Limita a memória da JVM para caber nos 512 MB do plano free do Render.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
