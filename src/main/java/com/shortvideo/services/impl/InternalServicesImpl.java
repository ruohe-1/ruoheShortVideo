package com.shortvideo.services.impl;

import com.shortvideo.client.PythonKnowledgeClient;
import com.shortvideo.mapper.*;
import com.shortvideo.mq.RagIndexProducer;
import com.shortvideo.pojo.dto.ai.KnowledgeUpsertRequestDTO;
import com.shortvideo.pojo.entity.UserHigh;
import com.shortvideo.pojo.entity.ai.AssistTask;
import com.shortvideo.pojo.vo.CursorPageVO;
import com.shortvideo.pojo.vo.ai.AiAuditVO;
import com.shortvideo.pojo.vo.ai.VideoKnowledgeVO;
import com.shortvideo.pojo.vo.dashboard.CreatorStatsVO;
import com.shortvideo.pojo.vo.internal.InternalVideoVO;
import com.shortvideo.pojo.vo.internal.ReportVO;
import com.shortvideo.pojo.vo.user.UserSearchVO;
import com.shortvideo.pojo.vo.video.VideoFeedVO;
import com.shortvideo.pojo.vo.video.VideoSearchVO;
import com.shortvideo.pojo.vo.video.VideoSummaryVO;
import com.shortvideo.services.InternalServices;
import com.shortvideo.services.SocialServices;
import com.shortvideo.services.VideoServices;
import com.shortvideo.util.CurrentHolderUtil;
import com.shortvideo.util.RedisConstants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Slf4j
public class InternalServicesImpl implements InternalServices {
    // core_text 是 OCR 出来的，一篇可能几万字：全塞给模型又贵又容易撑爆上下文
    private static final int CORE_TEXT_MAX = 3000;

    @Autowired
    private VideoMapper videoMapper;
    @Autowired
    private InternalMapper internalMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private SocialMapper socialMapper;
    @Autowired
    private DashboardMapper dashboardMapper;
    @Autowired
    private StringRedisTemplate stringRedisTemplate;
    //    @Autowired
//    private PythonKnowledgeClient pythonKnowledgeClient;
    @Autowired
    private RagIndexProducer ragIndexProducer;
    @Autowired
    private AssistTaskMapper assistTaskMapper;

    //获取待审核视频
    @Override
    public CursorPageVO<InternalVideoVO> getPendingVideos(Long lastId, Integer size) {
        Long userId = CurrentHolderUtil.getCurrent();
        UserHigh user = userMapper.findByUserId(userId);
        if (user == null) return new CursorPageVO<>(null, null, false, 0);
        boolean isInternal = user.getRole() == 2 || user.getRole() == 3;
        if (!isInternal) return new CursorPageVO<>(null, null, false, 0);
        List<InternalVideoVO> internalVideoVOList = videoMapper.findPendingVideos(lastId, size + 1);
        if (internalVideoVOList == null || internalVideoVOList.isEmpty())
            return new CursorPageVO<>(null, null, false, 0);
        boolean hasMore = false;
        if (internalVideoVOList.size() > size) {
            internalVideoVOList.removeLast();
            hasMore = true;
        }
        Long newLastId = internalVideoVOList.get(internalVideoVOList.size() - 1).getVideoId();
        //二开：获取视频ID集合查询AI审核结果
        List<Long> videoIds = internalVideoVOList.stream().map(InternalVideoVO::getVideoId).toList();
        List<AiAuditVO> aiAuditVOList = internalMapper.getAiAuditVOByVideoIds(videoIds);
        if (aiAuditVOList == null || aiAuditVOList.isEmpty())
            return new CursorPageVO<>(internalVideoVOList, newLastId, hasMore, size);
        Map<Long, AiAuditVO> aiAuditVOMap = aiAuditVOList
                .stream()// 使用视频ID作为键，如果存在重复的键，则保留第一个值
                .collect(Collectors.toMap(AiAuditVO::getVideoId, v -> v, (v1, v2) -> v1));
        internalVideoVOList.forEach(v -> {
            AiAuditVO aiAuditVO = aiAuditVOMap.get(v.getVideoId());
            if (aiAuditVO == null) return;
            v.setAiAuditVO(aiAuditVO);
        });
        return new CursorPageVO<>(internalVideoVOList, newLastId, hasMore, size);
    }

