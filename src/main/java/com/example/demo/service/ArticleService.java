package com.example.demo.service;


import com.example.demo.Entity.Article;
import com.example.demo.Entity.User;
import com.example.demo.common.ApiException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.*;
@SuppressWarnings({"SqlResolve", "SqlNoDataSourceInspection", "SqlDialectInspection"})
@Service
public class ArticleService {
    @Autowired
    JdbcTemplate jdbcTemplate;

    private Article mapArticle(ResultSet rs, int rowNow) throws SQLException {
        Article article = new Article();

        article.setId(rs.getLong("id"));

        article.setAuthorId(rs.getLong("author_id"));

        article.setSlug(rs.getString("slug"));

        article.setTitle(rs.getString("title"));

        article.setDescription(rs.getString("description"));

        article.setBody(rs.getString("body"));

        Timestamp createdAt = rs.getTimestamp("created_at");
        article.setCreatedAt(createdAt==null?null:createdAt.toLocalDateTime());

        Timestamp updateAt = rs.getTimestamp("updated_at");
        article.setUpdatedAt(updateAt == null?null:updateAt.toLocalDateTime());

return article;
    }

    private Article mapArticleWithState(ResultSet rs, int rowNum) throws SQLException {
        Article article = mapArticle(rs, rowNum);
        article.setFavoritesCount(rs.getLong("favorites_count"));
        article.setFavorited(rs.getBoolean("favorited"));
        article.setAuthorFollowing(rs.getBoolean("author_following"));
        return article;
    }


 @Transactional
 public Article create(User currentUser, String title, String description,
String body, List<String> tagList) {


     String cleanTitle = title == null ? "" : title.trim();
     String cleanDescription = description == null ? "" : description.trim();
     String cleanBody = body == null ? "" : body;

     Map<String, List<String>> errors = new LinkedHashMap<>();

     if (cleanTitle.isEmpty()) {
         errors.put("title", List.of("can't be blank"));
     } else if (cleanTitle.length() > 200) {
         errors.put("title", List.of("must be at most 200 characters"));
     }

     if (cleanDescription.isEmpty()) {
         errors.put("description", List.of("can't be blank"));
     } else if (cleanDescription.length() > 500) {
         errors.put("description", List.of("must at most 500 characters"));
     }

     if (cleanBody.isBlank()) {
         errors.put("body", List.of("can't be blank"));
     } else if (cleanBody.length() > 10000) {
         errors.put("body", List.of("must be at most 10000 characters"));
     }
     //标签集经过去重和删前后括号放进tags里面
     List<String> tags = normalizeTags(tagList);

     for (String tag : tags) {
         if (tag.length() > 50) {
             errors.put("tagList", List.of("each tag must be at most 50 characters"));
             break;
         }
     }

     if (!errors.isEmpty()) {
         throw new ApiException(422, errors);
     }

     String slug = createSlug(cleanTitle);

     KeyHolder keyHolder = new GeneratedKeyHolder();
        //这里写labdmd只是为了拿主键
     jdbcTemplate.update(connection ->{
         PreparedStatement ps = connection.prepareStatement(
                 "INSERT INTO articles (slug,title,description,body,author_id)"
                 +"VALUES (  ?, ?, ?, ?, ? )",
                 new String[]{"id"}
         );
         ps.setString(1,slug);
         ps.setString(2,cleanTitle);
         ps.setString(3,cleanDescription);
         ps.setString(4,cleanBody);
         ps.setLong(5,currentUser.getId());
         return ps;

     },keyHolder);
        //getKey()返回number，long去转
     long articleId = keyHolder.getKey().longValue();

     insertTags(articleId,tags);

        return getBySlug(slug);
 }

