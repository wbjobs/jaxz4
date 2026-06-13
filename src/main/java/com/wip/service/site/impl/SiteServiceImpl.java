/**
 * Created by IntelliJ IDEA.
 * User: Kyrie
 * DateTime: 2018/8/2 8:48
 **/
package com.wip.service.site.impl;

import com.github.pagehelper.PageHelper;
import com.wip.constant.Types;
import com.wip.dao.AttAchDao;
import com.wip.dao.CommentDao;
import com.wip.dao.ContentDao;
import com.wip.dao.MetaDao;
import com.wip.dto.MetaDto;
import com.wip.dto.StatisticsDto;
import com.wip.dto.cond.CommentCond;
import com.wip.dto.cond.ContentCond;
import com.wip.model.CommentDomain;
import com.wip.model.ContentDomain;
import com.wip.service.meta.MetaService;
import com.wip.service.site.SiteService;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class SiteServiceImpl implements SiteService {

    private static final Logger LOGGER = LoggerFactory.getLogger(SiteServiceImpl.class);

    @Autowired
    private CommentDao commentDao;

    @Autowired
    private ContentDao contentDao;

    @Autowired
    private MetaDao metaDao;

    @Autowired
    private AttAchDao attAchDao;

    @Autowired
    private MetaService metaService;



    @Override
    @Cacheable(value = "siteCache", key = "'comments_' + #p0")
    public List<CommentDomain> getComments(int limit) {
        LOGGER.debug("Enter recentComments method: limit={}", limit);
        if (limit < 0 || limit > 10) {
            limit = 10;
        }
        PageHelper.startPage(1,limit);
        List<CommentDomain> rs = commentDao.getCommentsByCond(new CommentCond());
        LOGGER.debug("Exit recentComments method");
        return rs;
    }

    @Override
    @Cacheable(value = "siteCache", key = "'newArticles_' + #p0")
    public List<ContentDomain> getNewArticles(int limit) {
        LOGGER.debug("Enter recentArticles method:limit={}",limit);
        if (limit < 0 || limit > 10) {
            limit = 10;
        }
        PageHelper.startPage(1,limit);
        List<ContentDomain> rs = contentDao.getArticleByCond(new ContentCond());
        LOGGER.debug("Exit recentArticles method");
        return rs;
    }

    @Override
    @Cacheable(value = "siteCache", key = "'statistics_'")
    public StatisticsDto getStatistics() {
        LOGGER.debug("Enter recentStatistics method");

        // 文章总数
        Long articles = contentDao.getArticleCount();

        // 评论总数
        Long comments = commentDao.getCommentCount();

        // 链接数
        Long links = metaDao.getMetasCountByType(Types.LINK.getType());

        // 获取附件数
        Long attAches = attAchDao.getAttAchCount();

        StatisticsDto rs = new StatisticsDto();
        rs.setArticles(articles);
        rs.setComments(comments);
        rs.setLinks(links);
        rs.setAttachs(attAches);
        LOGGER.debug("Exit recentStatistics method");
        return rs;
    }

    @Override
    @Cacheable(value = "siteCache", key = "'tagCloud_' + #p0")
    public List<MetaDto> getTagCloud(int limit) {
        LOGGER.debug("Enter getTagCloud method: limit={}", limit);
        // 按文章数降序获取标签列表（已通过 LEFT JOIN t_relationships 统计文章数）
        List<MetaDto> tags = metaService.getMetaList(Types.TAG.getType(), "count desc, a.mid desc", limit);
        // 过滤掉 name 为空的标签，并只保留有文章关联的标签
        List<MetaDto> result = tags.stream()
                .filter(tag -> StringUtils.isNotBlank(tag.getName()) && tag.getCount() > 0)
                .collect(Collectors.toList());
        LOGGER.debug("Exit getTagCloud method, result size={}", result.size());
        return result;
    }
}
