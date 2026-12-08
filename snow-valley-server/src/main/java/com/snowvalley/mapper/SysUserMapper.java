package com.snowvalley.mapper;

import com.snowvalley.entity.SysUser;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SysUserMapper {

    @Select("SELECT id, nickname, avatar_url AS avatarUrl, is_anonymous AS isAnonymous, "
            + "is_demo AS isDemo, deleted, create_time AS createTime "
            + "FROM sys_user WHERE id = #{id} AND deleted = 0 LIMIT 1")
    SysUser findById(@Param("id") long id);

    /**
     * 新建匿名游客。openid 固定为 NULL，不接受前端传入的微信身份或 userId。
     */
    @Insert("INSERT INTO sys_user (openid, nickname, avatar_url, is_anonymous, is_demo) "
            + "VALUES (NULL, #{nickname}, NULL, 1, 1)")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertAnonymous(SysUser user);
}
