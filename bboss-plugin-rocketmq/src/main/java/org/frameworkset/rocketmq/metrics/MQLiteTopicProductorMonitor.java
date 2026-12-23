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

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 主topic及多个LiteTopic监控器
 * RocketMQ生产者发送监控：负责主topic与每个liteTopic的发送计数、定时输出发送监控指标以及输出最终监控指标，
 * 其中主topic汇总所有发送指标（包含携带liteTopic的消息），每个liteTopic单独统计各自的发送指标
 *
 * @author biaoping.yin
 * @Date 2026/12/17
 */
public class MQLiteTopicProductorMonitor {
	private static final Logger logger = LoggerFactory.getLogger(MQLiteTopicProductorMonitor.class);

	public static final long MONITOR_INTERVAL_SECONDS = 30;
	private final TopicMetrics mainTopicMetrics = new TopicMetrics();
	private final Map<String, TopicMetrics> liteTopicMetrics = new ConcurrentHashMap<>();
	private long startNanos = System.nanoTime();
	private long lastMonitorNanos = startNanos;
	private ScheduledExecutorService monitor = null;
	private String monitorName = "rocketmq-productor-monitor";
	private long monitorInterval = MONITOR_INTERVAL_SECONDS;
	private String topic;

	public MQLiteTopicProductorMonitor() {
	}

