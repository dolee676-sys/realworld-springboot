package com.example.demo.web;

import com.example.demo.Entity.Comment;
import com.example.demo.Entity.User;
import com.example.demo.common.ApiException;
import com.example.demo.service.ArticleService;
import com.example.demo.service.CommentService;
import com.example.demo.service.FollowService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@RestController
@RequestMapping("/api")
public class CommentController {

    @Autowired
    CommentService commentService;

    @Autowired
    ArticleService articleService;

    @Autowired
    FollowService followService;

    @GetMapping("/articles/{slug}/comments")
    public Map<String,Object> list(@PathVariable String slug,
            @RequestAttribute(value = "currentUser", required = false) User viewer){

        long viewerId = viewer == null ? -1 : viewer.getId();

        List<Map<String, Object>> comments = commentService.list(slug).stream()
                .map(comment -> toCommentResponse(comment, viewerId))
                .toList();

        return Map.of("comments",comments);

    }

    @PostMapping("/articles/{slug}/comments")
    public Map<String,Object> create(@RequestAttribute("currentUser") User currentUser,
                                      @PathVariable String slug,
                                      @RequestBody  CreateRequest request){

        if(request == null || request.comment == null){
            throw new ApiException(422, Map.of("body", List.of("is invalid")));

        }

        Comment comment = commentService.create(currentUser, slug, request.comment.body);

        Map<String, Object> commentResponse = toCommentResponse(comment, currentUser.getId());

        return Map.of("comment",commentResponse);

    }
        @DeleteMapping("/articles/{slug}/comments/{id}")
    public ResponseEntity<Object> delete(@RequestAttribute("currentUser")User currentUser,
                                         @PathVariable String slug,
                                         @PathVariable ("id") long id
                       ){
        commentService.delect(currentUser,slug,id);

        return ResponseEntity.ok().build();
        }



    public Map<String,Object> toCommentResponse(Comment comment, long viewerId){
        Map<String,Object> authorMap = new LinkedHashMap<>();
        authorMap.put("username", comment.getAuthorUsername());
        authorMap.put("bio", comment.getAuthorBio());
        authorMap.put("image", comment.getAuthorImage());
        authorMap.put("following", followService.isFollowing(viewerId, comment.getAuthorId()));

        Map<String,Object> map = new LinkedHashMap<>();
        map.put("id", comment.getId());
        map.put("createdAt", comment.getCreatedAt()==null?null:comment.getCreatedAt().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        map.put("updatedAt", comment.getUpdatedAt()==null?null:comment.getUpdatedAt().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        map.put("body", comment.getBody());
        map.put("author", authorMap);
        return map;
    }

    public static class CreateRequest{
        public CommentData comment;
    }

    public static class CommentData{
        public String body;
    }
}





























