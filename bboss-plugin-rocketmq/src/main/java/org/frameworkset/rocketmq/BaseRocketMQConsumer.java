package org.frameworkset.rocketmq;

import org.frameworkset.rocketmq.codec.BytesCodecDeserial;
import org.frameworkset.rocketmq.codec.CodecDeserial;
import org.frameworkset.rocketmq.codec.RocketmqCodecUtil;
import org.frameworkset.rocketmq.metrics.MQConsumerMonitor;
import org.frameworkset.spi.support.ApplicationObjectSupport;

import java.util.Map;
 

public class BaseRocketMQConsumer extends ApplicationObjectSupport implements RocketMQListener {
	protected BaseRocketMQConsumerThread baseRocketMQConsumerThread;
	protected String topic;

    protected String accessKey;
    protected String secretKey;
    private String securityToken;
    private String signature;
    protected String endpoints ;
    protected Boolean enableSsl ;
    protected String tag  ;
    /**
     * 命名空间
     */
    private String namespace;
    /**
     * 请求超时时间，单位：毫秒
     */
    private Long requestTimeout = 10000L;
    /**
     * 长轮询等待时间，单位：毫秒
     */
    private Long awaitDuration;
    /**
     * 拉取到的消息在ack前的不可见时长，单位：毫秒
     */
    private Long invisibleDuration;
    /**
     * 是否自动ack，true：消息拉取后立即ack；false：默认手动ack，批量存储成功后才ack
     */
    private Boolean autoAck = false;
    
    private String consumerGroup;
	private long monitorInterval = MQConsumerMonitor.MONITOR_INTERVAL_SECONDS;
	private boolean enableMonitor = true;
	
	
    /**
     * namesrv地址
     */
    private String namesrvAddr ;


    /**
     * CONSUME_FROM_LAST_OFFSET,
     *
     *     @Deprecated
     *     CONSUME_FROM_LAST_OFFSET_AND_FROM_MIN_WHEN_BOOT_FIRST,
     *     @Deprecated
     *     CONSUME_FROM_MIN_OFFSET,
     *     @Deprecated
     *     CONSUME_FROM_MAX_OFFSET,
     *     CONSUME_FROM_FIRST_OFFSET,
     *     CONSUME_FROM_TIMESTAMP,
     */
    private String consumeFromWhere;


    /**
     *      
     *

    BROADCASTING 
     

    CLUSTERING 
     */
    private String messageModel ;
 
    protected  volatile boolean shutdown ;
    private Object shutdownlock = new Object();

	//	private String zookeeperConnect;
	protected Map<String,Object> consumerPropes;
	private boolean autoCommit;
 
    private int oldThreads ;
//	protected ExecutorService executor;
    /**
     * 保留定义
     */
	protected String keyDeserializer;
    /**
     * 对消息内容进行反序列化
     */
	protected String valueDeserializer;

    /**
     * 从rocketmq一次性拉取的最大记录数据，同时也是批量消费的批次大小
     */
    protected Integer maxPollRecords;
	
	public int getReceiveThreadNums() {
		return receiveThreadNums;
	}
	
	public void setReceiveThreadNums(int receiveThreadNums) {
		this.receiveThreadNums = receiveThreadNums;
	}
	
	/**
	 * 消费线程数，用于提升消息接收并发度
	 */
	protected int receiveThreadNums = 3;


	protected Integer workThreads ;
    private Object lock = new Object();
	

	protected Integer workQueue = 100;
 
  
 
	public String getTopic() {
		return topic;
	}
 

	public void setWorkQueue(Integer workQueue) {
		this.workQueue = workQueue;
	}

	public void setWorkThreads(Integer workThreads) {
		this.workThreads = workThreads;
	}

	public Integer getWorkQueue() {
		return workQueue;
	}

	public Integer getWorkThreads() {
		return workThreads;
	}

	public void setKeyDeserializer(String keyDeserializer) {
		this.keyDeserializer = keyDeserializer;
	}

