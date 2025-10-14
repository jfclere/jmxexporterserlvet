# jmxexporterserlvet
A jmx exporter using a servlet
The goal is to replace the jmxexporter by something more simple and just for Tomcat.

# The jmx exporter output:
```
curl -v http://localhost:9404/
# HELP tomcat_session_rejectedsessions_total Tomcat session rejectedSessions total
# TYPE tomcat_session_rejectedsessions_total counter
tomcat_session_rejectedsessions_total{context="/",host="localhost",} 0.0
# HELP tomcat_session_expiredsessions_total Tomcat session expiredSessions total
# TYPE tomcat_session_expiredsessions_total counter
tomcat_session_expiredsessions_total{context="/",host="localhost",} 0.0
```

# The servlet:
```
curl -v http://localhost:8080/exporter-1.0/export
# TYPE os_available_processors counter
os_available_processors 8.0
# TYPE os_available_processors gauge
os_system_load_average 0.08
tomcat_threadpool_maxthreads{pool="http-nio-8080"} 200.0
```
Result: [Here on OpenShift](monitor.png)

# To use:
```
mvn install
podman build -f Dockerfile . -t  quay.io/${USER}/jmxexporterserlvet
podman push quay.io/${USER}/jmxexporterserlvet
```
Note the base image used is https://quay.io/repository/rhn_engineering_jclere/tomcat10 for the moment.
