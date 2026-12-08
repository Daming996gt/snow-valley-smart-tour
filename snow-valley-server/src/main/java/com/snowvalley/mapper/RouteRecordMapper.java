package com.snowvalley.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.snowvalley.entity.RouteRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;

@Mapper
public interface RouteRecordMapper {

    String COLUMNS = "id, user_id AS userId, route_name AS routeName, preference, "
            + "start_area_id AS startAreaId, max_duration AS maxDuration, "
            + "total_wait_minutes AS totalWaitMinutes, total_walk_minutes AS totalWalkMinutes, "
            + "crowd_cost AS crowdCost, total_cost AS totalCost, computed_at AS computedAt, "
            + "algorithm_version AS algorithmVersion, graph_version AS graphVersion, "
            + "scenario_id AS scenarioId, data_source AS dataSource, "
            + "save_token_hash AS saveTokenHash, is_demo AS isDemo, deleted, "
            + "create_time AS createTime, update_time AS updateTime";

    @Select("SELECT " + COLUMNS + " FROM route_record WHERE id = #{id} AND deleted = 0 LIMIT 1")
    RouteRecord findById(@Param("id") long id);

    @Select("SELECT " + COLUMNS + " FROM route_record "
            + "WHERE user_id = #{userId} AND save_token_hash = #{tokenHash} AND deleted = 0 LIMIT 1")
    RouteRecord findByUserAndTokenHash(@Param("userId") long userId,
                                       @Param("tokenHash") String tokenHash);

    @Select("SELECT " + COLUMNS + " FROM route_record "
            + "WHERE user_id = #{userId} AND deleted = 0 "
            + "AND computed_at >= #{startTime} AND computed_at <= #{endTime} "
            + "ORDER BY computed_at DESC, id DESC")
    IPage<RouteRecord> selectHistoryPage(Page<RouteRecord> page,
                                         @Param("userId") long userId,
                                         @Param("startTime") LocalDateTime startTime,
                                         @Param("endTime") LocalDateTime endTime);

    @Insert("INSERT INTO route_record (user_id, route_name, preference, start_area_id, max_duration, "
            + "total_wait_minutes, total_walk_minutes, crowd_cost, total_cost, computed_at, "
            + "algorithm_version, graph_version, scenario_id, data_source, save_token_hash, "
            + "is_demo, deleted, create_time, update_time) VALUES (#{userId}, #{routeName}, "
            + "#{preference}, #{startAreaId}, #{maxDuration}, #{totalWaitMinutes}, "
            + "#{totalWalkMinutes}, #{crowdCost}, #{totalCost}, #{computedAt}, #{algorithmVersion}, "
            + "#{graphVersion}, #{scenarioId}, #{dataSource}, #{saveTokenHash}, 0, 0, "
            + "#{createTime}, #{createTime})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(RouteRecord record);
}
