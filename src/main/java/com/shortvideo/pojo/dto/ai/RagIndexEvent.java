package com.shortvideo.pojo.dto.ai;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/*
RAG索引事件 (rabbitmq)
消息里只放引用 不放正文
正文消费的时候得去数据库里取 队列里躺多久都不会把旧标题写进索引
 */
@Data
@AllArgsConstructor
@Builder// 构建器 传参时能指定字段并且可以链式调用
@NoArgsConstructor
public class RagIndexEvent {
    private String action; // upsert/delete
    private String source; // video / doc
    private String sourceId; //来源ID
    private Integer attempts; // 重试次数

    public static RagIndexEvent upsert(String source,String sourceId){
        return RagIndexEvent.builder()
                .action("upsert").source(source).sourceId(sourceId).attempts(0).build();
    }
    public static RagIndexEvent delete(String source, String sourceId) {
        return RagIndexEvent.builder()
                .action("delete").source(source).sourceId(sourceId).attempts(0).build();
    }
}
