
FROM maven:3-eclipse-temurin-26 AS build
WORKDIR /src
COPY pom.xml .
COPY src src
RUN mvn -B -q -DskipTests package

FROM eclipse-temurin:26-jre
COPY --from=public.ecr.aws/awsguru/aws-lambda-adapter:0.9.0 /lambda-adapter /opt/extensions/lambda-adapter
ENV AWS_LWA_PORT=8080 AWS_LWA_READINESS_CHECK_PATH=/health PORT=8080
COPY --from=build /src/target/secret-santa-backend-1.0.0.jar /app/app.jar
ENTRYPOINT ["java","-XX:+UseSerialGC","-XX:TieredStopAtLevel=1","-jar","/app/app.jar"]
