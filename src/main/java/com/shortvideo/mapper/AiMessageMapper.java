package com.shortvideo.mapper;

import com.shortvideo.pojo.entity.ai.AiConversation;
import com.shortvideo.pojo.entity.ai.AiMessage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface AiMessageMapper {
    // 根据用户ID和客户端消息ID查询AI消息是否存在
    AiMessage selectByClientMsgId(@Param("userId") Long userId, @Param("clientMsgId") String clientMsgId);

    // 插入AI消息
    void insert(AiMessage aiMessage);

    // 更新AI消息为完成状态
    void finish(AiMessage update);

    //取最近N条消息记录
    List<AiMessage> selectRecent(@Param("conversationId") Long conversationId,
                                 @Param("limit") int limit);

    // 根据ID和用户ID查询消息列表
    List<AiMessage> selectMessages(@Param("conversationId") Long id, @Param("lastId") Long lastId, @Param("limit") int i, @Param("userId")  Long userId);

    // 根据ID查询消息
    AiMessage selectById(Long regenerateMessageId);

    // 根据ID更新消息状态
    void updateAiMessageStatusById(@Param("regenerateMessageId") Long regenerateMessageId,@Param("status") String streaming,@Param("userId") Long userId,@Param("conversationId") Long conversationId);

    // 根据用户ID和AI消息ID和会话ID查找最近的一条用户消息
    AiMessage selectByUserIdAndMessageId(@Param("userId") Long userId, @Param("regenerateMessageId") Long regenerateMessageId, @Param("conversationId") Long conversationId);

    // 根据消息ID、用户ID和会话ID查找所属助手
    AiConversation selectOwnedAssistant(@Param("messageId") Long messageId, @Param("userId") Long userId, @Param("conversationId") Long conversationId);

    // 取最近N条消息记录，但不包括ID （重新生成拼历史用）
    List<AiMessage> selectRecentBefore(@Param("conversationId") Long conversationId, @Param("beforeId") Long beforeId, @Param("historyLimit") int historyLimit);

    //取某个会话里ID大于水位线的消息(正序) 摘要消费者
    List<AiMessage> selectAfter(@Param("conversationId") Long conversationId,
                                @Param("afterId") Long afterId,
                                @Param("limit") int limit);

    // 计算有效消息数量
    int countMessages(@Param("conversationId") Long conversationId, @Param("userId") Long userId, @Param("coveredUntilId") Long coveredUntilId);

    // 给每条消息打反馈
    int updateFeedback(@Param("messageId") Long messageId, @Param("userId") Long userId, @Param("feedback") Integer feedback, @Param("reason") String reason);

    // 标记 stale 消息为失败
    int failStale(@Param("localDateTime") LocalDateTime localDateTime);

    // 根据消息ID查询前一条用户消息
    AiMessage selectQuestionBefore(Long messageId);
}
