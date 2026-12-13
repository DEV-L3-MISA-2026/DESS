# Builds the two images that one DESS environment runs:
#   --target app      WildFly 42 with the PostgreSQL driver, the DessDS datasource and the WAR.
#   --target runtime  The same server without the WAR; the local compose.yaml mounts a WAR on it.
#   --target migrate  Flyway with the SQL migrations; it runs once before the application.
# Build from the repository root:  docker build -f deploy/Dockerfile --target app .

ARG WILDFLY_IMAGE=quay.io/wildfly/wildfly:42.0.1.Final-jdk21
# No image exists for 11.8.2, the version of the Maven plugin; 11.8.1 reads the same migrations.
ARG FLYWAY_IMAGE=flyway/flyway:11.8.1-alpine

# ---------------------------------------------------------------------------
# Maven build. The tests already ran in CI on the same commit, so they are skipped here.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml ./
COPY dess-app/pom.xml dess-app/
COPY db-migration/pom.xml db-migration/
# Resolving dependencies first keeps them in a cached layer while only the sources change.
RUN mvn -B -ntp -pl dess-app -am dependency:go-offline -DskipTests || true
COPY dess-app/src dess-app/src
RUN mvn -B -ntp -pl dess-app -am package -DskipTests

# ---------------------------------------------------------------------------
FROM ${FLYWAY_IMAGE} AS migrate
COPY db-migration/src/main/resources/db/migration /flyway/sql
# Connection settings come from FLYWAY_URL, FLYWAY_USER and FLYWAY_PASSWORD at run time.
CMD ["migrate"]

# ---------------------------------------------------------------------------
FROM ${WILDFLY_IMAGE} AS runtime
ARG POSTGRES_JDBC_VERSION=42.7.15

USER root
RUN mkdir -p /opt/jboss/wildfly/modules/org/postgresql/main /var/lib/dess \
    && curl -fsSL --retry 3 \
       "https://repo1.maven.org/maven2/org/postgresql/postgresql/${POSTGRES_JDBC_VERSION}/postgresql-${POSTGRES_JDBC_VERSION}.jar" \
       -o /opt/jboss/wildfly/modules/org/postgresql/main/postgresql.jar \
    && chown -R jboss:jboss /opt/jboss/wildfly/modules/org/postgresql /var/lib/dess
COPY --chown=jboss:jboss deploy/wildfly/postgresql-module.xml /opt/jboss/wildfly/modules/org/postgresql/main/module.xml
COPY --chown=jboss:jboss deploy/wildfly/datasource.cli /tmp/datasource.cli
COPY --chown=jboss:jboss ops/wildfly/logging.cli /tmp/logging.cli
USER jboss

# The datasource stores ${env.*} expressions, so one image serves dev, test and prod.
# The log rotation policy is the one of the native server (ops/wildfly/logging.cli).
RUN /opt/jboss/wildfly/bin/jboss-cli.sh --file=/tmp/datasource.cli \
    && { echo "embed-server --server-config=standalone.xml"; cat /tmp/logging.cli; echo "stop-embedded-server"; } > /tmp/logging-embed.cli \
    && /opt/jboss/wildfly/bin/jboss-cli.sh --file=/tmp/logging-embed.cli \
    && rm -rf /opt/jboss/wildfly/standalone/configuration/standalone_xml_history \
              /opt/jboss/wildfly/standalone/data /opt/jboss/wildfly/standalone/log /tmp/datasource.cli /tmp/logging.cli /tmp/logging-embed.cli

ENV DESS_INSTITUTION_CONFIG=/var/lib/dess/institution.xml
VOLUME /var/lib/dess
EXPOSE 8080
HEALTHCHECK --interval=15s --timeout=5s --start-period=120s --retries=5 \
    CMD curl -fsS http://localhost:8080/dess-app/api/health | grep -q '"UP"' || exit 1
CMD ["/opt/jboss/wildfly/bin/standalone.sh", "-b", "0.0.0.0"]

# ---------------------------------------------------------------------------
FROM runtime AS app
COPY --from=build --chown=jboss:jboss /src/dess-app/target/dess-app.war /opt/jboss/wildfly/standalone/deployments/
