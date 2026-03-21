package com.example.flashsale.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * 在响应头中标记当前后端实例，便于 Nginx 负载均衡压测时对照日志（如 JMeter 打 /api 时观察两台后端请求量）。
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class AppInstanceHeaderFilter extends OncePerRequestFilter {

    public static final String HEADER_NAME = "X-App-Instance";

    @Value("${app.instance-id:local}")
    private String instanceId;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        response.setHeader(HEADER_NAME, instanceId);
        filterChain.doFilter(request, response);
    }
}
