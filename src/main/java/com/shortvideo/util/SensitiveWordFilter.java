package com.shortvideo.util;


import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;

/*
 * 敏感词过滤器（DFA 字典树）
 *
 * 为什么用 DFA：一次扫描 O(文本长度 × 最大词长)，不用逐词 contains，
 * 几百个词也不会拖慢发弹幕。
 *
 * 词表来源优先级：
 *   1. 配置了 sensitive.words-path 且文件存在 → 用外部文件（线上运维改这个）
 *   2. 否则用 classpath:sensitive-words.txt（打进 jar 的默认词表）
 * 热更新：每分钟检查一次文件修改时间，变了就重建字典树（构建新树后整体替换引用，读线程不会看到半成品）。
 */
@Slf4j
@Component
public class SensitiveWordFilter {

    //字典树节点
    private static class Node{
        final Map<Character,Node> next = new HashMap<>(4);
        boolean end; //是否是敏感词的结尾
    }
    // 词表根节点 volatile + 整体替换，保证读线程要么看到旧树要么看到新树
    private volatile Node root = new Node();
    private volatile int wordCount = 0;

    // 外部词表路径（可选）：为空时用 classpath 里的默认词表
    @Value("${sensitive.words-path:}")
    private String wordsPath;

    // 上次加载时的文件修改时间，用于热更新判断
    private volatile long lastModified = -1;

    @PostConstruct
    public void init(){
        reloadIfChanged();
    }

    //检查文本里命中的敏感词 字典树
    public Set<String> check(String text){
        Set<String> hits = new LinkedHashSet<>();
        if(text == null || text.isBlank()){
            return hits;
        }
        Node r = root;
        int n = text.length();
        for(int i = 0;i < n;i++){  // 第一层循环：控制起始匹配位置
            Node node = r; // // 每次换新起点，都从根节点开始
            for(int j = i;j<n;j++){ // 从当前起点开始，顺藤摸瓜
                node = node.next.get(text.charAt(j)); // 匹配下一个字符
                if(node == null){ // 树里没有这个字符，直接放弃这个起点
                    break; // 这条前缀走不通，换下一个起点
                }
                if(node.end){ // 匹配成功
                    hits.add(text.substring(i,j+1));
                }
            }
        }
        return hits;
    }

    // 将命中的词替换成 *
    public String mask(String text){
        if(text == null || text.isEmpty()){
            return text;
        }
        StringBuilder sb = new StringBuilder(text);
        Node r = root;
        int n = text.length();
        int i = 0;
        while (i<n){
            Node node = r;
            int hitEnd = -1; // 记录命中敏感词的结束位置 最长的位置
            for(int j = i;j<n;j++){
                node = node.next.get(text.charAt(j));
                if(node == null){
                    break;
                }
                if(node.end){
                    hitEnd = j; //  记最长命中
                }
            }
            if(hitEnd >= 0){
                for(int k = i;k <= hitEnd;k++){
                    sb.setCharAt(k,'*');
                }
                i = hitEnd + 1; // 跳过已处理的敏感词
            }else {
                i++; // 继续尝试下一个字符作为起点
            }
        }
        return sb.toString();
    }

    // 热更新 文件变了才重建，没变直接返回
    @Scheduled(fixedDelay = 60_000) // 每分钟检查一次
    public void reloadIfChanged(){
        try {
            File external = externalFile();
            if(external != null){ // 外部文件存在
                long mtime = external.lastModified();
                if(mtime  == lastModified){
                    return;
                }
                build(Files.readAllLines(external.toPath(), StandardCharsets.UTF_8));
                lastModified = mtime;
            }else { // 外部文件不存在
                if(lastModified > 0){
                    return; // classpath 词表只会载入一次
                }
                ClassPathResource resource = new ClassPathResource("sensitive-words.txt");
                try (InputStream in = resource.getInputStream()){
                    build(readAllLines(in));
                }
                lastModified = System.currentTimeMillis();
            }
        }catch (Exception e){
            // 词表坏了不能让发弹幕全挂：保留旧词表继续跑
            log.warn("[sensitive] 敏感词表加载失败，继续使用旧词表", e);
        }
    }

    private File externalFile() {
        if (wordsPath == null || wordsPath.isBlank()) {
            return null;
        }
        File f = new File(wordsPath.trim());
        return f.isFile() ? f : null;
    }

    private List<String> readAllLines(InputStream in) throws Exception {
        List<String> lines = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8))){
            String line;
            while((line = reader.readLine()) != null){
                lines.add(line);
            }
        }
        return lines;
    }

    // 从词表文件构建字典树
    private void build(List<String> lines) {
        Node newRoot = new Node();
        int count = 0;
        for (String raw : lines) {
            if (raw == null) {
                continue;
            }
            String word = raw.trim();
            if (word.isEmpty() || word.startsWith("#")) {
                continue;
            }
            Node node = newRoot;
            for (int i = 0; i < word.length(); i++) {
                node = node.next.computeIfAbsent(word.charAt(i), k -> new Node());
            }
            if (!node.end) {
                node.end = true;
                count++;
            }
        }
        this.root = newRoot;
        this.wordCount = count;
    }

}

