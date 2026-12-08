package com.snowvalley.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.snowvalley.entity.ParkArea;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface ParkAreaMapper {

    String COLUMNS = "id, area_code AS areaCode, area_name AS areaName, center_x AS centerX, "
            + "center_y AS centerY, capacity, is_open AS isOpen, description, is_demo AS isDemo, "
            + "deleted, create_time AS createTime, update_time AS updateTime";

    @Select("SELECT " + COLUMNS + " FROM park_area WHERE deleted = 0 ORDER BY area_code")
    List<ParkArea> selectAllActive();

    @Select("SELECT " + COLUMNS + " FROM park_area WHERE id = #{id} AND deleted = 0 LIMIT 1")
    ParkArea findById(@Param("id") long id);

    /**
     * 预警判定前锁定区域行，串行化同一区域的并发上报。
     */
    @Select("SELECT id FROM park_area WHERE id = #{id} AND deleted = 0 FOR UPDATE")
    Long lockById(@Param("id") long id);

    /**
     * 唯一键包含逻辑删除行，创建前需要连同已删除记录一起检查。
     */
    @Select("SELECT " + COLUMNS + " FROM park_area WHERE area_code = #{areaCode} LIMIT 1")
    ParkArea findByCodeIncludingDeleted(@Param("areaCode") String areaCode);

    @Select("<script>"
            + "SELECT " + COLUMNS + " FROM park_area WHERE deleted = 0 "
            + "<if test=\"keyword != null and keyword.length() > 0\">"
            + "AND area_name LIKE CONCAT('%', #{keyword}, '%') "
            + "</if>"
            + "<if test=\"isOpen != null\">AND is_open = #{isOpen} </if>"
            + "</script>")
    IPage<ParkArea> selectPage(Page<ParkArea> page,
                               @Param("keyword") String keyword,
                               @Param("isOpen") Integer isOpen);

    @Insert("INSERT INTO park_area (area_code, area_name, center_x, center_y, capacity, is_open, "
            + "description, is_demo, deleted) "
            + "VALUES (#{areaCode}, #{areaName}, #{centerX}, #{centerY}, #{capacity}, #{isOpen}, "
            + "#{description}, 0, 0)")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(ParkArea area);

    @Update("UPDATE park_area SET area_code = #{areaCode}, area_name = #{areaName}, "
            + "center_x = #{centerX}, center_y = #{centerY}, capacity = #{capacity}, is_open = #{isOpen}, "
            + "description = #{description} WHERE id = #{id} AND deleted = 0")
    int update(ParkArea area);

    @Update("UPDATE park_area SET deleted = 1 WHERE id = #{id} AND deleted = 0")
    int logicDelete(@Param("id") long id);
}
