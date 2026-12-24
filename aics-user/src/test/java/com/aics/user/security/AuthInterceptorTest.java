package com.aics.user.security;

import com.aics.common.AuthContext;
import com.aics.common.LoginUser;
import com.aics.user.config.JwtProperties;
import com.aics.user.entity.UserEntity;
import com.aics.user.service.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.method.HandlerMethod;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthInterceptorTest {

    private JwtService jwtService;
    private AuthInterceptor interceptor;

    @BeforeEach
    void setUp() {
        AuthContext.clear();
        JwtProperties properties = new JwtProperties();
        properties.setSecret("0123456789abcdef0123456789abcdef0123456789abcdef");
        properties.setExpiration(Duration.ofHours(1));
        jwtService = new JwtService(properties);
        interceptor = new AuthInterceptor(jwtService, new ObjectMapper());
    }

    @Test
    void shouldRejectRequestWithoutToken() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = interceptor.preHandle(new MockHttpServletRequest(), response, handlerMethod("user"));

        assertFalse(allowed);
        assertEquals(401, response.getStatus());
    }

    @Test
    void shouldSetAndClearCurrentUser() throws Exception {
        MockHttpServletRequest request = requestWithToken("ADMIN");
        MockHttpServletResponse response = new MockHttpServletResponse();
        HandlerMethod handler = handlerMethod("user");

        assertTrue(interceptor.preHandle(request, response, handler));
        assertEquals(7L, AuthContext.get().userId());

        interceptor.afterCompletion(request, response, handler, null);
        assertNull(AuthContext.get());
    }

    @Test
    void shouldAcceptSessionLogin() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.getSession().setAttribute(AuthInterceptor.SESSION_USER_KEY,
                new LoginUser(9L, 4L, "session-user", "ADMIN"));
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertTrue(interceptor.preHandle(request, response, handlerMethod("admin")));
        assertEquals(9L, AuthContext.get().userId());
    }

    @Test
    void shouldRejectInsufficientRole() throws Exception {
        MockHttpServletRequest request = requestWithToken("AGENT");
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = interceptor.preHandle(request, response, handlerMethod("admin"));

        assertFalse(allowed);
        assertEquals(403, response.getStatus());
        assertNull(AuthContext.get());
    }

    private MockHttpServletRequest requestWithToken(String role) {
        UserEntity user = new UserEntity();
        user.setId(7L);
        user.setEnterpriseId(3L);
        user.setUsername("tester");
        user.setRole(role);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + jwtService.createToken(user));
        return request;
    }

    private HandlerMethod handlerMethod(String methodName) throws NoSuchMethodException {
        TestController controller = new TestController();
        return new HandlerMethod(controller, TestController.class.getMethod(methodName));
    }

    static class TestController {

        public void user() {
        }

        @RequireRole("ADMIN")
        public void admin() {
        }
    }
}