 @Transactional
 public Article update(User currentUser,String slug,String title,
                       String description,String body,List<String> tagList){
     Article article = getBySlug(slug);
     if(article == null){
         throw new ApiException(404,Map.of("resource",List.of("文章不存在")));

     }
    if(article.getAuthorId() != currentUser.getId()){
        throw new ApiException(403,Map.of("resource",List.of("不是作者本人")));

    }

    Map<String,List<String>> errors = new LinkedHashMap<>();

    String cleanTitle = null;

    if(title != null){
        cleanTitle = title.trim();
        if(cleanTitle.isEmpty()){
            errors.put("title",List.of("can't be blank"));
        } else if (cleanTitle.length() > 200) {
            errors.put("title",List.of("最多200个字"));
        }
    }
     String cleanDescription = null;
     if (description != null) {
         cleanDescription = description.trim();
         if (cleanDescription.isEmpty()) {
             errors.put("description", List.of("can't be blank"));
         } else if (cleanDescription.length() > 500) {
             errors.put("description", List.of("must be at most 500 characters"));
         }
     }

     String cleanBody = null;
     if (body != null) {
         cleanBody = body;
         if (cleanBody.isBlank()) {
             errors.put("body", List.of("can't be blank"));
         } else if (cleanBody.length() > 10000) {
             errors.put("body", List.of("must be at most 10000 characters"));
         }
     }

     List<String> tags = null;
     if (tagList != null) {
         tags = normalizeTags(tagList);
         for (String tag : tags) {
             if (tag.length() > 50) {
                 errors.put("tagList", List.of("each tag must be at most 50 characters"));
                 break;
             }
         }
     }
     if(!errors.isEmpty()){
         throw new ApiException(422,errors);
     }

     if(cleanTitle != null){
         jdbcTemplate.update(
                 "UPDATE articles SET title = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?",
                 cleanTitle, article.getId());
     }

     if(cleanBody != null){
         jdbcTemplate.update(
                 "UPDATE articles SET body = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?",
                 cleanBody, article.getId());
     }

     if (cleanDescription != null) {
         jdbcTemplate.update(
                 "UPDATE articles SET description = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?",
                 cleanDescription, article.getId());
     }

     if(tags != null){
         jdbcTemplate.update("DELETE FROM article_tags WHERE article_id = ?",article.getId());
         insertTags(article.getId(),tags);
         jdbcTemplate.update(
                 "UPDATE articles SET updated_at = CURRENT_TIMESTAMP WHERE id = ?",
                 article.getId());
     }

return getBySlug(slug, currentUser.getId());
 }

 @Transactional
 public void delete(User currentUser ,String slug){
     Article article = getBySlug(slug);
     if(article == null){
         throw new ApiException(404,Map.of("resource",List.of("文章不存在")));
     }

     if(article.getAuthorId() != currentUser.getId()){
         throw new ApiException(403,Map.of("resource",List.of("你不是作者！")));
     }

     jdbcTemplate.update("DELETE FROM articles WHERE id = ?",article.getId());

 }

 public List<Article> list(int limit,int offset,String tag,String author
                                ,String favoritedBy ,long viewerId){
        if(limit<1){
            limit=20;
        }

        if(limit>100){
            limit = 100;
        }

        if(offset <0){
            offset=0;
        }

     ArrayList<Object> args = new ArrayList<>();
    //造sql片段 ...and...
   String where = buildWhere(tag,author,favoritedBy,args);

     String sql = ARTICLE_SELECT + "WHERE 1 = 1" + where
             + " ORDER BY a.created_at DESC, a.id DESC LIMIT ? OFFSET ?";

     List<Object> allArgs = new ArrayList<>();
     allArgs.add(viewerId);
     allArgs.add(viewerId);
     allArgs.addAll(args);
     allArgs.add(limit);
     allArgs.add(offset);

     List<Article> articles = jdbcTemplate.query(sql, this::mapArticleWithState, allArgs.toArray());
    for(Article article:articles){
        article.setTagList(findTags(article.getId()));
    }

    return articles;

    }

    public List<Article> feed(long viewId , int limit ,int offset) {
        if (limit < 1) {
            limit = 20;
        }
        if (limit > 100) {
            limit = 100;
        }
        if (offset < 0) {
            offset = 0;
        }

        String sql = ARTICLE_SELECT
                + "WHERE a.author_id IN (SELECT following_id FROM follows WHERE follower_id = ?) "
                + "ORDER BY a.created_at DESC,a.id DESC LIMIT ? OFFSET ?";
        List<Article> articles = jdbcTemplate.query(
                sql, this::mapArticleWithState, viewId, viewId, viewId, limit, offset
        );
        for (Article article : articles) {
            article.setTagList(findTags(article.getId()));
        }
        return articles;
    }

