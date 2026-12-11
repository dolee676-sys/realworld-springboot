package com.example.demo.service;

import com.example.demo.Entity.Article;
import com.example.demo.Entity.Comment;
import com.example.demo.Entity.User;
import com.example.demo.common.ApiException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Map;

@SuppressWarnings({"SqlResolve", "SqlNoDataSourceInspection", "SqlDialectInspection"})

@Service
public class CommentService {

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Autowired
    ArticleService articleService;
    //查看所有评论
    public List<Comment> list(String slug){
        Article article = findArticleOr404(articleService.getBySlug(slug));

        return jdbcTemplate.query(
                "SELECT c.id, c.article_id, c.author_id, c.body, c.created_at, c.updated_at, "
                + "u.username, u.bio, u.image "
                + "FROM comments c JOIN users u ON u.id = c.author_id "
                + "WHERE c.article_id = ? "
                + "ORDER BY c.created_at ASC, c.id ASC",
                this::mapComment,article.getId()
        );


    }

    @Transactional
    public Comment create(User currentUser,String slug,String body) {
        Article article = findArticleOr404(articleService.getBySlug(slug));

        String cleanbody = body == null ? "" : body.trim();

        if (cleanbody.isEmpty()) {
            throw new ApiException(422, Map.of("body", List.of("can't be blank")));
        }

        if (cleanbody.length() > 1000) {
            throw new ApiException(422, Map.of("body", List.of("不能超过1000个字符")));
        }

        KeyHolder keyHolder = new GeneratedKeyHolder();


        jdbcTemplate.update(
                connection -> {
                    PreparedStatement ps = connection.prepareStatement(
                            "INSERT INTO comments (article_id,author_id,body)"
                                    + "VALUES ( ?,?,? )",
                            new String[]{"id"}
                    );
                    ps.setLong(1, article.getId());
                    ps.setLong(2, currentUser.getId());
                    ps.setString(3, cleanbody);

                    return ps;
                }, keyHolder
        );
return getById(keyHolder.getKey().longValue());
    }


    //删评论
    @Transactional
    public void delect(User currentUser,String slug,Long commentId){
        Article article = findArticleOr404(articleService.getBySlug(slug));

        Comment comment = getById(commentId);

        if(comment == null){
            throw new ApiException(404,Map.of("resource",List.of("is not found")));
        }

        if(article.getId() !=comment.getArticleId() ){
            throw new ApiException(403, Map.of("resource", List.of("forbidden")));
        }

        if(currentUser.getId() != comment.getAuthorId()){
            throw new ApiException(403,Map.of("resource",List.of("你不是作者本人")));
        }
        jdbcTemplate.update(
                "DELETE FROM comments WHERE id = ?"
                ,commentId
        )  ;
    }




    public Comment getById(long id){
        List<Comment> comments = jdbcTemplate.query(
                "SELECT c.id,c.article_id,c.author_id,c.body,c.created_at,c.updated_at,u.username,u.bio,u.image"
                        + " FROM comments c LEFT JOIN users u ON u.id = c.author_id "
                        + "WHERE c.id = ?",
                this::mapComment,
                id
        );

      return comments.isEmpty()?null:comments.get(0);

    }








    public Article findArticleOr404(Article article){
        if(article == null){
            throw new ApiException(404,Map.of("resource",List.of("not found")));
        }

        return article;
    }

    public Comment mapComment(ResultSet rs,int rowNum) throws SQLException {

        Comment comment = new Comment();

        comment.setId( rs.getLong("id"));
        comment.setArticleId(rs.getLong("article_id"));
        comment.setAuthorId(rs.getLong("author_id"));
        comment.setBody(rs.getString("body"));
        Timestamp createdAt = rs.getTimestamp("created_at");
        comment.setCreatedAt(createdAt ==null?null:createdAt.toLocalDateTime());
        Timestamp updateAt = rs.getTimestamp("updated_at");
        comment.setUpdatedAt(updateAt == null?null:updateAt.toLocalDateTime());

        comment.setAuthorUsername(rs.getString("username"));
        comment.setAuthorBio(rs.getString("bio"));
        comment.setAuthorImage(rs.getString("image"));

    return comment;

    }




}































