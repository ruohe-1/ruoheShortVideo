package com.shortvideo.mapper;

import org.apache.ibatis.annotations.MapKey;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface AiMetricsMapper {

    // 今日回答按状态分组： DONE / FAILED / INTERRUPTED
    List<Map<String, Object>> selectTodayStatus(Long userId);

    // 区间内token汇总
    List<Map<String, Object>> selectTokenSum(@Param("days") int d,@Param("userId") Long userId);

    // 首字延迟原始样本
    List<Integer> selectTtftSamples(@Param("days") int d,@Param("userId") Long userId);

    // 回答来源分布：agent / rule / cache
    List<Map<String, Object>> selectRouteCount(@Param("days") int d,@Param("userId") Long userId);

    // 反馈汇总
    List<Map<String, Object>> selectFeedbackSum(@Param("days") int d,@Param("userId") Long userId);

    // 反馈原因分布
    List<Map<String, Object>> selectFeedbackReasons(@Param("days") int d,@Param("limit") int i,@Param("userId") Long userId);

    // 近N天每日趋势
    List<Map<String, Object>> selectDailyTrend(@Param("days") int d,@Param("userId") Long userId);
}
