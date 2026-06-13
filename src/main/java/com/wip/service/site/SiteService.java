/**
 * Created by IntelliJ IDEA.
 * User: Kyrie
 * DateTime: 2018/8/2 8:48
 **/
package com.wip.service.site;

import com.wip.dto.MetaDto;
import com.wip.dto.StatisticsDto;
import com.wip.model.CommentDomain;
import com.wip.model.ContentDomain;

import java.util.List;

/**
 * 网站相关Service接口
 */
public interface SiteService {

    /**
     * 获取评论列表
     * @param limit
     * @return
     */
    List<CommentDomain> getComments(int limit);

    /**
     * 获取文章列表
     * @param limit
     * @return
     */
    List<ContentDomain> getNewArticles(int limit);

    /**
     * 获取后台统计数
     * @return
     */
    StatisticsDto getStatistics();

    /**
     * 获取标签云数据（最多 limit 个标签，按文章数降序）
     * @param limit 最大标签数
     * @return 标签列表（带文章数）
     */
    List<MetaDto> getTagCloud(int limit);
}
