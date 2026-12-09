package com.shortvideo.services.impl;

import com.shortvideo.mapper.BgmMapper;
import com.shortvideo.mapper.UserMapper;
import com.shortvideo.pojo.entity.Bgm;
import com.shortvideo.pojo.entity.UserHigh;
import com.shortvideo.services.BgmServices;
import com.shortvideo.util.AliyunOSSperator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
@Slf4j
public class BgmServicesImpl implements BgmServices {

    // 只放行这几种音频：后面 ffmpeg 直接读、浏览器直接播都没问题
    private static final Set<String> ALLOWED_EXT = Set.of("mp3","m4a","aac","wav","ogg");
    private static final long MAX_SIZE = 50L * 1024 * 1024;
    private static final long MAX_DURATION_MS = 30 * 60 * 1000;// 30分钟
    @Value("${file.ffprobe-path}")
    private String ffprobePath;

    @Autowired
    private BgmMapper bgmMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private AliyunOSSperator aliyunOSSperator;


    // 获取所有启用的配乐
    @Override
    public List<Bgm> listEnabled() {
       return bgmMapper.selectEnabled();
    }

    // 获取所有配乐 包含已经下架的
    @Override
    public List<Bgm> listAll(Long currentUserId) {
        //1. 先校验当前登录用户身份是否合法
        if(currentUserId == null){
            return null;
        }
        UserHigh userHigh = userMapper.findByUserId(currentUserId);
        if(userHigh == null || userHigh.getRole() != 3){
            throw new RuntimeException("无权限");
        }
        //2. 查询所有配乐
        return bgmMapper.selectListAll();
    }

    // 上传配乐
    @Override
    public Bgm upload(Long currentUserId, MultipartFile file, String name, String artist) {
        //1. 校验用户是否合法
        UserHigh userHigh = currentUserId == null ? null : userMapper.findByUserId(currentUserId);
        if(userHigh == null || userHigh.getRole() != 3){
            throw new RuntimeException("您暂无权限");
        }
        //2. 校验文件是否合规
        if(file == null || file.isEmpty()){
            throw new RuntimeException("文件不能为空");
        }
        if(file.getSize() > MAX_SIZE) throw new RuntimeException("文件大小超出限制，不能超过50M");
        if(name == null || name.isBlank()) throw new RuntimeException("曲名不能为空");

        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        int dot = original.lastIndexOf(".");
        String ext = dot > 0 ? original.substring(dot + 1).toLowerCase() : "";
        if(!ALLOWED_EXT.contains(ext)) throw new RuntimeException("只支持 " + ALLOWED_EXT + " 格式");
        //3. 校验作者名
        if(artist == null || artist.isBlank()) artist = "";
        if(name.length() > 60) name = name.substring(0, 60);
        if(artist.length() > 60) artist = artist.substring(0, 60);

        //3.1 先落到临时文件 用ffprobe解析真实时长
        // 只读一次上传内容
        // 坑：MultipartFile.transferTo() 对 Tomcat 的 Part 是"移动"语义，
        //     把临时文件搬走后，再调 file.getInputStream() 会 FileNotFoundException。
        //     所以先一次性读成字节数组，后面探测/上传都从这份内存数据读。
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (Exception e) {
            log.error("[bgm] 读取上传文件失败", e);
            throw new RuntimeException("音频读取失败，请重试");
        }
        //3.2 写临时文件 用ffprobe解析真实时长
        Path tmp = null;
        int durationMs;
        try{
            tmp = Files.createTempFile("bgm-","."+ext);
            Files.write(tmp, bytes);                     // 从字节写，不再动 MultipartFile
            durationMs = probeDurationMs(tmp.toString());
        }catch (Exception e){
            log.error("[bgm] 临时文件写入失败", e);
            throw new RuntimeException("音频读取失败，请重试");
        }finally {
            if(tmp !=null){
                try { java.nio.file.Files.deleteIfExists(tmp); }
                catch (Exception ignore) { }
            }
        }
        if(durationMs <= 0) throw new RuntimeException("无法解析音频时长，请确认文件是有效音频");
        if(durationMs > MAX_DURATION_MS) throw new RuntimeException("音频时长超出限制，不能超过30分钟");

        //4. 上传阿里云
        // 对contentType进行处理 否则OSS 里存成 application/octet-stream 时，部分浏览器 <audio> 不肯播
        String contentType = switch (ext){
            case "mp3" -> "audio/mpeg"; // 等同于 yield  "audio/mpeg"
            case "m4a" -> "audio/mp4";
            case "wav" -> "audio/wav";
//            case "ogg" -> "audio/ogg";
//            default -> throw new RuntimeException("不支持的文件类型");
            default -> "audio/ogg";
        };
        String url;
        try (InputStream in = new ByteArrayInputStream(bytes)) { // 从字节读，不再动 MultipartFile
            url = aliyunOSSperator.upload(in, file.getSize(), contentType, original);
        }catch (Exception e){
            log.error("[bgm] 上传 OSS 失败", e);
            throw new RuntimeException("音频上传失败");
        }
        //5. 落库数据
        Bgm bgm = new Bgm();
        bgm.setName(name);
        bgm.setArtist(artist);
        bgm.setUrl(url);
        bgm.setDurationMs(durationMs); // 前端 audio 元数据拿到的一般是秒（浮点），这里统一收毫秒
        bgm.setCoverUrl("");
        bgm.setStatus(1);
        bgm.setUploaderId(currentUserId);
        bgm.setCreatedTime(LocalDateTime.now());
        bgmMapper.insert(bgm);
        log.info("[bgm] 新增配乐 id={} name={} url={}", bgm.getId(), name, url);
        return bgm;

    }

