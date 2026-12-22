FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace

COPY gradlew .
COPY gradle/wrapper/ gradle/wrapper/
COPY lab7/src/main/ lab7/src/main/
COPY lab9/src/main/ lab9/src/main/
COPY lab10/ lab10/

RUN sed -i 's/\r$//' gradlew && bash gradlew -p lab10 shadowJar --no-daemon

FROM eclipse-temurin:21-jre
WORKDIR /app

COPY --from=build /workspace/lab10/build/libs/task-api.jar /app/task-api.jar

USER 10001
ENV HTTP_HOST=0.0.0.0
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/task-api.jar"]