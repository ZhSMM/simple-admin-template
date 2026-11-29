package com.example.admin.common;

import java.util.List;

/**
 * 【文件职责】分页查询结果的统一结构
 * 【在架构中的位置】common 层，所有"列表 + 分页"接口的 data 部分都用它
 * 【初学者先看这里】为什么前端不能只返回一个数组？
 *   因为前端还要知道"一共多少条""当前第几页""总共有几页"，
 *   才能画出分页条、并判断"是否还有下一页"。这几个数字必须和列表一起返回。
 *
 * 【字段与前端分页组件的对应关系】
 *   records → el-table 的 data
 *   total   → el-pagination 的 total
 *   current → el-pagination 的 current-page
 *   size    → el-pagination 的 page-size
 *   pages   → el-pagination 的 page-count（一般由前端自己算，这里一并给出更省事）
 */
public class PageResult<T> {

    /** 当前页的数据 */
    private List<T> records;

    /** 总记录数 */
    private Long total;

    /** 当前页码，从 1 开始 */
    private Long current;

    /** 每页条数 */
    private Long size;

    /** 总页数 */
    private Long pages;

    public PageResult() {
    }

    /**
     * 把分页数据装进统一结构
     *
     * 【为什么在这里算 pages，而不是让前端自己算】
     *   公式是 (total + size - 1) / size（向上取整）。
     *   放在后端算一次，所有调用方拿到的结果一致，不会有人漏写除零保护。
     *
     * @param records 当前页数据
     * @param total   总记录数
     * @param current 当前页码
     * @param size    每页条数
     */
    public static <T> PageResult<T> of(List<T> records, long total, long current, long size) {
        PageResult<T> result = new PageResult<>();
        result.setRecords(records);
        result.setTotal(total);
        result.setCurrent(current);
        result.setSize(size);
        // size 为 0 时直接判 0，避免除以 0 抛异常
        result.setPages(size <= 0 ? 0L : (total + size - 1) / size);
        return result;
    }

    public List<T> getRecords() {
        return records;
    }

    public void setRecords(List<T> records) {
        this.records = records;
    }

    public Long getTotal() {
        return total;
    }

    public void setTotal(Long total) {
        this.total = total;
    }

    public Long getCurrent() {
        return current;
    }

    public void setCurrent(Long current) {
        this.current = current;
    }

    public Long getSize() {
        return size;
    }

    public void setSize(Long size) {
        this.size = size;
    }

    public Long getPages() {
        return pages;
    }

    public void setPages(Long pages) {
        this.pages = pages;
    }
}
