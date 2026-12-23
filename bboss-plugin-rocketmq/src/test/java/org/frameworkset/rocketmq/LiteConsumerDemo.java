package org.frameworkset.rocketmq;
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

/**
 *
 * @author biaoping.yin
 * @Date 2026/12/16
 */
import org.apache.rocketmq.client.apis.*;
import org.apache.rocketmq.client.apis.consumer.*;
import org.apache.rocketmq.client.apis.message.MessageView;
import org.apache.rocketmq.client.java.exception.LiteSubscriptionQuotaExceededException;


public class LiteConsumerDemo {
	public static void main(String[] args) throws Exception {
		ClientServiceProvider provider = ClientServiceProvider.loadService();
		
		ClientConfiguration clientConfig = ClientConfiguration.newBuilder()
				.setEndpoints("10.13.6.210:9876")
				.build();
		
		// 1. 创建 LitePushConsumer，绑定父 Topic 和消费组
		LitePushConsumer consumer = provider.newLitePushConsumerBuilder()
				.setClientConfiguration(clientConfig)
				.setConsumerGroup("YOUR_CONSUMER_GROUP")
				.bindTopic("YOUR_PARENT_TOPIC")
				.setConsumptionThreadCount(64)          // 消费线程池大小（可选）
				.setMessageListener(messageView -> {
					// 2. 从消息中获取 LiteTopic 标识
					String liteTopic = messageView.getLiteTopic()
							.orElseThrow(() -> new IllegalStateException("LiteTopic missing"));
					
					// 3. 业务处理
					processMessage(messageView);
					
					// 可选：限流场景返回 Suspend，暂停该 LiteTopic 拉取
					// if (needSuspend(liteTopic)) {
					//     return ConsumeResultSuspend.of(Duration.ofMillis(500));
					// }
					
					return ConsumeResult.SUCCESS;
				})
				.build();
		
		// 4. 动态订阅 LiteTopic 集合（可失败，需处理配额异常）
		try {
			consumer.subscribeLite("tenant_10001");
			consumer.subscribeLite("tenant_10002");
			// 可从最小位点开始消费
			// consumer.subscribeLite("tenant_10003", OffsetOption.MIN_OFFSET);
		} catch (LiteSubscriptionQuotaExceededException e) {
			// 订阅配额超限：取消无用订阅或申请扩容
			System.err.println("Subscription quota exceeded");
			throw e;
		}
		
		// 5. 业务运行中可动态调整
		// consumer.unsubscribeLite("tenant_10001");
		
		// 保持运行
		Thread.sleep(Long.MAX_VALUE);
	}
	
	private static void processMessage(MessageView messageView) {
		System.out.printf("liteTopic=%s, body=%s%n",
				messageView.getLiteTopic().orElse(""),
				new String(messageView.getBody().array()));
	}
}
