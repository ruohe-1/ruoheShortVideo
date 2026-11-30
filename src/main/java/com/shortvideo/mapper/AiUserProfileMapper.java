package com.shortvideo.mapper;

import com.shortvideo.pojo.entity.ai.AiUserProfile;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface AiUserProfileMapper {
    // 根据用户ID查询用户画像
    AiUserProfile selectByUserId(Long userId);

    // 插入或更新用户画像
    int upsert(AiUserProfile newAiUserProfile);

    // 清空用户画像
    void clearProfile(Long userId);

    // 衰减所有用户画像
    int decayAll();

    // 反馈修正 点踩 -0.05 点赞 +0.02 夹在 0.20~1.00
    int adjustConfidence(@Param("userId") Long userId, @Param("delta") double adjustment);


    // 查指标面板：画像健康度
    List<Map<String, Object>> selectStats(Long userId);

}
