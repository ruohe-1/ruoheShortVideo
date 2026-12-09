package com.shortvideo.config;


import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {
    // 群消息
    public static final String GROUP_MESSAGE_EXCHANGE = "group_message_exchange";
    public static final String GROUP_MESSAGE_QUEUE = "group_message_queue";
    public static final String GROUP_MESSAGE_ROUTING_KEY = "group.message";
    // 播放量消息
    public static final String VIEW_EXCHANGE = "view.exchange";
    public static final String VIEW_QUEUE = "view.queue";
    public static final String VIEW_ROUTING_KEY = "view.report";

    // AI生成标题交换机
    public static final String AI_TITLE_EXCHANGE = "ai.title.exchange";
    // AI生成标题队列
    public static final String AI_TITLE_QUEUE = "ai.title.queue";
    public static final String AI_TITLE_ROUTING_KEY = "ai.title";
    //RAG索引
    public static final String RAG_INDEX_EXCHANGE = "rag.index.exchange";
    public static final String RAG_INDEX_QUEUE = "rag.index.queue";
    public static final String RAG_INDEX_RETRY_QUEUE = "rag.index.retry.queue";
    public static final String RAG_INDEX_DLX = "rag.index.dlx";
    public static final String RAG_INDEX_DLQ = "rag.index.dlq";
    public static final String RAG_INDEX_ROUTING_KEY = "rag.index";
    // AI会话滚动摘要
    public static final String AI_SUMMARY_EXCHANGE = "ai.summary.exchange";
    public static final String AI_SUMMARY_QUEUE = "ai.summary.queue";
    public static final String AI_SUMMARY_ROUTING_KEY = "ai.summary";
    // AI用户长期画像
    public static final String AI_PROFILE_EXCHANGE = "ai.profile.exchange";
    public static final String AI_PROFILE_QUEUE = "ai.profile.queue";
    public static final String AI_PROFILE_ROUTING_KEY = "ai.profile";
    // 弹幕异步落库
    public static final String DANMAKU_EXCHANGE = "danmaku.exchange";
    public static final String DANMAKU_QUEUE = "danmaku.queue";
    public static final String DANMAKU_ROUTING_KEY = "danmaku.send";

    // 群消息交换机
    @Bean
    public DirectExchange groupMessageExchange(){
        return new DirectExchange(GROUP_MESSAGE_EXCHANGE,true,false);
    }
    // 群消息队列
    @Bean
    public Queue groupMessageQueue() {
        return new Queue(GROUP_MESSAGE_QUEUE, true);
    }
    // 群消息绑定
    @Bean
    public Binding groupMessageBinding(Queue groupMessageQueue, DirectExchange groupMessageExchange){
        return BindingBuilder.bind(groupMessageQueue)
                .to(groupMessageExchange)
                .with(GROUP_MESSAGE_ROUTING_KEY);
    }
    // 播放量消息交换机
    @Bean
    public DirectExchange viewExchange(){
        return new DirectExchange(VIEW_EXCHANGE,true,false);
    }
    // 播放量消息队列
    @Bean
    public Queue viewQueue() {
        return new Queue(VIEW_QUEUE, true);
    }
    // 播放量消息绑定
    @Bean
    public Binding viewBinding(Queue viewQueue, DirectExchange viewExchange){
        return BindingBuilder.bind(viewQueue)
                .to(viewExchange)
                .with(VIEW_ROUTING_KEY);
    }

    // AI生成标题交换机
    @Bean
    public DirectExchange aiTitleExchange(){
        return new DirectExchange(AI_TITLE_EXCHANGE,true,false);
    }
    // AI生成标题队列
    @Bean
    public Queue aiTitleQueue() {
        return new Queue(AI_TITLE_QUEUE, true);
    }
    // AI生成标题绑定
    @Bean
    public Binding aiTitleBinding(Queue aiTitleQueue, DirectExchange aiTitleExchange){
        return BindingBuilder.bind(aiTitleQueue)
                .to(aiTitleExchange)
                .with(AI_TITLE_ROUTING_KEY);
    }

    //RAG索引交换机
    @Bean
    public DirectExchange ragIndexExchange(){
        return new DirectExchange(RAG_INDEX_EXCHANGE,true,false);
    }
    //死信交换机 ：主队列重试耗尽后，消息从这里转进 DLQ
    @Bean
    public DirectExchange regIndexDlx(){
        return new DirectExchange(RAG_INDEX_DLX,true,false);
    }

    @Bean
    public Queue ragIndexQueue(){ //工厂流式写法方便参数多的 普通的写法 return new Queue(RAG_INDEX_QUEUE, true);本质一样
        return QueueBuilder.durable(RAG_INDEX_QUEUE)
                // 没有这两个参数，basicNack(requeue=false) 会直接把消息丢掉
                // 配置死信交换机和路由键 消费者直接拒绝（Nack），且不愿意重试走死信交换机
                .withArgument("x-dead-letter-exchange",RAG_INDEX_DLX) //指定死信交换机
                .withArgument("x-dead-letter-routing-key",RAG_INDEX_DLQ) // 指定死信路由键
                .build();
    }
    /**
     * 延迟重试队列：没有消费者，只靠 TTL 熬 30 秒，
     * 到期后按 x-dead-letter-* 把消息送回主队列。
     * 这样就不需要任何定时器/调度线程。
     */
    @Bean
    public Queue ragIndexRetryQueue() {
        return QueueBuilder.durable(RAG_INDEX_RETRY_QUEUE)
                .withArgument("x-message-ttl", 30_000)//存活时间
                .withArgument("x-dead-letter-exchange", RAG_INDEX_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", RAG_INDEX_ROUTING_KEY)
                .build();
    }
    // 死信队列 ：主队列重试耗尽后，消息从这里转进 DLQ
    @Bean
    public Queue ragIndexDlq(){
        return QueueBuilder.durable(RAG_INDEX_DLQ).build();
    }
    // RAG索引队列 绑定
    @Bean
    public Binding ragIndexBinding() {
        return BindingBuilder.bind(ragIndexQueue()).to(ragIndexExchange()).with(RAG_INDEX_ROUTING_KEY);
    }
    // 死信队列绑定
    @Bean
    public Binding ragIndexDlqBinding(){
        return BindingBuilder.bind(ragIndexDlq()).to(regIndexDlx()).with(RAG_INDEX_DLQ);
    }

    // Ai摘要交换机
    @Bean
    public DirectExchange aiSummaryExchange(){
        return new DirectExchange(AI_SUMMARY_EXCHANGE,true,false);
    }
    // Ai摘要队列
    @Bean
    public Queue aiSummaryQueue() {
        return new Queue(AI_SUMMARY_QUEUE, true);
    }

    // Ai摘要绑定
    @Bean
    public Binding aiSummaryBinding(Queue aiSummaryQueue, DirectExchange aiSummaryExchange){
        return BindingBuilder.bind(aiSummaryQueue)
                .to(aiSummaryExchange)
                .with(AI_SUMMARY_ROUTING_KEY);
    }
    // Ai用户长期画像交换机
    @Bean
    public DirectExchange aiProfileExchange(){
        return new DirectExchange(AI_PROFILE_EXCHANGE,true,false);
    }
    // Ai用户长期画像队列
    @Bean
    public Queue aiProfileQueue() {
        return new Queue(AI_PROFILE_QUEUE, true);
    }
    // Ai用户长期画像绑定
    @Bean
    public Binding aiProfileBinding(Queue aiProfileQueue,DirectExchange aiProfileExchange){
        return BindingBuilder.bind(aiProfileQueue)
                .to(aiProfileExchange)
                .with(AI_PROFILE_ROUTING_KEY);
    }
    // 弹幕异步落库交换机
    @Bean
    public DirectExchange danmakuExchange(){
        return new DirectExchange(DANMAKU_EXCHANGE,true,false);
    }
    // 弹幕异步落库队列
    @Bean
    public Queue danmakuQueue() {
        return new Queue(DANMAKU_QUEUE, true);
    }
    // 弹幕异步落库绑定
    @Bean
    public Binding danmakuBinding(Queue danmakuQueue, DirectExchange danmakuExchange){
        return BindingBuilder.bind(danmakuQueue)
                .to(danmakuExchange)
                .with(DANMAKU_ROUTING_KEY);
    }
}
