# SPDX-FileCopyrightText: 2026 CodeAIForge
# SPDX-License-Identifier: MIT
#
# One image recipe for every lab service: docker compose passes the Maven module as MODULE.
# The build runs inside Docker, so `docker compose up --build` needs nothing but Docker on the host.
FROM eclipse-temurin:25-jdk AS build
WORKDIR /src
COPY . .
ARG MODULE
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -q -pl "$MODULE" -am package -DskipTests \
    && cp "$MODULE"/target/"$MODULE"-*.jar /app.jar

FROM eclipse-temurin:25-jre
COPY --from=build /app.jar /app.jar
# Not root. No fixed UID is needed: the service writes nothing to disk.
USER nobody
ENTRYPOINT ["java", "-jar", "/app.jar"]
