package com.shortvideo.controller;

import com.shortvideo.common.Result;
import com.shortvideo.pojo.vo.video.VideoUploadInitVO;
import com.shortvideo.pojo.vo.video.VideoUploadVO;
import com.shortvideo.services.VideoServices;
import com.shortvideo.services.VideoUploadChunkServices;
import com.shortvideo.util.CurrentHolderUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

// 大文件视频分片上传控制器 + 图文上传控制器
// 分片流程 init - chunk - complete
//断点续传 刷新后 GET status 拿到已传分片，只补缺的
@RestController
@RequestMapping("/api/video/upload")
public class VideoUploadController {

    @Autowired
    private VideoUploadChunkServices videoUploadChunkServices;
    @Autowired
    private VideoServices videoServices;

    // 创建会话 size <= 8MB 返回 {mode:"single"}，前端就直接走老的 /api/video/upload
    @PostMapping("/init")
    public Result<Map<String,Object>> init(@RequestBody Map<String,Object> body){
        String fileName = body.get("fileName") == null ? null : String.valueOf(body.get("fileName"));
        long size = Long.parseLong(String.valueOf(body.getOrDefault("size", 0)));
        long chunkSize =  Long.parseLong(String.valueOf(body.getOrDefault("chunkSize", 0)));
        String md5 = (String) body.getOrDefault("md5", null);
        return Result.success(videoUploadChunkServices.init(fileName, size, chunkSize, md5));
    }

    // 分片上传
    @PostMapping("/chunk")
    public Result<Map<String,Object>> chunk(@RequestParam("uploadId") String uploadId,
                                            @RequestParam("chunkIndex") int chunkIndex,
                                            @RequestParam("file")MultipartFile file){
        return Result.success(videoUploadChunkServices.uploadChunk(uploadId, chunkIndex, file));
    }

    // 查看哪些分片已上传 （断点续传用）
    @GetMapping("/status")
    public Result<Map<String,Object>> status(@RequestParam("uploadId") String uploadId){
        return Result.success(videoUploadChunkServices.status(uploadId));
    }

    // 合片+收尾 返回 { videoUrl, taskId }，和 /api/video/upload 的返回完全一样
    @PostMapping("/complete")
    public Result<VideoUploadInitVO> complete(@RequestBody Map<String,Object> body){
        String uploadId = (String) body.get("uploadId");
        Integer duration = body.get("duration") == null ? null : Integer.parseInt(String.valueOf(body.get("duration")));
        return Result.success(videoUploadChunkServices.complete(uploadId, duration));
    }

    // 放弃上传
    @DeleteMapping("/abort")
    public Result<Void> abort(@RequestParam("uploadId") String uploadId){
        videoUploadChunkServices.abort(uploadId);
        return Result.success();
    }

    // 上传图文用 单张图片上传，返回 url（发布时校验归属）
    @PostMapping("/image")
    public Result<String> uploadImage(@RequestParam("file") MultipartFile file){
        if(CurrentHolderUtil.getCurrent() == null) return  Result.error(401, "用户未登录");
        return Result.success(videoServices.uploadImage(file));
    }
}
