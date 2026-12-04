# Two stages: Maven builds the jar on a full JDK, and only the jar ships on a JRE.
#
# JDK 21 on purpose. On 23 and later javac stops running Lombok's annotation processor unless the
# compiler plugin lists it, and the build fails to compile.
FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN ./mvnw -B -q dependency:go-offline
COPY src src
RUN ./mvnw -B -q -DskipTests package && cp target/*.jar app.jar

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 10001 --home /app portfolio \
    && mkdir -p /app/data && chown portfolio /app/data
COPY --from=build /src/app.jar app.jar
USER portfolio

# The file-backed H2 database lives here. Mount a volume on it or every restart starts empty.
VOLUME /app/data
EXPOSE 8083

# Heap sized from the container's memory limit rather than the host's, so a mem_limit on the
# service is what actually bounds the JVM.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=65 -XX:+UseSerialGC -XX:+ExitOnOutOfMemoryError"
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
