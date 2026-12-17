package org.frameworkset.rocketmq;



import com.frameworkset.util.SimpleStringUtil;
import org.apache.rocketmq.client.apis.ClientConfiguration;
import org.apache.rocketmq.client.apis.ClientConfigurationBuilder;
import org.apache.rocketmq.client.apis.ClientServiceProvider;
import org.apache.rocketmq.client.apis.StaticSessionCredentialsProvider;
import org.apache.rocketmq.client.apis.consumer.FilterExpression;
import org.apache.rocketmq.client.apis.consumer.FilterExpressionType;
import org.apache.rocketmq.client.apis.consumer.SimpleConsumer;
import org.apache.rocketmq.client.apis.consumer.SimpleConsumerBuilder;
import org.apache.rocketmq.client.apis.message.MessageView;
import org.frameworkset.rocketmq.codec.CodecDeserial;
import org.frameworkset.rocketmq.codec.RocketmqMessage;
import org.frameworkset.rocketmq.metrics.MQConsumerMonitor;
import org.frameworkset.util.concurrent.ThreadPoolFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;

public class BaseRocketMQConsumerThread extends Thread {
	private static final Logger logger = LoggerFactory.getLogger(BaseRocketMQConsumerThread.class);
    private static final int DEFAULT_RECEIVE_MAX_MESSAGE_NUM = 32;
    private static final long DEFAULT_AWAIT_DURATION = 10000L;
    private static final long DEFAULT_INVISIBLE_DURATION = 43200000L;
    private static final long RECEIVE_ERROR_SLEEP_INTERVAL = 1000L;

    private String accessKey;
    private String secretKey;
    private String securityToken;
    private String signature;
 

    /**
     * @deprecated rocketmq-client-java需要配置Proxy的endpoints，namesrvAddr仅作为endpoints未配置时的兼容回退
     */
    @Deprecated
    private String namesrvAddr ;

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
    private Long requestTimeout = 10000L;
    /**
     * 长轮询等待时间，单位：毫秒
     */
    private Long awaitDuration = DEFAULT_AWAIT_DURATION;
    /**
     * 拉取到的消息在ack前的不可见时长，单位：毫秒；未能ack的消息在超时后会被重新投递
     */
    private Long invisibleDuration = DEFAULT_INVISIBLE_DURATION;
    /**
     * 是否自动ack，true：消息拉取后立即ack（处理失败时可能丢消息）；false：默认手动ack，批量存储成功后才ack
     */
    private Boolean autoAck = false;
    
    
    private String consumeFromWhere;



    private String messageModel ;
 
    private Boolean enableSsl ;
    private String tag  ;

    private String consumerGroup;
    
	protected StoreService storeService;
	protected String workThreadname;
	protected String receiveThreadname;
	protected  boolean shutdown ;
	protected BaseRocketMQConsumer consumer;
	private SimpleConsumer simpleConsumer;


    protected String[] topics;


    protected CodecDeserial keyCodecDeserial;
    protected CodecDeserial valueCodecDeserial;
    /**
     * 从rocketmq一次性拉取的最大消息数量，同时也是批量消费的批次大小
     */
	protected Integer maxPollRecords;
    /**
     * 批量处理消息的工作线程数，未配置时在消费线程中同步处理
     */
	protected Integer workThreads ;
    /**
     * 工作线程池队列长度
     */
	protected Integer workQueue = 100;
    /**
     * 工作线程池队列满时的阻塞等待超时时间，-1表示一直等待
     */
	protected long blockedWaitTimeout = -1l;
	
	/**
	 * 消费线程数，用于提升消息接收并发度
	 */
	protected int receiveThreadNums = 3;
	
	/**
	 * 消费线程数，用于提升消息接收并发度
	 */
	protected List<Thread> receiveThreads;
    /**
     * 工作线程池队列满时丢弃日志的告警频率
     */
	protected int warnMultsRejects = 500;
	protected String discardRejectMessage;
	protected ExecutorService workExecutor;
	protected MQConsumerMonitor consumerMonitor;
	private long monitorInterval = MQConsumerMonitor.MONITOR_INTERVAL_SECONDS;
	private boolean enableMonitor = true;
	public boolean isEnableMonitor() {
		return enableMonitor;
	}
	
	public void setEnableMonitor(boolean enableMonitor) {
		this.enableMonitor = enableMonitor;
	}
	

    /**
     * 队列编号
     */
	protected int partition;
	
	public void setReceiveThreadNums(int receiveThreadNums) {
		this.receiveThreadNums = receiveThreadNums;
	}
	
