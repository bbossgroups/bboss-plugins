package org.frameworkset.rocketmq;

import com.frameworkset.util.SimpleStringUtil;
import org.apache.rocketmq.client.apis.ClientConfiguration;
import org.apache.rocketmq.client.apis.ClientConfigurationBuilder;
import org.apache.rocketmq.client.apis.ClientException;
import org.apache.rocketmq.client.apis.ClientServiceProvider;
import org.apache.rocketmq.client.apis.StaticSessionCredentialsProvider;
import org.apache.rocketmq.client.apis.message.Message;
import org.apache.rocketmq.client.apis.message.MessageBuilder;
import org.apache.rocketmq.client.apis.producer.Producer;
import org.apache.rocketmq.client.apis.producer.ProducerBuilder;
import org.apache.rocketmq.client.apis.producer.SendReceipt;
import org.frameworkset.rocketmq.codec.CodecSerial;
import org.frameworkset.rocketmq.codec.RocketmqCodecUtil;
import org.frameworkset.rocketmq.codec.StringBytesCodecSerial;
import org.frameworkset.rocketmq.codec.StringCodecSerial;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;



public class RocketmqProductor {
	private Producer producer = null;
	private ClientServiceProvider provider = null;
	private static final Logger logger = LoggerFactory.getLogger(RocketmqProductor.class);
	private boolean sendDatatoRocketmq = true;
    private Map<String,Object> productorPropes;
    
    /**
     * rocketmq 5.x生产者组标识，rocketmq-client-java不再要求配置生产者组，保留用于兼容配置
     */
    private String productGroup;
    /**
     * @deprecated rocketmq-client-java需要配置Proxy的endpoints，namesrvAddr仅作为endpoints未配置时的兼容回退
     */
    @Deprecated
    private String namesrvAddr;
    /**
     * rocketmq 5.x Proxy接入点地址，例如：ip1:8080;ip2:8080
     */
    private String endpoints;
    /**
     * 命名空间
     */
    private String namespace;
    /**
     * 请求超时时间，单位：毫秒
     */
    private Long requestTimeout;
    /**
     * 消息发送最大尝试次数
     */
    private Integer maxAttempts;
    private String valueCodecSerial;
    private String keyCodecSerial;

    private String accessKey;
    private String secretKey;
    private String securityToken;
    private String signature;


    private Boolean enableSsl ;

    private CodecSerial<byte[]> valueCodecSerial_;
    private CodecSerial<String> keyCodecSerial_;
    private boolean destroied;

    public String getValueCodecSerial() {
        return valueCodecSerial;
    }

    public void setValueCodecSerial(String valueCodecSerial) {
        this.valueCodecSerial = valueCodecSerial;
    }

    public String getKeyCodecSerial() {
        return keyCodecSerial;
    }

    public void setKeyCodecSerial(String keyCodecSerial) {
        this.keyCodecSerial = keyCodecSerial;
    }

    public String getProductGroup() {
        return productGroup;
    }

    public void setProductGroup(String productGroup) {
        this.productGroup = productGroup;
    }

    public void setNamesrvAddr(String namesrvAddr) {
        this.namesrvAddr = namesrvAddr;
    }

    public String getNamesrvAddr() {
        return namesrvAddr;
    }

    public String getEndpoints() {
        return endpoints;
    }

    public void setEndpoints(String endpoints) {
        this.endpoints = endpoints;
    }

    public String getNamespace() {
        return namespace;
    }

    public void setNamespace(String namespace) {
        this.namespace = namespace;
    }

    public Long getRequestTimeout() {
        return requestTimeout;
    }

    public void setRequestTimeout(Long requestTimeout) {
        this.requestTimeout = requestTimeout;
    }

    public Integer getMaxAttempts() {
        return maxAttempts;
    }

    public void setMaxAttempts(Integer maxAttempts) {
        this.maxAttempts = maxAttempts;
    }

