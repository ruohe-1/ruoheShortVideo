package com.shortvideo.services.impl;

import com.shortvideo.exceptionHandler.BusinessException;
import com.shortvideo.governance.RateLimiter;
import com.shortvideo.mapper.DanmakuMapper;
import com.shortvideo.mapper.UserMapper;
import com.shortvideo.mapper.VideoMapper;
import com.shortvideo.mq.DanmakuProducer;
import com.shortvideo.pojo.dto.danmaku.DanmakuEvent;
import com.shortvideo.pojo.dto.danmaku.DanmakuSendDTO;
import com.shortvideo.pojo.entity.Danmaku;
import com.shortvideo.pojo.entity.DanmakuBlockWord;
import com.shortvideo.pojo.entity.UserHigh;
import com.shortvideo.pojo.entity.Video;
import com.shortvideo.pojo.vo.danmaku.DanmakuVO;
import com.shortvideo.services.DanmakuServices;
import com.shortvideo.util.CurrentHolderUtil;
import com.shortvideo.util.SensitiveWordFilter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

@Service
@Slf4j
public class DanmakuServicesImpl implements DanmakuServices {

    private static final int MAX_CONTENT_LENGTH = 30;
    // 每个用户对同一个视频：桶容量 5，每分钟最多 20 条
    private static final int BUCKET_CAPACITY = 5;
    private static final int PER_MINUTE = 20;
    // 同一条内容10秒钟内不能重复发
    private static final Duration DUP_TTL = Duration.ofSeconds(10);
    private static final int MAX_QUERY = 3000; // 每次查询最多返回 3000 条
    private static final int MAX_PER_SECOND = 20; // 同一秒最多下发多少条（超出的丢弃，前端看起来就是"没那么糊"
    // 屏蔽词最大长度
    private static final int MAX_BLOCK_WORD_LENGTH = 30;
    // 每人最多屏蔽多少个词
    private static final int MAX_BLOCK_WORDS = 100;
    @Autowired
    private DanmakuMapper danmakuMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private VideoMapper videoMapper;
    @Autowired
    private RateLimiter rateLimiter;
    @Autowired
    private StringRedisTemplate stringRedisTemplate;
    @Autowired
    private DanmakuProducer danmakuProducer;
    @Autowired
    private SensitiveWordFilter sensitiveWordFilter;

