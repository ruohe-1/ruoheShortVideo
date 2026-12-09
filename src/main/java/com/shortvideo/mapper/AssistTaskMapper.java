package com.shortvideo.mapper;

import com.shortvideo.pojo.entity.ai.AssistTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface AssistTaskMapper
{
    // 插入一条初始任务
    void insert(AssistTask t);

    // 根据任务ID查询任务
    @Select("SELECT * FROM assist_task WHERE task_id = #{taskId}")
    AssistTask selectByTaskId(String taskId);

    // 任务状态完成
    int updateSuccess(@Param("taskId") String taskId,@Param("resultJson") String s, @Param("coreText") String msg);

    // 更新任务进度
    int updateProgress(@Param("taskId") String taskId, @Param("progress") int progess, @Param("msg") String msg);

    // 任务状态失败
    int updateFailed(@Param("taskId") String taskId, @Param("reason") String r);

    // 重置任务状态为PENDING
    int resetForRetry(String taskId);

    // 绑定视频ID
    @Update("""
        update assist_task set video_id = #{videoId} where task_id  = #{taskId}
           and user_id  = #{userId}
           and video_url = #{videoUrl}
           and video_id is null
        """)
    int bindVideoId(@Param("taskId") String taskId,
                    @Param("userId") Long userId,
                    @Param("videoUrl") String videoUrl,
                    @Param("videoId") Long videoId);

    // AI工具使用 取某个视频最近一次成功的文案
    @Select(
            """
    select * from assist_task
    where video_id = #{videoId}
    and status = 'SUCCESS'
    and core_text is not null
    and core_text <> ''
    order by id desc
    limit 1
"""
    )
    AssistTask selectByVideoId(@Param("videoId") Long videoId);

    // 更新任务进度如果任务状态是RUNNING
    int updateProgressIfRunning(@Param("taskId") String taskId,@Param("progress") int progress,@Param("msg") String msg);

    // 标记任务为处理中
    void markProcessing(String taskId);
}
