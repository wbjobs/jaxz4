/**
 * Created by IntelliJ IDEA.
 * User: Kyrie
 * DateTime: 2018/7/31 15:40
 **/
package com.wip.service.comment.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.wip.constant.ErrorConstant;
import com.wip.dao.CommentDao;
import com.wip.dto.cond.CommentCond;
import com.wip.exception.BusinessException;
import com.wip.model.CommentDomain;
import com.wip.model.ContentDomain;
import com.wip.service.article.ContentService;
import com.wip.service.comment.CommentService;
import com.wip.utils.DateKit;
import com.wip.utils.TaleUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class CommentServiceImpl implements CommentService {

    @Autowired
    private CommentDao commentDao;

    @Autowired
    private ContentService contentService;

    private static final Map<String,String> STATUS_MAP = new ConcurrentHashMap<>();

    /**
     * 评论状态：正常
     */
    private static final String STATUS_NORMAL = "approved";
    /**
     * 评论状态：不不显示
     */
    private static final String STATUS_BLANK = "not_audit";

    static {
        STATUS_MAP.put("approved",STATUS_NORMAL);
        STATUS_MAP.put("not_audit",STATUS_BLANK);
    }


    @Override
    @Transactional
    @CacheEvict(value = "commentCache", allEntries = true)
    public void addComment(CommentDomain comments) {
        String msg = null;

        if (null == comments) {
            msg = "评论对象为空";
        }
        if (comments == null) {
            throw BusinessException.withErrorCode("评论不能为空");
        }
        if (StringUtils.isBlank(comments.getAuthor())) {
            comments.setAuthor("热心网友");
        }
        if (StringUtils.isNotBlank(comments.getEmail()) && !TaleUtils.isEmail(comments.getEmail())) {
            msg =  "请输入正确的邮箱格式";
        }
        if (StringUtils.isBlank(comments.getContent())) {
            msg = "评论内容不能为空";
        }
        if (comments.getContent().length() < 5 || comments.getContent().length() > 2000) {
            msg = "评论字数在5-2000个字符";
        }
        if (null == comments.getCid()) {
            msg = "评论文章不能为空";
        }
        if (msg != null)
            throw BusinessException.withErrorCode(msg);

        ContentDomain article = contentService.getArticleById(comments.getCid());
        if (null == article) {
            throw BusinessException.withErrorCode("该文章不存在");
        }

        comments.setOwnerId(article.getAuthorId());
        comments.setStatus(STATUS_MAP.get(STATUS_BLANK));
        comments.setCreated(DateKit.getCurrentUnixTime());
        commentDao.addComment(comments);

        ContentDomain temp = new ContentDomain();
        temp.setCid(article.getCid());
        Integer count = article.getCommentsNum();
        if (null == count) {
            count = 0;
        }
        temp.setCommentsNum(count + 1);
        contentService.updateContentByCid(temp);

    }

    @Override
    @Cacheable(value = "commentCache", key = "'commentsByCId_' + #p0")
    public List<CommentDomain> getCommentsByCId(Integer cid) {
        if (null == cid)
            throw BusinessException.withErrorCode(ErrorConstant.Common.PARAM_IS_EMPTY);
        return commentDao.getCommentByCId(cid);
    }

    @Override
    @Cacheable(value = "commentCache", key = "'commentsTreeByCId_' + #p0")
    public List<CommentDomain> getCommentsTreeByCId(Integer cid) {
        if (null == cid)
            throw BusinessException.withErrorCode(ErrorConstant.Common.PARAM_IS_EMPTY);
        List<CommentDomain> comments = commentDao.getCommentByCId(cid);
        return assembleCommentTree(comments);
    }

    @Override
    @Cacheable(value = "commentCache", key = "'commentsByCond_'+ #p1")
    public PageInfo<CommentDomain> getCommentsByCond(CommentCond commentCond, int pageNum, int pageSize) {
        if (null == commentCond)
            throw BusinessException.withErrorCode(ErrorConstant.Common.PARAM_IS_EMPTY);
        PageHelper.startPage(pageNum,pageSize);
        List<CommentDomain> comments = commentDao.getCommentsByCond(commentCond);
        return new PageInfo<>(comments);
    }

    @Override
    @Cacheable(value = "commentCache",key = "'commentById_' + #p0")
    public CommentDomain getCommentById(Integer coid) {
        if (null == coid)
            throw BusinessException.withErrorCode(ErrorConstant.Common.PARAM_IS_EMPTY);
        return commentDao.getCommentById(coid);
    }

    @Override
    @CacheEvict(value = "commentCache", allEntries = true)
    public void updateCommentStatus(Integer coid, String status) {
        if (null == coid)
            throw BusinessException.withErrorCode(ErrorConstant.Common.PARAM_IS_EMPTY);
        commentDao.updateCommentStatus(coid, status);
    }

    @Override
    public void deleteComment(Integer coid) {
        if (null == coid)
            throw BusinessException.withErrorCode(ErrorConstant.Common.PARAM_IS_EMPTY);
        commentDao.deleteComment(coid);
    }

    /**
     * 将扁平的评论列表按 parent 组装成最多两级的评论树。
     * 一级评论放入返回列表，二级及更深的回复统一挂到其顶级评论的 children 下，
     * 从而保证最多两级嵌套，避免层级过深。
     *
     * @param comments 扁平评论列表（已按 created 排序）
     * @return 顶级评论列表
     */
    private List<CommentDomain> assembleCommentTree(List<CommentDomain> comments) {
        if (comments == null || comments.isEmpty()) {
            return comments;
        }

        // 以 coid 为键建立索引，并初始化每条评论的子评论容器
        Map<Integer, CommentDomain> commentMap = new HashMap<>();
        for (CommentDomain comment : comments) {
            comment.setChildren(new ArrayList<>());
            commentMap.put(comment.getCoid(), comment);
        }

        List<CommentDomain> roots = new ArrayList<>();
        for (CommentDomain comment : comments) {
            CommentDomain topParent = findTopParent(commentMap, comment);
            if (null == topParent) {
                // 一级评论
                roots.add(comment);
            } else {
                // 二级评论：超过两级的回复也归并到顶级评论下展示
                topParent.getChildren().add(comment);
            }
        }
        return roots;
    }

    /**
     * 沿 parent 向上查找评论的顶级父评论。
     * 若评论本身即为一级评论（无 parent、parent 为 0 或 parent 已不存在/未审核），返回 null。
     *
     * @param commentMap coid 到评论的索引
     * @param comment    当前评论
     * @return 顶级父评论，或 null
     */
    private CommentDomain findTopParent(Map<Integer, CommentDomain> commentMap, CommentDomain comment) {
        Integer parentId = comment.getParent();
        if (null == parentId || parentId == 0 || !commentMap.containsKey(parentId)) {
            return null;
        }

        CommentDomain current = commentMap.get(parentId);
        // 防御性处理：若 parent 引用形成环，借助 visited 终止循环
        Set<Integer> visited = new HashSet<>();
        visited.add(comment.getCoid());
        while (true) {
            if (!visited.add(current.getCoid())) {
                return current;
            }
            Integer pid = current.getParent();
            if (null == pid || pid == 0 || !commentMap.containsKey(pid)) {
                return current;
            }
            current = commentMap.get(pid);
        }
    }
}
