/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.frameworkset.rocketmq;

import org.apache.rocketmq.client.apis.ClientConfiguration;
import org.apache.rocketmq.client.apis.ClientException;
import org.apache.rocketmq.client.apis.ClientServiceProvider;
import org.apache.rocketmq.client.apis.message.Message;
import org.apache.rocketmq.client.apis.producer.SendReceipt;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * This class demonstrates how to send messages to brokers using rocketmq-client-java.
 */
public class Producer {

    /**
     * The number of produced messages.
     */
    public static final int MESSAGE_COUNT = 1000;
    public static final String PRODUCER_GROUP = "please_rename_unique_group_name";
    public static final String DEFAULT_ENDPOINTS = "172.24.176.18:8080";
    public static final String TOPIC = "TestTopic";
    public static final String TAG = "TagA";

    public static void main(String[] args) throws ClientException, InterruptedException, IOException {
        ClientServiceProvider provider = ClientServiceProvider.loadService();
        ClientConfiguration clientConfiguration = ClientConfiguration.newBuilder()
                .setEndpoints(DEFAULT_ENDPOINTS)
                .enableSsl(false)
                .build();
        org.apache.rocketmq.client.apis.producer.Producer producer = provider.newProducerBuilder()
                .setClientConfiguration(clientConfiguration)
                .build();

        for (int i = 0; i < MESSAGE_COUNT; i++) {
            try {
                Message msg = provider.newMessageBuilder()
                        .setTopic(TOPIC)
                        .setTag(TAG)
                        .setBody(("Hello RocketMQ " + i).getBytes(StandardCharsets.UTF_8))
                        .build();
                SendReceipt sendReceipt = producer.send(msg);
                System.out.printf("%s%n", sendReceipt);
            } catch (Exception e) {
                e.printStackTrace();
                Thread.sleep(1000);
            }
        }

        producer.close();
    }
}
