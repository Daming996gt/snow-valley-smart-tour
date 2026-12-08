package com.snowvalley.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.snowvalley.dto.AreaComparisonRow;
import com.snowvalley.dto.CrowdTrendRow;
import com.snowvalley.entity.CrowdData;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 客流快照查询。所有“当前”查询统一按场景 + 来源过滤，
 * 再按 record_time DESC, id DESC 取最新，且不返回未来时间的记录。
 */
@Mapper
public interface CrowdDataMapper {

    String COLUMNS = "c.id, c.area_id AS areaId, c.visitor_count AS visitorCount, "
            + "c.crowd_index AS crowdIndex, c.crowd_level AS crowdLevel, c.data_source AS dataSource, "
            + "c.scenario_id AS scenarioId, c.record_time AS recordTime, c.created_by AS createdBy, "
            + "c.is_demo AS isDemo, c.deleted, c.create_time AS createTime, c.update_time AS updateTime, "
            + "a.area_code AS areaCode, a.area_name AS areaName";

    String FROM_WITH_AREA = "FROM crowd_data c JOIN park_area a ON a.id = c.area_id AND a.deleted = 0 ";

    String OUTER_COLUMNS = "t.id, t.area_id AS areaId, t.visitor_count AS visitorCount, "
            + "t.crowd_index AS crowdIndex, t.crowd_level AS crowdLevel, t.data_source AS dataSource, "
            + "t.scenario_id AS scenarioId, t.record_time AS recordTime, t.created_by AS createdBy, "
            + "t.is_demo AS isDemo, t.deleted, t.create_time AS createTime, t.update_time AS updateTime, "
            + "a.area_code AS areaCode, a.area_name AS areaName";

    @Select("SELECT " + OUTER_COLUMNS + " FROM ("
            + "SELECT c.*, ROW_NUMBER() OVER (PARTITION BY c.area_id "
            + "ORDER BY c.record_time DESC, c.id DESC) AS rn "
            + "FROM crowd_data c WHERE c.deleted = 0 "
            + "AND c.scenario_id = #{scenarioId} AND c.data_source = #{dataSource} "
            + "AND c.record_time <= #{asOf}) t "
            + "JOIN park_area a ON a.id = t.area_id AND a.deleted = 0 "
            + "WHERE t.rn = 1 ORDER BY a.area_code")
    List<CrowdData> selectLatestPerArea(@Param("scenarioId") String scenarioId,
                                        @Param("dataSource") String dataSource,
                                        @Param("asOf") LocalDateTime asOf);

    @Select("SELECT " + COLUMNS + " " + FROM_WITH_AREA
            + "WHERE c.deleted = 0 AND c.area_id = #{areaId} "
            + "AND c.scenario_id = #{scenarioId} AND c.data_source = #{dataSource} "
            + "AND c.record_time <= #{asOf} "
            + "ORDER BY c.record_time DESC, c.id DESC LIMIT 1")
    CrowdData findLatestByArea(@Param("areaId") long areaId,
                               @Param("scenarioId") String scenarioId,
                               @Param("dataSource") String dataSource,
                               @Param("asOf") LocalDateTime asOf);

    @Select("<script>"
            + "SELECT " + COLUMNS + " " + FROM_WITH_AREA
            + "WHERE c.deleted = 0 "
            + "<if test=\"areaId != null\">AND c.area_id = #{areaId} </if>"
            + "<if test=\"scenarioId != null and scenarioId.length() > 0\">"
            + "AND c.scenario_id = #{scenarioId} </if>"
            + "<if test=\"dataSource != null and dataSource.length() > 0\">"
            + "AND c.data_source = #{dataSource} </if>"
            + "<if test=\"startTime != null\">AND c.record_time &gt;= #{startTime} </if>"
            + "<if test=\"endTime != null\">AND c.record_time &lt;= #{endTime} </if>"
            + "ORDER BY c.record_time DESC, c.id DESC"
            + "</script>")
    IPage<CrowdData> selectHistoryPage(Page<CrowdData> page,
                                       @Param("areaId") Long areaId,
                                       @Param("scenarioId") String scenarioId,
                                       @Param("dataSource") String dataSource,
                                       @Param("startTime") LocalDateTime startTime,
                                       @Param("endTime") LocalDateTime endTime);

