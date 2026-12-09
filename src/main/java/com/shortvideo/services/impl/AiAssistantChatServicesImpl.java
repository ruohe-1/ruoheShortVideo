package com.shortvideo.services.impl;


import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shortvideo.client.AiAssistantClient;
import com.shortvideo.governance.AiQuota;
import com.shortvideo.governance.CircuitBreaker;
import com.shortvideo.governance.RedisHealth;
import com.shortvideo.mapper.*;
import com.shortvideo.mq.AiSummaryProducer;
import com.shortvideo.pojo.dto.ai.*;
import com.shortvideo.pojo.entity.UserHigh;
import com.shortvideo.pojo.entity.ai.AiConversation;
import com.shortvideo.pojo.entity.ai.AiConversationSummary;
import com.shortvideo.pojo.entity.ai.AiMessage;
import com.shortvideo.pojo.entity.ai.AiUserProfile;
import com.shortvideo.pojo.vo.CursorPageVO;
import com.shortvideo.pojo.vo.ai.AiConversationVO;
import com.shortvideo.pojo.vo.ai.AiMemoryVO;
import com.shortvideo.pojo.vo.ai.AiMessageVO;
import com.shortvideo.services.AiAssistantChatServices;
import com.shortvideo.sse.SseSink;
import com.shortvideo.util.RedisConstants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

@Service
@Slf4j
public class AiAssistantChatServicesImpl implements AiAssistantChatServices {
    // 老逻辑保留（重新生成时用）
    private static final int HISTORY_LIMIT = 10;
    // 热窗口：最近20条原文
    private static final int WINDOW_LIMIT = 20;
    // 长期画像：最大字符数
    private static final int PROFILE_MAX_CHARS = 500;
    // 长期画像：最小置信度
    private static final double PROFILE_MIN_CONFIDENCE = 0.30;


    @Autowired
    private AiMessageMapper aiMessageMapper;
    @Autowired
    private AiAssistantClient aiAssistantClient;
    @Autowired
    private AiConversationMapper aiConversationMapper;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private AiConversationSummaryMapper aiConversationSummaryMapper;
    @Autowired
    private AiSummaryProducer aiSummaryProducer;
    @Autowired
    private StringRedisTemplate stringRedisTemplate;
    @Autowired
    private AiUserProfileMapper aiUserProfileMapper;
    @Autowired
    private AiQuota aiQuota;
    @Autowired
    private CircuitBreaker circuitBreaker;
    @Autowired
    private AiMetricsMapper aiMetricsMapper;
    @Autowired
    private RedisHealth redisHealth;
    @Autowired
    private UserMapper userMapper;

    private static final int CONVERSATION_DEFAULT = 20;
    private static final int CONVERSATION_MAX = 50;
    private static final int MESSAGE_DEFAULT = 50;
    private static final int MESSAGE_MAX = 100;


