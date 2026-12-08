package com.snowvalley.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.metadata.OrderItem;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.snowvalley.common.BusinessException;
import com.snowvalley.common.PageResult;
import com.snowvalley.common.ResultCode;
import com.snowvalley.dto.AdminAreaQuery;
import com.snowvalley.dto.AdminAttractionQuery;
import com.snowvalley.dto.AreaUpsertRequest;
import com.snowvalley.dto.AttractionUpsertRequest;
import com.snowvalley.entity.CrowdData;
import com.snowvalley.entity.ParkArea;
import com.snowvalley.entity.ParkAttraction;
import com.snowvalley.entity.ParkInfo;
import com.snowvalley.entity.QueueRecord;
import com.snowvalley.mapper.ParkAreaMapper;
import com.snowvalley.mapper.ParkAttractionMapper;
import com.snowvalley.vo.AdminAreaVO;
import com.snowvalley.vo.AdminAttractionVO;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 管理端区域与项目维护。所有写操作成功后写入审计日志，并与业务同事务提交。
 */
@Service
public class ParkAdminService {

    private static final Set<String> AREA_SORT_COLUMNS =
            Set.of("area_code", "area_name", "create_time", "id");
    private static final Set<String> ATTRACTION_SORT_COLUMNS =
            Set.of("sort_weight", "name", "create_time", "id");

    private final ParkQueryService parkQueryService;
    private final ParkAreaMapper parkAreaMapper;
    private final ParkAttractionMapper parkAttractionMapper;
    private final ParkAssembler parkAssembler;
    private final CurrentDataService currentDataService;
    private final AuditLogService auditLogService;

    public ParkAdminService(ParkQueryService parkQueryService,
                            ParkAreaMapper parkAreaMapper,
                            ParkAttractionMapper parkAttractionMapper,
                            ParkAssembler parkAssembler,
                            CurrentDataService currentDataService,
                            AuditLogService auditLogService) {
        this.parkQueryService = parkQueryService;
        this.parkAreaMapper = parkAreaMapper;
        this.parkAttractionMapper = parkAttractionMapper;
        this.parkAssembler = parkAssembler;
        this.currentDataService = currentDataService;
        this.auditLogService = auditLogService;
    }

    public PageResult<AdminAreaVO> listAreas(AdminAreaQuery query) {
        ParkInfo park = parkQueryService.requirePark();
        Page<ParkArea> page = query.toPage(AREA_SORT_COLUMNS);
        if (query.getSortBy() == null || query.getSortBy().isBlank()) {
            page.addOrder(OrderItem.asc("area_code"));
        }

        IPage<ParkArea> result = parkAreaMapper.selectPage(page, query.getKeyword(), query.getIsOpen());
        Map<Long, CrowdData> crowdByArea = currentDataService.latestCrowdByArea(
                park, park.getCurrentScenarioId(), LocalDateTime.now());
        List<AdminAreaVO> list = new ArrayList<>();
        for (ParkArea area : result.getRecords()) {
            list.add(parkAssembler.toAdminAreaVO(area, park, park.getCurrentScenarioId(),
                    crowdByArea.get(area.getId())));
        }
        return new PageResult<>(result.getTotal(), list, result.getCurrent(), result.getSize(), result.getPages());
    }

    public PageResult<AdminAttractionVO> listAttractions(AdminAttractionQuery query) {
        ParkInfo park = parkQueryService.requirePark();
        Page<ParkAttraction> page = query.toPage(ATTRACTION_SORT_COLUMNS);
        if (query.getSortBy() == null || query.getSortBy().isBlank()) {
            page.addOrder(OrderItem.desc("sort_weight"));
            page.addOrder(OrderItem.asc("id"));
        }

        IPage<ParkAttraction> result = parkAttractionMapper.selectPage(
                page,
                query.getAreaId(),
                null,
                query.getStatus(),
                query.getKeyword()
        );
        List<AdminAttractionVO> list = new ArrayList<>();
        Map<Long, ParkArea> areaById = new HashMap<>();
        for (ParkArea area : parkAreaMapper.selectAllActive()) {
            areaById.put(area.getId(), area);
        }
        String scenario = park.getCurrentScenarioId();
        LocalDateTime asOf = LocalDateTime.now();
        Map<Long, CrowdData> crowdByArea = currentDataService.latestCrowdByArea(park, scenario, asOf);
        Map<Long, QueueRecord> queueByAttraction = currentDataService.latestQueueByAttraction(
                park, scenario, asOf);
        for (ParkAttraction attraction : result.getRecords()) {
            enrichArea(attraction, areaById.get(attraction.getAreaId()));
            list.add(parkAssembler.toAdminAttractionVO(attraction, park, scenario,
                    crowdByArea.get(attraction.getAreaId()),
                    queueByAttraction.get(attraction.getId())));
        }
        return new PageResult<>(result.getTotal(), list, result.getCurrent(), result.getSize(), result.getPages());
    }