    //获取视频详情
    @Override
    public InternalVideoVO getVideoDetail(Long videoId) {
        //1. 审核当前用户
        Long userId = CurrentHolderUtil.getCurrent();
        if (userId == null) throw new RuntimeException("用户未登录");
        UserHigh user = userMapper.findByUserId(userId);
        if (user == null || user.getRole() != 2 && user.getRole() != 3) throw new RuntimeException("无权限查看");
        if (videoId == null) throw new RuntimeException("视频ID为空");
        //1. 判断该视频是否存在
        if (!videoMapper.existsVideoById(videoId)) throw new RuntimeException("视频不存在");
        //2. 获取视频详情
        InternalVideoVO internalVideoVO = videoMapper.getVideoDetail(videoId);
        //3. 二开：获取AI审核结果
        AiAuditVO aiAuditVO = internalMapper.getAiAuditVOByVideoId(videoId);
        if (aiAuditVO != null) internalVideoVO.setAiAuditVO(aiAuditVO);
        return internalVideoVO;
    }

    //审核视频(通过)
    @Override
    public boolean approveVideo(Long videoId) {
        Long userId = CurrentHolderUtil.getCurrent();
        UserHigh user = userMapper.findByUserId(userId);
//        String text = "标题：" + video.getTitle()
//                + "\n标签：" + video.getTags()
//                + "\n分类：" + categoryName
//                + "\n内容：" + coreText      //rag 核心文本
//                + "\n描述：" + truncate(video.getDescription(), 200); // todo 后续异步rag建立索引
        if (user == null || user.getRole() != 2 && user.getRole() != 3) return false;
        int result = internalMapper.approveVideo(videoId, userId);
        if (result <= 0) return false;
        // 只有状态真的从 2 改成 1 了才建索引（重复点通过不会重复写）
        indexVideoForRag(videoId);
        return true;
    }

    //审核视频(拒绝)
    @Override
    public boolean rejectVideo(Long videoId) {
        Long userId = CurrentHolderUtil.getCurrent();
        UserHigh user = userMapper.findByUserId(userId);
        if (user == null || user.getRole() != 2 && user.getRole() != 3) return false;
        int result = internalMapper.rejectVideo(videoId, userId);
        if (result < 0) return false;
        // 之前可能通过过、已经进过索引，下架就得清掉
//        pythonKnowledgeClient.deleteAsync("video", String.valueOf(videoId));
        ragIndexProducer.delete("video", String.valueOf(videoId));
        return true;
    }

    // 为视频建立RAG索引 组装content 丢给后台线程
    private void indexVideoForRag(Long videoId) {
//        try{
//            VideoKnowledgeVO v = internalMapper.selectVideoKnowledge(videoId);
//            if( v == null) return;
//            String content = buildKnowledgeContent(v);
//            if(content.isBlank()){
//                log.warn("[rag] 视频 {} 没有可索引的文本，跳过", videoId);
//                return;
//            }
//            pythonKnowledgeClient.upsertAsync(KnowledgeUpsertRequestDTO.builder()
//                    .source("video")
//                    .sourceId(String.valueOf(videoId))
//                    .title(v.getTitle())
//                    .content(content)
//                    .videoId(videoId)
//                    .authorName(v.getAuthorName())
//                    .taskId(v.getTaskId())
//                    .build()
//            );
//        } catch (Exception e) {
//            // 查库失败也不能影响审核结果
//            log.warn("[rag] 组装视频 {} 索引内容失败: {}", videoId, e.getMessage());
//        }
        // 只投递一条消息： DB查询、正文、http在消费者端
        ragIndexProducer.upsert("video", String.valueOf(videoId));
    }

    // 构建知识内容
    // 顺序有讲究：标题和 core_text 最像"用户会问的内容"，放最前面，
    // 即使后面被截断，检索信号也不会丢。
//    private String buildKnowledgeContent(VideoKnowledgeVO v) {
//        StringBuilder sb = new StringBuilder();
//        appendLine(sb,"标题",v.getTitle());
//        appendLine(sb, "分类", v.getCategoryName());
//        appendLine(sb, "标签", v.getTags());
//        appendLine(sb, "作者", v.getAuthorName());
//        appendLine(sb, "内容", truncate(v.getCoreText(), 6000));
//        appendLine(sb, "描述", truncate(v.getDescription(), 300));
//        return sb.toString().trim();
//    }
//    // 追加一行
//    private void appendLine(StringBuilder sb, String label, String value) {
//        if (value == null || value.isBlank()) return;
//        sb.append(label).append('：').append(value.trim()).append('\n');
//    }
//
//    // 截断文本
//    private String truncate(String text, int max) {
//        if (text == null) return null;
//        String t = text.trim();
//        return t.length() <= max ? t : t.substring(0, max);
//    }


