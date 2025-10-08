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
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.MemoryUsage;
import java.lang.management.OperatingSystemMXBean;
import java.lang.management.ThreadMXBean;
import java.lang.reflect.Method;
import java.util.concurrent.TimeUnit;

@WebServlet(description = "JMX export webapp", urlPatterns = { "/export" })
public class JmxMetricsServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        // 1. Set the response content type to plain text
        response.setContentType("text/plain; charset=UTF-8");
        response.setStatus(HttpServletResponse.SC_OK);
        PrintWriter writer = response.getWriter();

        writer.println("# JVM Metrics Exposed via Servlet");
        writer.println("# Timestamp: " + System.currentTimeMillis());
        writer.println("---");

        // 2. Expose JVM Memory Metrics
        exposeMemoryMetrics(writer);

        // 3. Expose Threading Metrics
        exposeThreadingMetrics(writer);
        
        // 4. Expose Operating System Metrics
        exposeOperatingSystemMetrics(writer);
        
        writer.println("---");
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

        writer.println("# OS Information");
        writer.println("os_available_processors " + osBean.getAvailableProcessors());
        writer.println("os_system_load_average " + osBean.getSystemLoadAverage());
        
        // Use reflection for sun.management methods (more common on Linux/modern JVMs)
        try {
            // Process CPU Load (JVM process consumption)
            Method getProcessCpuLoad = osBean.getClass().getMethod("getProcessCpuLoad");
            double processCpuLoad = (double) getProcessCpuLoad.invoke(osBean);
            
            // System CPU Load (Total system consumption)
            Method getSystemCpuLoad = osBean.getClass().getMethod("getSystemCpuLoad");
            double systemCpuLoad = (double) getSystemCpuLoad.invoke(osBean);
            
            writer.printf("os_cpu_load_process_percent %.4f\n", processCpuLoad * 100);
            writer.printf("os_cpu_load_system_percent %.4f\n", systemCpuLoad * 100);
            
        } catch (Exception e) {
            writer.println("# os_cpu_load_process_percent [Metric unavailable on this JVM/OS combination]");
        }
    }
}
