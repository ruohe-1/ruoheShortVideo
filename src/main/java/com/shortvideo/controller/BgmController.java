package com.shortvideo.controller;


import com.shortvideo.common.Result;
import com.shortvideo.pojo.entity.Bgm;
import com.shortvideo.services.BgmServices;
import com.shortvideo.util.CurrentHolderUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
public class BgmController {

    @Autowired
    private BgmServices bgmServices;

    //发布页/详情页用
    @GetMapping("/api/bgm/list")
    public Result<List<Bgm>> list(){
        return Result.success(bgmServices.listEnabled());
    }

    //后台列表用 包含下架的
    @GetMapping("/api/admin/bgm/list")
    public Result<List<Bgm>> adminList(){
        return Result.success(bgmServices.listAll(CurrentHolderUtil.getCurrent()));
    }

    //管理员上传配乐接口
    @PostMapping("/api/admin/bgm")
    public Result<Bgm> upload(@RequestParam("file")MultipartFile file,
                              @RequestParam("name") String name,
                              @RequestParam(value = "artist",required = false,defaultValue = "") String artist
                              ){
        return Result.success(bgmServices.upload(CurrentHolderUtil.getCurrent(), file, name, artist));
    }

    // 管理员上下架（0 下架 / 1 上架），软删除，不影响历史作品播放
    @PutMapping("/api/admin/bgm/{id}/status")
    public Result<Void> updateStatus(@PathVariable("id") Long id, @RequestParam("status") Integer status) {
        return bgmServices.updateStatus(CurrentHolderUtil.getCurrent(), id, status)
                ? Result.success(null) : Result.error(500, "操作失败");
    }

}