    public void destroy(){
		synchronized (this) {
			if(destroied)
				return;
			destroied = true;
		}

		try {
			if (producer != null) {
				producer.close();
			}
		}
		catch (Exception e){
			logger.warn("",e);
		}
	}
	public RocketmqProductor() {
		 
		
	}

	private String resolveEndpoints(){
		if(SimpleStringUtil.isNotEmpty(endpoints)){
			return endpoints;
		}
		if(SimpleStringUtil.isNotEmpty(namesrvAddr)){
			logger.warn("rocketmq-client-java requires proxy endpoints (such as ip:8080), namesrvAddr[{}] will be used as endpoints, please configure endpoints instead", namesrvAddr);
			return namesrvAddr;
		}
		throw new RockemqException("endpoints is required for RocketmqProductor");
	}
	
	public void init(){
		if(sendDatatoRocketmq) {
            Producer producer = null;
            try {
                if(SimpleStringUtil.isNotEmpty(valueCodecSerial) ){
                    valueCodecSerial_ = RocketmqCodecUtil.convertCodecSerial(valueCodecSerial,false,productorPropes);
                }
                else{
                    valueCodecSerial_ = new StringBytesCodecSerial();
                }
    
                if(SimpleStringUtil.isNotEmpty(keyCodecSerial) ){
                    keyCodecSerial_ = RocketmqCodecUtil.convertCodecSerial(keyCodecSerial,true,productorPropes);
                }
                else{
                    keyCodecSerial_ = new StringCodecSerial();
                }
                String _endpoints = resolveEndpoints();
                ClientConfigurationBuilder configBuilder = ClientConfiguration.newBuilder();
                configBuilder.setEndpoints(_endpoints);
                if(SimpleStringUtil.isNotEmpty(namespace)){
                    configBuilder.setNamespace(namespace);
                }
                if(requestTimeout != null && requestTimeout > 0){
                    configBuilder.setRequestTimeout(Duration.ofMillis(requestTimeout));
                }
				
                if(enableSsl != null){
                    configBuilder.enableSsl(enableSsl);
                }
                else{
                    configBuilder.enableSsl(false);
                }
                if(SimpleStringUtil.isNotEmpty(accessKey)){
                    StaticSessionCredentialsProvider credentialsProvider;
                    if(SimpleStringUtil.isNotEmpty(securityToken)){
                        credentialsProvider = new StaticSessionCredentialsProvider(accessKey, secretKey, securityToken);
                    }
                    else{
                        credentialsProvider = new StaticSessionCredentialsProvider(accessKey, secretKey);
                    }
                    configBuilder.setCredentialProvider(credentialsProvider);
                }
                ClientConfiguration clientConfiguration = configBuilder.build();
                ClientServiceProvider provider = ClientServiceProvider.loadService();
                ProducerBuilder producerBuilder = provider.newProducerBuilder()
                        .setClientConfiguration(clientConfiguration);
                if(maxAttempts != null && maxAttempts > 0){
                    producerBuilder.setMaxAttempts(maxAttempts);
                }
                if(logger.isInfoEnabled()) {
                    logger.info("producer endpoints:{},namespace:{},requestTimeout:{},maxAttempts:{},enableSsl:{},productGroup:{},accessKey:{}, secretKey:{}, securityToken:{},signature:{}" +
                                    ",keyCodecSerial:{},valueCodecSerial:{}", _endpoints, namespace, requestTimeout, maxAttempts, enableSsl, productGroup,
                            accessKey, "******"/*secretKey*/, securityToken, signature,
                            keyCodecSerial_ != null ? keyCodecSerial_.getClass().getCanonicalName() : "",
                            valueCodecSerial_ != null ? valueCodecSerial_.getClass().getCanonicalName() : "");
                }
                producer = producerBuilder.build();
                this.provider = provider;
                this.producer = producer;
            } catch (Exception e) {
                if(producer != null){
                    try {
                        producer.close();
                    }
                    catch (Exception ex){
                        
                    }
                }
                throw new RockemqException(e);
            }
        }


	}

