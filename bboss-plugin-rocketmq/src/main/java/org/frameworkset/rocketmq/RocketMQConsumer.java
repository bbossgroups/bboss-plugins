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
public interface RocketMQConsumer {
	/**
	 * Acknowledge the specified message.
	 *
	 * @param message the message to acknowledge.
	 * @throws ClientException if an error occurs while acknowledging the message.
	 */
	void ack(MessageView message) throws ClientException;
	/**
	 * Acknowledge the specified message asynchronously for SimpleConsumer.
	 * 
	 *
	 * @param message the message to acknowledge.
	 * @return a future that will be completed when the acknowledgment is complete.
	 */
	CompletableFuture<Void> ackAsync(MessageView message);
	
	void close() throws IOException;
	
	List<MessageView> receive(int receiveMaxMessageNum, Duration invisible) throws ClientException;
	
	void changeInvisibleDuration(MessageView messageView, Duration retryInvisible) throws ClientException;
}
