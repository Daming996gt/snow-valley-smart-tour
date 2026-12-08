package com.snowvalley.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.snowvalley.entity.ParkAttraction;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface ParkAttractionMapper {

    String COLUMNS = "a.id, a.area_id AS areaId, a.name, a.category, a.image_url AS imageUrl, "
            + "a.description, a.pos_x AS posX, a.pos_y AS posY, a.status, a.sort_weight AS sortWeight, "
            + "a.is_demo AS isDemo, a.deleted, a.create_time AS createTime, a.update_time AS updateTime";

    String FROM_ATTRACTION = "FROM attraction a ";

    @Select("SELECT " + COLUMNS + " " + FROM_ATTRACTION
            + "WHERE a.id = #{id} AND a.deleted = 0 LIMIT 1")
    ParkAttraction findById(@Param("id") long id);

    @Select("SELECT " + COLUMNS + " " + FROM_ATTRACTION
            + "WHERE a.deleted = 0 ORDER BY a.id")
    List<ParkAttraction> selectAllActive();

    @Select("<script>"
            + "SELECT " + COLUMNS + " " + FROM_ATTRACTION
            + "WHERE a.deleted = 0 AND a.id IN "
            + "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach>"
            + " ORDER BY a.id"
            + "</script>")
    List<ParkAttraction> selectByIds(@Param("ids") List<Long> ids);

    @Select("SELECT " + COLUMNS + " " + FROM_ATTRACTION
            + "WHERE a.area_id = #{areaId} AND a.deleted = 0 "
            + "ORDER BY a.sort_weight DESC, a.id ASC")
    List<ParkAttraction> selectByAreaId(@Param("areaId") long areaId);

    @Select("<script>"
            + "SELECT " + COLUMNS + " " + FROM_ATTRACTION
            + "WHERE a.deleted = 0 "
            + "<if test=\"areaId != null\">AND a.area_id = #{areaId} </if>"
            + "<if test=\"category != null and category.length() > 0\">AND a.category = #{category} </if>"
            + "<if test=\"status != null\">AND a.status = #{status} </if>"
            + "<if test=\"keyword != null and keyword.length() > 0\">"
            + "AND a.name LIKE CONCAT('%', #{keyword}, '%') "
            + "</if>"
            + "</script>")
    IPage<ParkAttraction> selectPage(Page<ParkAttraction> page,
                                     @Param("areaId") Long areaId,
                                     @Param("category") String category,
                                     @Param("status") Integer status,
                                     @Param("keyword") String keyword);

    @Select("SELECT DISTINCT category FROM attraction "
            + "WHERE deleted = 0 AND category IS NOT NULL AND category <> '' ORDER BY category")
    List<String> selectCategories();

    @Select("SELECT COUNT(*) FROM attraction WHERE area_id = #{areaId} AND deleted = 0")
    int countActiveByAreaId(@Param("areaId") long areaId);

    @Select("SELECT id, pos_x AS posX, pos_y AS posY, category FROM attraction "
            + "WHERE deleted = 0 AND pos_x IS NOT NULL AND pos_y IS NOT NULL ORDER BY id")
    List<ParkAttraction> selectMapMarkers();

    @Insert("INSERT INTO attraction (area_id, name, category, image_url, description, pos_x, pos_y, "
            + "status, sort_weight, is_demo, deleted) "
            + "VALUES (#{areaId}, #{name}, #{category}, #{imageUrl}, #{description}, #{posX}, #{posY}, "
            + "#{status}, #{sortWeight}, 0, 0)")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(ParkAttraction attraction);

    @Update("UPDATE attraction SET area_id = #{areaId}, name = #{name}, category = #{category}, "
            + "image_url = #{imageUrl}, description = #{description}, pos_x = #{posX}, pos_y = #{posY}, "
            + "status = #{status}, sort_weight = #{sortWeight} WHERE id = #{id} AND deleted = 0")
    int update(ParkAttraction attraction);

    @Update("UPDATE attraction SET deleted = 1 WHERE id = #{id} AND deleted = 0")
    int logicDelete(@Param("id") long id);

    /**
     * 地图配置只更新示意图坐标，不触碰排队、路网或其他业务字段。
     */
    @Update("UPDATE attraction SET pos_x = #{x}, pos_y = #{y} WHERE id = #{id} AND deleted = 0")
    int updateMapPosition(@Param("id") long id,
                          @Param("x") double x,
                          @Param("y") double y);
}
