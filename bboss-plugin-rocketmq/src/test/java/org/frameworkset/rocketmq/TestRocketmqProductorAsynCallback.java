package org.frameworkset.rocketmq;

import org.apache.rocketmq.client.apis.producer.SendReceipt;
import org.frameworkset.rocketmq.SendCallback;

public class TestRocketmqProductorAsynCallback {

	public static void main(String[] args) {
        RocketmqUtil rocketmqUtil = new RocketmqUtil("rocketmq-productor.xml");
        RocketmqProductor rocketmqProductor = rocketmqUtil.getProductor("rocketmqproductor");

        for (int i = 0; i < 10000; i++) {
            try {
                rocketmqProductor.send("TestTopic", "testKey", "Hello RocketMQ " + i, "A", new SendCallback() {
                    @Override
                    public void onSuccess(SendReceipt sendResult) {
                        System.out.printf("%s%n", sendResult);
                    }

                    @Override
                    public void onException(Throwable e) {
                        e.printStackTrace();
                    }
                });
               
                

            } catch (Exception e) {
                e.printStackTrace();
            }
        }
//        rocketmqProductor.destroy();
	}

}
