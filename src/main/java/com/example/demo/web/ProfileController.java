package com.example.demo.web;

import com.example.demo.Entity.User;
import com.example.demo.common.ApiException;
import com.example.demo.service.ArticleService;
import com.example.demo.service.FollowService;
import com.example.demo.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ProfileController {

    @Autowired
    UserService userService;

    @Autowired
    FollowService followService;


    @GetMapping("/profiles/{username}")
    public Map<String,Object> profile(
            @PathVariable String username,
             @RequestAttribute(value = "currentUser", required = false) User viewer)
    {
        User user = userService.findByUsername(username);
        // 查不到返回 404。
        if (user == null) {
            throw new ApiException(404, Map.of("profile", List.of("not found")));
        }

        Map<String, Object> profile = new LinkedHashMap<>();
        profile.put("username", user.getUsername());
        profile.put("bio", user.getBio());
        profile.put("image", user.getImage());
        // 关注功能暂未实现，先固定 false。
        boolean following = viewer != null && followService.isFollowing(viewer.getId(), user.getId());    profile.put("following", following);
        return Map.of("profile",profile);

    }

    @PostMapping("/profiles/{username}/follow")
    public Map<String,Object> follow(@RequestAttribute("currentUser") User user,
                                     @PathVariable String username){

        followService.follow(user.getId(),username);

        User users = followService.findBydUsername(username);

        return Map.of("profile",toProfile(users,true));

    }

    @DeleteMapping("/profiles/{username}/follow")
    public Map<String,Object> unfollow (
            @RequestAttribute("currentUser") User user,
            @PathVariable String username
    ){
        followService.unfollow(user.getId(),username);

        User users = followService.findBydUsername(username);

        return Map.of("profile",toProfile(users,false));
    }


    public Map<String,Object> toProfile(User user,boolean following){
        Map<String, Object> map = new LinkedHashMap<>();

        map.put("username",user.getUsername());
        map.put("bio",user.getBio());
        map.put("image",user.getImage());
        map.put("following",following);
        return map ;
    }


}



























