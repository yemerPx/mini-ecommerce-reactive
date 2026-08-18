FROM quay.io/quarkus/ubi-quarkus-mandrel-builder-image:jdk-21 AS build
WORKDIR /build
COPY pom.xml .
COPY src src
RUN mvn package -Dnative -DskipTests

FROM quay.io/quarkus/quarkus-micro-image:2.0
WORKDIR /work
COPY --from=build /build/target/*-runner /work/application
EXPOSE 8083
RUN chmod 775 /work
ENTRYPOINT ["./application"]
