package com.snowvalley.controller;

import com.snowvalley.common.Result;
import com.snowvalley.dto.FeedbackRequest;
import com.snowvalley.security.AuthPrincipal;
import com.snowvalley.security.JwtAuthInterceptor;
import com.snowvalley.service.FeedbackService;
import com.snowvalley.vo.FeedbackResultVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 游客意见反馈。身份来自令牌，正文长度与字符在服务层再次校验。
 */
@RestController
@RequestMapping("/api/v1")
public class FeedbackController {

    private final FeedbackService feedbackService;

    public FeedbackController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    @PostMapping("/feedback")
    public Result<FeedbackResultVO> submit(
            @Valid @RequestBody FeedbackRequest body,
            @RequestAttribute(JwtAuthInterceptor.PRINCIPAL_ATTRIBUTE) AuthPrincipal principal) {
        return Result.success(feedbackService.submit(body, principal.id()));
    }
}