    public long feedCount (long viewerId) {
        Long total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM articles a WHERE a.author_id IN "
                        + "(SELECT following_id FROM follows WHERE follower_id = ?) "
                , Long.class, viewerId);
        return total == null? 0:total;
    }


    private static final String ARTICLE_SELECT =
            "SELECT a.id, a.slug, a.title, a.description, a.body, a.author_id, a.created_at, a.updated_at, "
                    + "(SELECT COUNT(*) FROM favorites f WHERE f.article_id = a.id) AS favorites_count, "
                    + "EXISTS (SELECT 1 FROM favorites f2 WHERE f2.article_id = a.id AND f2.user_id = ?) AS favorited, "
                    + "EXISTS (SELECT 1 FROM follows fo WHERE fo.follower_id = ? AND fo.following_id = a.author_id) AS author_following "
                    + "FROM articles a ";

    public long count (String tag,String author,String favoritedBy){
        ArrayList<Object> args = new ArrayList<>();
     String where =    buildWhere(tag,author,favoritedBy,args);
     Long total = jdbcTemplate.queryForObject(
             "SELECT COUNT(*) FROM articles a WHERE 1=1"+where,
             Long.class,args.toArray()
     );
     return total == null?0:total;
    }

 private List<String> normalizeTags(List<String> tagList){
     LinkedHashSet<String> tags = new LinkedHashSet<>();
     if(tagList !=null){
         for (String raw : tagList){
             if(raw == null){
                 continue;
             }
             String tag = raw.trim();
             if(!tag.isEmpty()){
                 tags.add(tag);
             }
         }
     }
     return new ArrayList<>(tags);
 }

 public List<String> getTags() {
        return jdbcTemplate.queryForList(
                "SELECT DISTINCT tag FROM article_tags ORDER BY tag", String.class);
    }
    //创建逻辑
 private String createSlug(String title){
        String base = title.toLowerCase(Locale.ROOT)
             .replaceAll("[^a-z0-9]+","-")
             .replaceAll("^-|-$","");
        if(base.isEmpty()){
            base="article";
        }
        return base+"-"+System.currentTimeMillis();

 }

 private void insertTags(long articleId,List<String> tags){
        for (String tag : tags){
            jdbcTemplate.update(
                    "INSERT INTO article_tags (article_id,tag)" +
                            "VALUES ( ?,? )",articleId,tag
            );
        }
 }

    public Article getBySlug(String slug) {
        return getBySlug(slug, -1);
    }

    public Article getBySlug(String slug, long viewerId) {
        List<Article> articles = jdbcTemplate.query(
                ARTICLE_SELECT + "WHERE a.slug = ?",
                this::mapArticleWithState, viewerId, viewerId, slug);
        if (articles.isEmpty()) {
            return null;
        }
        Article article = articles.get(0);
        article.setTagList(findTags(article.getId()));
        return article;
    }

 public List<String> findTags(long articledId) {
        return jdbcTemplate.queryForList(
                "SELECT tag FROM article_tags WHERE article_id = ?",
                String.class ,articledId
        );


 }
 private String buildWhere(String tag,String author,String favoritedBy ,List<Object> args){
     StringBuilder where = new StringBuilder();
     if(tag!= null &&!tag.isBlank()){
         where.append(" AND EXISTS(SELECT 1 FROM article_tags t "
         +"WHERE t.article_id = a.id AND t.tag = ?)");
         args.add(tag.trim());

     }

     if(author!= null&&!author.isBlank()){
         where.append(" AND a.author_id = (SELECT id FROM users WHERE username = ?)");
         args.add(author.trim());
     }

     if(favoritedBy != null && !favoritedBy.isBlank()){
         where.append(" AND EXISTS (SELECT 1 FROM favorites f JOIN users u ON u.id = f.user_id"
                 + " WHERE f.article_id = a.id AND u.username = ?)");
         args.add(favoritedBy.trim());
     }
     return where.toString();
     }

     @Transactional
    public Article favorite(User user,String slug){
         Article article = getBySlug(slug);
         if(article == null){
             throw new ApiException(404,Map.of("resource",List.of("is blank")));
         }
         try {
             jdbcTemplate.update(
                     "INSERT INTO favorites (user_id,article_id) VALUES ( ?,? )",
                     user.getId(),article.getId());
             }catch(DuplicateKeyException e){

             }
             return getBySlug(slug, user.getId());

     }

    @Transactional
    public Article unfavorite(User currentUser, String slug) {
        // 文章必须存在。
        Article article = getBySlug(slug);
        if (article == null) {
            throw new ApiException(404, Map.of("resource", List.of("not found")));
        }
        // 删除 0 行也没关系，就当已经取消过。
        jdbcTemplate.update(
                "DELETE FROM favorites WHERE user_id = ? AND article_id = ?",
                currentUser.getId(), article.getId());
        // 返回带最新收藏状态的文章。
        return getBySlug(slug, currentUser.getId());
    }

}

























