package com.snowvalley.controller;

import com.snowvalley.common.ClientIpResolver;
import com.snowvalley.common.Result;
import com.snowvalley.dto.ScenarioSwitchRequest;
import com.snowvalley.security.AuthPrincipal;
import com.snowvalley.security.JwtAuthInterceptor;
import com.snowvalley.service.ScenarioService;
import com.snowvalley.vo.ScenarioStateVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端演示场景切换，要求 ADMIN 角色。
 */
@RestController
@RequestMapping("/api/v1/admin/scenario")
public class AdminScenarioController {

    private final ScenarioService scenarioService;

    public AdminScenarioController(ScenarioService scenarioService) {
        this.scenarioService = scenarioService;
    }

    @GetMapping
    public Result<ScenarioStateVO> state() {
        return Result.success(scenarioService.getState());
    }

    @PutMapping
    public Result<ScenarioStateVO> switchScenario(
            @Valid @RequestBody ScenarioSwitchRequest body,
            @RequestAttribute(JwtAuthInterceptor.PRINCIPAL_ATTRIBUTE) AuthPrincipal principal,
            HttpServletRequest request) {
        return Result.success(scenarioService.switchScenario(
                body, principal.id(), ClientIpResolver.resolve(request)));
    }
}
