package com.csgo.trading.service.openapi;

import com.csgo.trading.dto.openapi.OpenApiEndpointDocDTO;
import com.csgo.trading.dto.openapi.OpenApiEndpointRateLimitDTO;
import com.csgo.trading.dto.openapi.OpenApiEndpointStatusDTO;
import com.csgo.trading.entity.openapi.OpenApiEndpoint;
import com.csgo.trading.vo.openapi.OpenApiDocVO;
import com.csgo.trading.vo.openapi.OpenApiEndpointVO;

import java.util.List;

/**
 * 开放平台接口目录。
 * <p>
 * 以路径为唯一标识，维护开放状态、每个接口的限流和文档。
 * 拦截器读取内存快照判断是否放行；管理员修改后立即换上新快照。
 * </p>
 */
public interface OpenApiEndpointService {
    /**
     * 查询全部接口，含已关闭的。按排序和主键升序。
     * @return 管理端列表
     */
    List<OpenApiEndpointVO> list();

    /**
     * 开放或关闭接口。关闭后外部调用返回 403，不消耗限流额度。
     * @param dto 路径和目标状态
     */
    void updateStatus(OpenApiEndpointStatusDTO dto);

    /**
     * 修改接口限流。额度是每个令牌每分钟可调用次数，下一笔调用按新额度计。
     * @param dto 路径和每分钟次数
     */
    void updateRateLimit(OpenApiEndpointRateLimitDTO dto);

    /**
     * 修改接口名称和文档。路径不变。
     * @param dto 路径、名称、摘要、说明、参数和响应文档
     */
    void updateDoc(OpenApiEndpointDocDTO dto);

    /**
     * 按唯一路径取内存中的接口。供开放接口拦截器在每次调用时使用，不访问数据库。
     * @param path 请求路径，允许带查询串或末尾斜杠
     * @return 未登记时返回 null
     */
    OpenApiEndpoint findByPath(String path);

    /**
     * 组装当前开放接口的文档。关闭的接口不出现。
     * @return 令牌头、鉴权说明和开放接口列表
     */
    OpenApiDocVO publishedDocs();
}
