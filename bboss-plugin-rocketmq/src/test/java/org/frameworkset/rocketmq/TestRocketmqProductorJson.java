package org.frameworkset.rocketmq;

import org.apache.rocketmq.client.apis.producer.SendReceipt;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

public class TestRocketmqProductorJson {
    private static final Logger logger = LoggerFactory.getLogger(TestRocketmqProductorJson.class);

	public static void main(String[] args) throws InterruptedException {
        RocketmqUtil rocketmqUtil = new RocketmqUtil("rocketmq-productor.xml");
        RocketmqProductor rocketmqProductor = rocketmqUtil.getProductor("rocketmqproductor");
        AtomicLong successCount = new AtomicLong();
		AtomicLong submitCount = new AtomicLong();
        AtomicLong failCount = new AtomicLong();
        long sendStartNanos = System.nanoTime();
		//运行10分钟后停止发送
		long sendEndTime = System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(5);
		Runnable runnable = new Runnable() {
			@Override
			public void run() {
				int i = 0;
				while(!Thread.currentThread().isInterrupted() && System.currentTimeMillis() < sendEndTime) {
					try {
						Map<String, Object> data = new LinkedHashMap<>();
						data.put("name", "石宇奇-" + i);
						data.put("job", "羽毛球职业运动员-" + i);
						data.put("id", i);
						submitCount.incrementAndGet();
						rocketmqProductor.send("etltopic", "key-" + i, data, "json", new SendCallback() {
							@Override
							public void onSuccess(SendReceipt sendReceipt) {
								successCount.incrementAndGet();
							}
							
							@Override
							public void onException(Throwable e) {
								failCount.incrementAndGet();
								logger.error("RocketMQ消息发送异常", e);
							}
						});
						
						Thread.currentThread().sleep(5L);
						
						 
					} catch (Exception e) {
						failCount.incrementAndGet();
						logger.error("RocketMQ消息发送提交异常", e);
					}
				}
			}
		};
		List<Thread> threads = new ArrayList<>();
		for (int i = 0; i < 10; i++) {
			Thread thread = new Thread(runnable);
			threads.add(thread);
			thread.start();
		}
		for (Thread thread : threads) {
			thread.join();
		}
        
        long submitElapsedNanos = System.nanoTime() - sendStartNanos;
        long submitElapsedMillis = TimeUnit.NANOSECONDS.toMillis(submitElapsedNanos);
     
        long totalElapsedNanos = System.nanoTime() - sendStartNanos;
        long totalElapsedMillis = TimeUnit.NANOSECONDS.toMillis(totalElapsedNanos);
        long finishedCount = successCount.get() + failCount.get();
        double sendTps = totalElapsedMillis > 0 ? finishedCount * 1000.0 / totalElapsedMillis : 0.0;
        logger.info(String.format("RocketMQ消息发送完成: finished=%s, total=%d, success=%d, fail=%d, elapsed=%d ms, avgCost=%.4f ms/msg, sendTps=%.2f msg/s",
                true, finishedCount, successCount.get(), failCount.get(), totalElapsedMillis,
                finishedCount > 0 ? totalElapsedMillis * 1.0 / finishedCount : 0.0, sendTps));
        //销毁productor
        rocketmqProductor.destroy();
	}

}
