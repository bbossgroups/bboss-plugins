package org.frameworkset.rocketmq.codec;
/**
 * Copyright 2024 bboss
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

import org.apache.rocketmq.client.apis.consumer.ConsumeResult;
import org.apache.rocketmq.client.apis.message.MessageId;
import org.apache.rocketmq.client.apis.message.MessageView;

import java.nio.ByteBuffer;
import java.util.Collection;
import java.util.Map;

/**
 * <p>Description: </p>
 * <p></p>
 *
 * @author biaoping.yin
 * @Date 2024/11/20
 */
public class RocketmqMessage<T> {
    private T data;
    private MessageView messageView;
	/**
	 * 不设置消费结果，即为自动提交ack
	 */
	private ConsumeResult consumeResult;

    public RocketmqMessage(){
        
    }

    public RocketmqMessage(T data, MessageView messageView) {
        this.data = data;
        this.messageView = messageView;
    }

    /**
     * 读取消息体的字节数组，不改变原始ByteBuffer的position/limit
     * @param messageView
     * @return
     */
    public static byte[] bodyBytes(MessageView messageView) {
        if (messageView == null) {
            return null;
        }
        return bodyBytes(messageView.getBody());
    }

    /**
     * 读取ByteBuffer中的字节数组，不改变原始ByteBuffer的position/limit
     * @param body
     * @return
     */
    public static byte[] bodyBytes(ByteBuffer body) {
        if (body == null) {
            return null;
        }
        ByteBuffer buffer = body.duplicate();
        byte[] bytes = new byte[buffer.remaining()];
        buffer.get(bytes);
        return bytes;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }

    public MessageView getMessageView() {
        return messageView;
    }

    public void setMessageView(MessageView messageView) {
        this.messageView = messageView;
    }

    /**
     * @deprecated use {@link #getMessageView()} instead
     */
    @Deprecated
    public MessageView getMessageExt() {
        return messageView;
    }

    /**
     * @deprecated use {@link #setMessageView(MessageView)} instead
     */
    @Deprecated
    public void setMessageExt(MessageView messageView) {
        this.messageView = messageView;
    }

    public String getTopic() {
        return messageView != null ? messageView.getTopic() : null;
    }

    public String getTag() {
        return messageView != null ? messageView.getTag().orElse(null) : null;
    }

    public Collection<String> getKeys() {
        return messageView != null ? messageView.getKeys() : null;
    }

    public MessageId getMessageId() {
        return messageView != null ? messageView.getMessageId() : null;
    }

    public Map<String, String> getProperties() {
        return messageView != null ? messageView.getProperties() : null;
    }

    public String getBornHost() {
        return messageView != null ? messageView.getBornHost() : null;
    }

    public long getBornTimestamp() {
        return messageView != null ? messageView.getBornTimestamp() : 0L;
    }

    public int getDeliveryAttempt() {
        return messageView != null ? messageView.getDeliveryAttempt() : 0;
    }
 
	
	public ConsumeResult getConsumeResult() {
		return consumeResult;
	}
	
	/**
	 * 设置消息的消费结果，由框架在 store 批量存储完成后调用 ackMessages 逐条处理：
	 * <ul>
	 *     <li>null 或 {@link ConsumeResult#SUCCESS}：视为消费成功，异步提交 ack（ackAsync）</li>
	 *     <li>{@link ConsumeResult#FAILURE}：不ack，等待消息不可见时长（invisibleDuration）到期后重新投递</li>
	 *     <li>{@link ConsumeResultSuspend}：限流/延迟消费，调用 changeInvisibleDuration 按 suspendTime 修改不可见时长，到期后重新投递</li>
	 * </ul>
	 * 未设置时等同于 SUCCESS；store 批量存储抛出异常时不会执行 ackMessages，整批消息均不ack，等待重新投递。
	 * @param consumeResult 消费结果，可为 null
	 */
	public void setConsumeResult(ConsumeResult consumeResult) {
		this.consumeResult = consumeResult;
	}
}