	public String getKeyDeserializer() {
		return keyDeserializer;
	}

	public void setValueDeserializer(String valueDeserializer) {
		this.valueDeserializer = valueDeserializer;
	}

	public String getValueDeserializer() {
		return valueDeserializer;
	}



 
	public void setMaxPollRecords(Integer maxPollRecords) {
		this.maxPollRecords = maxPollRecords;
	}

	public Integer getMaxPollRecords() {
		return maxPollRecords;
	}
//	public KafkaConsumer getConsumer() {
//		return consumer;
//	}

	public void setTopic(String topic) {
		this.topic = topic;
	}

 



	public void setConsumerPropes(Map<String,Object> consumerPropes) {
		this.consumerPropes = consumerPropes;
	}



    public String getNamesrvAddr() {
        return namesrvAddr;
    }

    public void setNamesrvAddr(String namesrvAddr) {
        this.namesrvAddr = namesrvAddr;
    }

    public String getConsumeFromWhere() {
        return consumeFromWhere;
    }

    /**
     * CONSUME_FROM_LAST_OFFSET,
     *
     *     @Deprecated
     *     CONSUME_FROM_LAST_OFFSET_AND_FROM_MIN_WHEN_BOOT_FIRST,
     *     @Deprecated
     *     CONSUME_FROM_MIN_OFFSET,
     *     @Deprecated
     *     CONSUME_FROM_MAX_OFFSET,
     *     CONSUME_FROM_FIRST_OFFSET,
     *     CONSUME_FROM_TIMESTAMP,
     */
    public void setConsumeFromWhere(String consumeFromWhere) {
        this.consumeFromWhere = consumeFromWhere;
    }

    public void shutdown(){
		synchronized (shutdownlock) {
			if(shutdown)
				return;
			shutdown = true;
		}

        synchronized (lock) {
            if (baseRocketMQConsumerThread != null) {
                baseRocketMQConsumerThread.shutdown();
            }
        }
 
	}

	public boolean isShutdown(){
        synchronized (shutdownlock) {
            return shutdown;
        }
	}

//	String topic,String zookeeperConnect, HDFSService logstashService
	
	public BaseRocketMQConsumer() {
	}
	public void init(){
	}
	protected StoreService storeService = null;

    public void run(boolean addShutdownHook){
        final String[] topics = topic.split("\\,"); 
        synchronized (lock) {
            this.baseRocketMQConsumerThread = buildRunnable(0, topics);
            this.baseRocketMQConsumerThread.start();
        }

        if(addShutdownHook) {
//            ShutdownUtil.addShutdownHook(new Runnable() {
//                @Override
//                public void run() {
//                    shutdown();
//                }
//            });
        }
    }

