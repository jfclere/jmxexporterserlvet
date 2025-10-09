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
What is needed (float?)
