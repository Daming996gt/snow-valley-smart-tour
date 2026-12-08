package com.snowvalley.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.snowvalley.entity.SystemNotice;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface SystemNoticeMapper {

    String COLUMNS = "id, title, content, status, publish_time AS publishTime, created_by AS createdBy, "
            + "warning_id AS warningId, is_demo AS isDemo, deleted, "
            + "create_time AS createTime, update_time AS updateTime";

    @Select("SELECT " + COLUMNS + " FROM system_notice WHERE id = #{id} AND deleted = 0 LIMIT 1")
    SystemNotice findById(@Param("id") long id);

    @Select("<script>"
            + "SELECT " + COLUMNS + " FROM system_notice WHERE deleted = 0 "
            + "<if test=\"status != null\">AND status = #{status} </if>"
            + "ORDER BY id DESC"
            + "</script>")
    IPage<SystemNotice> selectPage(Page<SystemNotice> page, @Param("status") Integer status);

    /**
     * 游客首页公告：只取已发布；自动引导公告还要求关联预警仍在当前场景/来源、未恢复，
     * 且是该区域最新一条预警，避免旧场景或已被替换的引导泄漏。
     */
    @Select("SELECT n.id, n.title, n.content, n.status, n.publish_time AS publishTime, "
            + "n.created_by AS createdBy, n.warning_id AS warningId, n.is_demo AS isDemo, n.deleted, "
            + "n.create_time AS createTime, n.update_time AS updateTime "
            + "FROM system_notice n "
            + "LEFT JOIN warning_record w ON w.id = n.warning_id AND w.deleted = 0 "
            + "WHERE n.deleted = 0 AND n.status = 1 "
            + "AND (n.warning_id IS NULL OR (w.id IS NOT NULL AND w.resolved_time IS NULL "
            + "AND w.scenario_id = #{scenarioId} AND w.data_source = #{dataSource} "
            + "AND w.id = (SELECT MAX(w2.id) FROM warning_record w2 WHERE w2.deleted = 0 "
            + "AND w2.area_id = w.area_id AND w2.scenario_id = w.scenario_id "
            + "AND w2.data_source = w.data_source))) "
            + "ORDER BY n.publish_time DESC, n.id DESC LIMIT #{limit}")
    List<SystemNotice> selectPublishedForScenario(@Param("scenarioId") String scenarioId,
                                                  @Param("dataSource") String dataSource,
                                                  @Param("limit") int limit);

    @Insert("INSERT INTO system_notice (title, content, status, publish_time, created_by, warning_id, "
            + "is_demo, deleted) VALUES (#{title}, #{content}, #{status}, #{publishTime}, #{createdBy}, "
            + "#{warningId}, 0, 0)")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(SystemNotice notice);

    @Update("UPDATE system_notice SET title = #{title}, content = #{content}, status = #{status}, "
            + "publish_time = #{publishTime} WHERE id = #{id} AND deleted = 0")
    int update(SystemNotice notice);

    @Update("UPDATE system_notice SET deleted = 1 WHERE id = #{id} AND deleted = 0")
    int logicDelete(@Param("id") long id);

    @Update("UPDATE system_notice SET status = 0 WHERE warning_id = #{warningId} AND deleted = 0")
    int unpublishByWarningId(@Param("warningId") long warningId);

    @Update("UPDATE system_notice SET warning_id = #{newWarningId} WHERE warning_id = #{oldWarningId} "
            + "AND deleted = 0")
    int relinkWarningId(@Param("oldWarningId") long oldWarningId,
                        @Param("newWarningId") long newWarningId);
}
