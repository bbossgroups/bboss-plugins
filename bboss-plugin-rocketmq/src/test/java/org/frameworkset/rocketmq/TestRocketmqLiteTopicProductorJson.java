package org.frameworkset.rocketmq;

import org.apache.rocketmq.client.apis.producer.SendReceipt;
import org.frameworkset.rocketmq.metrics.MQLiteTopicProductorMonitor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class TestRocketmqLiteTopicProductorJson {
    private static final Logger logger = LoggerFactory.getLogger(TestRocketmqLiteTopicProductorJson.class);

	public static void main(String[] args) throws InterruptedException {
        RocketmqUtil rocketmqUtil = new RocketmqUtil("rocketmq-productor.xml");
        RocketmqProductor rocketmqProductor = rocketmqUtil.getProductor("rocketmqproductor");
		//运行10分钟后停止发送
		long sendEndTime = System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(5);
		//每30秒输出一次发送监控指标，同时监控主topic和各个liteTopic
		MQLiteTopicProductorMonitor monitor = new MQLiteTopicProductorMonitor();
		monitor.setTopic("etltopic-parent");
		monitor.start();
		Runnable runnable = new Runnable() {
			@Override
			public void run() {
				int i = 0;
				while(!Thread.currentThread().isInterrupted() && System.currentTimeMillis() < sendEndTime) {
					for (int t = 0; t < 3; t++) {
						final String liteTopic = "lite-session-" + t;
						try {
							Map<String, Object> data = new LinkedHashMap<>();
							data.put("name", "石宇奇-" + i);
							data.put("job", "羽毛球职业运动员-" + i);
							data.put("id", i);
							monitor.submit(liteTopic);
							rocketmqProductor.send("etltopic-parent", liteTopic, "key-" + i, data, "lite-session-json" + t, new SendCallback() {
								@Override
								public void onSuccess(SendReceipt sendReceipt) {
									monitor.success(liteTopic);
								}

								@Override
								public void onException(Throwable e) {
									monitor.fail(liteTopic);
									logger.error("RocketMQ消息发送异常", e);
								}
							});
						} catch (Exception e) {
							monitor.fail(liteTopic);
							logger.error("RocketMQ消息发送提交异常", e);
						}
					}
					try {
						Thread.currentThread().sleep(5L);
					} catch (InterruptedException e) {
						Thread.currentThread().interrupt();
						break;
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
        
        monitor.stop();
        //销毁productor
        rocketmqProductor.destroy();
		monitor.printFinalMetrics();
	}

}