    // 处理一次流式对话
    //这里不加事务 因为流会持续几十秒 事务会一直占着数据库连接 不释放 改为各自提交就好
    @Override
    public void streamChat(AssistantChatRequestDTO req, Long userId, SseSink sseSink) throws IOException {
        String clientMsgId = trimToNull(req.getClientMsgId());
        if(clientMsgId != null && clientMsgId.length() > 40){
            clientMsgId = clientMsgId.substring(0, 40);
        }
        // 1. 幂等 同一个clientMsgId 不重复落库(前端网络抖动可能提交多次)
        if(clientMsgId != null){
            AiMessage old = aiMessageMapper.selectByClientMsgId(userId, clientMsgId);
            if(old != null){ //有重复信息
                writeSse(sseSink,"error", Map.of(
                        "code","DUPLICATE",
                        "message","这条消息已经发送过了"
                ));
                return;
            }
        }
        // 2. 判断是新建会话还是旧会话
        AiConversation conversation = null;
        if(req.getConversationId() != null){
            conversation = aiConversationMapper.selectOwned(req.getConversationId(),userId);
            if(conversation == null){ //3. 会话不存在 / 已删除 / 是别人的，都当成同一种错误，不泄露存在性
                writeSse(sseSink,"error",Map.of(
                        "code","NO_CONVERSATION",
                        "message","会话不存在或不属于你"
                ));
                return;
            }
        }
        LocalDateTime now = LocalDateTime.now();
        String title = makeTitle(req.getMessage());//新建或旧会话的标题
        // 4. 新建会话
        if(conversation == null){
            conversation = new AiConversation();
            conversation.setUserId(userId);
            conversation.setTitle(title);
            conversation.setMsgCount(0);
            conversation.setLastMsgTime(now);
            conversation.setDeleted(0); // 0: 未删 1已删
            conversation.setCreatedTime(now);
            aiConversationMapper.insert(conversation); // 插入新会话
        }else if(conversation.getMsgCount() == null || conversation.getMsgCount() == 0){
            // 会话已存在
            // 建了会话但一句话没说：拿第一条消息补标题
            aiConversationMapper.updateTitleIfDefault(conversation.getId(), userId, title);
        }
        //5. 读历史消息 后续组装上下文+插入本轮消息 改为 读摘要 + 水位线之后的历史原文
        AiConversationSummary memory = aiConversationSummaryMapper.selectByConversation(conversation.getId(), userId);
        long coveredUntil = (memory == null || memory.getCoveredUntilId() == null) ? 0L : memory.getCoveredUntilId();
        List<AssistantMessageDTO> history = loadHistory(conversation.getId(), coveredUntil);
        //6. 插入本轮消息
        AiMessage userMessage = new AiMessage();
        userMessage.setConversationId(conversation.getId());
        userMessage.setUserId(userId);
        userMessage.setRole("user");
        userMessage.setContent(req.getMessage());
        userMessage.setStatus("DONE");//STREAMING/DONE/FAILED/INTERRUPTED
        userMessage.setClientMsgId(clientMsgId);
        userMessage.setCreatedTime(now);
        try {
            aiMessageMapper.insert(userMessage);
        }catch (DuplicateKeyException e){
            // 并发下两个请求同时通过上面的查询，唯一键兜底
            // todo 这里可以做redis处理 高并发下，这里存在“查不到但插入时冲突”的并发问题，所以依然要配合唯一索引兜
            writeSse(sseSink,"error",Map.of(
                    "code","DUPLICATE",
                    "message","这条消息已经发送过了"
            ));
            return;
        }
        // 7. 先插入assistant消息占位
        // 流结束前先把行占住 即使java挂了能有记录
        AiMessage assistantMessage = new AiMessage();
        assistantMessage.setConversationId(conversation.getId());
        assistantMessage.setUserId(userId);
        assistantMessage.setRole("assistant");
        assistantMessage.setContent("");
        assistantMessage.setStatus("STREAMING");
        assistantMessage.setCreatedTime(now);
        aiMessageMapper.insert(assistantMessage);
        //8. 组装请求发给python
        req.setUserId(userId);
        req.setHistory(history);
        req.setSummary(memory == null || memory.getSummary() == null ? "" : memory.getSummary());
        AiUserProfile profile = loadProfile(userId);
        req.setProfile(profileText(profile));
        // 置信度一起给 Python：0.30~0.60 之间它会在 prompt 里补一句"画像略旧，以本轮为准"
        req.setProfileConfidence(profile == null || profile.getConfidence() == null
                ? null : profile.getConfidence().doubleValue());
        // 这里不用atomic 原因是 不会发生并发 底层是单线程的流式
        StringBuilder answer = new StringBuilder(); // 把AI吐出来的字拼成一句话
        // atomic 底层是cas(原子性) + volatile 保证可见性 因为正常在多线程环境下，一个线程修改了atomic的值，其他线程没办法立即看到
        // 改用atomic来保证可见性 原理是 底层硬件在变量修改的时候 立刻把这个值写到主存 并让其他线程本地缓存失效(cpu多线程为了快 会临时把值写到自己的寄存器或者缓存里)
        // 而cas是 比如两个线程同时修改一个值，cas会保证只有一个线程能修改成功 原理是 cas会比较内存中的值和线程中的值，如果一样则修改，否则不修改
        AtomicBoolean gotEvent = new AtomicBoolean(false); // 是否收到过事件 使用atomic
        AtomicReference<String> finishReason = new AtomicReference<>("stop"); // 流结束的原因
        AtomicReference<String> modelName = new AtomicReference<>(); // 模型名称
        AtomicReference<String> errorMsg = new AtomicReference<>(); // 错误信息
        String status = "DONE";
        // 工具轨迹：tool_start / tool_end 的 data 原样收起来，流结束一起落库
        List<JsonNode> toolEvents = new ArrayList<>();
        AtomicInteger promptTokens = new AtomicInteger(0); // 提示词 tokens
        AtomicInteger completionTokens = new AtomicInteger(0); // 回答 tokens
        AtomicReference<Integer> ttftMs = new AtomicReference<>(); // 首字毫秒
        AtomicReference<String> route = new AtomicReference<>("agent"); // 路由
        //9. java自己的meta conversationId
        try {
            //熔断闸门：python连接失败3此后后这里直接短路 不然用户要干等 120 秒的 request-timeout 才看到"失败"
            if(!circuitBreaker.allow(CircuitBreaker.PYTHON_AI)){
                writeSse(sseSink, "error", Map.of(
                        "code", "DEGRADED",
                        "message", "Python AI正在恢复中,请稍后再试"
                ));
                errorMsg.set("circuit open");
                status = "FAILED";
            }else {
                Map<String,Object> meta = new HashMap<>();
                meta.put("conversationId",conversation.getId());
                meta.put("messageId",assistantMessage.getId()); // 前端拿它继续重试同一条
                writeSse(sseSink,"meta",meta);
                //10. 边转发边解析
                aiAssistantClient.streamTo(req,sseSink,(event,data) ->{
                    // 回调函数 收到东西执行
                    gotEvent.set(true);
                    JsonNode node = readJson(data); // 解析json转对象
                    if(node == null){
                        return ;
                    }
                    if("delta".equals(event)){// node是一个json对象 .path拿字段而不报错 .asText默认值
                        answer.append(node.path("text").asText(""));
                    }else if("done".equals(event)){
                        finishReason.set(node.path("finishReason").asText(""));
                    }else if("meta".equals(event)){
                        modelName.set(node.path("model").asText(null));
                    }else if("error".equals(event)){
                        errorMsg.set(node.path("message").asText(null));
                    }else if("tool_start".equals(event) || "tool_end".equals(event)){
                        // 只存原始事件，配对交给前端：以后事件里加字段（citation/耗时）后端不用再改
                        toolEvents.add(node);
                    } else if ("usage".equals(event)) {
                        // 一次回答可能调多次模型（agent 循环），Python 那边已经累加好了
                        promptTokens.set(node.path("promptTokens").asInt(0));
                        completionTokens.set(node.path("completionTokens").asInt(0));
                        if(node.hasNonNull("ttftMs")){
                            ttftMs.set(node.path("ttftMs").asInt());
                        }
                        route.set(node.path("route").asText("agent"));
                    }
                });
                // 如果出现了错误
                if(errorMsg.get() != null || answer.isEmpty()){
                    status = "FAILED";
                }
                //熔断记账 真出错了才算失败，正常收尾就把失败计数清零
                if("FAILED".equals(status)){
                    circuitBreaker.onFailure(CircuitBreaker.PYTHON_AI);
                }else {
                    circuitBreaker.onSuccess(CircuitBreaker.PYTHON_AI);
                }
            }
        }catch (IOException e){
            // 有事件说明已经开始了，多半是用户点「停止」/ 关页面；一个事件都没收到，多半是 Python 没起来
            status = gotEvent.get() ? "INTERRUPTED" : "FAILED";
            // 只有"一个事件都没收到"才算 Python 真的挂了；用户主动中断不算故障
            if(!gotEvent.get()){
                circuitBreaker.onFailure(CircuitBreaker.PYTHON_AI);
            }
            log.error("streamChat error", e);
        }finally {
            //11. 更新消息 无论成功中断失败都落库
            saveAssistantResult(assistantMessage.getId(),answer.toString(),status,
                    finishReason.get(),modelName.get(),errorMsg.get(),toToolData(toolEvents),
                    promptTokens.get(), completionTokens.get(), ttftMs.get(), route.get());
            aiConversationMapper.touch(conversation.getId(), userId,2, LocalDateTime.now());
            // 配额扣除
            aiQuota.addTokenDays(userId, (long) (promptTokens.get() + completionTokens.get()));
            // 记忆：重建热窗口（下一轮直接从 Redis 读），再投一条摘要事件
            rebuildWindow(conversation.getId());
            aiSummaryProducer.summary(conversation.getId(), userId);
        }
    }

