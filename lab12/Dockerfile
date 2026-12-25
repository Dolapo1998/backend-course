FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace

COPY gradlew .
COPY gradle/wrapper/ gradle/wrapper/
COPY lab7/src/main/ lab7/src/main/
COPY lab9/src/main/ lab9/src/main/
COPY lab10/ lab10/
COPY lab12/ lab12/

RUN sed -i 's/\r$//' gradlew && bash gradlew -p lab12 shadowJar --no-daemon

FROM eclipse-temurin:21-jre
WORKDIR /app

COPY --from=build /workspace/lab12/build/libs/task-api.jar /app/task-api.jar

USER 10001
ENV HTTP_HOST=0.0.0.0
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/task-api.jar"]