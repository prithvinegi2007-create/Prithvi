FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace/backend
COPY backend/pom.xml ./pom.xml
COPY backend/.mvn ./.mvn
COPY backend/mvnw ./mvnw
COPY backend/src ./src
COPY frontend ../frontend
RUN chmod +x mvnw && ./mvnw -B -DskipTests package

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S servicekart && adduser -S servicekart -G servicekart \
    && mkdir -p /app/uploads && chown -R servicekart:servicekart /app
COPY --from=build --chown=servicekart:servicekart /workspace/backend/target/*.jar /app/app.jar
USER servicekart
EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70"
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
