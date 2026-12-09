package com.shortvideo.services;

import com.shortvideo.pojo.dto.danmaku.DanmakuSendDTO;
import com.shortvideo.pojo.entity.DanmakuBlockWord;
import com.shortvideo.pojo.vo.danmaku.DanmakuVO;
import jakarta.validation.Valid;

import java.util.List;

public interface DanmakuServices {
    // 发送弹幕
    DanmakuVO send(Long userId, @Valid DanmakuSendDTO danmakuSendDTO);


    // 根据视频id获取弹幕
    List<DanmakuVO> listByVideoId(Long videoId, Integer fromMs, Integer toMs, Integer limit);

    // 获取屏蔽词列表
    List<DanmakuBlockWord> listBlockWords(Long userId);

    // 添加屏蔽词
    DanmakuBlockWord addBlockWord(Long userId, String word);

    // 删除屏蔽词
    Boolean removeBlockWord(Long userId, Long id);
}
