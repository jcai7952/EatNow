package com.eatnow.module.push;

import cn.dev33.satoken.session.SaSession;
import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.util.StrUtil;
import com.eatnow.common.LoginHelper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Map;

/**
 * 握手校验：读取 query 参数 token → StpUtil.getLoginIdByToken；
 * /ws/admin 需 a_ 身份（把 role/shopId 放入 attributes），/ws/app 需 u_ 身份（userId）。
 */
@Slf4j
@Component
public class WsHandshakeInterceptor implements HandshakeInterceptor {

    @Override
    public boolean beforeHandshake(@NonNull ServerHttpRequest request, @NonNull ServerHttpResponse response,
                                   @NonNull WebSocketHandler wsHandler, @NonNull Map<String, Object> attributes) {
        String token = UriComponentsBuilder.fromUri(request.getURI()).build().getQueryParams().getFirst("token");
        if (StrUtil.isBlank(token)) {
            token = request.getHeaders().getFirst("Authorization");
        }
        Object loginId = StrUtil.isBlank(token) ? null : StpUtil.getLoginIdByToken(token);
        if (loginId == null) {
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            return false;
        }
        String id = loginId.toString();
        String path = request.getURI().getPath();
        attributes.put(WsSessionRegistry.ATTR_LOGIN_ID, id);
        if (path.endsWith("/ws/admin")) {
            if (!id.startsWith(LoginHelper.ADMIN_PREFIX)) {
                response.setStatusCode(HttpStatus.FORBIDDEN);
                return false;
            }
            SaSession session = StpUtil.getSessionByLoginId(id, false);
            Object role = session == null ? null : session.get(LoginHelper.SESSION_ROLE);
            Object shopId = session == null ? null : session.get(LoginHelper.SESSION_SHOP_ID);
            attributes.put(WsSessionRegistry.ATTR_ROLE, role == null ? LoginHelper.ROLE_STAFF : role.toString());
            if (shopId != null) attributes.put(WsSessionRegistry.ATTR_SHOP_ID, shopId.toString());
            return true;
        }
        if (path.endsWith("/ws/app")) {
            if (!id.startsWith(LoginHelper.USER_PREFIX)) {
                response.setStatusCode(HttpStatus.FORBIDDEN);
                return false;
            }
            attributes.put(WsSessionRegistry.ATTR_USER_ID, id.substring(LoginHelper.USER_PREFIX.length()));
            return true;
        }
        return true;
    }

    @Override
    public void afterHandshake(@NonNull ServerHttpRequest request, @NonNull ServerHttpResponse response,
                               @NonNull WebSocketHandler wsHandler, Exception exception) {
    }
}