	public void setMonitorInterval(long monitorInterval) {
		this.monitorInterval = monitorInterval;
	}
	
	public long getMonitorInterval() {
		return monitorInterval;
	}
	
	public int getReceiveThreadNums() {
		return receiveThreadNums;
	}
	
	public void setValueCodecDeserial(CodecDeserial valueCodecDeserial) {
        this.valueCodecDeserial = valueCodecDeserial;
    }

    public CodecDeserial getKeyCodecDeserial() {
        return keyCodecDeserial;
    }

    public void setKeyCodecDeserial(CodecDeserial keyCodecDeserial) {
        this.keyCodecDeserial = keyCodecDeserial;
    }

	public BaseRocketMQConsumerThread(int partition, BaseRocketMQConsumer consumer, String[] topics, StoreService storeService) {
		super("RocketmqBatchConsumer-"+topicsStr(topics)+"-p"+partition);
		workThreadname = this.getName() + "-work";
		receiveThreadname = this.getName() + "-receive";
		this.storeService = storeService;
		this.partition = partition;
		this.consumer = consumer;
		this.topics = topics;
		


	}

    public String getConsumeFromWhere() {
        return consumeFromWhere;
    }

    public void setConsumeFromWhere(String consumeFromWhere) {
        this.consumeFromWhere = consumeFromWhere;
    }

    private static String topicsStr(String[] topics){
		StringBuilder builder = new StringBuilder();
		boolean s = false;
		for(String topic:topics) {
			if(!s) {
				builder.append(topic);
				s = true;
			}
			else{
				builder.append(",").append(topic);
			}
		}
		return builder.toString();
	}
 

	public void setWorkThreads(Integer workThreads) {
		this.workThreads = workThreads;
	}


	public Integer getWorkThreads() {
		return workThreads;
	}

	public void setWorkQueue(Integer workQueue) {
		this.workQueue = workQueue;
	}

	public Integer getWorkQueue() {
		return workQueue;
	}

	public long getBlockedWaitTimeout() {
		return blockedWaitTimeout;
	}

	public void setBlockedWaitTimeout(long blockedWaitTimeout) {
		this.blockedWaitTimeout = blockedWaitTimeout;
	}

	public int getWarnMultsRejects() {
		return warnMultsRejects;
	}

	public void setWarnMultsRejects(int warnMultsRejects) {
		this.warnMultsRejects = warnMultsRejects;
	}

	public String getDiscardRejectMessage() {
		return discardRejectMessage;
	}

	public void setDiscardRejectMessage(String discardRejectMessage) {
		this.discardRejectMessage = discardRejectMessage;
	}
 


	public void setMaxPollRecords(Integer maxPollRecords) {
		this.maxPollRecords = maxPollRecords;
	}

	public Integer getMaxPollRecords() {
		return maxPollRecords;
	}

 

 
	private boolean consumerClosed;
	private void closeConsumer(){
		synchronized (this){
			if(consumerClosed)
				return;
			consumerClosed = true;
		}
		try {
			if (this.simpleConsumer != null) {
                simpleConsumer.close();
				logger.info("simpleConsumer[{}] closed topic:{}",workThreadname,topics);
			}
		}
		catch (Exception e){
			logger.warn("simpleConsumer["+workThreadname+"] closed topic:"+topics,e);
		}
	}

	public void shutdown(){
		synchronized (this) {
			if (shutdown)
				return;
			this.shutdown = true;

		}
 


        closeConsumer();
        try {
            this.join();

		}
		catch (Exception e){

		}
		if(workExecutor != null){
			try {
				ThreadPoolFactory.shutdownExecutor(workExecutor);
			}
			catch (Exception e){
				logger.warn("",e);
			}
		}
		if(consumerMonitor != null) {
			this.consumerMonitor.stop();
		}
		

	}

	private String resolveEndpoints(){
		if(SimpleStringUtil.isNotEmpty(endpoints)){
			return endpoints;
		}
		if(SimpleStringUtil.isNotEmpty(namesrvAddr)){
			logger.warn("rocketmq-client-java requires proxy endpoints (such as ip:8080), namesrvAddr[{}] will be used as endpoints, please configure endpoints instead", namesrvAddr);
			return namesrvAddr;
		}
		throw new RockemqException("endpoints is required for Rocketmq consumer");
	}
    
    private FilterExpression buildFilterExpression(){
        String _tag = null;
        if(SimpleStringUtil.isNotEmpty(tag)) {
            _tag = tag;
        }
        else{
            _tag = "*";
        }
        return new FilterExpression(_tag, FilterExpressionType.TAG);
    }

