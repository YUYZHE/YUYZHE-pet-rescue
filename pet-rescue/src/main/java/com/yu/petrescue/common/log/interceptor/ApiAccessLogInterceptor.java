package com.yu.petrescue.common.log.interceptor;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.io.resource.ResourceUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.servlet.JakartaServletUtil;
import cn.hutool.extra.spring.SpringUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.util.StopWatch;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.IntStream;

@Slf4j
public class ApiAccessLogInterceptor implements HandlerInterceptor {

    private static final String ATTRIBUTE_STOP_WATCH = "ApiAccessLogInterceptor.StopWatch";

    // 新增：日志打印的最大 Body 长度（超过此大小不再读取打印，避免 OOM 和撑爆日志）
    private static final int MAX_LOG_BODY_LENGTH = 2048;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        HandlerMethod handlerMethod = handler instanceof HandlerMethod ? (HandlerMethod) handler : null;

        if (!Objects.equals("prod", SpringUtil.getActiveProfile())) {
            Map<String, String> queryString = JakartaServletUtil.getParamMap(request);
            String requestBody = null;

            // 新增：带大小限制的 Body 读取逻辑
            if (StrUtil.startWithAnyIgnoreCase(request.getContentType(), MediaType.APPLICATION_JSON_VALUE)) {
                try {
                    // 【关键点】因为有 CacheBodyFilter，这里的流是 ByteArrayInputStream，available() 返回的是精确剩余字节数
                    int bodySize = request.getInputStream().available();

                    if (bodySize > MAX_LOG_BODY_LENGTH) {
                        // 超过限制，直接拼提示信息，根本不调用 getBody 读内存
                        requestBody = StrUtil.format("[请求体过大({} bytes)，已跳过打印]", bodySize);
                    } else {
                        // 未超过限制，正常读取并打印
                        requestBody = JakartaServletUtil.getBody(request);
                        // 双重保险：如果字符数超了也截断
                        if (StrUtil.length(requestBody) > MAX_LOG_BODY_LENGTH) {
                            requestBody = requestBody.substring(0, MAX_LOG_BODY_LENGTH) +
                                    StrUtil.format("...(截断，总长度: {})", requestBody.length());
                        }
                    }
                } catch (Exception e) {
                    requestBody = "[读取请求体异常]";
                }
            }

            // 打印日志
            if (CollUtil.isEmpty(queryString) && StrUtil.isBlank(requestBody)) {
                log.info("[preHandle][开始请求 URL({}) 无参数]", request.getRequestURI());
            } else {
                log.info("[preHandle][开始请求 URL({}) 参数({})]", request.getRequestURI(),
                        StrUtil.blankToDefault(requestBody, queryString.toString()));
            }

            // 计时与路径打印（保持不变）
            StopWatch stopWatch = new StopWatch();
            stopWatch.start();
            request.setAttribute(ATTRIBUTE_STOP_WATCH, stopWatch);
            printHandlerMethodPosition(handlerMethod);
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        if (!Objects.equals("prod", SpringUtil.getActiveProfile())) {
            StopWatch stopWatch = (StopWatch) request.getAttribute(ATTRIBUTE_STOP_WATCH);
            long cost = -1;
            if (stopWatch != null) {
                stopWatch.stop();
                cost = stopWatch.getTotalTimeMillis();
            }
            if (ex == null) {
                log.info("[afterCompletion][完成请求 URL({}) 状态({}) 耗时({} ms)]",
                        request.getRequestURI(), response.getStatus(), cost);
            } else {
                log.warn("[afterCompletion][请求异常 URL({}) 状态({}) 耗时({} ms) 异常({})]",
                        request.getRequestURI(), response.getStatus(), cost, ex.getMessage());
            }
        }
    }

    private void printHandlerMethodPosition(HandlerMethod handlerMethod) {
        // ... 保持你原来的代码不变 ...
        if (handlerMethod == null) {
            return;
        }
        Method method = handlerMethod.getMethod();
        Class<?> clazz = method.getDeclaringClass();
        try {
            List<String> clazzContents = FileUtil.readUtf8Lines(
                    ResourceUtil.getResource(null, clazz).getPath().replace("/target/classes/", "/src/main/java/")
                            + clazz.getSimpleName() + ".java");
            Optional<Integer> lineNumber = IntStream.range(0, clazzContents.size())
                    .filter(i -> clazzContents.get(i).contains(" " + method.getName() + "("))
                    .mapToObj(i -> i + 1)
                    .findFirst();
            if (lineNumber.isEmpty()) {
                return;
            }
            log.info("Controller 方法路径：{}({}.java:{})\n", clazz.getName(), clazz.getSimpleName(), lineNumber.get());
        } catch (Exception ignore) {
        }
    }
}
