# Clean WildFly 41 + an H2 datasource (LibraryDS) for development.
FROM quay.io/wildfly/wildfly:41.0.0.Final-jdk21
COPY --chown=jboss:jboss configure.cli /tmp/configure.cli
RUN /opt/jboss/wildfly/bin/jboss-cli.sh --file=/tmp/configure.cli \
 && rm -rf /opt/jboss/wildfly/standalone/configuration/standalone_xml_history \
           /opt/jboss/wildfly/standalone/data/* /opt/jboss/wildfly/standalone/log/* /tmp/configure.cli
# The data directory must exist and belong to jboss so a mounted volume inherits that owner.
RUN mkdir -p /opt/jboss/wildfly/standalone/data /opt/jboss/wildfly/standalone/log
