package com.snowvalley.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.snowvalley.entity.WarningRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 预警记录读写与生命周期维护。
 * 预警判定前先用 area 行锁串行化同一区域，再用 {@link #selectLatestEpisodeForUpdate} 做当前读，
 * 保证“先查询再插入”发生在同一事务与锁保护下，避免并发重复预警。
 */
@Mapper
public interface WarningRecordMapper {

    /** 仅预警表字段，供加锁当前读使用（不联表，避免 FOR UPDATE 锁到联表可选行）。 */
    String BASE_COLUMNS = "w.id, w.area_id AS areaId, w.level, w.crowd_index AS crowdIndex, w.status, "
            + "w.trigger_time AS triggerTime, w.last_over_time AS lastOverTime, "
            + "w.handled_by AS handledBy, w.handled_time AS handledTime, "
            + "w.handle_reason AS handleReason, w.notice, w.resolved_time AS resolvedTime, "
            + "w.scenario_id AS scenarioId, w.data_source AS dataSource, w.is_demo AS isDemo, "
            + "w.deleted, w.create_time AS createTime, w.update_time AS updateTime";

    String COLUMNS = BASE_COLUMNS + ", a.area_code AS areaCode, a.area_name AS areaName, "
            + "sa.username AS handledByName";

    String FROM_WITH_AREA = "FROM warning_record w "
            + "JOIN park_area a ON a.id = w.area_id AND a.deleted = 0 "
            + "LEFT JOIN sys_admin sa ON sa.id = w.handled_by ";

    @Select("SELECT " + COLUMNS + " " + FROM_WITH_AREA + "WHERE w.id = #{id} AND w.deleted = 0 LIMIT 1")
    WarningRecord findById(@Param("id") long id);

    /**
     * 当前读（FOR UPDATE）：在区域行锁之后调用，读取该区域 + 场景 + 来源的最新一条预警（含已人工确认未恢复的）。
     * 只有最新一条 episode 参与状态判定；旧的升级/降级记录自然被新记录覆盖。
     */
    @Select("SELECT " + BASE_COLUMNS + " FROM warning_record w "
            + "WHERE w.deleted = 0 AND w.area_id = #{areaId} "
            + "AND w.scenario_id = #{scenarioId} AND w.data_source = #{dataSource} "
            + "ORDER BY w.id DESC LIMIT 1 FOR UPDATE")
    WarningRecord selectLatestEpisodeForUpdate(@Param("areaId") long areaId,
                                               @Param("scenarioId") String scenarioId,
                                               @Param("dataSource") String dataSource);

    @Select("<script>"
            + "SELECT " + COLUMNS + " " + FROM_WITH_AREA
            + "WHERE w.deleted = 0 "
            + "<if test=\"areaId != null\">AND w.area_id = #{areaId} </if>"
            + "<if test=\"level != null and level != ''\">AND w.level = #{level} </if>"
            + "<if test=\"status != null\">AND w.status = #{status} </if>"
            + "<if test=\"scenarioId != null and scenarioId != ''\">AND w.scenario_id = #{scenarioId} </if>"
            + "<if test=\"start != null\">AND w.trigger_time &gt;= #{start} </if>"
            + "<if test=\"end != null\">AND w.trigger_time &lt;= #{end} </if>"
            + "ORDER BY w.trigger_time DESC, w.id DESC"
            + "</script>")
    IPage<WarningRecord> selectPage(Page<WarningRecord> page,
                                    @Param("areaId") Long areaId,
                                    @Param("level") String level,
                                    @Param("status") Integer status,
                                    @Param("scenarioId") String scenarioId,
                                    @Param("start") LocalDateTime start,
                                    @Param("end") LocalDateTime end);

    /**
     * 当前有效预警：未恢复（resolved_time IS NULL），限定当前场景/来源。
     * 人工确认但仍在超限中的预警也属于有效预警，由 status 区分是否未处理。
     */
    @Select("SELECT " + COLUMNS + " " + FROM_WITH_AREA
            + "WHERE w.deleted = 0 AND w.resolved_time IS NULL "
            + "AND w.scenario_id = #{scenarioId} AND w.data_source = #{dataSource} "
            + "ORDER BY w.trigger_time DESC, w.id DESC")
    List<WarningRecord> selectActive(@Param("scenarioId") String scenarioId,
                                     @Param("dataSource") String dataSource);

    /**
     * 当日预警数量：按 trigger_time 落在业务时区自然日内统计，包含已恢复/已关闭的历史预警。
     * 调用方负责传入 Asia/Shanghai 的当日 00:00:00 与查询时刻。
     */
    @Select("SELECT COUNT(*) FROM warning_record WHERE deleted = 0 "
            + "AND scenario_id = #{scenarioId} AND data_source = #{dataSource} "
            + "AND trigger_time >= #{start} AND trigger_time <= #{end}")
    int countTriggeredBetween(@Param("scenarioId") String scenarioId,
                              @Param("dataSource") String dataSource,
                              @Param("start") LocalDateTime start,
                              @Param("end") LocalDateTime end);

    /**
     * 同一区域 + 场景 + 来源是否已有更新的预警。用于拒绝处理已被升降级替换的旧记录。
     */
    @Select("SELECT COUNT(*) FROM warning_record WHERE deleted = 0 AND area_id = #{areaId} "
            + "AND scenario_id = #{scenarioId} AND data_source = #{dataSource} AND id > #{id}")
    int countNewer(@Param("areaId") long areaId,
                   @Param("scenarioId") String scenarioId,
                   @Param("dataSource") String dataSource,
                   @Param("id") long id);

    @Insert("INSERT INTO warning_record (area_id, level, crowd_index, status, trigger_time, "
            + "last_over_time, scenario_id, data_source, is_demo, deleted) "
            + "VALUES (#{areaId}, #{level}, #{crowdIndex}, 0, #{triggerTime}, #{lastOverTime}, "
            + "#{scenarioId}, #{dataSource}, 0, 0)")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(WarningRecord record);

    /**
     * 同级重复超限：刷新最近超限时间与指数，不新建记录；人工确认后（status=1、未恢复）同样只刷新。
     */
    @Update("UPDATE warning_record SET crowd_index = #{crowdIndex}, last_over_time = #{lastOverTime} "
            + "WHERE id = #{id} AND deleted = 0 AND resolved_time IS NULL")
    int touch(@Param("id") long id,
              @Param("crowdIndex") BigDecimal crowdIndex,
              @Param("lastOverTime") LocalDateTime lastOverTime);

    /**
     * 统一生命周期更新：人工确认、关闭、自动恢复、升级/降级留痕均走此方法。
     */
    @Update("UPDATE warning_record SET status = #{status}, crowd_index = #{crowdIndex}, "
            + "last_over_time = #{lastOverTime}, handled_by = #{handledBy}, handled_time = #{handledTime}, "
            + "handle_reason = #{handleReason}, notice = #{notice}, resolved_time = #{resolvedTime} "
            + "WHERE id = #{id} AND deleted = 0")
    int updateLifecycle(WarningRecord record);
}