    // 发送弹幕
    @Override
    public DanmakuVO send(Long userId, DanmakuSendDTO danmakuSendDTO) {
        //1. 检验用户是否有效
        UserHigh userHigh = userId == null ? null : userMapper.findByUserId(userId);
        if(userHigh == null){
            throw new BusinessException("用户不存在");
        }
        if(danmakuSendDTO == null ) throw new BusinessException("参数不存在");
        //2. 检验视频是否有效
        Video video = videoMapper.selectVideoById((danmakuSendDTO.getVideoId() != null) ? danmakuSendDTO.getVideoId() : null);
        if(video == null || video.getStatus() == null || video.getStatus() != 1)  throw new BusinessException("视频不存在或未过审");
        if (video.getType() != null && video.getType() == 2) {
            throw new BusinessException("图文作品不支持弹幕");
        }
        //3. 校验参数
        if(danmakuSendDTO.getClientMsgId() == null || danmakuSendDTO.getClientMsgId().isBlank()) throw new BusinessException("clientMsgId不能为空");
        int duration = (video.getDuration() == null ? 0 : video.getDuration()) * 1000;
        if(danmakuSendDTO.getTimeMs() == null || danmakuSendDTO.getTimeMs() < 0 || danmakuSendDTO.getTimeMs() > duration + 2000){
            throw new BusinessException("弹幕时间点超出视频长度");
        }
        String content = danmakuSendDTO.getContent().trim();
        if(content.isEmpty()) throw new BusinessException("弹幕内容不能为空");
        // 敏感词：命中就直接拒绝。注意别把命中的词回给前端，免得被拿来试词表
        Set<String> hits = sensitiveWordFilter.check(content);
        if(!hits.isEmpty()){
            log.info("[danmaku] 命中敏感词 userId={} videoId={} words={}", userId, danmakuSendDTO.getVideoId(), hits);
            throw new BusinessException("弹幕包含敏感内容，换种说法试试");
        }
        //4. 限流 按「用户 + 视频」维度扣令牌
        if(!rateLimiter.tryAcquire("danmaku",userId + ":"+ danmakuSendDTO.getVideoId(),
                BUCKET_CAPACITY,PER_MINUTE,1)){
            throw new BusinessException("弹幕发的太快了,歇一下再发吧");
        }
        //5. 同内容短时间去重
        String md5 = DigestUtils.md5DigestAsHex(content.getBytes(StandardCharsets.UTF_8));
        String dupKey = "danmaku:dup:"+ userId+":"+md5;
        Boolean first = stringRedisTemplate.opsForValue().setIfAbsent(dupKey,"1",DUP_TTL);
        if(Boolean.FALSE.equals(first)) throw new BusinessException("不要重复发送同一条弹幕");
        //6. 组装数据
//        Danmaku danmaku = new Danmaku();
//        danmaku.setUserId(userId);
//        danmaku.setVideoId(danmakuSendDTO.getVideoId());
//        danmaku.setContent(danmakuSendDTO.getContent());
//        danmaku.setTimeMs(danmakuSendDTO.getTimeMs());
//        danmaku.setColor((danmakuSendDTO.getColor() == null || danmakuSendDTO.getColor().isBlank()) ? "#ffffff" : danmakuSendDTO.getColor());
//        danmaku.setPosition(danmakuSendDTO.getPosition() == null ? 0 : danmakuSendDTO.getPosition());
//        danmaku.setClientMsgId(danmakuSendDTO.getClientMsgId());
//        danmaku.setStatus(1); // 1:正常 0:删除
//        danmaku.setCreatedTime(LocalDateTime.now());
//        danmakuMapper.insert(danmaku);
        //6. 发送消息到MQ
        DanmakuEvent event = new DanmakuEvent();
        event.setPosition(danmakuSendDTO.getPosition() == null ? 0 : danmakuSendDTO.getPosition());
        event.setUserId(userId);
        event.setVideoId(danmakuSendDTO.getVideoId());
        event.setContent(content);
        event.setTimeMs(danmakuSendDTO.getTimeMs());
        event.setColor((danmakuSendDTO.getColor() == null || danmakuSendDTO.getColor().isBlank()) ? "#ffffff" : danmakuSendDTO.getColor());
        event.setClientMsgId(danmakuSendDTO.getClientMsgId());
        event.setCreatedTime(LocalDateTime.now());
        danmakuProducer.send(event);
        //7. 组装返回数据
        DanmakuVO vo = new DanmakuVO();
//        vo.setId(danmaku.getId()); // 返回给前端的 VO 不再有真 id（异步落库拿不到），前端已兼容  res.data.id 为空时保留本地临时 id，刷新后从库里读到真数据
        vo.setContent(danmakuSendDTO.getContent());
        vo.setTimeMs(danmakuSendDTO.getTimeMs());
        vo.setColor(danmakuSendDTO.getColor());
        vo.setPosition(danmakuSendDTO.getPosition());
        vo.setUserId(userId);
        vo.setNickName(userHigh.getNickname() == null ? "" : userHigh.getNickname());
        return vo;
    }

