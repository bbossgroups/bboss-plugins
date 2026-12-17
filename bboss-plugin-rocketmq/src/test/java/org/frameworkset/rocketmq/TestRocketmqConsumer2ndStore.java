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
public class TestRocketmqConsumer2ndStore extends RocketmqConsumer2ndStore<String>{
    private static final Logger logger = LoggerFactory.getLogger(TestRocketmqConsumer2ndStore.class);
     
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
		
		 
    } 
}
