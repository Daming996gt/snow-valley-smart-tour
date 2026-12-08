package com.snowvalley.mapper;

import com.snowvalley.entity.RouteItem;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 路线明细。联表项目与区域时不过滤 deleted：
 * 逻辑删除保留物理行，历史详情据此展示失效项目的当时名称。
 */
@Mapper
public interface RouteItemMapper {

    @Select("SELECT ri.id, ri.route_id AS routeId, ri.attraction_id AS attractionId, "
            + "ri.`sequence` AS sequence, ri.wait_minutes AS waitMinutes, "
            + "ri.crowd_level AS crowdLevel, ri.walk_minutes_from_previous AS walkMinutesFromPrevious, "
            + "ri.data_quality AS dataQuality, ri.create_time AS createTime, "
            + "a.name AS attractionName, a.area_id AS areaId, a.status AS attractionStatus, "
            + "a.deleted AS attractionDeleted, ar.area_code AS areaCode, ar.area_name AS areaName, "
            + "ar.is_open AS areaOpen, ar.deleted AS areaDeleted "
            + "FROM route_item ri "
            + "LEFT JOIN attraction a ON a.id = ri.attraction_id "
            + "LEFT JOIN park_area ar ON ar.id = a.area_id "
            + "WHERE ri.route_id = #{routeId} ORDER BY ri.`sequence`")
    List<RouteItem> selectByRouteId(@Param("routeId") long routeId);

    @Insert("INSERT INTO route_item (route_id, attraction_id, `sequence`, wait_minutes, crowd_level, "
            + "walk_minutes_from_previous, data_quality) VALUES (#{routeId}, #{attractionId}, "
            + "#{sequence}, #{waitMinutes}, #{crowdLevel}, #{walkMinutesFromPrevious}, #{dataQuality})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(RouteItem item);
}
