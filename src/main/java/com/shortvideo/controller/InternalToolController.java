package com.shortvideo.controller;


import com.shortvideo.common.Result;
import com.shortvideo.mapper.AssistTaskMapper;
import com.shortvideo.pojo.dto.ai.toolDTO.TaskProgressDTO;
import com.shortvideo.pojo.dto.ai.toolDTO.ToolSearchRequestDTO;
import com.shortvideo.pojo.dto.ai.toolDTO.ToolVideoRequestDTO;
import com.shortvideo.pojo.vo.dashboard.CreatorStatsVO;
import com.shortvideo.pojo.vo.user.UserSearchVO;
import com.shortvideo.pojo.vo.video.VideoFeedVO;
import com.shortvideo.pojo.vo.video.VideoSearchVO;
import com.shortvideo.pojo.vo.video.VideoSummaryVO;
import com.shortvideo.services.InternalServices;
import com.shortvideo.sse.SseBus;
import com.shortvideo.util.RedisConstants;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;


//python agent调用工具时的内部接口
// 例如：/internal/tool/searchVideos 不是/api/** 没有jwt拦截
// 内网只能靠共享命令 X-Internal-token 验证
@RestController
@RequestMapping("/internal/tool")
@Slf4j
public class InternalToolController {

    @Value("${ai.internal-token}")
    private String internalToken;


    @Autowired
    private InternalServices internalServices;
    @Autowired
    private AssistTaskMapper assistTaskMapper;
    @Autowired
    private SseBus sseBus;

    //口令校验
    private boolean forbidden(String token){
        return internalToken == null || !internalToken.equals(token);
    }

    // 搜索视频工具
    @PostMapping("/searchVideos")
    public Result<List<VideoSearchVO>> searchVideos(
            @RequestHeader(value = "X-Internal-Token" , required = false) String token,
            @RequestBody ToolSearchRequestDTO req){
        if(forbidden(token)){
            log.warn("内部调用工具被拒绝:token不匹配");
            return Result.error(403,"forbidden");
        }
        log.info("ai调用工具了 {}", token);
        if(req.getUserId() == null){
            return Result.error(400, "userId不能为空");
        }

        int limit = req.getLimit() == null ? 5 : req.getLimit();
        List<VideoSearchVO> videos = internalServices.searchVideosForTool(
                req.getKeyword(),limit,req.getUserId());

        return Result.success(videos);
    }

    //单个视频详情工具
    @PostMapping("/getVideoDetail")
    public Result<VideoFeedVO> getVideoDetail(
            @RequestHeader(value = "X-Internal-Token",required = false) String token,
            @RequestBody ToolVideoRequestDTO req
            ){
        if(forbidden(token)){
            log.warn("内部调用工具被拒绝:token不匹配");
            return Result.error(403,"forbidden");
        }
        if(req == null || req.getUserId() == null){
            return Result.error(400, "参数错误");
        }
        VideoFeedVO detail = internalServices.getVideoDetailForTool(req.getVideoId(),req.getUserId());
        if(detail == null){
            return Result.error(404, "视频不存在或未过审");
        }

        return Result.success(detail);
    }
    // 站内热榜工具
    @PostMapping("/getHotVideos")
    public Result<List<VideoFeedVO>> getHotVideos(
            @RequestHeader(name = "X-Internal-Token",required = false) String token,
            @RequestBody ToolVideoRequestDTO req
    ){
        if(forbidden(token)){
            log.warn("内部调用工具被拒绝:token不匹配");
            return Result.error(403,"forbidden");
        }
        if(req == null || req.getUserId() == null){
            return Result.error(400, "userId不能为空");
        }
        int limit = req.getLimit() == null ? 5 : req.getLimit();
        List<VideoFeedVO> hotVideos = internalServices.getHotVideosForTool(req.getUserId(), limit);
        if(hotVideos == null || hotVideos.isEmpty()){
            return Result.error(404, "没有找到热榜视频");
        }
        return Result.success(hotVideos);
    }

