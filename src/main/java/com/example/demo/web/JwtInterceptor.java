package com.example.demo.web;

import com.example.demo.Entity.User;
import com.example.demo.service.JwtService;
import com.example.demo.service.UserService;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

@Order(1)
@Component
public class JwtInterceptor implements HandlerInterceptor {

    @Autowired
    JwtService jwtService;

    @Autowired
    UserService userService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,Object handler)
        throws Exception{
        if("OPTIONS".equalsIgnoreCase(request.getMethod())){
            return  true;
        }

        //为空或者格式不对
        String auth = request.getHeader("Authorization");

        String method = request.getMethod();
        String uri = request.getRequestURI();
        // 公开读：游客不登录也能看。
        // 例外：/api/articles/feed（关注动态）必须登录，所以从公开读里排除。
        boolean isFeed = "/api/articles/feed".equals(uri);
        boolean publicRead = "GET".equalsIgnoreCase(method)
                && (uri.equals("/api/articles")
                || (uri.startsWith("/api/articles/") && !isFeed)
                || uri.startsWith("/api/profiles/"));



        if (auth == null || !auth.startsWith("Token ")) {
            if (publicRead) {
                return true;
            }
            return fail(response, 401, "token", "is missing");
        }
        String token = auth.substring("Token ".length()).trim();

        if(token.isEmpty()){
            if (publicRead) {
                return true;
            }
            return fail(response,401,"token","is missing");
        }

        try{
            long userId = jwtService.parseUserId(token);

            User user = userService.getById(userId);

            if(user == null) {
                if (publicRead) {
                    return true;
                }
                return fail(response, 401, "token", "is invalid");
            }
                request.setAttribute("currentUser",user);

                return true;

        }catch (ExpiredJwtException e){
            if (publicRead) {
                return true;
            }
            return fail(response,401,"token","has expired");
        }catch (JwtException | IllegalArgumentException e){
            if (publicRead) {
                return true;
            }
            return fail(response, 401, "token", "is invalid");
        }

    }


    private boolean fail(HttpServletResponse response,int status,String field,String message)
        throws IOException{
        response.setStatus(status);

        response.setContentType("application/json;charset=UTF-8");

        response.getWriter().write("{\"errors\":{\"" + field + "\":[\"" + message + "\"]}}");

            return false;
    }



}





























