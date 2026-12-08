package com.snowvalley.mapper;

import com.snowvalley.entity.UserFeedback;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;

@Mapper
public interface UserFeedbackMapper {

    @Insert("INSERT INTO feedback (user_id, content, contact, status, is_demo, deleted, create_time) "
            + "VALUES (#{userId}, #{content}, #{contact}, 0, 0, 0, #{createTime})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(UserFeedback feedback);
}
