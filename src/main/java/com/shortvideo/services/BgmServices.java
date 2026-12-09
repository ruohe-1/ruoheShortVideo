package com.shortvideo.services;

import com.shortvideo.pojo.entity.Bgm;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface BgmServices {

    // 获取所有启用的配乐
    List<Bgm> listEnabled();

    // 获取所有配乐
    List<Bgm> listAll(Long current);

    // 上传配乐
    Bgm upload(Long current, MultipartFile file, String name, String artist);

    // 更新配乐状态
    boolean updateStatus(Long currentUserId, Long musicId, Integer status);
}
