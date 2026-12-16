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

import org.apache.rocketmq.client.apis.message.MessageView;
import org.frameworkset.rocketmq.RockemqException;

import java.nio.charset.StandardCharsets;

/**
 * <p>Description: </p>
 * <p></p>
 *
 * @author biaoping.yin
 * @Date 2024/11/20
 */
public class StringCodecDeserial implements CodecDeserial<String>{

    @Override
    public RocketmqMessage<String> deserial(MessageView data) {
        RocketmqMessage<String> rocketmqMessage = new RocketmqMessage<>();
        rocketmqMessage.setMessageView(data);
        try {
            byte[] bytes = RocketmqMessage.bodyBytes(data);
            rocketmqMessage.setData(bytes != null ? new String(bytes, StandardCharsets.UTF_8) : null);
        } catch (Exception e) {
            throw new RockemqException(e);
        }
        return rocketmqMessage;
    }
}
