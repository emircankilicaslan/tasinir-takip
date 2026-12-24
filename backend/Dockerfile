FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src src
# Testler gerçek veritabanı ister; CI'da ayrı adımda koşar.
RUN mvn -B -q package -Dmaven.test.skip=true

FROM eclipse-temurin:21-jre
RUN useradd --system app
COPY --from=build /src/target/app.jar /app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app.jar"]
