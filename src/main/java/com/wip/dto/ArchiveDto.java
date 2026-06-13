/**
 * Created by IntelliJ IDEA.
 * User: Kyrie
 * DateTime: 2018/7/25 16:50
 **/
package com.wip.dto;

import com.wip.model.ContentDomain;

import java.util.List;

/**
 * 归档分组DTO
 */
public class ArchiveDto {

    /** 年月标签，如 "2024年06月" */
    private String yearMonth;

    /** 该月文章数 */
    private int count;

    /** 该月文章列表 */
    private List<ContentDomain> articles;

    public String getYearMonth() {
        return yearMonth;
    }

    public void setYearMonth(String yearMonth) {
        this.yearMonth = yearMonth;
    }

    public int getCount() {
        return count;
    }

    public void setCount(int count) {
        this.count = count;
    }

    public List<ContentDomain> getArticles() {
        return articles;
    }

    public void setArticles(List<ContentDomain> articles) {
        this.articles = articles;
    }
}