    // 使用 ffprobe 解析音频时长 （毫秒）
    private int probeDurationMs(String path) {
        try{
            ProcessBuilder pb = new ProcessBuilder(List.of(
                    ffprobePath,"-v","error",
                    "-show_entries","format=duration",// 只看容器总时长
                    "-of","default=nw=1:nk=1",
                    path
            )).redirectErrorStream(true);
            Process process = pb.start();
            // 必须另开线程把输出读空：管道缓冲区满了子进程会卡住，waitFor 就永远等不到
            StringBuilder sb = new StringBuilder();
            Thread drain = new Thread(() -> {
                try (InputStream in = process.getInputStream()){
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = in.read(buf)) != -1){
                        synchronized (sb){
                            sb.append(new String(buf, 0, n, java.nio.charset.StandardCharsets.UTF_8));
                        }
                    }
                }catch (Exception ignore){}
            });
            drain.setDaemon(true);
            drain.start();

            if(!process.waitFor(20, java.util.concurrent.TimeUnit.SECONDS))
            {
                process.destroyForcibly();
                log.warn("[bgm] ffprobe 超时 path={}", path);
                return 0;
            }
            drain.join(1000);

            String out;
            synchronized (sb){
                out = sb.toString().trim();
            }
            if(process.exitValue() != 0 || out.isEmpty()){
                log.warn("[bgm] ffprobe 失败 exit={} out={}", process.exitValue(), out);
                return 0;
            }

            // 输出形如 "183.42"（秒，可能带小数）
            double seconds = Double.parseDouble(out.split("\\R")[0].trim());
            return (int) Math.round(seconds * 1000);
        }catch (Exception e){
            log.warn("[bgm] ffprobe 异常", e);
            return 0;
        }
    }

    @Override
    public boolean updateStatus(Long currentUserId, Long musicId, Integer status) {
        //1. 校验用户是否合法
        UserHigh userHigh = currentUserId == null ? null : userMapper.findByUserId(currentUserId);
        if(userHigh == null || userHigh.getRole() != 3) throw new RuntimeException("无权限");
        //2. 判断乐曲ID是否有效
        Bgm bgm = bgmMapper.selectById(musicId);
        if(bgm == null) throw new RuntimeException("乐曲不存在");
        //3. 更新状态
        if(status == null || (status != 0 && status != 1))  throw new RuntimeException("状态不合法");
        int row = bgmMapper.updateStatus(musicId, status);
        return row > 0;
    }

}
