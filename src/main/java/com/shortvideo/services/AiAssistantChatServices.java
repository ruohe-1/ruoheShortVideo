package com.shortvideo.services;


import com.shortvideo.pojo.dto.ai.AssistantChatRequestDTO;
import com.shortvideo.pojo.dto.ai.ConversationRenameDTO;
import com.shortvideo.pojo.dto.ai.RegenerateDTO;
import com.shortvideo.pojo.vo.CursorPageVO;
import com.shortvideo.pojo.vo.ai.AiConversationVO;
import com.shortvideo.pojo.vo.ai.AiMemoryVO;
import com.shortvideo.pojo.vo.ai.AiMessageVO;
import com.shortvideo.sse.SseSink;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.io.IOException;
import java.io.OutputStream;
import java.util.List;
import java.util.Map;

public interface AiAssistantChatServices {

    // 处理一次流式对话
    void streamChat(@Valid AssistantChatRequestDTO req, Long userId, SseSink sseSink) throws IOException;

    // 列出最近的会话
    List<AiConversationVO> listConversations(Long userId, Integer size);

    // 列出会话中的消息
    CursorPageVO<AiMessageVO> listMessages(Long userId, Long id, Integer size, Long lastId);

    // 软删除会话
    boolean deleteConversation(Long conversationId, Long userId);

    // 重新生成对话
    void regenerate(@Valid RegenerateDTO regenerateDTO, SseSink sseSink) throws IOException;

    // 重命名会话
    boolean renameConversation(Long id, Long userId, @Valid ConversationRenameDTO dto);

    // 清空会话记忆
    boolean clearMemory(Long id, Long userId);

    // 清除用户长期画像
    void clearProfile(Long userId);

    // 获取会话记忆信息
    AiMemoryVO getMemory(Long userId, Long conversationId);

    // 消息反馈 返回 false 表示这条不是他的回答
    boolean feedback(Long userId, Long messageId, @NotNull(message = "feedback 不能为空") @Min(value = -1, message = "feedback 只能是 -1 / 0 / 1") @Max(value = 1, message = "feedback 只能是 -1 / 0 / 1") Integer feedback, String feedbackReason,Long conversationId);

    // 获取指标面板信息
    Map<String, Object> metrics(Long userId,int days,Boolean all);
}
