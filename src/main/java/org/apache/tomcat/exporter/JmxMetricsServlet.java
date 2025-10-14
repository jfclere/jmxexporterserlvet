/**
 *  Copyright 2026 Jean-Frederic Clere
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */

package org.apache.tomcat.exporter;

import jakarta.servlet.annotation.WebServlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;

import javax.management.MBeanServer;
import javax.management.ObjectName;
import javax.management.Attribute;
import javax.management.AttributeList;
import javax.management.InstanceNotFoundException;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.MemoryUsage;
import java.lang.management.OperatingSystemMXBean;
import javax.management.ReflectionException;
import java.lang.management.ThreadMXBean;
import java.lang.reflect.Method;
import java.util.concurrent.TimeUnit;
import java.util.Set;

@WebServlet(description = "JMX export webapp", urlPatterns = { "/export" })
public class JmxMetricsServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        // Trace
        System.out.println("JmxMetricsServlet got request");

        // 1. Set the response content type to plain text
        response.setContentType("text/plain; charset=UTF-8");
        response.setStatus(HttpServletResponse.SC_OK);
        PrintWriter writer = response.getWriter();

        // writer.println("# JVM Metrics Exposed via Servlet");
        // writer.println("# TYPE timestamp counter");
        // writer.println("timestamp " + System.currentTimeMillis() + ".0");

        // 2. Expose JVM Memory Metrics
        // exposeMemoryMetrics(writer);

        // 3. Expose Threading Metrics
        // exposeThreadingMetrics(writer);
        
        // 4. Expose Operating System Metrics
        exposeOperatingSystemMetrics(writer);

        // 5. Expose tomcat stuff
        try {
            MBeanServer mbs = ManagementFactory.getPlatformMBeanServer();
            // Example MBean Name: Catalina:type=ThreadPool,name="http-nio-8080"
            queryAndExposeThreadPool(mbs, writer);
            // Example MBean Name: Catalina:type=GlobalRequestProcessor,name="http-nio-8080"
            queryAndExposeRequestProcessor(mbs, writer);
        } catch (Exception e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            writer.println("Error accessing JMX metrics: " + e.getMessage());
            e.printStackTrace(writer);
        }


        
    }

    // --- Metrics Exposure Methods ---

    private void exposeMemoryMetrics(PrintWriter writer) {
        MemoryMXBean memoryBean = ManagementFactory.getMemoryMXBean();
        MemoryUsage heapUsage = memoryBean.getHeapMemoryUsage();
        MemoryUsage nonHeapUsage = memoryBean.getNonHeapMemoryUsage();

        writer.println("# JVM Memory (Bytes)");
        writer.println("jvm_memory_heap_used " + heapUsage.getUsed());
        writer.println("jvm_memory_heap_committed " + heapUsage.getCommitted());
        writer.println("jvm_memory_heap_max " + heapUsage.getMax());
        writer.println("jvm_memory_nonheap_used " + nonHeapUsage.getUsed());
        writer.println("jvm_memory_nonheap_committed " + nonHeapUsage.getCommitted());
        writer.println("jvm_memory_nonheap_max " + nonHeapUsage.getMax());
    }

    private void exposeThreadingMetrics(PrintWriter writer) {
        ThreadMXBean threadBean = ManagementFactory.getThreadMXBean();

        writer.println("# JVM Threads");
        writer.println("jvm_threads_current " + threadBean.getThreadCount());
        writer.println("jvm_threads_peak " + threadBean.getPeakThreadCount());
        writer.println("jvm_threads_daemon " + threadBean.getDaemonThreadCount());
        writer.println("jvm_threads_total_started " + threadBean.getTotalStartedThreadCount());
    }

    private void exposeOperatingSystemMetrics(PrintWriter writer) {
        OperatingSystemMXBean osBean = ManagementFactory.getOperatingSystemMXBean();

        // writer.println("# OS Information");
        writer.println("# TYPE os_available_processors counter");
        writer.println("os_available_processors " + osBean.getAvailableProcessors() + ".0");
        writer.println("# TYPE os_available_processors gauge");
        writer.println("os_system_load_average " + osBean.getSystemLoadAverage());
        
        // Use reflection for sun.management methods (more common on Linux/modern JVMs)
        try {
            // Process CPU Load (JVM process consumption)
            Method getProcessCpuLoad = osBean.getClass().getMethod("getProcessCpuLoad");
            double processCpuLoad = (double) getProcessCpuLoad.invoke(osBean);
            
            // System CPU Load (Total system consumption)
            Method getSystemCpuLoad = osBean.getClass().getMethod("getSystemCpuLoad");
            double systemCpuLoad = (double) getSystemCpuLoad.invoke(osBean);
            
            writer.println("# TYPE os_cpu_load_process_percent gauge");
            writer.printf("os_cpu_load_process_percent %.4f\n", processCpuLoad * 100);
            writer.println("# TYPE os_cpu_load_system_percent gauge");
            writer.printf("os_cpu_load_system_percent %.4f\n", systemCpuLoad * 100);
            
        } catch (Exception e) {
            // writer.println("# os_cpu_load_process_percent [Metric unavailable on this JVM/OS combination]");
        }
    }
    /**
     * Queries Tomcat ThreadPool MBeans and writes metrics to the output stream.
     */
    private void queryAndExposeThreadPool(MBeanServer mbs, PrintWriter out) throws Exception {
        ObjectName threadPoolQuery = new ObjectName("Catalina:type=ThreadPool,name=*");
        Set<ObjectName> threadPools = mbs.queryNames(threadPoolQuery, null);

        String[] attrs = {"maxThreads", "currentThreadCount", "currentThreadsBusy"};

        for (ObjectName on : threadPools) {
            String poolName = on.getKeyProperty("name").replace("\"", "");

            AttributeList list = mbs.getAttributes(on, attrs);
            
            for (Attribute attr : list.asList()) {
                String metricName = "tomcat_threadpool_" + attr.getName().toLowerCase();
                String value = attr.getValue().toString();
                value = value + ".0";
                
                // Format: metric_name{pool="name"} value
                out.printf("tomcat_threadpool_%s{pool=\"%s\"} %s%n", 
                           attr.getName().toLowerCase(), poolName, value);
            }
        }
    }

    /**
     * Queries Tomcat GlobalRequestProcessor MBeans and writes metrics to the output stream.
     */
    private void queryAndExposeRequestProcessor(MBeanServer mbs, PrintWriter out) throws Exception {
        ObjectName processorQuery = new ObjectName("Catalina:type=GlobalRequestProcessor,name=*");
        Set<ObjectName> processors = mbs.queryNames(processorQuery, null);

        String[] attrs = {"requestCount", "errorCount", "bytesReceived", "bytesSent", "processingTime"};

        for (ObjectName on : processors) {
            String processorName = on.getKeyProperty("name").replace("\"", "");

            AttributeList list = mbs.getAttributes(on, attrs);
            
            for (Attribute attr : list.asList()) {
                String value = attr.getValue().toString();
                value = value + ".0";
                
                // Format: tomcat_requests_total{processor="name", metric="requestCount"} value
                out.printf("tomcat_request_processor_%s{processor=\"%s\"} %s%n", 
                           attr.getName().toLowerCase(), processorName, value);
            }
        }
    }
}