    private Message buildMessage(final String topic, final String liteTopic,final Object keys, final Object data, String tag){
        if(provider == null){
            throw new RockemqException("RocketmqProductor has not been initialized");
        }
        byte[] body = valueCodecSerial_.serial(data);
        MessageBuilder messageBuilder = null;
		
		if(liteTopic != null && !liteTopic.equals("")){
			messageBuilder = provider.newMessageBuilder()
					.setTopic(topic).setLiteTopic(liteTopic)
					.setBody(body != null ? body : new byte[0]);
		}
		else{
			messageBuilder = provider.newMessageBuilder()
					.setTopic(topic)
					.setBody(body != null ? body : new byte[0]);
		}
        if(SimpleStringUtil.isNotEmpty(tag)){
            messageBuilder.setTag(tag);
        }
        if(keys != null){
            String key = keyCodecSerial_.serial(keys);
            if(SimpleStringUtil.isNotEmpty(key)){
                messageBuilder.setKeys(key);
            }
        }
        return messageBuilder.build();
    }

    private static Throwable unwrap(Throwable throwable){
        Throwable result = throwable;
        while((result instanceof CompletionException || result instanceof ExecutionException) && result.getCause() != null){
            result = result.getCause();
        }
        return result;
    }

    /**
     * 异步发送消息，callback为null时等同于oneway发送（忽略发送结果，仅记录发送异常日志）
     */
    private SendReceipt doSendAsync(final Message msg, final SendCallback callback){
        try {
            CompletableFuture<SendReceipt> future = producer.sendAsync(msg);
            if(callback != null) {
                future.whenComplete((sendReceipt, throwable) -> {
                    if(throwable == null) {
                        callback.onSuccess(sendReceipt);
                    }
                    else {
                        callback.onException(unwrap(throwable));
                    }
                });
            }
            else {
                future.whenComplete((sendReceipt, throwable) -> {
                    if(throwable != null) {
                        logger.error("send message async failed,topic:{},messageId:{}", msg.getTopic(), sendReceipt != null ? sendReceipt.getMessageId() : "", unwrap(throwable));
                    }
                });
            }
			return null;
        } catch (Exception e) {
            throw new RockemqException(e);
        }
    }

    private SendReceipt doSendSync(final Message msg){
        try {
            return producer.send(msg);
        } catch (ClientException e) {
            throw new RockemqException(e);
        } catch (Exception e) {
            throw new RockemqException(e);
        }
    }

    public SendReceipt send(final String topic,  final Object data ){
        return send(  topic,  null, data, (String)null, (SendCallback)null);
    }
    public SendReceipt send(final String topic,  final Object data,   SendCallback callback){
        return send(  topic,  null, data, (String)null, callback);
    }

    public SendReceipt sendWithTag(final String topic,  final Object data,String tag,   SendCallback callback){
        return send(  topic,  null, data, tag, callback);
    }

    public SendReceipt sendWithKeys(final String topic, final Object keys, final Object data,  SendCallback callback){
        return send(  topic,  keys, data, (String)null, callback);
    }
    public SendReceipt sendWithTag(final String topic,  final Object data,String tag ){
        return send(  topic,  null, data, tag, (SendCallback)null);
    }

    public SendReceipt sendWithKeys(final String topic, final Object keys, final Object data ){
        return send(  topic,  keys, data, (String)null, (SendCallback)null);
    }


    public SendReceipt sendOneway(final String topic, final Object keys, final Object data, String tag){
        return send(  topic,  keys, data, tag, (SendCallback)null);
    }

    public Producer getProducer() {
        return producer;
    }

    public SendReceipt send(final String topic, final Object keys, final Object data, String tag, SendCallback callback){

		return send(topic, (String)null, keys, data, tag, callback);
	}
	