    // AI工具 搜索视频
    @Override
    public List<VideoSearchVO> searchVideosForTool(String keyword, int limit, Long userId) {
        if (keyword == null || keyword.isBlank()) return List.of();
        // 避免limit过大搜空整张表
        int size = Math.min(Math.max(limit, 1), 10);

        List<VideoSearchVO> list = videoMapper.searchVideo(keyword, 0L, size, userId);
        return list == null ? List.of() : list;
    }

    //AI工具 获取视频详情
    @Override
    public VideoFeedVO getVideoDetailForTool(Long videoId, Long userId) {
        if (videoId == null) {
            return null;
        }
        List<VideoFeedVO> list = videoMapper.selectFeedByIds(List.of(videoId), userId);
        return (list == null || list.isEmpty()) ? null : list.get(0);
    }

    //AI工具 获取用户站内创作数据
    @Override
    public CreatorStatsVO getMyStatsForTool(Long userId) {
        if (userId == null) {
            return null;
        }
        return dashboardMapper.getCreatorStatsSummary(userId);
    }

    // AI工具 获取热门视频
    @Override
    public List<VideoFeedVO> getHotVideosForTool(Long userId, int limit) {
        int size = Math.min(Math.max(limit, 1), 10);
        // 热榜是 HotScoreTask 每分钟刷一次的 zset，score 就是热度分，直接取前 N
        Set<String> ids = stringRedisTemplate.opsForZSet()
                .reverseRange(RedisConstants.FEED_HOT_KEY, 0, size - 1);
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        List<Long> videoIds = ids.stream().map(Long::valueOf).toList();
        List<VideoFeedVO> videoFeedVOS = videoMapper.selectFeedByIds(videoIds, userId);
        if (videoFeedVOS == null || videoFeedVOS.isEmpty()) {
            return List.of();
        }
        // SQL 的 in 不保证顺序 这里按热度顺序重排一次
        Map<Long, VideoFeedVO> byId = videoFeedVOS.stream()
                .collect(Collectors.toMap(VideoFeedVO::getVideoId, v -> v, (v1, v2) -> v1));
        List<VideoFeedVO> ordered = new ArrayList<>(videoIds.size());
        videoIds.forEach(videoId -> {
            VideoFeedVO v = byId.get(videoId);
            if (v != null) {
                ordered.add(v);
            }
        });
        return ordered;
    }

    // AI工具 获取视频摘要
    @Override
    public VideoSummaryVO getVideoSummaryForTool(Long videoId, Long userId) {
        if (videoId == null) {
            return null;
        }
        List<VideoFeedVO> videoFeedVO = videoMapper.selectFeedByIds(List.of(videoId), userId);
        if(videoFeedVO == null || videoFeedVO.isEmpty()){
            return null;
        }
        VideoFeedVO v = videoFeedVO.get(0);
        VideoSummaryVO videoSummaryVO = new VideoSummaryVO();
        videoSummaryVO.setVideoId(v.getVideoId());
        videoSummaryVO.setTitle(v.getTitle());
        videoSummaryVO.setCoverUrl(v.getCoverUrl());
        videoSummaryVO.setNickName(v.getNickName());
        videoSummaryVO.setLikeCount(v.getLikeCount());
        videoSummaryVO.setDuration(v.getDuration());
        AssistTask assistTask = assistTaskMapper.selectByVideoId(videoId);
        String core = assistTask == null ? null : assistTask.getCoreText();
        if(core == null || core.isBlank()){ // 视频是有的，只是没文案：hasText=false 让模型说"读不到"，而不是以为视频不存在
            videoSummaryVO.setCoreText(null);
            videoSummaryVO.setTruncated(false);
            videoSummaryVO.setHasText(false);
        }
        core = core.trim();
        boolean truncated = core.length() > CORE_TEXT_MAX ? true : false;
        if(truncated){
            core = cutAtSentence(core, CORE_TEXT_MAX);
        }
        videoSummaryVO.setCoreText(core);
        videoSummaryVO.setTruncated(truncated);
        videoSummaryVO.setHasText(true);
        return videoSummaryVO;
    }

    // AI工具 搜索创作者
    @Override
    public List<UserSearchVO> findCreatorsForTool(String keyword, int limit, Long userId) {
        if(keyword == null || keyword.isBlank() || userId == null)
            return List.of();

        int size = Math.min(Math.max(limit,1),5);
        List<UserSearchVO> vo = userMapper.searchUser(keyword, 0L, size, userId);
        if(vo == null || vo.isEmpty()){
            return List.of();
        }
        // 搜自己没意义，顺手滤掉
        return vo.stream()
                .filter(u -> u.getUserId() != null && !u.getUserId().equals(userId))
                .toList();

    }