    // 重建热窗口 数据库最新 20 条重建热窗口：写的频率低，直接重建比增量维护更不容易错
    private void rebuildWindow(Long conversationId) {
        String key = RedisConstants.AI_MEM_WINDOW_PREFIX+conversationId;
        try {
            List<AiMessage> rows = aiMessageMapper.selectRecent(conversationId, WINDOW_LIMIT);
            if(rows == null || rows.isEmpty()){
                return;
            }
            // 抽出来是降序的 转为正序
            Collections.reverse(rows);
            List<String> values = new ArrayList<>();
            for(AiMessage row : rows){
                if(!"user".equals(row.getRole()) && !"assistant".equals(row.getRole())) continue;
                if(row.getContent() == null || row.getContent().isEmpty()) continue;
                Map<String,Object> item = new HashMap<>();
                item.put("id",row.getId());
                item.put("role",row.getRole());
                item.put("content",row.getContent());
                values.add(objectMapper.writeValueAsString(item));
            }
            if(values.isEmpty()){
                return;
            }
            stringRedisTemplate.delete(key);
            stringRedisTemplate.opsForList().rightPushAll(key, values);
            stringRedisTemplate.expire(key, Duration.ofHours(2));
        } catch (Exception e) {
            log.warn("[memory] 重建热窗口失败 conversation={} {} ", conversationId, e.getMessage());
        }
    }

    private String makeTitle(String message) {
        String text = message == null ? "" : message.trim().replaceAll("\\s+"," ");
        if(text.isEmpty()){
            return "新对话";
        }
        return text.length() <= 30 ? text : text.substring(0, 30);
    }

    private JsonNode readJson(Object data) {
        try {
            return objectMapper.readTree(data.toString());
        } catch (IOException e) {
            log.error("SSE data 不是合法 JSON: {}", data);
            return null;
        }
    }

    // java端手写sse 回传自己的meta 跟前置校验失败的error
//    private void writeSse(OutputStream outputStream, String event, Map<String, Object> meta1) throws IOException {
//        String json = objectMapper.writeValueAsString(meta1);
//        outputStream.write(("event: " + event + "\ndata: " + json + "\n\n")
//                .getBytes(StandardCharsets.UTF_8));
//        outputStream.flush();
//    }
    private void writeSse(SseSink sseSink, String event, Map<String, Object> meta1) throws IOException {
        sseSink.send(event, meta1);
    }

    // 保存AI结果
    private void saveAssistantResult(Long messageId, String content, String status, String finishReason, String model, String errorMsg,
                                     String toolData, Integer promptTokens, Integer completionTokens, Integer ttftMs, String route) {
        if(messageId == null){
            return;
        }
        try {
            AiMessage update = new AiMessage();
            update.setId(messageId);
            update.setContent(content == null ? "" : content);
            update.setStatus(status);
            update.setToolData(toolData); // null 时 mapper 里的 <if> 会跳过，不会把老数据清掉
            update.setFinishReason("DONE".equals(status)? finishReason:status.toLowerCase());
            update.setModel(model);
            // 成本：即使为 0 也写，这样"规则直答 / 失败"能明确是 0 而不是没测到
            update.setPromptTokens(promptTokens);
            update.setCompletionTokens(completionTokens);
            update.setTtftMs(ttftMs);
            update.setRoute(route);
            aiMessageMapper.finish(update);
            if(errorMsg != null){
                log.warn("AI 回答失败 id={}, reason={}", messageId, errorMsg);
            }
        }catch (Exception e){
            log.error("AI 消息落库失败 id={}", messageId, e);
        }
    }

