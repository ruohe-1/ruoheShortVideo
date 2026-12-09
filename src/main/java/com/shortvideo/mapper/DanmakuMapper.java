package com.shortvideo.mapper;


import com.shortvideo.pojo.entity.Danmaku;
import com.shortvideo.pojo.entity.DanmakuBlockWord;
import com.shortvideo.pojo.vo.danmaku.DanmakuVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface DanmakuMapper {
    // 插入弹幕
    void insert(Danmaku danmaku);

    // 根据视频id和时间范围查询弹幕
    List<DanmakuVO> selectByVideoId(@Param("videoId") Long videoId, @Param("fromMs") Integer fromMs, @Param("toMs") Integer toMs, @Param("size") int size);

    // 批量插入弹幕
    void insertBatch(@Param("list") List<Danmaku> batch);

    // 根据用户id查询屏蔽词
    List<DanmakuBlockWord> selectBlockWordsByUserId(Long userId);

    // 插入屏蔽词
    int insertBlockWord(DanmakuBlockWord danmakuBlockWord);

    // 根据id查询屏蔽词
    DanmakuBlockWord selectBlockWordById(Long id);

    // 根据id删除屏蔽词
    int deleteBlockWord(@Param("userId") Long userId, @Param("id")   Long id);

    // 根据用户id和屏蔽词查询
    DanmakuBlockWord selectOne(@Param("userId") Long userId, @Param("newWord") String newWord);

    // 根据用户id查询屏蔽词数量
    int countByUser(Long userId);
}
