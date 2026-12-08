package com.snowvalley.controller;

import com.snowvalley.common.PageResult;
import com.snowvalley.common.Result;
import com.snowvalley.dto.PageQuery;
import com.snowvalley.dto.FavoriteAddRequest;
import com.snowvalley.security.AuthPrincipal;
import com.snowvalley.security.JwtAuthInterceptor;
import com.snowvalley.service.FavoriteService;
import com.snowvalley.vo.FavoriteItemVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 游客收藏。身份从令牌解析，读取与取消均校验归属。
 */
@RestController
@RequestMapping("/api/v1/favorites")
public class FavoriteController {

    private final FavoriteService favoriteService;

    public FavoriteController(FavoriteService favoriteService) {
        this.favoriteService = favoriteService;
    }

    @GetMapping
    public Result<PageResult<FavoriteItemVO>> list(
            @Valid PageQuery query,
            @RequestAttribute(JwtAuthInterceptor.PRINCIPAL_ATTRIBUTE) AuthPrincipal principal) {
        return Result.success(favoriteService.list(query, principal.id()));
    }

    @PostMapping
    public Result<FavoriteItemVO> add(
            @Valid @RequestBody FavoriteAddRequest body,
            @RequestAttribute(JwtAuthInterceptor.PRINCIPAL_ATTRIBUTE) AuthPrincipal principal) {
        return Result.success(favoriteService.add(body, principal.id()));
    }

    @DeleteMapping("/{id}")
    public Result<Void> remove(
            @PathVariable("id") long id,
            @RequestAttribute(JwtAuthInterceptor.PRINCIPAL_ATTRIBUTE) AuthPrincipal principal) {
        favoriteService.remove(id, principal.id());
        return Result.success(null);
    }
}
