FROM eclipse-temurin:25-jdk AS build
WORKDIR /build
COPY . .
# The cache keeps the Maven dependencies between two builds
RUN --mount=type=cache,target=/root/.m2 ./mvnw package -Dmaven.test.skip=true

FROM eclipse-temurin:25-jre
COPY --from=build /build/target/*.jar app.jar
USER nobody
ENTRYPOINT ["java", "-jar", "app.jar"]
