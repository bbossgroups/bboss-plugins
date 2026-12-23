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

import org.apache.rocketmq.client.apis.ClientException;
import org.apache.rocketmq.client.apis.consumer.SimpleConsumer;
import org.apache.rocketmq.client.apis.message.MessageView;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 *
 * @author biaoping.yin
 * @Date 2026/12/18
 */
public class RocketMQSimpleConsumer implements RocketMQConsumer{
	private SimpleConsumer simpleConsumer;
	public RocketMQSimpleConsumer(SimpleConsumer simpleConsumer){
		this.simpleConsumer = simpleConsumer;
	}
	@Override
	public void ack(MessageView message) throws ClientException {
		simpleConsumer.ack(message);
		
	}
	
	@Override
	public CompletableFuture<Void> ackAsync(MessageView message) {
		return simpleConsumer.ackAsync(message);
	}
	
	@Override
	public void close() throws IOException {
		simpleConsumer.close();
	}
	
	@Override
	public List<MessageView> receive(int receiveMaxMessageNum, Duration invisible) throws ClientException {
		return simpleConsumer.receive(receiveMaxMessageNum, invisible);
	}
	
	@Override
	public void changeInvisibleDuration(MessageView messageView, Duration retryInvisible) throws ClientException {
		simpleConsumer.changeInvisibleDuration(messageView, retryInvisible);
	}
	
	
}
