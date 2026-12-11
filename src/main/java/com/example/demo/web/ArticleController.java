package com.example.demo.web;

import com.example.demo.Entity.Article;
import com.example.demo.Entity.User;
import com.example.demo.common.ApiException;
import com.example.demo.service.ArticleService;
import com.example.demo.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


@RestController
@RequestMapping("/api")
public class ArticleController {

    @Autowired
    ArticleService articleService;

    @Autowired
    UserService userService;

    @GetMapping("/articles")
    public Map<String, Object> list(
            @RequestParam(defaultValue = "20") int limit,
            @RequestParam(defaultValue = "0") int offset,
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) String author,
            @RequestParam(required = false) String favorited,
            @RequestAttribute(value = "currentUser",required = false) User viewer


    ) {
        long viewerId = viewer == null?-1:viewer.getId();

        List<Article> articles = articleService.list(limit, offset, tag,author,favorited, viewerId);

        List<Map<String, Object>> data = articles.stream()
                .map(this::toArticleResponse)
                .toList();
        long total = articleService.count(tag, author,favorited);

        Map<String, Object> response = new LinkedHashMap<>();

        response.put("articles",data);
        response.put("articlesCount",total);

        return response;
    }

    @GetMapping("/articles/feed")
    public Map<String,Object> feed(@RequestAttribute("currentUser") User user,
                                   @RequestParam(defaultValue="20") int limit,
                                   @RequestParam(defaultValue="0") int offset) {
        List<Article> articles = articleService.feed(user.getId(), limit, offset);
        List<Map<String,Object>> data = articles.stream().map(this::toArticleResponse).toList();
        Map<String,Object> response = new LinkedHashMap<>();
        response.put("articles", data);
        response.put("articlesCount", articleService.feedCount(user.getId()));
        return response;
    }

    @GetMapping("/articles/{slug}")
    public Map<String,Object> detail(@PathVariable String slug,
            @RequestAttribute(value = "currentUser", required = false) User viewer){
        long viewerId = viewer == null ? -1 : viewer.getId();
        Article article = articleService.getBySlug(slug, viewerId);

        if(article == null){
            throw new ApiException(404,Map.of("resource",List.of("not found")));

        }

        return Map.of("article",toArticleResponse(article));
    }

    @PostMapping("/articles")
    public ResponseEntity<Map<String,Object>> create(
            @RequestAttribute("currentUser") User user,
            @RequestBody CreateRequest request){
        if(request == null || request.article == null){
            throw new ApiException(422,Map.of("body",List.of("is invalid")));
        }
        Article article = articleService.create(
                user,
                request.article.title,
                request.article.description,
                request.article.body,
                request.article.tagList);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("article",toArticleResponse(article)));

    }

    @PutMapping("/articles/{slug}")
    public Map<String,Object> update (
            @RequestAttribute("currentUser") User user,
            @PathVariable String slug,
            @RequestBody CreateRequest request){

        if(request == null || request.article == null) {
            throw new ApiException(422,Map.of("body",List.of("is invalid")));
        }

        ArticleData article = request.article;

        Article article1 = articleService.update(
                user,
                slug,
                article.title,
                article.description,
                article.body,
                article.tagList
        );

        return Map.of("article",toArticleResponse(article1));
    }

    @DeleteMapping("/articles/{slug}")
    public ResponseEntity<Void> delete(
            @RequestAttribute("currentUser") User user,
            @PathVariable String slug
    )
    {
        articleService.delete(user,slug);

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/tags")
    public Map<String,Object> tags(){
        return Map.of("tags",articleService.getTags());
    }


    @PostMapping("/articles/{slug}/favorite")
    public Map<String,Object> favorite(
            @RequestAttribute("currentUser") User user,
            @PathVariable String slug
    ){
        Article favorite = articleService.favorite(user, slug);
        return Map.of("article", toArticleResponse(favorite))
        ;
    }
    @DeleteMapping("/articles/{slug}/favorite")
    public Map<String, Object> unfavorite(
            @RequestAttribute("currentUser") User user,
            @PathVariable String slug) {
        // 业务层删除收藏关系，删 0 行也算成功。
        Article article = articleService.unfavorite(user, slug);
        // 返回更新后的文章：favorited=false。
        return Map.of("article", toArticleResponse(article));
    }


    private Map<String,Object> toArticleResponse(Article article){
        User author = userService.getById(article.getAuthorId());
        Map<Object, Object> authorMap = new LinkedHashMap<>();
        authorMap.put("username",author == null ? "":author.getUsername());
        authorMap.put("bio",author == null? "":author.getBio());
        authorMap.put("image",author == null?"" : author.getImage());

        authorMap.put("following", article.isAuthorFollowing());

        Map<String, Object> map = new LinkedHashMap<>();
        map.put("slug",article.getSlug());
        map.put("title", article.getTitle());
        map.put("description", article.getDescription());
        map.put("body", article.getBody());
        map.put("tagList",article.getTagList() == null?List.of():article.getTagList());
        map.put("author", authorMap);
        map.put("createdAt",article.getCreatedAt() == null?null:article.getCreatedAt().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        map.put("updatedAt", article.getUpdatedAt() == null
                ? null
                : article.getUpdatedAt().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));

        map.put("favorited", article.isFavorited());
        map.put("favoritesCount", article.getFavoritesCount());

        return map;

    }

    public static  class CreateRequest {
                public ArticleData article;
    }

    public static class ArticleData{
                public String title;
                public String description;
                public String body;
                public List<String> tagList;
    }

}






























