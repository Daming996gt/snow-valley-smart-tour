package com.snowvalley.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.snowvalley.entity.QueueRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 排队快照查询。所有“当前”查询统一按场景 + 来源过滤，
 * 再按 record_time DESC, id DESC 取最新，且不返回未来时间的记录。
 */
@Mapper
public interface QueueRecordMapper {

    String COLUMNS = "q.id, q.attraction_id AS attractionId, a.name AS attractionName, "
            + "q.waiting_minutes AS waitingMinutes, q.data_source AS dataSource, "
            + "q.scenario_id AS scenarioId, q.record_time AS recordTime, q.created_by AS createdBy, "
            + "q.is_demo AS isDemo, q.deleted, q.create_time AS createTime, q.update_time AS updateTime";

    String FROM_WITH_ATTRACTION = "FROM queue_record q "
            + "JOIN attraction a ON a.id = q.attraction_id AND a.deleted = 0 ";

    String OUTER_COLUMNS = "t.id, t.attraction_id AS attractionId, a.name AS attractionName, "
            + "t.waiting_minutes AS waitingMinutes, t.data_source AS dataSource, "
            + "t.scenario_id AS scenarioId, t.record_time AS recordTime, t.created_by AS createdBy, "
            + "t.is_demo AS isDemo, t.deleted, t.create_time AS createTime, t.update_time AS updateTime";

    @Select("SELECT " + OUTER_COLUMNS + " FROM ("
            + "SELECT q.*, ROW_NUMBER() OVER (PARTITION BY q.attraction_id "
            + "ORDER BY q.record_time DESC, q.id DESC) AS rn "
            + "FROM queue_record q WHERE q.deleted = 0 "
            + "AND q.scenario_id = #{scenarioId} AND q.data_source = #{dataSource} "
            + "AND q.record_time <= #{asOf}) t "
            + "JOIN attraction a ON a.id = t.attraction_id AND a.deleted = 0 "
            + "WHERE t.rn = 1 ORDER BY a.id")
    List<QueueRecord> selectLatestPerAttraction(@Param("scenarioId") String scenarioId,
                                                @Param("dataSource") String dataSource,
                                                @Param("asOf") LocalDateTime asOf);

    @Select("SELECT " + COLUMNS + " " + FROM_WITH_ATTRACTION
            + "WHERE q.deleted = 0 AND q.attraction_id = #{attractionId} "
            + "AND q.scenario_id = #{scenarioId} AND q.data_source = #{dataSource} "
            + "AND q.record_time <= #{asOf} "
            + "ORDER BY q.record_time DESC, q.id DESC LIMIT 1")
    QueueRecord findLatestByAttraction(@Param("attractionId") long attractionId,
                                       @Param("scenarioId") String scenarioId,
                                       @Param("dataSource") String dataSource,
                                       @Param("asOf") LocalDateTime asOf);

    @Select("<script>"
            + "SELECT " + COLUMNS + " " + FROM_WITH_ATTRACTION
            + "WHERE q.deleted = 0 "
            + "<if test=\"attractionId != null\">AND q.attraction_id = #{attractionId} </if>"
            + "<if test=\"scenarioId != null and scenarioId.length() > 0\">"
            + "AND q.scenario_id = #{scenarioId} </if>"
            + "<if test=\"dataSource != null and dataSource.length() > 0\">"
            + "AND q.data_source = #{dataSource} </if>"
            + "<if test=\"startTime != null\">AND q.record_time &gt;= #{startTime} </if>"
            + "<if test=\"endTime != null\">AND q.record_time &lt;= #{endTime} </if>"
            + "ORDER BY q.record_time DESC, q.id DESC"
            + "</script>")
    IPage<QueueRecord> selectHistoryPage(Page<QueueRecord> page,
                                         @Param("attractionId") Long attractionId,
                                         @Param("scenarioId") String scenarioId,
                                         @Param("dataSource") String dataSource,
                                         @Param("startTime") LocalDateTime startTime,
                                         @Param("endTime") LocalDateTime endTime);

    @Select("SELECT DISTINCT q.attraction_id FROM queue_record q "
            + "JOIN attraction a ON a.id = q.attraction_id AND a.deleted = 0 "
            + "WHERE q.deleted = 0 AND q.scenario_id = #{scenarioId} "
            + "AND q.data_source = #{dataSource}")
    List<Long> selectReportedAttractionIds(@Param("scenarioId") String scenarioId,
                                           @Param("dataSource") String dataSource);

    @Select("SELECT COUNT(*) FROM queue_record WHERE deleted = 0 "
            + "AND scenario_id = #{scenarioId} AND data_source = #{dataSource}")
    int countByScenarioAndSource(@Param("scenarioId") String scenarioId,
                                 @Param("dataSource") String dataSource);

    @Insert("INSERT INTO queue_record (attraction_id, waiting_minutes, data_source, scenario_id, "
            + "record_time, created_by, is_demo, deleted) "
            + "VALUES (#{attractionId}, #{waitingMinutes}, #{dataSource}, #{scenarioId}, "
            + "#{recordTime}, #{createdBy}, 0, 0)")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(QueueRecord record);
}
