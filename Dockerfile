# One container: Spring serves the API and the built React client.
# The client build is copied into the jar's static resources here, so the
# repository never holds a generated copy of it.

FROM node:22-alpine AS client
WORKDIR /client
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

FROM maven:3-eclipse-temurin-25 AS build
WORKDIR /app
COPY pom.xml ./
COPY .mvn .mvn
RUN mvn -B -q dependency:go-offline
COPY src src
COPY --from=client /client/dist src/main/resources/static
RUN mvn -B -q package -DskipTests
RUN java -Djarmode=tools -jar target/*.jar extract --destination target/extracted --application-filename app.jar

FROM eclipse-temurin:25-jre
RUN useradd --system --uid 10001 pvpwow
USER pvpwow
WORKDIR /app
COPY --from=build /app/target/extracted/lib ./lib
COPY --from=build /app/target/extracted/app.jar ./app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
