package com.shortvideo.services;


import com.shortvideo.pojo.vo.video.VideoUploadInitVO;
import com.shortvideo.pojo.vo.video.VideoUploadVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

// 视频分块上传服务类
public interface VideoUploadChunkServices {
    // 初始化分块上传，返回上传会话ID
    Map<String, Object> init(String fileName, long size, long chunkSize, String md5);

    // 上传分块
    Map<String, Object> uploadChunk(String uploadId, int chunkIndex, MultipartFile file);

    // 获取分块上传状态
    Map<String, Object> status(String uploadId);

    // 完成分块上传 返回 { videoUrl, taskId }
    VideoUploadInitVO complete(String uploadId, Integer duration);

    // 放弃上传
    void abort(String uploadId);
}
