package com.snowvalley.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.snowvalley.entity.UserFavorite;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface UserFavoriteMapper {

    /**
     * 唯一键包含逻辑删除行，添加前必须连同已删除记录一起检查，以便恢复原记录。
     */
    @Select("SELECT id, user_id AS userId, attraction_id AS attractionId, is_demo AS isDemo, "
            + "deleted, create_time AS createTime, update_time AS updateTime "
            + "FROM user_favorite WHERE user_id = #{userId} AND attraction_id = #{attractionId} LIMIT 1")
    UserFavorite findByUserAndAttractionIncludingDeleted(@Param("userId") long userId,
                                                         @Param("attractionId") long attractionId);

    @Select("SELECT id, user_id AS userId, attraction_id AS attractionId, is_demo AS isDemo, "
            + "deleted, create_time AS createTime, update_time AS updateTime "
            + "FROM user_favorite WHERE id = #{id} LIMIT 1")
    UserFavorite findByIdIncludingDeleted(@Param("id") long id);

    @Select("SELECT f.id, f.attraction_id AS attractionId, a.name AS attractionName, "
            + "a.image_url AS imageUrl, ar.area_name AS areaName, a.area_id AS areaId, "
            + "f.create_time AS createTime "
            + "FROM user_favorite f "
            + "JOIN attraction a ON a.id = f.attraction_id AND a.deleted = 0 "
            + "LEFT JOIN park_area ar ON ar.id = a.area_id "
            + "WHERE f.user_id = #{userId} AND f.deleted = 0 "
            + "ORDER BY f.create_time DESC, f.id DESC")
    IPage<UserFavorite> selectPage(Page<UserFavorite> page, @Param("userId") long userId);

    @Insert("INSERT INTO user_favorite (user_id, attraction_id, is_demo, deleted) "
            + "VALUES (#{userId}, #{attractionId}, 0, 0)")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(UserFavorite favorite);

    @Update("UPDATE user_favorite SET deleted = 0, create_time = CURRENT_TIMESTAMP, "
            + "update_time = CURRENT_TIMESTAMP WHERE id = #{id}")
    int restore(@Param("id") long id);

    @Update("UPDATE user_favorite SET deleted = 1 WHERE id = #{id} AND user_id = #{userId} "
            + "AND deleted = 0")
    int logicDelete(@Param("id") long id, @Param("userId") long userId);
}
