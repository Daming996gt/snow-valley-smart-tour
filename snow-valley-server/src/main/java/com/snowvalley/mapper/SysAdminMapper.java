package com.snowvalley.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.snowvalley.entity.SysAdmin;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface SysAdminMapper {

    String COLUMNS = "id, username, password_hash AS passwordHash, role, status, "
            + "token_version AS tokenVersion, deleted, create_time AS createTime, "
            + "update_time AS updateTime";

    @Select("SELECT " + COLUMNS + " FROM sys_admin WHERE username = #{username} AND deleted = 0 LIMIT 1")
    SysAdmin findByUsername(@Param("username") String username);

    /**
     * 用户名唯一键包含逻辑删除行，创建前必须连同已删除记录一起检查。
     */
    @Select("SELECT " + COLUMNS + " FROM sys_admin WHERE username = #{username} LIMIT 1")
    SysAdmin findAnyByUsername(@Param("username") String username);

    @Select("SELECT " + COLUMNS + " FROM sys_admin WHERE id = #{id} AND deleted = 0 LIMIT 1")
    SysAdmin findById(@Param("id") long id);

    /**
     * 修改或删除前锁定目标行，避免并发操作绕过“最后一个超级管理员”校验。
     */
    @Select("SELECT " + COLUMNS + " FROM sys_admin WHERE id = #{id} AND deleted = 0 FOR UPDATE")
    SysAdmin findByIdForUpdate(@Param("id") long id);

    /**
     * 锁定全部启用的超级管理员行，用于统计可用高权限账号数量。
     */
    @Select("SELECT id FROM sys_admin WHERE deleted = 0 AND status = 1 AND role = 'ADMIN_MANAGE' FOR UPDATE")
    List<Long> lockActiveManageIds();

    /**
     * 锁定全部未删除的超级管理员行，用于“不得删除最后一个超级管理员”校验。
     */
    @Select("SELECT id FROM sys_admin WHERE deleted = 0 AND role = 'ADMIN_MANAGE' FOR UPDATE")
    List<Long> lockManageIds();

    @Select("SELECT " + COLUMNS + " FROM sys_admin WHERE deleted = 0 ORDER BY id")
    IPage<SysAdmin> selectPage(Page<SysAdmin> page);
    @Insert("INSERT INTO sys_admin (username, password_hash, role, status, deleted) "
            + "VALUES (#{username}, #{passwordHash}, #{role}, #{status}, 0)")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(SysAdmin admin);

    @Update("UPDATE sys_admin SET username = #{username}, role = #{role}, status = #{status}, "
            + "token_version = token_version + 1 WHERE id = #{id} AND deleted = 0")
    int updateProfile(SysAdmin admin);

    @Update("UPDATE sys_admin SET username = #{username}, password_hash = #{passwordHash}, "
            + "role = #{role}, status = #{status}, token_version = token_version + 1 "
            + "WHERE id = #{id} AND deleted = 0")
    int updateWithPassword(SysAdmin admin);

    @Update("UPDATE sys_admin SET deleted = 1 WHERE id = #{id} AND deleted = 0")
    int logicDelete(@Param("id") long id);
}
