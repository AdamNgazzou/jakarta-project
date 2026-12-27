# Clean WildFly 41 + PostgreSQL JDBC driver module + LibraryProdDS datasource.
# The datasource reads DB_URL / DB_USER / DB_PASSWORD from the environment at runtime:
# no credential is baked into the image or stored in the repository.
FROM quay.io/wildfly/wildfly:41.0.0.Final-jdk21
ARG PG_JDBC_VERSION=42.7.15
ADD --chown=jboss:jboss https://repo1.maven.org/maven2/org/postgresql/postgresql/${PG_JDBC_VERSION}/postgresql-${PG_JDBC_VERSION}.jar /tmp/postgresql.jar
COPY --chown=jboss:jboss configure.cli /tmp/configure.cli
RUN /opt/jboss/wildfly/bin/jboss-cli.sh --file=/tmp/configure.cli \
 && rm -rf /opt/jboss/wildfly/standalone/configuration/standalone_xml_history \
           /opt/jboss/wildfly/standalone/data/* /opt/jboss/wildfly/standalone/log/* \
           /tmp/configure.cli /tmp/postgresql.jar
RUN mkdir -p /opt/jboss/wildfly/standalone/data /opt/jboss/wildfly/standalone/log