	public SendReceipt send(final String topic, final String liteTopic,final Object keys, final Object data, String tag, SendCallback callback){
		
		if(sendDatatoRocketmq){
			if(producer != null) {
				Message msg = buildMessage(topic, liteTopic,keys, data, tag);
				return doSendAsync(msg, callback);
			}
			else {
				if (logger.isInfoEnabled())
					logger.info("Ignore send Data to Rocketmq:sendDatatoRocketmq={} and producer is null", sendDatatoRocketmq);
			}
		}
		else{
			if(logger.isInfoEnabled())
				logger.info("Ignore send Data to Rocketmq:sendDatatoRocketmq={} ", sendDatatoRocketmq);
		}
		return null;
	}
    public SendReceipt send(Message msg, SendCallback callback){

        if(sendDatatoRocketmq){
            if(producer != null) {
                return doSendAsync(msg, callback);
            }
            else {
                if (logger.isInfoEnabled())
                    logger.info("Ignore send Data to Rocketmq:sendDatatoRocketmq={} and producer is null", sendDatatoRocketmq);
            }
        }
        else{
            if(logger.isInfoEnabled())
                logger.info("Ignore send Data to Rocketmq:sendDatatoRocketmq={} ", sendDatatoRocketmq);
        }
        return null;
    }
    public SendReceipt sendSynWithKeys(final String topic, final Object keys, final Object data){
        return send(  topic,  keys,   data, (String)null);
    }
    public SendReceipt sendSynWithTag(final String topic,   final Object data, String tag){
        return send(  topic,  null,   data, tag);
    }
    public SendReceipt send(Message msg,
                           long timeout){
        if(timeout > 0 && logger.isDebugEnabled()){
            logger.debug("rocketmq-client-java send timeout is configured by requestTimeout of RocketmqProductor, ignore timeout:{}", timeout);
        }
        return send(msg);
    }
    public SendReceipt sendSyn(final String topic, final Object data){
        return send( topic, null, data, (String)null);
    }
    public SendReceipt send(final String topic, final Object keys, final Object data, String tag){

        if(sendDatatoRocketmq){
            if(producer != null) {
                Message msg = buildMessage(topic, null,keys, data, tag);
                return doSendSync(msg);
            }
            else {
                if (logger.isInfoEnabled())
                    logger.info("Ignore send Data to Rocketmq:sendDatatoRocketmq={} and producer is null", sendDatatoRocketmq);
            }
        }
        else{
            if(logger.isInfoEnabled())
                logger.info("Ignore send Data to Rocketmq:sendDatatoRocketmq={} ", sendDatatoRocketmq);
        }
        return null;
    }

    public SendReceipt send(Message msg){
        if(sendDatatoRocketmq){
            if(producer != null) {
                return doSendSync(msg);
            }
            else {
                if (logger.isInfoEnabled())
                    logger.info("Ignore send Data to Rocketmq:sendDatatoRocketmq={} and producer is null", sendDatatoRocketmq);
            }
        }
        else{
            if(logger.isInfoEnabled())
                logger.info("Ignore send Data to Rocketmq:sendDatatoRocketmq={} ", sendDatatoRocketmq);
        }
        return null;
    }



	public Map<String,Object> getProductorPropes() {
		return productorPropes;
	}
   
	public void setProductorPropes(Map<String,Object> productorPropes) {
		this.productorPropes = productorPropes;
	}

	public boolean isSendDatatoRocketmq() {
		return sendDatatoRocketmq;
	}

	public void setSendDatatoRocketmq(boolean sendDatatoRocketmq) {
		this.sendDatatoRocketmq = sendDatatoRocketmq;
	}


    public void setAccessKey(String accessKey) {
        this.accessKey = accessKey;
    }

    public void setSecretKey(String secretKey) {
        this.secretKey = secretKey;
    }

    public String getSecurityToken() {
        return securityToken;
    }

    public void setSecurityToken(String securityToken) {
        this.securityToken = securityToken;
    }

    public String getSignature() {
        return signature;
    }

    public void setSignature(String signature) {
        this.signature = signature;
    }

    public Boolean getEnableSsl() {
        return enableSsl;
    }

    public void setEnableSsl(Boolean enableSsl) {
        this.enableSsl = enableSsl;
    }
}
