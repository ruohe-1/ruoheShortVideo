package com.shortvideo.util;

import com.aliyun.oss.ClientBuilderConfiguration;
import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.oss.common.auth.DefaultCredentialProvider;
import com.aliyun.oss.model.*;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Component
@Slf4j
public class AliyunOSSperator {
//    方式一 通过Value注解一个属性一个属性注入（属性较少）
    @Value("${aliyun.oss.endpoint}")
    private String endpoint;
    @Value("${aliyun.oss.bucketName}")
    private String bucketName;
    @Value("${aliyun.oss.region}")
    private String region;
    //方式二 类加@ConfigurationProperties注入（属性较多）
//    @Autowired
//    private AliyunOSSproperties aliyunOSSproperties;
//    public String upload(byte[] content, String originalFileName) {
//        String endpoint = this.endpoint;
//        String bucketName = this.bucketName;
//        String region = this.region;
//        //从环境变量中获取阿里云的AccessKey和SecretKey
//        //todo 这里部署的时候可能不行 需要修改
//        String accessKeyId = System.getenv("OSS_ACCESS_KEY_ID");
//        String accessKeySecret = System.getenv("OSS_ACCESS_KEY_SECRET");
//        //填写Object完整路径和本地文件的完整路径。Object完整路径中不能包含Bucket名称。
//        //获取当前系统日期字符串
//        String dir = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM"));
//        //生成一个新的不重复的文件名
//        String newFileName = UUID.randomUUID().toString() + originalFileName.substring(originalFileName.lastIndexOf("."));
//        String objectName = dir + "/" + newFileName;
//        //创建oss客户端实例
//        OSS client = OSSClientBuilder.create()
//                .credentialsProvider(new DefaultCredentialProvider(accessKeyId, accessKeySecret))
//                .region(region)
//                .endpoint(endpoint)
//                // 请注意，设置true开启CNAME选项，否则无法使用自定义域名
//                .clientConfiguration(new ClientBuilderConfiguration())
//                .build();
//        try{
//            client.putObject(bucketName,objectName,new ByteArrayInputStream(content));
//        }finally {
//            client.shutdown();
//        }
//        return endpoint.split("//")[0] + "//" + bucketName + "." + endpoint.split("//")[1] + "/" + objectName;
//    }
//    都用 file.getBytes()，而 application.yml:29 单文件上限 1000MB。1000MB 会尝试分配 1GB 数组，必 OOM。
//    原来的本地版用 transferTo（流式）就是为了避免这个。
//    而 AliyunOSSperator.java:51 的 putObject(bucket,key,InputStream) 不带 ObjectMetadata 时，SDK 又会把流又读一遍来算长度 → 二次内存开销。
//    改进方法是把工具方法改成接收流 + 长度 + 类型，并用 ObjectMetadata 指定长度：
    public String upload(InputStream in, long size, String contentType, String originalFileName) {
        String endpoint = this.endpoint;
        String bucketName = this.bucketName;
        String region = this.region;
        //从环境变量中获取阿里云的AccessKey和SecretKey
        //todo 这里部署的时候可能不行 需要修改
        String accessKeyId = System.getenv("OSS_ACCESS_KEY_ID");
        String accessKeySecret = System.getenv("OSS_ACCESS_KEY_SECRET");
        if(accessKeySecret == null || accessKeyId == null) throw new RuntimeException("阿里云环境变量为空");
        //填写Object完整路径和本地文件的完整路径。Object完整路径中不能包含Bucket名称。
        //获取当前系统日期字符串
        String dir = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM"));
        //生成一个新的不重复的文件名
        String name = (originalFileName == null || originalFileName.isBlank()) ? "" : originalFileName;
        int dot = name.lastIndexOf('.');
        String suffix = dot > 0 ? name.substring(dot) : "";
//        String newFileName = UUID.randomUUID().toString() + originalFileName.substring(originalFileName.lastIndexOf("."));
        //原本截取是从最后一个.截 但是如果文件名没有. 就会出错 加了判断 防止npe
        String newFileName = UUID.randomUUID().toString().replace("-", "") + suffix;
        String objectName = dir + "/" + newFileName;
        //创建oss客户端实例
        OSS client = OSSClientBuilder.create()
                .credentialsProvider(new DefaultCredentialProvider(accessKeyId, accessKeySecret))
                .region(region)
                .endpoint(endpoint)
                // 请注意，设置true开启CNAME选项，否则无法使用自定义域名
                .clientConfiguration(new ClientBuilderConfiguration())
                .build();
        ObjectMetadata metadata = new ObjectMetadata();
        metadata.setContentLength(size); // 告诉 OSS 长度，避免SDK缓存整个流
        if(contentType != null && !contentType.isBlank()) metadata.setContentType(contentType);
        try{
            client.putObject(bucketName,objectName,in,metadata);
        }finally {
            client.shutdown();  // 若改成单例客户端，这里就不 shutdown
        }
        return endpoint.split("//")[0] + "//" + bucketName + "." + endpoint.split("//")[1] + "/" + objectName;
    }
    //todo 现在是每次调用都会创建新的oss实例 性能差 并发浪费 OSS客户端本身是线程安全的 后续改进为全局单例复用
    private OSS buildClient(){
        String accessKeyId = System.getenv("OSS_ACCESS_KEY_ID");
        String accessKeySecret = System.getenv("OSS_ACCESS_KEY_SECRET");
        if(accessKeySecret == null || accessKeyId == null) throw new RuntimeException("阿里云环境变量为空");
        return OSSClientBuilder.create()
                .credentialsProvider(new DefaultCredentialProvider(accessKeyId, accessKeySecret))
                .region(region)
                .endpoint(endpoint)
                .clientConfiguration(new ClientBuilderConfiguration())
                .build();
    }