    @Select("<script>"
            + "SELECT DATE_FORMAT(c.record_time, #{dateFormat}) AS bucket, "
            + "ROUND(AVG(c.visitor_count), 1) AS avgVisitors, "
            + "ROUND(AVG(c.crowd_index), 2) AS avgCrowdIndex, "
            + "ROUND(MAX(c.crowd_index), 2) AS maxCrowdIndex "
            + "FROM crowd_data c WHERE c.deleted = 0 "
            + "AND c.scenario_id = #{scenarioId} AND c.data_source = #{dataSource} "
            + "AND c.record_time &gt;= #{startTime} AND c.record_time &lt;= #{endTime} "
            + "<if test=\"areaId != null\">AND c.area_id = #{areaId} </if>"
            + "GROUP BY bucket ORDER BY bucket"
            + "</script>")
    List<CrowdTrendRow> selectTrend(@Param("areaId") Long areaId,
                                    @Param("scenarioId") String scenarioId,
                                    @Param("dataSource") String dataSource,
                                    @Param("startTime") LocalDateTime startTime,
                                    @Param("endTime") LocalDateTime endTime,
                                    @Param("dateFormat") String dateFormat);

    @Select("SELECT DISTINCT c.area_id FROM crowd_data c "
            + "JOIN park_area a ON a.id = c.area_id AND a.deleted = 0 "
            + "WHERE c.deleted = 0 AND c.scenario_id = #{scenarioId} "
            + "AND c.data_source = #{dataSource}")
    List<Long> selectReportedAreaIds(@Param("scenarioId") String scenarioId,
                                     @Param("dataSource") String dataSource);

    /**
     * 区域对比聚合。crowdedRecordCount 与驾驶舱等级口径一致：
     * 等级指数 61 起为拥挤，即原始指数严格大于 60 的记录数。
     * 仅返回有记录的区域，缺失区域不补 0。
     */
    @Select("SELECT a.id AS areaId, a.area_name AS areaName, "
            + "ROUND(AVG(c.visitor_count), 1) AS avgVisitors, "
            + "MAX(c.visitor_count) AS maxVisitors, "
            + "ROUND(AVG(c.crowd_index), 2) AS avgCrowdIndex, "
            + "ROUND(MAX(c.crowd_index), 2) AS maxCrowdIndex, "
            + "SUM(CASE WHEN c.crowd_index > 60 THEN 1 ELSE 0 END) AS crowdedRecordCount "
            + "FROM crowd_data c JOIN park_area a ON a.id = c.area_id AND a.deleted = 0 "
            + "WHERE c.deleted = 0 AND c.scenario_id = #{scenarioId} "
            + "AND c.data_source = #{dataSource} "
            + "AND c.record_time >= #{startTime} AND c.record_time <= #{endTime} "
            + "GROUP BY a.id, a.area_code, a.area_name "
            + "ORDER BY avgVisitors DESC, a.area_code")
    List<AreaComparisonRow> selectAreaComparison(@Param("scenarioId") String scenarioId,
                                                 @Param("dataSource") String dataSource,
                                                 @Param("startTime") LocalDateTime startTime,
                                                 @Param("endTime") LocalDateTime endTime);

    @Select("SELECT COUNT(*) FROM crowd_data WHERE deleted = 0 "
            + "AND scenario_id = #{scenarioId} AND data_source = #{dataSource}")
    int countByScenarioAndSource(@Param("scenarioId") String scenarioId,
                                 @Param("dataSource") String dataSource);

    @Insert("INSERT INTO crowd_data (area_id, visitor_count, crowd_index, crowd_level, data_source, "
            + "scenario_id, record_time, created_by, is_demo, deleted) "
            + "VALUES (#{areaId}, #{visitorCount}, #{crowdIndex}, #{crowdLevel}, #{dataSource}, "
            + "#{scenarioId}, #{recordTime}, #{createdBy}, 0, 0)")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(CrowdData record);
}
