package com.shortvideo.mapper;


import com.shortvideo.pojo.entity.ai.AiConversation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface AiConversationMapper {
    // 根据会话ID和用户ID查询会话
    AiConversation selectOwned(@Param("id") Long conversationId,@Param("userId") Long userId);

    // 插入会话
    void insert(AiConversation conversation);

    // 更新会话标题
    void updateTitleIfDefault(@Param("id") Long id, @Param("userId") Long userId, @Param("title") String title);

    // 更新会话的最后活动时间(消息数+最后时间)
    void touch(@Param("id") Long id, @Param("userId") Long userId, @Param("delta") int i, @Param("time") LocalDateTime now);

    // 根据用户ID查询会话列表
    List<AiConversation> selectConversations(@Param("userId") Long userId, @Param("size") Integer size);

    // 软删除会话
    int softDeleteConversation(@Param("conversationId") Long conversationId, @Param("userId") Long userId);

    // 重命名会话标题
    int updateTitle(@Param("conversationId") Long conversationId, @Param("userId") Long userId, @Param("title") String title);
}
