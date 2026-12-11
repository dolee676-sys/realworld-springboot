package com.example.demo.web;

import com.example.demo.Entity.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

@Order(2)
@Component
public class AdminInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        User user = (User) request.getAttribute("currentUser");

        if (user == null || !"ADMIN".equals(user.getRole())) {
            fail(response);
            return false;
        }
        return true;
    }

    public void fail(HttpServletResponse response) throws IOException {
        response.setStatus(403);

        response.setContentType("application/json;charset=UTF-8");

        response.getWriter().write("{\"errors\":{\"resource\":[\"forbidden\"]}}");
    }
}






