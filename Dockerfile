FROM eclipse-temurin:21-jdk AS build

WORKDIR /app
COPY . .

# Maven Wrapper must be executable in the Linux build environment.
RUN chmod +x ./mvnw \
    && ./mvnw -B -DskipTests package

FROM eclipse-temurin:21-jre

WORKDIR /app
COPY --from=build /app/target/*.jar app.jar

EXPOSE 10000

ENTRYPOINT ["sh", "-c", "exec java -XX:MaxRAMPercentage=${JAVA_MAX_RAM_PERCENTAGE:-70.0} -Dspring.profiles.active=${SPRING_PROFILES_ACTIVE:-prod} -Dserver.address=0.0.0.0 -Dserver.port=${PORT:-10000} -jar /app/app.jar"]