	public MQLiteTopicProductorMonitor(String monitorName, String topic, long monitorInterval) {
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

	/**
	 * 主topic发送提交计数
	 */
	public void submit() {
		mainTopicMetrics.submit();
	}

	/**
	 * 指定liteTopic发送提交计数，同时计入主topic
	 */
	public void submit(String liteTopic) {
		if (liteTopic == null || liteTopic.isEmpty()) {
			mainTopicMetrics.submit();
			return;
		}
		mainTopicMetrics.submit();
		getLiteTopicMetrics(liteTopic).submit();
	}

	/**
	 * 主topic发送成功计数
	 */
	public void success() {
		mainTopicMetrics.success();
	}

	/**
	 * 指定liteTopic发送成功计数，同时计入主topic
	 */
	public void success(String liteTopic) {
		if (liteTopic == null || liteTopic.isEmpty()) {
			mainTopicMetrics.success();
			return;
		}
		mainTopicMetrics.success();
		getLiteTopicMetrics(liteTopic).success();
	}

	/**
	 * 主topic发送失败计数
	 */
	public void fail() {
		mainTopicMetrics.fail();
	}

	/**
	 * 指定liteTopic发送失败计数，同时计入主topic
	 */
	public void fail(String liteTopic) {
		if (liteTopic == null || liteTopic.isEmpty()) {
			mainTopicMetrics.fail();
			return;
		}
		mainTopicMetrics.fail();
		getLiteTopicMetrics(liteTopic).fail();
	}

	private TopicMetrics getLiteTopicMetrics(String liteTopic) {
		return liteTopicMetrics.computeIfAbsent(liteTopic, k -> new TopicMetrics());
	}

	private void logIntervalMetrics() {
		try {
			long nowNanos = System.nanoTime();
			long intervalMillis = TimeUnit.NANOSECONDS.toMillis(nowNanos - lastMonitorNanos);
			lastMonitorNanos = nowNanos;
			mainTopicMetrics.logIntervalMetrics(topic, null, nowNanos, intervalMillis, startNanos);
			for (Map.Entry<String, TopicMetrics> entry : liteTopicMetrics.entrySet()) {
				entry.getValue().logIntervalMetrics(topic, entry.getKey(), nowNanos, intervalMillis, startNanos);
			}
		} catch (Exception e) {
			logger.error("RocketMQ发送监控指标输出异常", e);
		}
	}

	/**
	 * 输出主topic与所有liteTopic的最终发送监控指标，并对比submitCount与finishedCount
	 */
	public void printFinalMetrics() {
		long nowNanos = System.nanoTime();
		mainTopicMetrics.printFinalMetrics(topic, null, nowNanos, startNanos);
		for (Map.Entry<String, TopicMetrics> entry : liteTopicMetrics.entrySet()) {
			entry.getValue().printFinalMetrics(topic, entry.getKey(), nowNanos, startNanos);
		}
	}

	public void stop() {
		if (monitor != null) {
			monitor.shutdownNow();
		}
	}

	public long getSubmitCount() {
		return mainTopicMetrics.getSubmitCount();
	}

	public long getSuccessCount() {
		return mainTopicMetrics.getSuccessCount();
	}

	public long getFailCount() {
		return mainTopicMetrics.getFailCount();
	}

	public long getSubmitCount(String liteTopic) {
		TopicMetrics metrics = liteTopicMetrics.get(liteTopic);
		return metrics != null ? metrics.getSubmitCount() : 0;
	}

	public long getSuccessCount(String liteTopic) {
		TopicMetrics metrics = liteTopicMetrics.get(liteTopic);
		return metrics != null ? metrics.getSuccessCount() : 0;
	}

	public long getFailCount(String liteTopic) {
		TopicMetrics metrics = liteTopicMetrics.get(liteTopic);
		return metrics != null ? metrics.getFailCount() : 0;
	}

	/**
	 * liteTopic指标数量
	 */
	public int getLiteTopicCount() {
		return liteTopicMetrics.size();
	}

	private static class TopicMetrics {
		private final AtomicLong submitCount = new AtomicLong();
		private final AtomicLong successCount = new AtomicLong();
		private final AtomicLong failCount = new AtomicLong();
		private long lastSubmitCount;
		private long lastSuccessCount;
		private long lastFailCount;

		private void submit() {
			submitCount.incrementAndGet();
		}

		private void success() {
			successCount.incrementAndGet();
		}

		private void fail() {
			failCount.incrementAndGet();
		}

		private void logIntervalMetrics(String topic, String liteTopic, long nowNanos, long intervalMillis, long startNanos) {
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
			if (liteTopic == null) {
				logger.info(String.format("RocketMQ发送监控: topic=%s, runTime=%s, submit=%d, success=%d, fail=%d, totalSubmit=%d, totalSuccess=%d, totalFail=%d, pending=%d, intervalTps=%.2f msg/s, avgTps=%.2f msg/s",
						topic,
						MetricsUtil.formatDuration(totalElapsedMillis), intervalSubmit, intervalSuccess, intervalFail,
						nowSubmit, nowSuccess, nowFail, nowSubmit - finished, intervalTps, avgTps));
			}
			else {
				logger.info(String.format("RocketMQ发送监控: topic=%s, liteTopic=%s, runTime=%s, submit=%d, success=%d, fail=%d, totalSubmit=%d, totalSuccess=%d, totalFail=%d, pending=%d, intervalTps=%.2f msg/s, avgTps=%.2f msg/s",
						topic, liteTopic,
						MetricsUtil.formatDuration(totalElapsedMillis), intervalSubmit, intervalSuccess, intervalFail,
						nowSubmit, nowSuccess, nowFail, nowSubmit - finished, intervalTps, avgTps));
			}
		}

		private void printFinalMetrics(String topic, String liteTopic, long nowNanos, long startNanos) {
			long totalElapsedMillis = TimeUnit.NANOSECONDS.toMillis(nowNanos - startNanos);
			long totalSubmit = submitCount.get();
			long success = successCount.get();
			long fail = failCount.get();
			long finishedCount = success + fail;
			long pending = totalSubmit - finishedCount;
			double sendTps = totalElapsedMillis > 0 ? finishedCount * 1000.0 / totalElapsedMillis : 0.0;
			if (liteTopic == null) {
				logger.info(String.format("RocketMQ消息发送完成: topic=%s, runTime=%s, submitCount=%d, finishedCount=%d, pending=%d, submitEqualsFinished=%s, success=%d, fail=%d, avgCost=%.4f ms/msg, sendTps=%.2f msg/s",
						topic,
						MetricsUtil.formatDuration(totalElapsedMillis), totalSubmit, finishedCount, pending, totalSubmit == finishedCount, success, fail,
						finishedCount > 0 ? totalElapsedMillis * 1.0 / finishedCount : 0.0, sendTps));
			}
			else {
				logger.info(String.format("RocketMQ消息发送完成: topic=%s, liteTopic=%s, runTime=%s, submitCount=%d, finishedCount=%d, pending=%d, submitEqualsFinished=%s, success=%d, fail=%d, avgCost=%.4f ms/msg, sendTps=%.2f msg/s",
						topic, liteTopic,
						MetricsUtil.formatDuration(totalElapsedMillis), totalSubmit, finishedCount, pending, totalSubmit == finishedCount, success, fail,
						finishedCount > 0 ? totalElapsedMillis * 1.0 / finishedCount : 0.0, sendTps));
			}
		}

		private long getSubmitCount() {
			return submitCount.get();
		}

		private long getSuccessCount() {
			return successCount.get();
		}

		private long getFailCount() {
			return failCount.get();
		}
	}
}
