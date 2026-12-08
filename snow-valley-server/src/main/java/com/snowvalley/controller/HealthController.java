package com.snowvalley.controller;

import com.snowvalley.common.Result;
import com.snowvalley.common.TimeFormats;
import com.snowvalley.vo.HealthVO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.ZoneId;

@RestController
@RequestMapping("/api/v1")
public class HealthController {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");

    private final String version;

    public HealthController(@Value("${info.app.version:0.1.0}") String version) {
        this.version = version;
    }

    @GetMapping("/health")
    public Result<HealthVO> health() {
        HealthVO vo = new HealthVO(
                "UP",
                LocalDateTime.now(BUSINESS_ZONE).format(TimeFormats.DATE_TIME),
                version
        );
        return Result.success(vo);
    }
}
