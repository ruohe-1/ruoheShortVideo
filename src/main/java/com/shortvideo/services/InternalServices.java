package com.shortvideo.services;

import com.shortvideo.pojo.vo.CursorPageVO;
import com.shortvideo.pojo.vo.dashboard.CreatorStatsVO;
import com.shortvideo.pojo.vo.internal.InternalVideoVO;
import com.shortvideo.pojo.vo.internal.ReportVO;
import com.shortvideo.pojo.vo.user.UserSearchVO;
import com.shortvideo.pojo.vo.video.VideoFeedVO;
import com.shortvideo.pojo.vo.video.VideoSearchVO;
import com.shortvideo.pojo.vo.video.VideoSummaryVO;

import java.util.List;

public interface InternalServices {
    CursorPageVO<InternalVideoVO> getPendingVideos(Long lastId,Integer size);

    InternalVideoVO getVideoDetail(Long videoId);

    boolean approveVideo(Long videoId);

    boolean rejectVideo(Long videoId);


    // AI工具调用: 关键词搜索站内视频
    List<VideoSearchVO> searchVideosForTool(String keyword, int limit, Long userId);

    // AI工具调用: 获取视频详情
    VideoFeedVO getVideoDetailForTool(Long videoId, Long userId);

    // AI工具调用: 获取创作者统计信息
    CreatorStatsVO getMyStatsForTool(Long userId);

    // AI工具调用: 获取热门视频
    List<VideoFeedVO> getHotVideosForTool(Long userId, int limit);

    // AI工具调用: 获取视频摘要
    VideoSummaryVO getVideoSummaryForTool(Long videoId, Long userId);

    // AI工具调用: 搜索创作者
    List<UserSearchVO> findCreatorsForTool(String keyword, int limit, Long userId);

//    CursorPageVO<ReportVO> getPendingReports(Long lastId, Integer size);
//
//    boolean approveReport(Long reportId);
//
//    boolean rejectReport(Long reportId);
}
