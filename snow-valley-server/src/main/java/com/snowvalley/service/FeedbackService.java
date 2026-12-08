package com.snowvalley.service;

import com.snowvalley.common.BusinessException;
import com.snowvalley.common.ResultCode;
import com.snowvalley.common.TimeFormats;
import com.snowvalley.dto.FeedbackRequest;
import com.snowvalley.entity.UserFeedback;
import com.snowvalley.mapper.UserFeedbackMapper;
import com.snowvalley.vo.FeedbackResultVO;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * 意见反馈。正文去除控制字符后校验 5—500 字符；
 * 响应只返回编号、状态与时间，不回显正文。
 */
@Service
public class FeedbackService {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private static final int MIN_CONTENT_LENGTH = 5;
    private static final int MAX_CONTENT_LENGTH = 500;
    private static final int MAX_CONTACT_LENGTH = 64;

    private final UserFeedbackMapper userFeedbackMapper;

    public FeedbackService(UserFeedbackMapper userFeedbackMapper) {
        this.userFeedbackMapper = userFeedbackMapper;
    }

    public FeedbackResultVO submit(FeedbackRequest request, long userId) {
        String content = normalize(request.getContent());
        if (content.length() < MIN_CONTENT_LENGTH) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "反馈内容至少 5 个字符");
        }
        if (content.length() > MAX_CONTENT_LENGTH) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "反馈内容不能超过 500 个字符");
        }
        String contact = normalize(request.getContact());
        if (contact.length() > MAX_CONTACT_LENGTH) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "联系方式不能超过 64 个字符");
        }

        LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
        UserFeedback feedback = new UserFeedback();
        feedback.setUserId(userId);
        feedback.setContent(content);
        feedback.setContact(contact.isEmpty() ? null : contact);
        feedback.setCreateTime(now);
        userFeedbackMapper.insert(feedback);
        if (feedback.getId() == null) {
            throw new IllegalStateException("反馈保存失败");
        }
        return new FeedbackResultVO(Long.toString(feedback.getId()), 0,
                now.format(TimeFormats.DATE_TIME));
    }

    private String normalize(String value) {
        if (value == null) {
            return "";
        }
        String text = value.replace("\r\n", "\n").replace('\r', '\n');
        text = text.replaceAll("[\\p{Cntrl}&&[^\n\t]]", "");
        return text.trim();
    }
}