	private synchronized void buildConsumerAndSubscribe()   {
        if(shutdown)
            return;
 
        SimpleConsumer consumer = null;
        try {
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
            if(SimpleStringUtil.isNotEmpty(accessKey)) {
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
            if(workThreads != null && workThreads > 0){
                int queueSize = workQueue != null && workQueue > 0 ? workQueue : 100;
                workExecutor = ThreadPoolFactory.buildThreadPool(workThreadname,
                        discardRejectMessage == null ? "Rocketmq consumer message handle" : discardRejectMessage,
                        workThreads, queueSize, blockedWaitTimeout, warnMultsRejects, true, false);
            }
            FilterExpression filterExpression = buildFilterExpression();
            Map<String, FilterExpression> subscriptionExpressions = new LinkedHashMap<>();
            long awaitMs = awaitDuration != null && awaitDuration > 0 ? awaitDuration : DEFAULT_AWAIT_DURATION;
            for(String topic:topics){
                if(logger.isInfoEnabled()) {
                    logger.info("Subscribe topic:{},tag:{},endpoints:{},namespace:{},requestTimeout:{},awaitDuration:{},invisibleDuration:{},autoAck:{},consumerGroup:{},maxPollRecords:{},workThreads:{},workQueue:{},enableSsl:{},accessKey:{}, secretKey:{}, securityToken:{},signature:{}" +
                                    ",keyCodecDeserial:{},valueCodecDeserial:{}",
                            topic, filterExpression.getExpression(), _endpoints, namespace, requestTimeout, awaitMs, invisibleDuration, autoAck, consumerGroup, maxPollRecords, workThreads, workQueue, enableSsl,
                            accessKey, "******"/*secretKey*/, securityToken, signature,
                            keyCodecDeserial != null ? keyCodecDeserial.getClass().getCanonicalName() : "",
                            valueCodecDeserial != null ? valueCodecDeserial.getClass().getCanonicalName() : ""
                    );
                }
                subscriptionExpressions.put(topic, filterExpression);
            }
            if(SimpleStringUtil.isNotEmpty(consumeFromWhere) && !"CONSUME_FROM_LAST_OFFSET".equals(consumeFromWhere)){
                logger.warn("rocketmq-client-java SimpleConsumer does not support consumeFromWhere[{}], it will be ignored, please reset offset by rocketmq admin tool if needed", consumeFromWhere);
            }
            if(SimpleStringUtil.isNotEmpty(messageModel)){
                logger.warn("rocketmq-client-java SimpleConsumer does not support messageModel[{}], it will be ignored, please configure message model on subscription group of broker", messageModel);
            }
            SimpleConsumerBuilder consumerBuilder = provider.newSimpleConsumerBuilder()
                    .setClientConfiguration(clientConfiguration)
                    .setConsumerGroup(consumerGroup)
                    .setSubscriptionExpressions(subscriptionExpressions)
                    .setAwaitDuration(Duration.ofMillis(awaitMs));
            consumer = consumerBuilder.build();
            this.simpleConsumer = consumer;
			if(enableMonitor) {
				consumerMonitor = new MQConsumerMonitor(this.getName()+"-monitor", monitorInterval);
				consumerMonitor.start();
			}
        }
        catch (Exception e){
            if(consumer != null){
                try{
                    consumer.close();
                }
                catch (Exception ex){
                    
                }
            }
            throw new RockemqException(e);
        }
        
       
	}

	@Override
	public void run() {
        try {
            buildConsumerAndSubscribe();
            if(shutdown){
                return;
            }
            int receiveMaxMessageNum = maxPollRecords != null && maxPollRecords > 0 ? maxPollRecords : DEFAULT_RECEIVE_MAX_MESSAGE_NUM;
            long invisibleMs = invisibleDuration != null && invisibleDuration > 0 ? invisibleDuration : DEFAULT_INVISIBLE_DURATION;
            Duration invisible = Duration.ofMillis(invisibleMs);
			Runnable runnable = new Runnable() {
				@Override
				public void run() {
					while(!shutdown){
						List<MessageView> messageViews;
						try {
							messageViews = simpleConsumer.receive(receiveMaxMessageNum, invisible);
						}
						catch (Throwable e){
							if(shutdown){
								break;
							}
							logger.error("simpleConsumer[{}] receive message from topic:{} failed", workThreadname, Arrays.toString(topics), e);
							sleepQuietly(RECEIVE_ERROR_SLEEP_INTERVAL);
							continue;
						}
						Future<?> future = null;
						if(messageViews != null && !messageViews.isEmpty()){
							// autoAck=true：接收消息后立即ack（自动ack语义，不等业务处理结果），再提交到工作线程池处理
							if(autoAck != null && autoAck){
								ackMessages(simpleConsumer, messageViews);
							}
							try {
								future = handleDatas(workExecutor, simpleConsumer, messageViews);
							}
							catch (Throwable e){
								logger.error("handle batch messages from topic:{} failed", Arrays.toString(topics), e);
							}
						}
						if(shutdown){
							if(future != null){
								try {
									future.get();
								}
								catch (InterruptedException e){
									Thread.currentThread().interrupt();
								}
								catch (ExecutionException e){
									logger.error("handle batch messages from topic:{} failed", Arrays.toString(topics), e.getCause());
								}
							}
							break;
						}
					}
				}
			};
			
			if(receiveThreadNums > 1) {
				List<Thread> threads = new ArrayList<Thread>(receiveThreadNums);
				receiveThreads = threads;
				for (int i = 0; i < receiveThreadNums; i++) {
					Thread thread = new Thread(runnable,receiveThreadname + "-" + i);
					threads.add(thread);
					thread.start();
					
				}
				for(Thread thread : threads) {
					try {
						thread.join();
					}
					catch (InterruptedException e) {
//						Thread.currentThread().interrupt();
					}
				}
			}
			else{
				runnable.run();
			}
            
        }
        catch (Throwable e){
            if(!shutdown){
                logger.error("simpleConsumer[{}] start failed, topic:{}", workThreadname, Arrays.toString(topics), e);
            }
        }
        finally {
            closeConsumer();
        }
	}

    /**
     * 将一次拉取到的消息作为一个批次，提交到工作线程池批量处理，未配置工作线程时在当前线程同步处理；
     * 手动ack模式下批量存储成功后才对消息执行ack，处理失败的消息不ack，等待不可见时间到期后重新投递
     */
    protected Future<?> handleDatas(ExecutorService executor, final SimpleConsumer consumer, final List<MessageView> records){
        if(executor != null) {
            return executor.submit(new Runnable() {
                @Override
                public void run() {
                    try {
                        doHandle(consumer, records);
                    }
                    catch (Throwable e){
                        logger.error("handle batch messages from topic:{} failed", Arrays.toString(topics), e);
                    }
                }
            });
        }
        else{
            doHandle(consumer, records);
            return null;
        }
    }

    private void doHandle(SimpleConsumer consumer, List<MessageView> records){
        try {
            List<RocketmqMessage> messages = new ArrayList<>(records.size());
            for(MessageView record : records){
                messages.add(valueCodecDeserial.deserial(record));
            }
            storeService.store(messages);
            // autoAck=true时已在receive后立即ack，这里仅处理autoAck=false的手动ack：批量存储成功后才ack
            if(autoAck == null || !autoAck){
                ackMessages(consumer, records);
            }
			if(consumerMonitor != null){
				consumerMonitor.addAndGet(messages.size());
			}
        }
        catch (RockemqException e){
            throw e;
        }
        catch (Exception e){
            throw new RockemqException(e);
        }
        catch (Throwable e){
            throw new RockemqException(e);
        }
    }

    private void ackMessages(SimpleConsumer consumer, List<MessageView> records){
        for(MessageView messageView : records){
            try {
                consumer.ackAsync(messageView);
            }
            catch (Throwable e){
                logger.error("ack message failed, topic:{}, messageId:{}", messageView.getTopic(), messageView.getMessageId(), e);
            }
        }
    }

    private static void sleepQuietly(long millis){
        try {
            Thread.sleep(millis);
        }
        catch (InterruptedException e){
            Thread.currentThread().interrupt();
        }
    }

    public String getConsumerGroup() {
        return consumerGroup;
    }

    public void setConsumerGroup(String consumerGroup) {
        this.consumerGroup = consumerGroup;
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
 
    public String getNamesrvAddr() {
        return namesrvAddr;
    }

    public void setNamesrvAddr(String namesrvAddr) {
        this.namesrvAddr = namesrvAddr;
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


    public String[] getTopics() {
        return topics;
    }

    public void setTopics(String[] topics) {
        this.topics = topics;
    }

    public void setSignature(String signature) {
        this.signature = signature;
    }

    public void setSecurityToken(String securityToken) {
        this.securityToken = securityToken;
    }

 

    public String getMessageModel() {
        return messageModel;
    }

    public void setMessageModel(String messageModel) {
        this.messageModel = messageModel;
    }
}
