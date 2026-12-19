# Author: Suraj Bhan Gaur

# Maven 3.8 on JDK 16 matches java.version in pom.xml
FROM maven:3.8-openjdk-16 AS build
WORKDIR /app

# copy the pom first so the dependency download is cached until the pom changes
COPY pom.xml .
RUN mvn -q -B dependency:go-offline

# packaging runs the tests, so a failing test fails the image build
COPY src ./src
RUN mvn -q -B package

# there is no JRE-only image for Java 16
FROM eclipse-temurin:16-jdk
WORKDIR /app
COPY --from=build /app/target/back-end-test-1.0-SNAPSHOT.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
