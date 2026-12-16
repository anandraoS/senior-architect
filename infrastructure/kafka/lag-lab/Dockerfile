FROM apache/kafka:4.1.1 AS client
FROM eclipse-temurin:21-jdk
WORKDIR /app
COPY --from=client /opt/kafka/libs/ libs/
COPY LagLab.java .
RUN javac -cp 'libs/*' LagLab.java
USER 1000
ENTRYPOINT ["java","-Xmx256m","-cp",".:libs/*","LagLab"]
