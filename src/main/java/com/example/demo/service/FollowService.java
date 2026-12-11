package com.example.demo.service;

import com.example.demo.Entity.User;
import com.example.demo.common.ApiException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
@SuppressWarnings({"SqlResolve", "SqlNoDataSourceInspection", "SqlDialectInspection"})

@Service
public class FollowService {

    @Autowired
    UserService userService;

    @Autowired
    JdbcTemplate jdbcTemplate;

    public void follow (long follower ,String username){
        User users = findBydUsername(username);

        if (users == null){
            throw new ApiException(404, Map.of("profile", List.of("not found")));
        }

        long following_id = users.getId();

        if(follower == following_id){
            throw new ApiException(422,Map.of("following",List.of("can't follow yourself")));
        }

        try {
            jdbcTemplate.update(
                    " INSERT INTO follows (follower_id,following_id) " +
                            " VALUES ( ?,? )", follower, following_id
            );
        }catch (DuplicateKeyException e){

        }
    }

    public void unfollow(long follower, String username){
        User user = findBydUsername(username);
        if(user == null){
            throw new ApiException(404,Map.of("profile",List.of("not found")));
        }

        jdbcTemplate.update(
                "DELETE FROM follows WHERE follower_id = ? AND following_id = ?"
                , follower,user.getId()
        );

    }


    public User findBydUsername(String username) {
        User byUsername = userService.findByUsername(username);
        return byUsername;
    }
    public boolean isFollowing(long followerId, long followingId) {
        if (followerId <= 0) {
            return false;
        }
        // COUNT 只可能是 0 或 1。
        Integer n = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM follows WHERE follower_id = ? AND following_id = ?",
                Integer.class, followerId, followingId);
        return n != null && n > 0;
    }
}