    // 获取用户站内创作数据
    @PostMapping("getMyStats")
    public Result<CreatorStatsVO> getMyStats(
            @RequestHeader(name = "X-Internal-Token",required = false) String token,
            @RequestBody ToolVideoRequestDTO req
    ){
        if(forbidden(token)){
            log.warn("内部调用工具被拒绝:token不匹配");
            return Result.error(403,"forbidden");
        }
        if(req == null || req.getUserId() == null){
            return Result.error(400, "userId不能为空");
        }
        CreatorStatsVO stats = internalServices.getMyStatsForTool(req.getUserId());
        if(stats == null){
            return Result.error(404, "没有找到用户数据");
        }
        return Result.success(stats);
    }

    // 读视频文案工具 （总结/提炼标签/重写标题）
    @PostMapping("/getVideoSummary")
    public  Result<VideoSummaryVO> getVideoSummary(
            @RequestHeader(value = "X-Internal-Token",required = false) String  token,
            @RequestBody ToolVideoRequestDTO req
    ){
        if(forbidden(token)){
            log.warn("内部调用工具被拒绝:token不匹配");
            return Result.error(403,"forbidden");
        }
        if(req == null || req.getUserId() == null ||req.getVideoId() == null){
            return Result.error(400, "videoId、userId不能为空");
        }
        VideoSummaryVO vo = internalServices.getVideoSummaryForTool(req.getVideoId(),req.getUserId());
        if(vo == null){
            return Result.error(404, "视频不存在或未过审");
        }
        //没文案也回 200，视频本身是存在的
        return Result.success(vo);
    }

    //找创作者工具
    @PostMapping("/findCreators")
    public Result<List<UserSearchVO>> findCreators(
            @RequestHeader(value = "X-Internal-Token",required = false)String token,
            @RequestBody ToolSearchRequestDTO req
    ){
        if(forbidden(token)){
            log.warn("内部调用工具被拒绝:token不匹配");
            return Result.error(403,"forbidden");
        }
        if(req == null || req.getUserId() == null){
            return Result.error(400, "userId不能为空");
        }
        if(req.getKeyword() == null || req.getKeyword().isBlank()){
            return Result.error(400, "keyword不能为空");
        }
        int limit = req.getLimit() == null ? 3 : req.getLimit();
        List<UserSearchVO> creators = internalServices.findCreatorsForTool(req.getKeyword(), limit, req.getUserId());
        if(creators == null || creators.isEmpty()){
            return Result.error(404, "没有找到创作者");
        }
        // 空列表也回 200：让模型自己解释"没找到"，而不是当成接口出错
        return Result.success(creators);
    }


    // 内部接口收进度
    @PostMapping("/taskProgress")
    public Result<Void> taskProgress(@RequestHeader(
            value = "X-Internal-Token",required = false) String token,
                                     @RequestBody TaskProgressDTO req)
    {
        if(forbidden(token))
            return Result.error(403,"forbidden");
        if(req.getTaskId() == null || req.getProgress() == null )
            return  Result.error(400, "taskId/progress 不能为空");
        // 钳制写法/夹逼定理 将一个数夹死
        int progress = Math.max(0,Math.min(88,req.getProgress()));// 88 是 Python 的上限，90 留给"结果整理中"
        String msg = req.getMsg() == null ? "处理中" : req.getMsg();
        // 只更新仍在执行中的任务：迟到上报绝不能把已 SUCCESS 的任务改回 PROCESSING
        int rows = assistTaskMapper.updateProgressIfRunning(req.getTaskId(),progress,msg);
        if(rows == 0){
            // 任务已结束 / 进度比库里还小：库里都不收，事件流更不该收
            return Result.success(null);
        }
        sseBus.sink(RedisConstants.AI_TASK_STREAM_PREFIX + req.getTaskId())
                .send("progress",
                        Map.of("status","PROCESSING","progress",progress,"msg",msg));

        return Result.success(null);
    }

}
