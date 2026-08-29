package com.yu.petrescue.config;

import cn.dev33.satoken.stp.StpUtil;
import com.yu.petrescue.user.entity.UserEntity;
import com.yu.petrescue.user.service.UserService;
import java.util.List;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import static com.yu.petrescue.chat.enums.ChatErrorCodeConstants.CHAT_WEBSOCKET_AUTHORIZATION_MISSING;
import static com.yu.petrescue.chat.enums.ChatErrorCodeConstants.CHAT_WEBSOCKET_TOKEN_INVALID;
import static com.yu.petrescue.common.exception.util.ServiceExceptionUtil.exception;
import static com.yu.petrescue.user.constant.AuthConstants.USER_STATUS_ACTIVE;

/**
 * STOMP连接鉴权拦截器。
 */
@Slf4j
@Component
public class WebSocketAuthChannelInterceptor implements ChannelInterceptor {

    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";

    private final UserService userService;

    public WebSocketAuthChannelInterceptor(UserService userService) {
        this.userService = userService;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null) {
            return message;
        }
        if (!StompCommand.CONNECT.equals(accessor.getCommand())) {
            return message;
        }

        String authorization = firstNativeHeader(accessor, AUTHORIZATION_HEADER);
        String tokenValue = resolveTokenValue(authorization);
        if (!StringUtils.hasText(tokenValue)) {
            throw exception(CHAT_WEBSOCKET_AUTHORIZATION_MISSING);
        }

        Object loginId = StpUtil.getLoginIdByToken(tokenValue);
        if (loginId == null) {
            throw exception(CHAT_WEBSOCKET_TOKEN_INVALID);
        }
        UserEntity user = userService.getById(Long.valueOf(String.valueOf(loginId)));
        if (user == null || !Objects.equals(user.getStatus(), USER_STATUS_ACTIVE)) {
            throw exception(CHAT_WEBSOCKET_TOKEN_INVALID);
        }

        // 必须写入当前消息头 accessor；如果用 wrap(message) 的副本，后续 @MessageMapping 解析 Principal 时可能为空。
        accessor.setUser(new StompUserPrincipal(String.valueOf(loginId)));
        log.debug("WebSocket连接鉴权通过，userId={}", loginId);
        return message;
    }

    private String firstNativeHeader(StompHeaderAccessor accessor, String name) {
        List<String> values = accessor.getNativeHeader(name);
        if (values == null || values.isEmpty()) {
            return null;
        }
        return values.get(0);
    }

    private String resolveTokenValue(String authorization) {
        if (!StringUtils.hasText(authorization)) {
            return null;
        }
        String value = authorization.trim();
        if (value.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
            return value.substring(BEARER_PREFIX.length()).trim();
        }
        return value;
    }
}
