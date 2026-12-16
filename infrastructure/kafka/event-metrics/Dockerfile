FROM apache/kafka:4.1.1 AS client
FROM eclipse-temurin:21-jdk
WORKDIR /app
COPY --from=client /opt/kafka/libs/ libs/
COPY EventMetrics.java .
RUN javac -cp 'libs/*' EventMetrics.java
USER 1000
ENTRYPOINT ["java","-Xmx128m","-cp",".:libs/*","EventMetrics"]
