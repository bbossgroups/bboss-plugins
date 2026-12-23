package org.frameworkset.rocketmq;

public class TestRocketmqConsumerSimple1 {

	public static void main(String[] args) {
		RocketMQConsumersStarter.startConsumers("rocketmqconsumer-litetopic.xml");
	}

}
