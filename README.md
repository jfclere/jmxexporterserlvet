# jmxexporterserlvet
A jmx exporter using a servlet

The jmx exporter output:
curl -v http://localhost:9404/
+++
# HELP tomcat_session_rejectedsessions_total Tomcat session rejectedSessions total
# TYPE tomcat_session_rejectedsessions_total counter
tomcat_session_rejectedsessions_total{context="/",host="localhost",} 0.0
# HELP tomcat_session_expiredsessions_total Tomcat session expiredSessions total
# TYPE tomcat_session_expiredsessions_total counter
tomcat_session_expiredsessions_total{context="/",host="localhost",} 0.0
+++

The servlet:
curl -v http://localhost:8080/exporter-1.0/export
What is needed (float?)
+++
# OS Information
os_available_processors 8
os_system_load_average 1.35
+++
More complex???


