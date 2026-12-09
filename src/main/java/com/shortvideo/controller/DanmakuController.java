package com.shortvideo.controller;


import com.shortvideo.common.Result;
import com.shortvideo.pojo.dto.danmaku.DanmakuSendDTO;
import com.shortvideo.pojo.entity.DanmakuBlockWord;
import com.shortvideo.pojo.vo.danmaku.DanmakuVO;
import com.shortvideo.services.DanmakuServices;
import com.shortvideo.util.CurrentHolderUtil;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
public class DanmakuController {

    private final DanmakuServices danmakuServices;
    public DanmakuController(DanmakuServices danmakuServices) {
        this.danmakuServices = danmakuServices;
    }

    // 发送弹幕
    @PostMapping("/api/danmaku/send")
    public Result<DanmakuVO> send(@Valid @RequestBody DanmakuSendDTO danmakuSendDTO){
        Long userId = CurrentHolderUtil.getCurrent();
        if(userId == null) return Result.error(401, "用户未登录");
        return Result.success(danmakuServices.send(userId, danmakuSendDTO));
    }


    // 拉取某个视频的弹幕 （不传区间就全量，前端自己按 timeMs 排队）
    @GetMapping("/api/video/{videoId}/danmaku")
    public Result<List<DanmakuVO>> getDanmaku(@PathVariable(name = "videoId") Long videoId,
                                              @RequestParam(required = false) Integer fromMs,
                                              @RequestParam(required = false) Integer toMs,
                                              @RequestParam(required = false) Integer limit){
        return Result.success(danmakuServices.listByVideoId(videoId, fromMs, toMs, limit));
    }

    // 我的屏蔽词列表
    @GetMapping("/api/danmaku/block")
    public Result<List<DanmakuBlockWord>> blockWords(){
        Long userId = CurrentHolderUtil.getCurrent();
        if(userId == null) {
            return Result.error(401, "用户未登录");
        }
        return Result.success(danmakuServices.listBlockWords(userId));
    }

    // 添加一个屏蔽词
    @PostMapping("/api/danmaku/block")
    public Result<DanmakuBlockWord> addBlockWord(@RequestBody Map<String,String> body){
        Long userId = CurrentHolderUtil.getCurrent();
        if(userId == null){
            return Result.error(401, "用户未登录");
        }
        return Result.success(danmakuServices.addBlockWord(userId,body == null ? null :body.get("word") ));
    }


    // 删除一个屏蔽词
    @DeleteMapping("/api/danmaku/block/{id}")
    public Result<Boolean> deleteBlockWord(@PathVariable Long id){
        Long userId = CurrentHolderUtil.getCurrent();
        if(userId == null){
            return Result.error(401, "用户未登录");
        }
        return Result.success(danmakuServices.removeBlockWord(userId, id));
    }
}
