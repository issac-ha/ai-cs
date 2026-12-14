FROM maven:3.9.16-eclipse-temurin-17 AS build
WORKDIR /app

COPY deploy/maven-settings.xml /root/.m2/settings.xml
COPY pom.xml ./
COPY aics-common/pom.xml aics-common/
COPY aics-user/pom.xml aics-user/
COPY aics-enterprise/pom.xml aics-enterprise/
COPY aics-kb/pom.xml aics-kb/
COPY aics-chat/pom.xml aics-chat/
COPY aics-ticket/pom.xml aics-ticket/
COPY aics-admin/pom.xml aics-admin/
COPY aics-gateway/pom.xml aics-gateway/
RUN mvn -q -DskipTests dependency:go-offline

COPY . .
RUN mvn -DskipTests package

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/aics-gateway/target/aics-gateway-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
