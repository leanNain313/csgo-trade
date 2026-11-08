package com.csgo.trading.controller.system;

import com.csgo.trading.common.Result;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 未单独映射的 {@code /api} 请求。
 * <p>
 * MVC 拦截器只在找到处理器之后执行。保留这条映射后，不存在的接口也会先经过登录拦截器或开放平台拦截器。
 * 已登记的接口路径更具体，仍然优先匹配到原来的控制器。
 * </p>
 */
@Hidden
@RestController
@CrossOrigin
public class ApiFallbackController {
    /**
     * 已登录或已通过开放令牌、但路径没有对应接口时返回 404。
     * 未登录访问受保护路径会先被登录拦截器拒绝，到不了这里。
     * @param response 当前响应，用于设置 HTTP 404
     * @return code=404 的统一响应
     */
    @Hidden
    @RequestMapping("/api/**")
    public Result<Void> missing(HttpServletResponse response) {
        response.setStatus(404);
        Result<Void> body = new Result<>();
        body.setCode(404);
        body.setMessage("接口不存在");
        return body;
    }
}
