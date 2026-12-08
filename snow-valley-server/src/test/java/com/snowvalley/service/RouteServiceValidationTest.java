package com.snowvalley.service;

import com.snowvalley.algorithm.cost.RouteCostCalculator;
import com.snowvalley.algorithm.graph.ParkGraphLoader;
import com.snowvalley.algorithm.route.RouteSearcher;
import com.snowvalley.common.BusinessException;
import com.snowvalley.common.ResultCode;
import com.snowvalley.dto.RouteRecommendRequest;
import com.snowvalley.mapper.ParkAreaMapper;
import com.snowvalley.mapper.ParkAttractionMapper;
import com.snowvalley.security.RouteCredentialService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

/**
 * 路线推荐输入边界：0/9 个项目、重复与非法 ID、maxDuration 范围。
 * 只验证不依赖数据库的入口校验；真实接口场景由 Node 用例覆盖。
 */
class RouteServiceValidationTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        validatorFactory.close();
    }

    @Test
    void emptyAttractionIdsIsRejectedBeforeAnyDatabaseAccess() {
        RouteService service = unboundService();

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.recommend(request(List.of(), "BALANCED", 240)));

        assertEquals(ResultCode.BAD_REQUEST, exception.getResultCode());
    }

    @Test
    void nineUniqueAttractionsIsRejectedWith1001() {
        RouteService service = unboundService();
        List<String> nine = List.of("101", "102", "103", "104", "105",
                "106", "107", "108", "109");

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.recommend(request(nine, "BALANCED", 240)));

        assertEquals(ResultCode.TOO_MANY_ATTRACTIONS, exception.getResultCode());
        assertEquals(1001, exception.getResultCode().getCode());
    }

    @Test
    void nonNumericIdAndUnknownPreferenceAreRejectedBeforeDatabaseAccess() {
        RouteService service = unboundService();

        BusinessException idException = assertThrows(BusinessException.class,
                () -> service.recommend(request(List.of("abc"), "BALANCED", 240)));
        assertEquals(ResultCode.BAD_REQUEST, idException.getResultCode());

        BusinessException preferenceException = assertThrows(BusinessException.class,
                () -> service.recommend(request(List.of("101"), "FAST", 240)));
        assertEquals(ResultCode.BAD_REQUEST, preferenceException.getResultCode());
    }

    @Test
    void maxDurationBelowThirtyIsRejectedByRequestValidation() {
        Set<ConstraintViolation<RouteRecommendRequest>> violations =
                validator.validate(request(List.of("101"), "BALANCED", 10));

        assertEquals(1, violations.size());
        assertTrue(violations.iterator().next().getMessage().contains("不能小于 30"));
    }

    @Test
    void maxDurationThirtyAndFourHundredEightyAreValid() {
        assertTrue(validator.validate(request(List.of("101"), "BALANCED", 30)).isEmpty());
        assertTrue(validator.validate(request(List.of("101"), "BALANCED", 480)).isEmpty());
        assertEquals(1, validator.validate(request(List.of("101"), "BALANCED", 481)).size());
    }

    @Test
    void nineIdsPassBeanValidationAndAreRejectedByServiceWith1001() {
        List<String> nine = List.of("101", "102", "103", "104", "105",
                "106", "107", "108", "109");
        assertTrue(validator.validate(request(nine, "BALANCED", 240)).isEmpty(),
                "9 个项目不属于 Bean Validation 范围，由服务层返回 1001");
    }

    @Test
    void duplicateIdsAreNotRejectedByBeanValidation() {
        assertTrue(validator.validate(request(List.of("101", "101"), "BALANCED", 240)).isEmpty());
    }

    private RouteService unboundService() {
        return new RouteService(
                mock(CurrentDataService.class),
                mock(ParkAreaMapper.class),
                mock(ParkAttractionMapper.class),
                mock(ParkGraphLoader.class),
                mock(RouteSearcher.class),
                mock(RouteCostCalculator.class),
                mock(RouteCredentialService.class));
    }

    private static RouteRecommendRequest request(List<String> ids, String preference, int maxDuration) {
        RouteRecommendRequest request = new RouteRecommendRequest();
        request.setStartAreaId("1");
        request.setAttractionIds(ids);
        request.setPreference(preference);
        request.setMaxDuration(maxDuration);
        return request;
    }
}
