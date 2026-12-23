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
import org.apache.rocketmq.client.apis.message.Message;
import org.apache.rocketmq.client.apis.producer.Producer;
import org.apache.rocketmq.client.apis.producer.SendReceipt;
import org.apache.rocketmq.client.java.exception.LiteTopicQuotaExceededException;

import java.nio.charset.StandardCharsets;

public class LiteProducerDemo {
	public static void main(String[] args) throws Exception {
		// 1. 加载服务提供者（正确入口）
		ClientServiceProvider provider = ClientServiceProvider.loadService();
		
		// 2. 构建客户端配置
		ClientConfiguration clientConfig = ClientConfiguration.newBuilder()
				.setEndpoints("172.24.176.18:18091")
				// 如需 ACL，取消注释下一行
				// .setCredentialProvider(new StaticSessionCredentialsProvider("ACCESS_KEY", "SECRET_KEY"))
				.build();
		
		// 3. 创建 Producer，绑定父 Topic
		Producer producer = provider.newProducerBuilder()
				.setClientConfiguration(clientConfig)
				.setTopics("YOUR_PARENT_TOPIC")
				.build();
		
		// 4. 发送消息到指定 LiteTopic
		Message message = provider.newMessageBuilder()
				.setTopic("YOUR_PARENT_TOPIC")
				.setLiteTopic("tenant_10001")          // 关键：指定子通道
				.setKeys("order-123")
				.setBody("hello LiteTopic tenant_10001".getBytes(StandardCharsets.UTF_8))
				.build();
		
		try {
			SendReceipt receipt = producer.send(message);
			System.out.println("Sent: " + receipt.getMessageId());
			
			message = provider.newMessageBuilder()
					.setTopic("YOUR_PARENT_TOPIC")
					.setLiteTopic("tenant_10002")          // 关键：指定子通道
					.setKeys("order-123")
					.setBody("hello LiteTopic tenant_10002".getBytes(StandardCharsets.UTF_8))
					.build();
			
			receipt = producer.send(message);
			System.out.println("Sent: " + receipt.getMessageId());
		} catch (LiteTopicQuotaExceededException e) {
			// LiteTopic 数量达到实例配额，需清理或扩容
			System.err.println("LiteTopic quota exceeded");
			throw e;
		} finally {
			producer.close();
		}
	}
}