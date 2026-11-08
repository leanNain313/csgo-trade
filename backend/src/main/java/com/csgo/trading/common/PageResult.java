package com.csgo.trading.common;

import lombok.Data;
import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 通用分页响应结果封装类。
 * 与 MyBatis-Plus {@link com.baomidou.mybatisplus.extension.plugins.pagination.Page} 配合，
 * 向前端返回数据列表及分页元信息（总数、当前页、每页大小、总页数）。
 * @param <T> 分页数据元素的类型
 */
@Data
@Schema(description = "通用分页响应结果封装类")
public class PageResult<T> {
    /** 当前页的数据记录列表 */
    @Schema(description = "当前页的数据记录列表")
    private List<T> records;
    /** 符合条件的总记录数 */
    @Schema(description = "符合条件的总记录数")
    private Long total;
    /** 当前页码，从 1 开始 */
    @Schema(description = "当前页码，从 1 开始")
    private Long current;
    /** 每页显示的记录条数 */
    @Schema(description = "每页显示的记录条数")
    private Long size;
    /** 总页数，由 total 和 size 向上取整计算 */
    @Schema(description = "总页数，由 total 和 size 向上取整计算")
    private Long pages;
    /**
     * 无参构造方法，供 Jackson 反序列化及框架反射实例化使用。
     */
    public PageResult() {
    }

    /**
     * 全参构造方法，自动计算总页数。
     * 总页数公式为 {@code (total + size - 1) / size}，即向上取整除法。
     * 当 total 为 0 时 pages 也为 0。
     * @param records 当前页数据列表
     * @param total   总记录数
     * @param current 当前页码
     * @param size    每页大小
     */
    public PageResult(List<T> records, Long total, Long current, Long size) {
        this.records = records;
        this.total = total;
        this.current = current;
        this.size = size;
        this.pages = (total + size - 1) / size;
    }

    /**
     * 静态工厂方法，便捷创建分页结果对象。
     * 语义等价于调用四参构造方法，推荐在 Service 层转换 MyBatis-Plus Page 时使用。
     * 避免 Controller 层手动拼装分页字段，保持响应结构一致。
     * @param records 当前页数据列表
     * @param total   总记录数
     * @param current 当前页码
     * @param size    每页大小
     * @param <T>     数据元素类型
     * @return 填充完毕的 PageResult 实例
     */
    public static <T> PageResult<T> of(List<T> records, Long total, Long current, Long size) {
        return new PageResult<>(records, total, current, size);
    }
}
