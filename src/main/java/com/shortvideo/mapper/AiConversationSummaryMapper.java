package com.shortvideo.mapper;

import com.shortvideo.pojo.entity.ai.AiConversationSummary;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AiConversationSummaryMapper {
    //拿摘要+水位线
    AiConversationSummary selectByConversation(@Param("conversationId") Long conversationId,
                                               @Param("userId") Long userId);

    //有就覆盖、没有就插入（会话级唯一，幂等）
    int upsert(AiConversationSummary summary);

    //清空记忆
    int deleteByConversation(@Param("conversationId") Long conversationId,
                             @Param("userId") Long userId);

    // 根据用户ID查询会话摘要列表
    List<AiConversationSummary> selectRecentByUserId(@Param("userId") Long userId,@Param("limit") int maxSummaries);

    // 统计所有会话摘要数量
    int countAll(Long userId);
}
