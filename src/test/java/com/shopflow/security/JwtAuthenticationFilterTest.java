package com.shopflow.security;

import com.shopflow.service.JwtService;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JwtAuthenticationFilterTest {

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void continuesAsAnonymousWhenBearerTokenIsInvalid() throws Exception {
        JwtService jwtService = mock(JwtService.class);
        when(jwtService.extractEmail("expired-token"))
                .thenThrow(new JwtException("Token expired"));

        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtService);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer expired-token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean chainInvoked = new AtomicBoolean();
        FilterChain chain = (servletRequest, servletResponse) ->
                chainInvoked.set(true);

        filter.doFilterInternal(request, response, chain);

        assertTrue(chainInvoked.get());
        assertEquals(200, response.getStatus());
        assertFalse(response.isCommitted());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }
}