    //把本轮下的工具事件转成json字符串 没有工具就是null
    private String toToolData(List<JsonNode> events){
        if(events == null || events.isEmpty()){
            return null;
        }
        try {
            return objectMapper.writeValueAsString(events); // 把工具事件转成json字符串
        }catch (Exception e){
            log.warn("工具轨迹序列化失败，本次不存", e);
            return null;
        }
    }



    // 去除空格
    private String trimToNull(String clientMsgId) {
        if(clientMsgId ==null){
            return null;
        }
        String trimmed = clientMsgId.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    // 获取会话列表
    @Override
    public List<AiConversationVO> listConversations(Long userId, Integer size) {
        if(size == null){
            size = CONVERSATION_DEFAULT;
        }
//        size = Math.min(size, CONVERSATION_MAX);
        // 注意size为null时，Math.min会报错 0
        size = Math.max(1, Math.min(size, CONVERSATION_MAX));
        List<AiConversation> rows = aiConversationMapper.selectConversations(userId, size);
        List<AiConversationVO> result = rows.stream().map(
                row -> {
                    AiConversationVO vo = new AiConversationVO();
                    vo.setId(row.getId());
                    vo.setTitle(row.getTitle() == null ? "新对话" : row.getTitle());
                    vo.setMsgCount(row.getMsgCount());
                    vo.setLastMsgTime(row.getLastMsgTime());
                    vo.setCreatedTime(row.getCreatedTime());
                    return vo;
                }
        ).toList();
        return result;
    }
    // 获取会话消息列表
    @Override
    public CursorPageVO<AiMessageVO> listMessages(Long userId, Long id, Integer size, Long lastId) {
        AiConversation aiConversation = aiConversationMapper.selectOwned(id, userId);
        if(aiConversation == null){
            return new CursorPageVO<>(Collections.emptyList(), null, false, size);
        }
        if(size == null){
            size = MESSAGE_DEFAULT;
        }
        size = Math.max(1, Math.min(size, MESSAGE_MAX));
        List<AiMessage> rows = aiMessageMapper.selectMessages(id, lastId, size+1,userId);
        if(rows == null || rows.isEmpty()){
            return new CursorPageVO<>(Collections.emptyList(), null, false, size);
        }
        boolean hasMore = false;
        if(rows.size() > size){
            hasMore = true;
            rows.remove(rows.size()-1);
        }
        List<AiMessageVO> result = rows.stream().map(
                row -> {
                    AiMessageVO vo = new AiMessageVO();
                    vo.setId(row.getId());
                    vo.setContent(row.getContent() == null ? "" : row.getContent());
                    vo.setRole(row.getRole());
                    vo.setStatus(row.getStatus());
                    vo.setToolData(row.getToolData());
                    vo.setCreatedTime(row.getCreatedTime());
                    vo.setFeedback(row.getFeedback() == null ? 0 : row.getFeedback());
                    vo.setTtftMs(row.getTtftMs() == null ? 0 : row.getTtftMs());
                    vo.setPromptTokens(row.getPromptTokens() == null ? 0 : row.getPromptTokens());
                    vo.setCompletionTokens(row.getCompletionTokens() == null ? 0 : row.getCompletionTokens());
                    return vo;
                }
        ).toList();
        Long newLastId = result.get(result.size() - 1).getId();
        return new CursorPageVO<>(result, newLastId, hasMore, size);
    }

    // 软删除会话
    @Override
    public boolean deleteConversation(Long conversationId, Long userId) {
        AiConversation conversation = aiConversationMapper.selectOwned(conversationId, userId);
        if(conversation == null){
            return false;
        }
        return aiConversationMapper.softDeleteConversation(conversationId,userId) > 0;
    }

    // 重新生成
    @Override
    public void regenerate(RegenerateDTO regenerateDTO, SseSink sseSink) throws IOException {
        Long userId = regenerateDTO.getUserId();
        Long conversationId = regenerateDTO.getConversationId();
        Long messageId = regenerateDTO.getRegenerateMessageId();
        //1. 判断会话是否存在
        if(conversationId == null || messageId == null){
            writeSse(sseSink,"error", Map.of(
                    "code","BAD_REQUEST",
                    "message","参数不完整"
            ));
            return;
        }
        AiConversation conversation = aiMessageMapper.selectOwnedAssistant(messageId, userId, conversationId);
        if(conversation == null){
            writeSse(sseSink,"error", Map.of(
                    "code","NOEXIST",
                    "message","消息不存在"
            ));
            return;
        }
        //2. 判断这条assistant是否属于当前用户会话 改为了三者一起校验了
//        AiMessage aiMessage = aiMessageMapper.selectById(messageId);
//        if(aiMessage == null){
//            writeSse(outputStream,"error", Map.of(
//                    "code","NOEXIST",
//                    "message","消息不存在"
//            ));
//            return;
//        }
        //4. 找到用户信息
        AiMessage userMessage = aiMessageMapper.selectByUserIdAndMessageId(userId, messageId,conversationId);
        //3. 修改状态
        aiMessageMapper.updateAiMessageStatusById(messageId, "STREAMING",userId,conversationId);
        //5. 组装调用信息
//        AiUserProfile userProfile = aiUserProfileMapper.selectByUserId(userId);
        AiConversationSummary memory = aiConversationSummaryMapper.selectByConversation(conversationId, userId);
        long coveredUntil = (memory == null || memory.getCoveredUntilId() == null)
                ? 0L : memory.getCoveredUntilId();
        List<AssistantMessageDTO> history = loadHistoryBefore(conversationId, userMessage.getId(),coveredUntil);
        if(!history.isEmpty()){
            if(history.get(history.size()-1).getRole().equals("assistant")){
                history.remove(history.size() - 1); //去除最后一条AI失败消息
            }
        }
        AssistantChatRequestDTO req = new AssistantChatRequestDTO();
        req.setMessage(userMessage.getContent());
        req.setHistory(history);
        req.setUserId(userId);
        req.setSummary(memory == null || memory.getSummary() == null ? "" : memory.getSummary());
        AiUserProfile p = loadProfile(userId);
        req.setProfile(profileText(p));
        req.setProfileConfidence(p == null || p.getConfidence() == null ? 0.0 : p.getConfidence().doubleValue());
        //6. 调用AI
        StringBuilder result = new StringBuilder();
        AtomicBoolean gotEvent = new AtomicBoolean(false);
        AtomicReference<String> errorMsg = new AtomicReference<>(null);
        AtomicReference<String> modelName = new AtomicReference<>(null);
        AtomicReference<String> finishReason = new AtomicReference<>("stop");
        String status = "DONE";
        List<JsonNode> toolEvents = new ArrayList<>();
        AtomicInteger promptTokens = new AtomicInteger(0);
        AtomicInteger completionTokens = new AtomicInteger(0);
        AtomicReference<Integer> ttftMs = new AtomicReference<>(0);
        AtomicReference<String> route = new AtomicReference<>("agent");
        try {
            Map<String,Object> map = new HashMap<>();
            map.put("conversationId",conversation.getId());
            map.put("messageId",messageId); // 前端拿它继续重试同一条
            writeSse(sseSink, "meta", map);
            aiAssistantClient.streamTo(req, sseSink, (event, data) -> {
                //1. 先设置信号
                gotEvent.set(true);
                JsonNode node = readJson(data);
                if(node == null){
                    return;
                }
                if("error".equals(event)){
                    errorMsg.set(node.get("message").asText(null));
                }else if("meta".equals(event)){
                    modelName.set(node.get("model").asText(null));
                }else if("done".equals(event)){
                    finishReason.set(node.get("finishReason").asText(""));
                }else if("delta".equals(event)){
                    result.append(node.get("text").asText(""));
                }else if("tool_start".equals(event) || "tool_end".equals(event)){
                    toolEvents.add(node);
                }else if("usage".equals(event)){
                    promptTokens.set(node.get("promptTokens").asInt(0));
                    completionTokens.set(node.get("completionTokens").asInt(0));
                    if(node.hasNonNull("ttftMs")){
                        ttftMs.set(node.get("ttftMs").asInt());
                    }
                    route.set(node.get("route").asText("agent"));
                }
            });
            if(errorMsg.get() != null || result.length() == 0){
                status = "FAILED";
            }
        }catch (Exception e){
            status = gotEvent.get() ? "INTERRUPTED" : "FAILED";
            log.error("streamChat error", e);
        }finally {
            saveAssistantResult(messageId, result.toString(), status, finishReason.get(),
                    modelName.get(), errorMsg.get(), toToolData(toolEvents),
                    promptTokens.get(), completionTokens.get(), ttftMs.get(), route.get());
//            aiConversationMapper.touch(conversation.getId(), regenerateDTO.getUserId(),2,LocalDateTime.now());
            aiQuota.addTokenDays(userId, (long) (promptTokens.get() + completionTokens.get()));
            rebuildWindow(conversationId);
            aiSummaryProducer.summary(conversationId, userId);
        }

    }

    // 重命名会话
    @Override
    public boolean renameConversation(Long conversationId, Long userId, ConversationRenameDTO dto) {
        AiConversation conversation = aiConversationMapper.selectOwned(conversationId, userId);
        if(conversation == null){
            return false;
        }
        String title = dto.getTitle().trim();
        if(title.length() > 20){
            title = title.substring(0, 20);

        }
        return aiConversationMapper.updateTitle(conversationId, userId, title) > 0;
    }
    // 清空会话
    @Override
    public boolean clearMemory(Long id, Long userId) {
        if(aiConversationMapper.selectOwned(id,userId) == null){
            return false;
        }
        aiConversationSummaryMapper.deleteByConversation(id, userId);
        stringRedisTemplate.delete(RedisConstants.AI_MEM_WINDOW_PREFIX+id);
        log.info("[memory] 用户清空记忆 conversation={} user={}", id, userId);
        return true;
    }
    // 清空用户长期画像
    @Override
    public void clearProfile(Long userId) {
        if(userId == null){
            return;
        }
        aiUserProfileMapper.clearProfile(userId);
        log.info("[memory] 用户清空长期画像 user={}", userId);
    }

    // 获取会话记忆信息
    @Override
    public AiMemoryVO getMemory(Long userId, Long conversationId) {
        //1. 判断用户是否存在并且登录
        if(userId == null){
            return null;
        }
        //2. 判断当前用户是否拥有这个会话
        if(conversationId == null || aiConversationMapper.selectOwned(conversationId, userId) == null){
            return null;
        }
        AiMemoryVO vo = new AiMemoryVO();
        //3. 根据用户id获取画像
        AiUserProfile aiUserProfile = aiUserProfileMapper.selectByUserId(userId);
        if(aiUserProfile != null){
            vo.setProfile(aiUserProfile.getProfile() == null ? "" : aiUserProfile.getProfile());
            vo.setProfileUpdatedTime(aiUserProfile.getUpdatedTime());
            vo.setProfileConfidence(aiUserProfile.getConfidence() == null
                    ? null : aiUserProfile.getConfidence().doubleValue());
        }
        //4. 获取当前会话摘要
        AiConversationSummary aiConversationSummary = aiConversationSummaryMapper.selectByConversation(conversationId, userId);
        if(aiConversationSummary != null){
            vo.setSummary(aiConversationSummary.getSummary() == null ? "" : aiConversationSummary.getSummary());
            vo.setCoveredUntilId(aiConversationSummary.getCoveredUntilId()  == null ? 0L : aiConversationSummary.getCoveredUntilId());
        }
        //5. 获取当前热窗口原文条数
        try {
            Long len = stringRedisTemplate.opsForList().size(RedisConstants.AI_MEM_WINDOW_PREFIX+conversationId);
            vo.setWindowCount(len == null ? 0: len.intValue());
        }catch (Exception e){ // 失败了就从数据库中取？
            log.warn("[memory] 获取会话记忆信息失败 conversationId={}, {}", conversationId, e.getMessage());
            int count = aiMessageMapper.countMessages(conversationId,userId,vo.getCoveredUntilId());
            vo.setWindowCount(count);
        }
        return vo;
    }

    // 用户反馈
    @Transactional
    @Override
    public boolean feedback(Long userId, Long messageId, Integer feedback, String feedbackReason,Long conversationId) {
        if(userId == null || messageId == null || feedback == null || conversationId == null){
            return false;
        }
        if(feedback != -1 && feedback != 1 && feedback != 0){
            return false;
        }
        String text = ((feedback == -1 && feedbackReason != null && !feedbackReason.trim().isEmpty()) ? feedbackReason.trim() : null);
        if(text != null && text.length() > 40 ){
            text = text.substring(0, 40);
        }
        boolean ok =  aiMessageMapper.updateFeedback(messageId,userId,feedback,text) > 0;
        // 反馈反过来修正画像：点踩说明画像把人带偏了，点赞说明画像有用
        // 这两句只影响"下一次生成时注入与否"，不会改画像正文
        if(feedback == -1){
            aiUserProfileMapper.adjustConfidence(userId, -0.05);
            // todo 这边得同步调清空那一条语义缓存
            AiMessage question = aiMessageMapper.selectQuestionBefore(messageId);
            if(question != null  && question.getContent() != null )
            {
                String invalidate = aiAssistantClient.invalidate(userId, question.getContent());
                log.info("[feedback] 删除语义缓存: {} {}", invalidate, question.getContent());
            }
        }else if (feedback == 1){
            aiUserProfileMapper.adjustConfidence(userId, 0.02);
        }
        return ok;
    }

    // 指标面板信息
    @Override
    public Map<String, Object> metrics(Long userId,int days, Boolean all) {
        //1. 窗口只能1-30天
        int d = Math.min(Math.max(days, 1), 30);
        LocalDate to = LocalDate.now();
        LocalDate from = to.minusDays(d - 1);
        //2. 权限：审核员(2)/管理员(3) 才能看全站，其他人传 all=true 也只当 false
        //   查角色失败按普通用户处理 —— 指标面板不能因为一次查库失败把整个人挡住
        boolean admin = false;
        try {
            UserHigh user = userMapper.findByUserId(userId);
            admin = user != null &&  user.getRole() != null && user.getRole() >= 2;
        }catch (Exception e) {
            log.warn("[metrics] 角色查询失败，按普通用户处理：{}", e.getMessage());
        }
        // 二者都为true才能看全站
        boolean scopeAll = all && admin;
        // scopeUserId = null 代表全站（XML 里 <if> 就不拼 user_id 条件）
        Long scopeUserId = scopeAll ? null : userId;
        Map<String,Object> data = new LinkedHashMap<>();
        // 把视角回给前端：这是唯一真相源，前端开关跟着它对齐，避免"显示全站其实是我自己的"
        data.put("scope", scopeAll ? "all" : "mine");
        data.put("isAdmin", admin);
        Map<String,Object> range = new LinkedHashMap<>();
        range.put("days",d);
        range.put("from",from.toString());
        range.put("to",to.toString());
        data.put("range",range);

        try{
            //2. 今日各状态条数
            long done = 0,failed = 0,interrupted = 0,answers = 0;
            for(Map<String,Object> row: aiMetricsMapper.selectTodayStatus(scopeUserId)){
                String status = String.valueOf(row.get("status"));
                long cnt = num(row.get("cnt"));
                answers += cnt;
                if("DONE".equals(status)) done += cnt;
                else if("FAILED".equals(status)) failed += cnt;
                else if("INTERRUPTED".equals(status)) interrupted += cnt;
            }
            Map<String,Object> today = new LinkedHashMap<>();
            today.put("answers",answers);
            today.put("done",done);
            today.put("failed",failed);
            today.put("interrupted",interrupted);
            data.put("today",today);

            //3. token汇总
            Map<String,Object> sum = aiMetricsMapper.selectTokenSum(d,scopeUserId).get(0);
            long prompt = num(sum == null ? null : sum.get("prompt"));
            long completion = num(sum == null ? null : sum.get("completion"));
            long total = prompt + completion;
            long doneCount = num(sum == null ? null : sum.get("answers"));
            Map<String,Object> tokens = new LinkedHashMap<>();
            tokens.put("prompt",prompt);
            tokens.put("completion", completion);
            tokens.put("total", total);
            tokens.put("avgPerAnswer", doneCount == 0 ? 0 : total / doneCount);
            data.put("tokens", tokens);

            //4. 首字延迟分位
            List<Integer> samples = aiMetricsMapper.selectTtftSamples(d,scopeUserId);
            List<Integer> sorted = samples == null ? new ArrayList<>() : new ArrayList<>(samples);
            Collections.sort(sorted);
            Map<String,Object> ttft = new LinkedHashMap<>();
            ttft.put("p50",percentile(sorted,50)); // 50%分位
            ttft.put("p90",percentile(sorted,90)); // 90%分位
            ttft.put("samples",sorted.size());
            data.put("ttft",ttft);

            //5. 回答来源分布 + 缓存命中率
            long agent = 0,rule = 0,cache = 0,routeTotal = 0;
            for(Map<String,Object> row: aiMetricsMapper.selectRouteCount(d,scopeUserId)){
                String route = String.valueOf(row.get("route"));
                long cnt = num(row.get("cnt"));
                routeTotal += cnt;
                if("rule".equals(route)) rule += cnt;
                else if("cache".equals(route)) cache += cnt;
                else if("agent".equals(route)) agent += cnt;
            }
            Map<String,Object> route = new LinkedHashMap<>();
            route.put("agent",agent);
            route.put("rule",rule);
            route.put("cache",cache);
            data.put("route",route);
            // 缓存命中率
            data.put("cacheHitRate",routeTotal == 0 ? 0D : Math.round(cache * 1000.0 / routeTotal) / 1000.0);

            //6. 反馈
            Map<String,Object> fbSum = aiMetricsMapper.selectFeedbackSum(d,scopeUserId).get(0);
            Map<String,Object> feedback = new LinkedHashMap<>();
            feedback.put("up",num(fbSum == null ? null : fbSum.get("up")));
            feedback.put("down",num(fbSum == null ? null : fbSum.get("down")));
            List<Map<String,Object>> reasons = new ArrayList<>();
            for(Map<String,Object> row : aiMetricsMapper.selectFeedbackReasons(d,5,scopeUserId)){
                Map<String,Object> item = new LinkedHashMap<>();
                item.put("reason",String.valueOf(row.get("reason")));
                item.put("count",num(row.get("cnt")));
                reasons.add(item);
            }
            feedback.put("reasons",reasons);
            data.put("feedback",feedback);

            //7. 每日趋势
            List<Map<String,Object>> trend = new ArrayList<>();
            for(Map<String,Object> row: aiMetricsMapper.selectDailyTrend(d,scopeUserId)){
                Map<String,Object> item = new LinkedHashMap<>();
                item.put("data",String.valueOf(row.get("date")));
                item.put("answers",num(row.get("answers")));
                item.put("failed",num(row.get("failed")));
                item.put("tokens",num(row.get("tokens")));
                trend.add(item);
            }
            data.put("trend",trend);

            //8. 画像健康 衰减的观测面
            Map<String,Object> mem = new LinkedHashMap<>();
            Map<String,Object> pStats = aiUserProfileMapper.selectStats(scopeUserId).get(0);
            mem.put("profiles", num(pStats == null ? null : pStats.get("profiles")));
            mem.put("avgConfidence", pStats == null ? 0D : dbl(pStats.get("avgConfidence")));
            mem.put("lowConfidence", num(pStats == null ? null : pStats.get("lowConfidence")));
            mem.put("summaries", aiConversationSummaryMapper.countAll(scopeUserId));
            data.put("memory", mem);
        }catch (Exception e) {
            //指标面板挂了不能影响对话：返回部分数据 + 一句说明
            log.warn("[metrics] 聚合失败：{}", e.getMessage());
            data.put("error", "部分指标读取失败");
        }

        //9. 依赖状态：熔断器 + Redis 探活
        Map<String, Object> breakers = new LinkedHashMap<>();
        breakers.put("python", circuitBreaker.status(CircuitBreaker.PYTHON_AI));
        breakers.put("memory", circuitBreaker.status(CircuitBreaker.PYTHON_MEMORY));
        breakers.put("knowledge", circuitBreaker.status(CircuitBreaker.PYTHON_KNOWLEDGE));
        breakers.put("redis", redisHealth.isUp() ? "UP" : "DOWN");
        data.put("breakers", breakers);
        return data;
    }

    // /MyBatis 的 sum()/count() 回来可能是 BigDecimal/Long/Integer，统一转 long
    private static long num(Object v){
        if(v == null) return 0L;
        if(v instanceof Number) return ((Number) v).longValue();
        try {
            return Long.parseLong(String.valueOf(v));
        }catch (Exception e){
            return 0L;
        }
    }


    private static double dbl(Object v){
        if(v == null) return 0D;
        if(v instanceof Number) return ((Number) v).doubleValue();
        try {
            return Double.parseDouble(String.valueOf(v));
        }catch (Exception e){
            return 0D;
        }
    }

    // 线性插值算分位： sorted 已升序
    private static long percentile(List<Integer> sorted,int p ){
        if(sorted == null || sorted.isEmpty()) return 0L;
        if(sorted.size() == 1) return sorted.get(0);
        // 获取目标分位下标
        double rank = (p / 100.0) * (sorted.size() - 1);

        int low = (int) Math.floor(rank);
        int high = (int) Math.ceil(rank);
        if(low == high) return sorted.get(low);
        // 线性插值
        return Math.round(sorted.get(low) + (sorted.get(high) - sorted.get(low)) * (rank - low));
    }

    private List<AssistantMessageDTO> loadHistoryBefore(Long conversationId, Long beforeId,Long afterId) {
        return toHistory(aiMessageMapper.selectRecentBefore(conversationId, beforeId, HISTORY_LIMIT),afterId);
    }

    // 从库里读最近N条消息 转成DTO
    private List<AssistantMessageDTO> loadHistory(Long conversationId, Long afterId) {
//        List<AiMessage> rows = aiMessageMapper.selectAfter(conversationId, afterId, HISTORY_LIMIT);
//        return toHistory(rows);
        List<AssistantMessageDTO> fromRedis = readWindow(conversationId, afterId);
        if(!fromRedis.isEmpty())
        {
            return fromRedis;
        }
        return toHistory(aiMessageMapper.selectRecent(conversationId,WINDOW_LIMIT),afterId);
    }

    // AiMessage行 转成python DTO
    private List<AssistantMessageDTO> toHistory(List<AiMessage> rows,long afterId) {
        if (rows == null || rows.isEmpty()) {
            return new ArrayList<>();
        }
        // 抽出来是倒序的，转正序
        Collections.reverse(rows);
        List<AssistantMessageDTO> history = new ArrayList<>();
        for (AiMessage message : rows) {
            if(message.getId() != null && message.getId() <= afterId) continue;
            if (!"user".equals(message.getRole()) && !"assistant".equals(message.getRole())) {
                continue;
            }
            if ("STREAMING".equals(message.getStatus())) {
                continue;
            }
            if (message.getContent() == null || message.getContent().isEmpty()) {
                continue;
            }
            AssistantMessageDTO dto = new AssistantMessageDTO();
            dto.setRole(message.getRole());
            dto.setContent(message.getContent());
            history.add(dto);
        }
        return history;
    }
    // 读长期画像 没有/空的当没记忆
    private AiUserProfile loadProfile(Long userId){
//        try {
//            AiUserProfile aiUserProfile = aiUserProfileMapper.selectByUserId(userId);
//            if(aiUserProfile == null || aiUserProfile.getProfile() == null){
//                return "";
//            }
//            String text = aiUserProfile.getProfile().trim();
//            if(text.isEmpty()){
//                return "";
//            }
//            return text.length() > PROFILE_MAX_CHARS ? text.substring(0, PROFILE_MAX_CHARS) : text;
//        }catch (Exception e){
//            log.warn("[memory] 读长期画像失败 userId={}, {}", userId, e.getMessage());
//            return "";
//        }
        try{
            return aiUserProfileMapper.selectByUserId(userId);
        }catch (Exception e){
            log.warn("[memory] 读长期画像失败 userId={}, {}", userId, e.getMessage());
            return null;
        }
    }

    // 画像文本：低于阈值的直接返回空  等于"这次先别用这份画像"
    private String profileText(AiUserProfile p){
        if(p == null || p.getProfile() == null){
            return "";
        }
        // 置信度太低说明画像旧 宁可不用，也不能拿三周前的偏好回答今天的问题
        if(p.getConfidence() != null && p.getConfidence().doubleValue() < PROFILE_MIN_CONFIDENCE){
            return "";
        }
        String text = p.getProfile().trim();
        if(text.isEmpty()){
            return "";
        }
        return text.length() > PROFILE_MAX_CHARS ? text.substring(0, PROFILE_MAX_CHARS) : text;
    }
    //从redis读热窗口
    private List<AssistantMessageDTO> readWindow(Long conversationId,Long afterId){
        List<AssistantMessageDTO> out = new ArrayList<>();
        try {
            List<String> raw = stringRedisTemplate.opsForList()
                    .range(RedisConstants.AI_MEM_WINDOW_PREFIX+conversationId,0,-1);
            if(raw == null || raw.isEmpty()){
                return out;
            }
            for(String r : raw){
                JsonNode node = objectMapper.readTree(r);
                if(node.path("id").asLong(0) <= afterId) continue;// 已经被摘要覆盖
                String role = node.path("role").asText("");
                String content = node.path("content").asText("");
                if(!"user".equals(role) && !"assistant".equals(role)) continue;
                if(content.isEmpty()) continue;
                AssistantMessageDTO dto = new AssistantMessageDTO();
                dto.setRole(role);
                dto.setContent(content);
                out.add(dto);
            }
        }catch (Exception e){
            // Redis 挂了就当没有，直接走数据库（记忆是优化，不是依赖）
            log.warn("[memory] 读热窗口失败 conversationId={}, {}", conversationId, e.getMessage());
            return new ArrayList<>();
        }
        return out;
    }
}