    // 根据视频id查询弹幕列表
    @Override
    public List<DanmakuVO> listByVideoId(Long videoId, Integer fromMs, Integer toMs, Integer limit) {
        int size = limit == null ? MAX_QUERY : Math.min(Math.max(1,limit),MAX_QUERY);
        List<DanmakuVO> rows = danmakuMapper.selectByVideoId(videoId,fromMs,toMs,size);
        if(rows == null || rows.isEmpty()){
            return Collections.emptyList();
        }
        Long userId = CurrentHolderUtil.getCurrent();
        List<String> blockWords = new ArrayList<>();
        if(userId != null){
            for(DanmakuBlockWord w : danmakuMapper.selectBlockWordsByUserId(userId)){
                blockWords.add(w.getWord());
            }
        }
        Map<Long,Integer> perSecond = new HashMap<>();
        List<DanmakuVO> result = new ArrayList<>(rows.size());
        for(DanmakuVO vo : rows){
            // 个人屏蔽词：命中任意一个就丢掉 不传
            if(hitBlockWord(vo.getContent(),blockWords)){
                continue;
            }
            long second = vo.getTimeMs() == null ? 0:vo.getTimeMs() / 1000;
            int used = perSecond.merge(second,1,Integer::sum); // 统计每秒的弹幕数量
            if(used > MAX_PER_SECOND){
                continue;
            }
            result.add(vo);
        }
        return result;
    }

    // 判断是否命中个人的屏蔽词
    private boolean hitBlockWord(String content,List<String> blockWords){
        if(content == null || blockWords == null || blockWords.isEmpty()){
            return false;
        }
        String lower = content.toLowerCase();
        for(String word: blockWords){
            if(word != null && !word.isBlank() && lower.contains(word.toLowerCase())){
                return true;
            }
        }
        return false;
    }


    // 根据用户id查询屏蔽词列表
    @Override
    public List<DanmakuBlockWord> listBlockWords(Long userId) {
        UserHigh userHigh = userId == null ? null : userMapper.findByUserId(userId);
        if(userHigh == null){
            throw new BusinessException("用户不存在");
        }
        List<DanmakuBlockWord> result = danmakuMapper.selectBlockWordsByUserId(userId);
        if(result == null || result.isEmpty())
            return Collections.emptyList();
        return result;
    }

    // 添加屏蔽词
    @Override
    public DanmakuBlockWord addBlockWord(Long userId, String word) {
        UserHigh userHigh = userId == null ? null : userMapper.findByUserId(userId);
        if(userHigh == null){
            throw new BusinessException("用户不存在");
        }
        if(word == null || word.isBlank()){
            throw new BusinessException("请输入要屏蔽的词");
        }
        String newWord = word.trim();
        if(newWord.length() > MAX_BLOCK_WORD_LENGTH){
            throw new BusinessException("屏蔽词不能超过30个字");
        }
        // 已经屏蔽过就直接返回, 不重复添加
        DanmakuBlockWord exist = danmakuMapper.selectOne(userId,newWord);
        if(exist != null){
            return exist;
        }
        // 每人最多屏蔽 MAX_BLOCK_WORDS 个词
        if(danmakuMapper.countByUser(userId) >= MAX_BLOCK_WORDS){
            throw new BusinessException("每人最多屏蔽 " + MAX_BLOCK_WORDS + " 个词");
        }
        DanmakuBlockWord danmakuBlockWord = new DanmakuBlockWord();
        danmakuBlockWord.setUserId(userId);
        danmakuBlockWord.setWord(newWord);
        danmakuBlockWord.setCreatedTime(LocalDateTime.now());
        int row = danmakuMapper.insertBlockWord(danmakuBlockWord);
        if(row == 0){
            throw new BusinessException("重复添加啦");
        }
        return danmakuBlockWord;
    }

    // 删除屏蔽词
    @Override
    public Boolean removeBlockWord(Long userId, Long id) {
        UserHigh userHigh = userId == null ? null : userMapper.findByUserId(userId);
        if(userHigh == null){
            throw new BusinessException("用户不存在");
        }
        DanmakuBlockWord danmakuBlockWord = danmakuMapper.selectBlockWordById(id);
        if(danmakuBlockWord == null || danmakuBlockWord.getUserId() == null || !danmakuBlockWord.getUserId().equals(userId)){
            throw new BusinessException("屏蔽词不存在");
        }
        int row = danmakuMapper.deleteBlockWord(userId,id);
        return row > 0;
    }
}
