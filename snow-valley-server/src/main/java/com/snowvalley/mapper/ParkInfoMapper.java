package com.snowvalley.mapper;

import com.snowvalley.entity.ParkInfo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface ParkInfoMapper {

    @Select("SELECT id, park_name AS parkName, description, cover_url AS coverUrl, open_status AS openStatus, "
            + "current_scenario_id AS currentScenarioId, current_data_source AS currentDataSource, "
            + "threshold_yellow AS thresholdYellow, threshold_red AS thresholdRed, "
            + "scenario_revision AS scenarioRevision, map_config_version AS mapConfigVersion, "
            + "map_config AS mapConfig, is_demo AS isDemo, deleted, "
            + "create_time AS createTime, update_time AS updateTime "
            + "FROM park_info WHERE deleted = 0 ORDER BY id LIMIT 1")
    ParkInfo findCurrent();

    /**
     * 场景切换只更新生效场景、来源与修订号，不删除任何历史记录。
     */
    @Update("UPDATE park_info SET current_scenario_id = #{scenarioId}, "
            + "current_data_source = #{dataSource}, scenario_revision = scenario_revision + 1 "
            + "WHERE id = #{id} AND deleted = 0")
    int updateScenario(@Param("id") long id,
                       @Param("scenarioId") String scenarioId,
                       @Param("dataSource") String dataSource);

    /**
     * 只更新预警阈值，不触碰热力颜色分级与场景配置。
     */
    @Update("UPDATE park_info SET threshold_yellow = #{yellow}, threshold_red = #{red} "
            + "WHERE id = #{id} AND deleted = 0")
    int updateThresholds(@Param("id") long id,
                         @Param("yellow") int yellow,
                         @Param("red") int red);

    /**
     * 只更新地图配置与版本号。路网边权保存在 park-graph-*.json，不由地图拖动改写。
     */
    @Update("UPDATE park_info SET map_config_version = #{version}, map_config = #{mapConfig} "
            + "WHERE id = #{id} AND deleted = 0")
    int updateMapConfig(@Param("id") long id,
                        @Param("version") String version,
                        @Param("mapConfig") String mapConfig);
}
