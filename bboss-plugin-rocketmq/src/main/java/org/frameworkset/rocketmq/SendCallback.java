package org.frameworkset.rocketmq;

import org.apache.rocketmq.client.apis.producer.SendReceipt;

/**
 * <p>Description: 异步发送消息回调，适配rocketmq-client-java的SendReceipt</p>
 * <p></p>
 * @author biaoping.yin
 * @Date 2026/12/16
 */
public interface SendCallback {
    void onSuccess(SendReceipt sendReceipt);

    void onException(Throwable e);
}
