package org.frameworkset.rocketmq;
/**
 * Copyright 2008 biaoping.yin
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


import org.frameworkset.rocketmq.codec.RocketmqMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * <p>Description: </p>
 * <p></p>
 * <p>Copyright (c) 2018</p>
 * @Date 2019/9/28 10:41
 * @author biaoping.yin
 * @version 1.0
 */
public class TestRocketmqConsumer2ndStore1 extends RocketmqConsumer2ndStore<String>{
    private static final Logger logger = LoggerFactory.getLogger(TestRocketmqConsumer2ndStore1.class);
    private static final long MONITOR_INTERVAL_SECONDS = 30;
    private static final long startTimeMillis = System.currentTimeMillis();
    private static final AtomicLong totalCount = new AtomicLong();
    private static final AtomicLong lastPrintCount = new AtomicLong();
    private static final ScheduledExecutorService monitor = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "rocketmq-consumer-monitor");
        t.setDaemon(true);
        return t;
    });

    static {
        monitor.scheduleAtFixedRate(() -> {
            long currentTotal = totalCount.get();
            long lastTotal = lastPrintCount.getAndSet(currentTotal);
            long intervalCount = currentTotal - lastTotal;
            double tps = intervalCount * 1.0 / MONITOR_INTERVAL_SECONDS;
            long runningMillis = System.currentTimeMillis() - startTimeMillis;
            double avgTps = runningMillis > 0 ? currentTotal * 1000.0 / runningMillis : 0.0;
            logger.info(String.format("RocketMQ消费监控: total=%d, interval=%ds, intervalCount=%d, tps=%.2f msg/s, runTime=%s, avgTps=%.2f msg/s",
                    currentTotal, MONITOR_INTERVAL_SECONDS, intervalCount, tps, formatDuration(runningMillis), avgTps));
        }, MONITOR_INTERVAL_SECONDS, MONITOR_INTERVAL_SECONDS, TimeUnit.SECONDS);
    }

    private static String formatDuration(long millis) {
        long days = millis / (24 * 3600 * 1000L);
        long hours = millis % (24 * 3600 * 1000L) / (3600 * 1000L);
        long minutes = millis % (3600 * 1000L) / (60 * 1000L);
        long seconds = millis % (60 * 1000L) / 1000L;
        long ms = millis % 1000L;
        return String.format("%dd %02dh %02dm %02ds %03dms", days, hours, minutes, seconds, ms);
    }

    @Override
    public void store(List<RocketmqMessage<String>> messages) throws Exception   {
         
        for(RocketmqMessage<String> message:messages) {
            String data = message.getData();
            String key = message.getKeys() != null ? String.join(",", message.getKeys()) : null;
            String topic = message.getTopic();
            String messageId = message.getMessageId() != null ? message.getMessageId().toString() : null;
            int deliveryAttempt = message.getDeliveryAttempt();
//            logger.info("key={},data={},topic={},messageId={},deliveryAttempt={}", key, data, topic, messageId, deliveryAttempt);
        }
		
		if (messages != null) {
			totalCount.addAndGet(messages.size());
		}
    } 
}
