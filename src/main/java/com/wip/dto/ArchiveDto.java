package com.wip.dto;

import com.wip.model.ContentDomain;

import java.util.List;

/**
 * 归档列表（按年月分组）
 */
public class ArchiveDto {

    /**
     * 归档的年月，例如 2024年03月
     */
    private String date;

    /**
     * 该年月下的文章数量
     */
    private Integer count;

    /**
     * 该年月下的文章列表
     */
    private List<ContentDomain> articles;

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public Integer getCount() {
        return count;
    }

    public void setCount(Integer count) {
        this.count = count;
    }

    public List<ContentDomain> getArticles() {
        return articles;
    }

    public void setArticles(List<ContentDomain> articles) {
        this.articles = articles;
    }
}