    @Transactional
    public AdminAreaVO createArea(AreaUpsertRequest request, long adminId, String ip) {
        ParkInfo park = parkQueryService.requirePark();
        validatePoint("区域中心", request.getCenterX(), request.getCenterY(), parkQueryService.canvas());
        if (parkAreaMapper.findByCodeIncludingDeleted(request.getAreaCode()) != null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "areaCode 已存在");
        }

        ParkArea area = new ParkArea();
        applyArea(area, request);
        try {
            parkAreaMapper.insert(area);
        } catch (DuplicateKeyException ex) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "areaCode 已存在");
        }
        if (area.getId() == null) {
            throw new IllegalStateException("区域创建失败");
        }

        ParkArea saved = requireArea(area.getId());
        auditLogService.recordSuccess(adminId, "CREATE_AREA", "AREA", Long.toString(saved.getId()), ip);
        return parkAssembler.toAdminAreaVO(saved, park, park.getCurrentScenarioId(),
                currentCrowd(saved.getId(), park));
    }

    @Transactional
    public AdminAreaVO updateArea(long areaId, AreaUpsertRequest request, long adminId, String ip) {
        ParkInfo park = parkQueryService.requirePark();
        ParkArea existing = requireArea(areaId);
        validatePoint("区域中心", request.getCenterX(), request.getCenterY(), parkQueryService.canvas());

        ParkArea byCode = parkAreaMapper.findByCodeIncludingDeleted(request.getAreaCode());
        if (byCode != null && !byCode.getId().equals(existing.getId())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "areaCode 已存在");
        }

        applyArea(existing, request);
        try {
            parkAreaMapper.update(existing);
        } catch (DuplicateKeyException ex) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "areaCode 已存在");
        }

        ParkArea saved = requireArea(areaId);
        auditLogService.recordSuccess(adminId, "UPDATE_AREA", "AREA", Long.toString(areaId), ip);
        return parkAssembler.toAdminAreaVO(saved, park, park.getCurrentScenarioId(),
                currentCrowd(saved.getId(), park));
    }

    @Transactional
    public void deleteArea(long areaId, long adminId, String ip) {
        requireArea(areaId);
        if (parkAttractionMapper.countActiveByAreaId(areaId) > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "区域下存在有效项目，不能删除");
        }
        parkAreaMapper.logicDelete(areaId);
        auditLogService.recordSuccess(adminId, "DELETE_AREA", "AREA", Long.toString(areaId), ip);
    }

    @Transactional
    public AdminAttractionVO createAttraction(AttractionUpsertRequest request, long adminId, String ip) {
        ParkInfo park = parkQueryService.requirePark();
        long areaId = parseAreaId(request.getAreaId());
        ParkArea area = requireActiveArea(areaId);
        validatePoint("项目坐标", request.getPosX(), request.getPosY(), parkQueryService.canvas());

        ParkAttraction attraction = new ParkAttraction();
        applyAttraction(attraction, request, areaId);
        parkAttractionMapper.insert(attraction);
        if (attraction.getId() == null) {
            throw new IllegalStateException("项目创建失败");
        }

        ParkAttraction saved = requireAttraction(attraction.getId());
        enrichArea(saved, area);
        auditLogService.recordSuccess(adminId, "CREATE_ATTRACTION", "ATTRACTION",
                Long.toString(saved.getId()), ip);
        return adminAttractionVO(saved, park);
    }

    @Transactional
    public AdminAttractionVO updateAttraction(long attractionId, AttractionUpsertRequest request,
                                              long adminId, String ip) {
        ParkInfo park = parkQueryService.requirePark();
        ParkAttraction existing = requireAttraction(attractionId);
        long areaId = parseAreaId(request.getAreaId());
        ParkArea area = requireActiveArea(areaId);
        validatePoint("项目坐标", request.getPosX(), request.getPosY(), parkQueryService.canvas());

        applyAttraction(existing, request, areaId);
        parkAttractionMapper.update(existing);

        ParkAttraction saved = requireAttraction(attractionId);
        enrichArea(saved, area);
        auditLogService.recordSuccess(adminId, "UPDATE_ATTRACTION", "ATTRACTION",
                Long.toString(attractionId), ip);
        return adminAttractionVO(saved, park);
    }

    @Transactional
    public void deleteAttraction(long attractionId, long adminId, String ip) {
        requireAttraction(attractionId);
        parkAttractionMapper.logicDelete(attractionId);
        auditLogService.recordSuccess(adminId, "DELETE_ATTRACTION", "ATTRACTION",
                Long.toString(attractionId), ip);
    }

    private ParkArea requireArea(long areaId) {
        ParkArea area = parkAreaMapper.findById(areaId);
        if (area == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "区域不存在");
        }
        return area;
    }

    private CrowdData currentCrowd(long areaId, ParkInfo park) {
        return currentDataService.latestCrowd(areaId, park.getCurrentScenarioId(),
                park.getCurrentDataSource(), LocalDateTime.now());
    }

    private AdminAttractionVO adminAttractionVO(ParkAttraction attraction, ParkInfo park) {
        LocalDateTime asOf = LocalDateTime.now();
        String scenario = park.getCurrentScenarioId();
        CrowdData crowd = currentDataService.latestCrowd(attraction.getAreaId(), scenario,
                park.getCurrentDataSource(), asOf);
        QueueRecord queue = currentDataService.latestQueue(attraction.getId(), scenario,
                park.getCurrentDataSource(), asOf);
        return parkAssembler.toAdminAttractionVO(attraction, park, scenario, crowd, queue);
    }

    private ParkAttraction requireAttraction(long attractionId) {
        ParkAttraction attraction = parkAttractionMapper.findById(attractionId);
        if (attraction == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "项目不存在");
        }
        return attraction;
    }

    private ParkArea requireActiveArea(long areaId) {
        ParkArea area = parkAreaMapper.findById(areaId);
        if (area == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "areaId 不存在或已删除");
        }
        return area;
    }

    private void enrichArea(ParkAttraction attraction, ParkArea area) {
        if (area != null) {
            attraction.setAreaCode(area.getAreaCode());
            attraction.setAreaName(area.getAreaName());
        }
    }

    private long parseAreaId(String value) {
        try {
            long areaId = Long.parseLong(value);
            if (areaId <= 0) {
                throw new NumberFormatException("non-positive");
            }
            return areaId;
        } catch (NumberFormatException ex) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "areaId 不合法");
        }
    }

    private void validatePoint(String label, Double x, Double y, MapCanvas canvas) {
        if (x != null && (x < 0 || x > canvas.width())) {
            throw new BusinessException(ResultCode.BAD_REQUEST,
                    label + " X 坐标必须在 0 到 " + (long) canvas.width() + " 之间");
        }
        if (y != null && (y < 0 || y > canvas.height())) {
            throw new BusinessException(ResultCode.BAD_REQUEST,
                    label + " Y 坐标必须在 0 到 " + (long) canvas.height() + " 之间");
        }
    }

    private void applyArea(ParkArea area, AreaUpsertRequest request) {
        area.setAreaCode(request.getAreaCode());
        area.setAreaName(request.getAreaName());
        area.setCenterX(request.getCenterX());
        area.setCenterY(request.getCenterY());
        area.setCapacity(request.getCapacity());
        area.setIsOpen(request.getIsOpen());
        area.setDescription(request.getDescription());
    }

    private void applyAttraction(ParkAttraction attraction, AttractionUpsertRequest request, long areaId) {
        attraction.setAreaId(areaId);
        attraction.setName(request.getName());
        attraction.setCategory(request.getCategory());
        attraction.setImageUrl(request.getImageUrl());
        attraction.setDescription(request.getDescription());
        attraction.setPosX(request.getPosX());
        attraction.setPosY(request.getPosY());
        attraction.setStatus(request.getStatus());
        attraction.setSortWeight(request.getSortWeight());
    }
}
