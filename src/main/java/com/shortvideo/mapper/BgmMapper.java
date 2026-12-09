package com.shortvideo.mapper;


import com.shortvideo.pojo.entity.Bgm;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface BgmMapper {
    // 获取所有启用的配乐
    List<Bgm> selectEnabled();

    // 获取所有配乐
    List<Bgm> selectListAll();

    // 根据id获取配乐
    Bgm selectById(Long musicId);

    // 更新配乐状态
    int updateStatus(@Param("musicId") Long musicId, @Param("status")   Integer status);

    // 插入配乐
    void insert(Bgm bgm);
}