    // 拼 OSS 上的 object 名：yyyy/MM/uuid.ext，服务端生成，绝不接受前端传路径
    public String buildObjectName(String originalFileName){
        String dir = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM"));
        String name = (originalFileName == null || originalFileName.isBlank()) ? "" : originalFileName;
        int dot = name.lastIndexOf(".");
        String suffix = dot > 0 ? name.substring(dot) : "";
        return dir + "/" + UUID.randomUUID().toString().replace("-", "") + suffix;
    }

    // 由 objectName 反推可访问 URL（和上传成功后返回的格式一致）
    public String objectUrl(String objectName){
        return endpoint.split("//")[0] + "//" + bucketName+"."+endpoint.split("//")[1] + "/" + objectName;
    }

    //初始化分片上传 返回oss侧的uploadId
    public String initMultipart(String objectName,String contentType){
        OSS client = buildClient();
        try {
            ObjectMetadata md = new ObjectMetadata();
            if(contentType != null && !contentType.isBlank()) md.setContentType(contentType);
            InitiateMultipartUploadRequest req = new InitiateMultipartUploadRequest(bucketName, objectName, md);
            return client.initiateMultipartUpload(req).getUploadId();
        }finally {
            client.shutdown();
        }
    }

    // 传一片 返回每一片的指纹ETag partNumber 从 1 开始
    public PartETag uploadPart(String objectName,String uploadId,int partNumber,
                               InputStream in,long size){
        OSS client = buildClient();
        try {
            UploadPartRequest req = new UploadPartRequest();
            req.setBucketName(bucketName);
            req.setKey(objectName);
            req.setUploadId(uploadId);
            req.setInputStream(in);
            req.setPartSize(size);// 告诉 OSS 长度，避免 SDK 二次读流
            req.setPartNumber(partNumber);
            return client.uploadPart(req).getPartETag();
        }finally {
            client.shutdown();
        }
    }

    //  合片，返回可访问 URL
    public String completeMultipart(String objectName, String uploadId, List<PartETag> parts){
        OSS client = buildClient();
        try{
            CompleteMultipartUploadRequest req =
                    new CompleteMultipartUploadRequest(bucketName, objectName, uploadId, parts);
            client.completeMultipartUpload(req);
            return objectUrl(objectName);
        }finally {
            client.shutdown();
        }
    }

    // 放弃上传（会话过期/用户取消）
    public void abortMultipart(String objectName,String uploadId){
        OSS client =   buildClient();
        try {
            client.abortMultipartUpload(new AbortMultipartUploadRequest(bucketName, objectName, uploadId));
        }catch (Exception e){
            log.error("放弃上传失败", e);
        }finally {
            client.shutdown();
        }
    }
}