    // 在句末标点处截断：宁可少给几十字，也不要让模型读到半个句子后自己脑补
    private String cutAtSentence(String core, int coreTextMax) {
        if(core.length() <= coreTextMax){
            return core;
        }
        int end = coreTextMax;
        //  从 max 往前找最近的句末标点，最多回退 200 字
        for(int i = coreTextMax -1 ; i >= Math.max(0, coreTextMax - 200);i-- ){
            char c = core.charAt(i);
            if (c == '。' || c == '！' || c == '？' || c == '\n'
                    || c == '.' || c == '!' || c == '?') {
                end = i + 1;
                break;
            }
        }
        return core.substring(0, end);
    }

    //获取举报列表
//    @Override
//    public CursorPageVO<ReportVO> getPendingReports(Long lastId, Integer size) {
//        //1. 判断该用户是否是管理员
//        Long userId = CurrentHolderUtil.getCurrent();
//        UserHigh user = userMapper.findByUserId(userId);
//        if(user == null || user.getRole() != 2 && user.getRole() != 3) return new CursorPageVO<>(null, null, false, 0);
//        //2. 获取举报列表
//        List<ReportVO> reportVOList = internalMapper.getPendingReports(lastId, size+1);
//        if(reportVOList == null || reportVOList.isEmpty())  return new CursorPageVO<>(null, null, false, 0);
//        boolean hasMore = false;
//        if(reportVOList.size() > size)
//        {
//            reportVOList.removeLast();
//            hasMore = true;
//        }
//        Long newLastId = reportVOList.get(reportVOList.size()-1).getReportId();
//        return new CursorPageVO<>(reportVOList, newLastId, hasMore, size);
//    }
//    @Transactional
//    @Override
//    public boolean approveReport(Long reportId) {
//        //1. 判断当前用户是否是管理员
//        Long userId = CurrentHolderUtil.getCurrent();
//        UserHigh user = userMapper.findByUserId(userId);
//        if(user == null || user.getRole() != 2 && user.getRole() != 3) return false;
//        //2. 查找记录获取举报类型
//        ReportVO reportVO = internalMapper.getReportById(reportId);
//        if(reportVO == null) return false;
//        Integer targetType = reportVO.getTargetType();
//        LocalDateTime reportTime = LocalDateTime.now();
//        if(targetType == 1)
//        {
//            //3. 删除视频
//            try{
//                videoMapper.deleteVideoById(reportVO.getTargetId());
//                internalMapper.updateStatusById(reportId,userId,reportTime,2);
//                return true;
//            }catch (Exception e)
//            {
//                log.error("删除视频失败", e);
//                throw new RuntimeException("删除视频失败");
//            }
//        }
//        else if(targetType == 2)
//        {
//            //4. 删除评论
//            try {
//                //删除评论
//                socialMapper.deleteComment(reportVO.getTargetId());
//                //删除评论的回复
//                socialMapper.deleteReplyByCommentId(reportVO.getTargetId());
//                internalMapper.updateStatusById(reportId,userId,reportTime,2);
//                return true;
//            } catch (Exception e) {
//                log.error("删除评论失败", e);
//                throw new RuntimeException("删除评论失败");
//            }
//        }
//        else if(targetType == 3)
//        {
//            //5. 冻结用户
//            try{
//                userMapper.freezeUserById(reportVO.getTargetId(), reportTime.plusDays(3));
//                internalMapper.updateStatusById(reportId,userId,reportTime,2);
//                return true;
//            }catch (Exception e)
//            {
//                log.error("冻结用户失败", e);
//                throw new RuntimeException("冻结用户失败");
//            }
//        }
//        return false;
//    }
//
//    @Override
//    public boolean rejectReport(Long reportId) {
//        //1. 判断当前用户是否是管理员
//        Long userId = CurrentHolderUtil.getCurrent();
//        UserHigh user = userMapper.findByUserId(userId);
//        if(user == null || user.getRole() != 2 && user.getRole() != 3) return false;
//        //2. 删除举报记录
//        try{
//            internalMapper.updateStatusById(reportId,userId,LocalDateTime.now(),1);
//            return true;
//        }catch (Exception e)
//        {
//            log.error("删除举报记录失败", e);
//            return false;
//        }

}
