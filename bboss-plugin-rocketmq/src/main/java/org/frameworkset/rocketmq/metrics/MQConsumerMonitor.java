package org.frameworkset.rocketmq.metrics;
/**
 * Copyright 2026 bboss
 * <p>
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * <p>
 * http://www.apache.org/licenses/LICENSE-2.0
 * <p>
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 *
 * @author biaoping.yin
 * @Date 2026/12/17
 */
public class MQConsumerMonitor {
	private static final Logger logger = LoggerFactory.getLogger(MQConsumerMonitor.class);
	
	public static final long MONITOR_INTERVAL_SECONDS = 30;
	private   long startTimeMillis ;
	private   AtomicLong totalCount = new AtomicLong();
	private   AtomicLong lastPrintCount = new AtomicLong();
	private  ScheduledExecutorService monitor = null;
	private String monitorName = "rocketmq-consumer-monitor";
	private long monitorInterval = MONITOR_INTERVAL_SECONDS;
	public MQConsumerMonitor(String monitorName, long monitorInterval) {
		this.monitorName = monitorName;
		this.monitorInterval = monitorInterval;
	}
	public void start() {
		monitor = Executors.newSingleThreadScheduledExecutor(r -> {
			Thread t = new Thread(r, monitorName);
			t.setDaemon(true);
			return t;
		});
		startTimeMillis = System.currentTimeMillis();
		monitor.scheduleAtFixedRate(() -> {
			long currentTotal = totalCount.get();
			long lastTotal = lastPrintCount.getAndSet(currentTotal);
			long intervalCount = currentTotal - lastTotal;
			double tps = intervalCount * 1.0 / monitorInterval;
			long runningMillis = System.currentTimeMillis() - startTimeMillis;
			double avgTps = runningMillis > 0 ? currentTotal * 1000.0 / runningMillis : 0.0;
			logger.info(String.format("RocketMQ消费监控: total=%d, interval=%ds, intervalCount=%d, tps=%.2f msg/s, runTime=%s, avgTps=%.2f msg/s",
					currentTotal, monitorInterval, intervalCount, tps, formatDuration(runningMillis), avgTps));
		}, monitorInterval, monitorInterval, TimeUnit.SECONDS);
	}
	
	public void stop() {
		if(monitor != null) {
			monitor.shutdown();
		}
	}
	
	private String formatDuration(long millis) {
		long days = millis / (24 * 3600 * 1000L);
		long hours = millis % (24 * 3600 * 1000L) / (3600 * 1000L);
		long minutes = millis % (3600 * 1000L) / (60 * 1000L);
		long seconds = millis % (60 * 1000L) / 1000L;
		long ms = millis % 1000L;
		return String.format("%dd %02dh %02dm %02ds %03dms", days, hours, minutes, seconds, ms);
	}
	
	public long addAndGet(int size){
		return totalCount.addAndGet(size);
	}
}
