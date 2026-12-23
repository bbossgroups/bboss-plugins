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
 * 单主题监控器
 * RocketMQ生产者发送监控：负责发送计数、定时输出发送监控指标以及输出最终监控指标
 *
 * @author biaoping.yin
 * @Date 2026/12/17
 */
public class MQProductorMonitor {
	private static final Logger logger = LoggerFactory.getLogger(MQProductorMonitor.class);

	public static final long MONITOR_INTERVAL_SECONDS = 30;
	private final AtomicLong submitCount = new AtomicLong();
	private final AtomicLong successCount = new AtomicLong();
	private final AtomicLong failCount = new AtomicLong();
	private long startNanos = System.nanoTime();
	private long lastMonitorNanos = startNanos;
	private long lastSubmitCount;
	private long lastSuccessCount;
	private long lastFailCount;
	private ScheduledExecutorService monitor = null;
	private String monitorName = "rocketmq-productor-monitor";
	private long monitorInterval = MONITOR_INTERVAL_SECONDS;
	private String topic;

	public MQProductorMonitor() {
	}

	public MQProductorMonitor(String monitorName, String topic,long monitorInterval) {
		this.monitorName = monitorName;
		this.topic = topic;
		this.monitorInterval = monitorInterval;
	}
	
	public void setTopic(String topic) {
		this.topic = topic;
	}
	
	public void start() {
		startNanos = System.nanoTime();
		lastMonitorNanos = startNanos;
		monitor = Executors.newSingleThreadScheduledExecutor(r -> {
			Thread t = new Thread(r, monitorName);
			t.setDaemon(true);
			return t;
		});
		monitor.scheduleAtFixedRate(this::logIntervalMetrics,
				monitorInterval, monitorInterval, TimeUnit.SECONDS);
	}

	public void submit() {
		submitCount.incrementAndGet();
	}

	public void success() {
		successCount.incrementAndGet();
	}

	public void fail() {
		failCount.incrementAndGet();
	}

	private void logIntervalMetrics() {
		try {
			long nowNanos = System.nanoTime();
			long intervalMillis = TimeUnit.NANOSECONDS.toMillis(nowNanos - lastMonitorNanos);
			lastMonitorNanos = nowNanos;
			long nowSubmit = submitCount.get();
			long nowSuccess = successCount.get();
			long nowFail = failCount.get();
			long intervalSubmit = nowSubmit - lastSubmitCount;
			long intervalSuccess = nowSuccess - lastSuccessCount;
			long intervalFail = nowFail - lastFailCount;
			lastSubmitCount = nowSubmit;
			lastSuccessCount = nowSuccess;
			lastFailCount = nowFail;
			long totalElapsedMillis = TimeUnit.NANOSECONDS.toMillis(nowNanos - startNanos);
			long finished = nowSuccess + nowFail;
			double intervalTps = intervalMillis > 0 ? intervalSubmit * 1000.0 / intervalMillis : 0.0;
			double avgTps = totalElapsedMillis > 0 ? finished * 1000.0 / totalElapsedMillis : 0.0;
			logger.info(String.format("RocketMQ发送监控: topic=%s, runTime=%s, submit=%d, success=%d, fail=%d, totalSubmit=%d, totalSuccess=%d, totalFail=%d, pending=%d, intervalTps=%.2f msg/s, avgTps=%.2f msg/s",
					topic,
					MetricsUtil.formatDuration(totalElapsedMillis), intervalSubmit, intervalSuccess, intervalFail,
					nowSubmit, nowSuccess, nowFail, nowSubmit - finished, intervalTps, avgTps));
		} catch (Exception e) {
			logger.error("RocketMQ发送监控指标输出异常", e);
		}
	}

	/**
	 * 输出最终发送监控指标，并对比submitCount与finishedCount
	 */
	public void printFinalMetrics() {
		long totalElapsedMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
		long totalSubmit = submitCount.get();
		long success = successCount.get();
		long fail = failCount.get();
		long finishedCount = success + fail;
		long pending = totalSubmit - finishedCount;
		double sendTps = totalElapsedMillis > 0 ? finishedCount * 1000.0 / totalElapsedMillis : 0.0;
		logger.info(String.format("RocketMQ消息发送完成: topic=%s, runTime=%s, submitCount=%d, finishedCount=%d, pending=%d, submitEqualsFinished=%s, success=%d, fail=%d, avgCost=%.4f ms/msg, sendTps=%.2f msg/s",
				topic,
				MetricsUtil.formatDuration(totalElapsedMillis),totalSubmit, finishedCount, pending, totalSubmit == finishedCount, success, fail, 
				finishedCount > 0 ? totalElapsedMillis * 1.0 / finishedCount : 0.0, sendTps));
	}

	public void stop() {
		if (monitor != null) {
			monitor.shutdownNow();
		}
	}

	public long getSubmitCount() {
		return submitCount.get();
	}

	public long getSuccessCount() {
		return successCount.get();
	}

	public long getFailCount() {
		return failCount.get();
	}
}
