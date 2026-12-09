package com.shortvideo.sse;


// 流式输出的出口 以前是一个 OutputStream，现在抽成接口：既可以直连浏览器（单机）， 也可以写进 Redis Stream（多实例，谁都能来读）。
public interface SseSink {

    // 发送事件 data会被序列化成json
    void send(String event,Object data);

    // 发一个事件 data 已经是 JSON 原文（转发 Python 时用，不重新序列化
    void sendRaw(String event,String json);
}