	@Override
	public void run() {

        run(true);

	}
	
     
	protected BaseRocketMQConsumerThread buildRunnable(int partition, String[] topic){
		BaseRocketMQConsumerThread baseRocketMQConsumerThread = new BaseRocketMQConsumerThread(partition,this,topic,storeService);
		if(keyDeserializer != null) {
            baseRocketMQConsumerThread.setKeyCodecDeserial(RocketmqCodecUtil.convertCodecDeserial(keyDeserializer, true,consumerPropes));
        }
        CodecDeserial codecDeserial = RocketmqCodecUtil.convertCodecDeserial(valueDeserializer, true,consumerPropes);
        if(codecDeserial == null){            
            codecDeserial = new BytesCodecDeserial();
        }
		baseRocketMQConsumerThread.setValueCodecDeserial(codecDeserial);
		baseRocketMQConsumerThread.setMaxPollRecords(maxPollRecords);
		baseRocketMQConsumerThread.setWorkThreads(workThreads);
		baseRocketMQConsumerThread.setWorkQueue(workQueue);
        baseRocketMQConsumerThread.setConsumerGroup(this.consumerGroup);
        baseRocketMQConsumerThread.setAccessKey(accessKey);
        baseRocketMQConsumerThread.setSecretKey(secretKey);
        baseRocketMQConsumerThread.setSignature(signature);
        baseRocketMQConsumerThread.setSecurityToken(securityToken);
        baseRocketMQConsumerThread.setTag(tag);
        baseRocketMQConsumerThread.setEnableSsl(enableSsl);
        baseRocketMQConsumerThread.setNamesrvAddr(this.namesrvAddr);
        baseRocketMQConsumerThread.setEndpoints(this.endpoints);
        baseRocketMQConsumerThread.setNamespace(namespace);
        baseRocketMQConsumerThread.setRequestTimeout(requestTimeout);
        baseRocketMQConsumerThread.setAwaitDuration(awaitDuration);
        baseRocketMQConsumerThread.setInvisibleDuration(invisibleDuration);
        baseRocketMQConsumerThread.setAutoAck(autoAck);
        baseRocketMQConsumerThread.setConsumeFromWhere(consumeFromWhere);
        baseRocketMQConsumerThread.setMessageModel(messageModel);
		baseRocketMQConsumerThread.setReceiveThreadNums(receiveThreadNums);
		baseRocketMQConsumerThread.setEnableMonitor(enableMonitor);
		baseRocketMQConsumerThread.setMonitorInterval(monitorInterval);
		return baseRocketMQConsumerThread;
	}

	public boolean isAutoCommit() {
		return autoCommit;
	}

	public void setAutoCommit(boolean autoCommit) {
		this.autoCommit = autoCommit;
	}


    public String getAccessKey() {
        return accessKey;
    }

    public void setAccessKey(String accessKey) {
        this.accessKey = accessKey;
    }

    public String getSecretKey() {
        return secretKey;
    }

    public void setSecretKey(String secretKey) {
        this.secretKey = secretKey;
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

    public Long getAwaitDuration() {
        return awaitDuration;
    }

    public void setAwaitDuration(Long awaitDuration) {
        this.awaitDuration = awaitDuration;
    }

    public Long getInvisibleDuration() {
        return invisibleDuration;
    }

    public void setInvisibleDuration(Long invisibleDuration) {
        this.invisibleDuration = invisibleDuration;
    }

    public Boolean getAutoAck() {
        return autoAck;
    }

    public void setAutoAck(Boolean autoAck) {
        this.autoAck = autoAck;
    }

    public Boolean getEnableSsl() {
        return enableSsl;
    }

    public void setEnableSsl(Boolean enableSsl) {
        this.enableSsl = enableSsl;
    }

    public String getTag() {
        return tag;
    }

    public void setTag(String tag) {
        this.tag = tag;
    }

//    public long getAwaitDuration() {
//        return awaitDuration;
//    }
//
//    public void setAwaitDuration(long awaitDuration) {
//        this.awaitDuration = awaitDuration;
//    }

    public String getConsumerGroup() {
        return consumerGroup;
    }

    public void setConsumerGroup(String consumerGroup) {
        this.consumerGroup = consumerGroup;
    }

    public Map<String,Object> getConsumerPropes() {
        return consumerPropes;
    }

    public String getSignature() {
        return signature;
    }

    public void setSignature(String signature) {
        this.signature = signature;
    }

    public String getSecurityToken() {
        return securityToken;
    }

    public void setSecurityToken(String securityToken) {
        this.securityToken = securityToken;
    }

 

    public String getMessageModel() {
        return messageModel;
    }
	
	public long getMonitorInterval() {
		return monitorInterval;
	}
	
	public void setMonitorInterval(long monitorInterval) {
		this.monitorInterval = monitorInterval;
	}
	
	public boolean isEnableMonitor() {
		return enableMonitor;
	}
	
	public void setEnableMonitor(boolean enableMonitor) {
		this.enableMonitor = enableMonitor;
	}
	
	/**
     *
     *

     BROADCASTING 


     CLUSTERING 
     */
    public void setMessageModel(String messageModel) {
        this.messageModel = messageModel;
    }
}
