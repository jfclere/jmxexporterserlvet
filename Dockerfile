FROM quay.io/rhn_engineering_jclere/tomcat10
LABEL Description="Tomcat webapp image to test the JMX exporter servlet"

COPY ./target/exporter-1.0.war  /deployments/exporter-1.0.war
