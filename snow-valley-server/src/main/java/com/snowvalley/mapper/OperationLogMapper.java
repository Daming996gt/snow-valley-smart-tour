package com.snowvalley.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.snowvalley.entity.OperationLog;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;

@Mapper
public interface OperationLogMapper {

    String COLUMNS = "l.id, l.admin_id AS adminId, a.username AS adminUsername, "
            + "l.operation, l.target_type AS targetType, l.target_id AS targetId, "
            + "l.result, l.ip, l.create_time AS createTime";

    @Insert("INSERT INTO operation_log (admin_id, operation, target_type, target_id, result, ip) "
            + "VALUES (#{adminId}, #{operation}, #{targetType}, #{targetId}, #{result}, #{ip})")
    int insert(OperationLog log);

    /**
     * 操作日志只读分页。时间筛选作用于 create_time，场景与来源不属于日志维度。
     */
    @Select("<script>"
            + "SELECT " + COLUMNS + " FROM operation_log l "
            + "LEFT JOIN sys_admin a ON a.id = l.admin_id "
            + "WHERE l.create_time &gt;= #{startTime} AND l.create_time &lt;= #{endTime} "
            + "<if test=\"adminId != null\">AND l.admin_id = #{adminId} </if>"
            + "<if test=\"operation != null and operation.length() > 0\">"
            + "AND l.operation LIKE CONCAT('%', #{operation}, '%') </if>"
            + "<if test=\"targetType != null and targetType.length() > 0\">"
            + "AND l.target_type LIKE CONCAT('%', #{targetType}, '%') </if>"
            + "ORDER BY l.create_time DESC, l.id DESC"
            + "</script>")
    IPage<OperationLog> selectPage(Page<OperationLog> page,
                                   @Param("adminId") Long adminId,
                                   @Param("operation") String operation,
                                   @Param("targetType") String targetType,
                                   @Param("startTime") LocalDateTime startTime,
                                   @Param("endTime") LocalDateTime endTime);
}
