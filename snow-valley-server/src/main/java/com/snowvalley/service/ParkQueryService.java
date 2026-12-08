package com.snowvalley.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.metadata.OrderItem;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.snowvalley.common.BusinessException;
import com.snowvalley.common.PageResult;
import com.snowvalley.common.ResultCode;
import com.snowvalley.dto.AttractionQuery;
import com.snowvalley.entity.CrowdData;
import com.snowvalley.entity.ParkArea;
import com.snowvalley.entity.ParkAttraction;
import com.snowvalley.entity.ParkInfo;
import com.snowvalley.entity.QueueRecord;
import com.snowvalley.mapper.ParkAreaMapper;
import com.snowvalley.mapper.ParkAttractionMapper;
import com.snowvalley.mapper.ParkInfoMapper;
import com.snowvalley.vo.AreaDetailVO;
import com.snowvalley.vo.AreaVO;
import com.snowvalley.vo.AttractionDetailVO;
import com.snowvalley.vo.AttractionStatusVO;
import com.snowvalley.vo.AttractionVO;
import com.snowvalley.vo.MapConfigVO;
import com.snowvalley.vo.ParkInfoVO;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 园区、区域与项目的游客端只读查询。动态字段统一调用 CurrentDataService。
 */
@Service
public class ParkQueryService {

    private static final Set<String> ATTRACTION_SORT_COLUMNS =
            Set.of("sort_weight", "name", "create_time", "id");
    private static final int DEFAULT_MAP_WIDTH = 1200;
    private static final int DEFAULT_MAP_HEIGHT = 900;

    private final ParkInfoMapper parkInfoMapper;
    private final ParkAreaMapper parkAreaMapper;
    private final ParkAttractionMapper parkAttractionMapper;
    private final ParkAssembler parkAssembler;
    private final CurrentDataService currentDataService;
    private final ObjectMapper objectMapper;

    public ParkQueryService(ParkInfoMapper parkInfoMapper,
                            ParkAreaMapper parkAreaMapper,
                            ParkAttractionMapper parkAttractionMapper,
                            ParkAssembler parkAssembler,
                            CurrentDataService currentDataService,
                            ObjectMapper objectMapper) {
        this.parkInfoMapper = parkInfoMapper;
        this.parkAreaMapper = parkAreaMapper;
        this.parkAttractionMapper = parkAttractionMapper;
        this.parkAssembler = parkAssembler;
        this.currentDataService = currentDataService;
        this.objectMapper = objectMapper;
    }

    public ParkInfoVO getParkInfo() {
        return parkAssembler.toParkInfoVO(requirePark());
    }

    public MapConfigVO getMapConfig() {
        ParkInfo park = requirePark();
        Map<?, ?> config = parseMapConfig(park);
        if (config == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "地图配置不存在");
        }

        MapConfigVO vo = new MapConfigVO();
        vo.setVersion(park.getMapConfigVersion());
        vo.setBackgroundUrl(asString(config.get("backgroundUrl")));
        vo.setWidth(positiveInt(config.get("width"), DEFAULT_MAP_WIDTH));
        vo.setHeight(positiveInt(config.get("height"), DEFAULT_MAP_HEIGHT));
        vo.setIsAssumption(true);
        vo.setUpdatedAt(parkAssembler.format(park.getUpdateTime()));

        Map<Long, ParkArea> areaById = new HashMap<>();
        for (ParkArea area : parkAreaMapper.selectAllActive()) {
            areaById.put(area.getId(), area);
        }

        List<MapConfigVO.MapAreaVO> areas = new ArrayList<>();
        for (Object item : asList(config.get("areas"))) {
            Map<?, ?> entry = asMap(item);
            Long areaId = asLong(entry.get("areaId"));
            ParkArea area = areaId == null ? null : areaById.get(areaId);
            if (area == null) {
                continue;
            }
            MapConfigVO.MapAreaVO areaVO = new MapConfigVO.MapAreaVO();
            areaVO.setAreaId(Long.toString(area.getId()));
            areaVO.setAreaCode(area.getAreaCode());
            areaVO.setX(asDouble(entry.get("x"), 0.0));
            areaVO.setY(asDouble(entry.get("y"), 0.0));
            areaVO.setWidth(asDouble(entry.get("width"), 0.0));
            areaVO.setHeight(asDouble(entry.get("height"), 0.0));
            areas.add(areaVO);
        }
        vo.setAreas(areas);

        List<MapConfigVO.MapAttractionVO> attractions = new ArrayList<>();
        for (ParkAttraction marker : parkAttractionMapper.selectMapMarkers()) {
            MapConfigVO.MapAttractionVO markerVO = new MapConfigVO.MapAttractionVO();
            markerVO.setAttractionId(Long.toString(marker.getId()));
            markerVO.setX(marker.getPosX());
            markerVO.setY(marker.getPosY());
            markerVO.setMarkerIcon("default");
            attractions.add(markerVO);
        }
        vo.setAttractions(attractions);
        return vo;
    }

    public List<AreaVO> listAreas(String scenarioId) {
        ParkInfo park = requirePark();
        String scenario = currentDataService.resolveScenario(scenarioId, park);
        Map<Long, CrowdData> crowdByArea = currentDataService.latestCrowdByArea(
                park, scenario, LocalDateTime.now());
        List<AreaVO> result = new ArrayList<>();
        for (ParkArea area : parkAreaMapper.selectAllActive()) {
            result.add(parkAssembler.toAreaVO(area, park, scenario, crowdByArea.get(area.getId())));
        }
        return result;
    }

    public AreaDetailVO getAreaDetail(long areaId) {
        ParkInfo park = requirePark();
        ParkArea area = requireArea(areaId);
        String scenario = park.getCurrentScenarioId();
        LocalDateTime asOf = LocalDateTime.now();
        CrowdData crowd = currentDataService.latestCrowd(
                areaId, scenario, park.getCurrentDataSource(), asOf);
        Map<Long, QueueRecord> queueByAttraction = currentDataService.latestQueueByAttraction(
                park, scenario, asOf);

        AreaDetailVO vo = parkAssembler.toAreaDetailVO(area, park, scenario, crowd);
        List<AttractionVO> attractions = new ArrayList<>();
        for (ParkAttraction attraction : parkAttractionMapper.selectByAreaId(areaId)) {
            enrichArea(attraction, area);
            attractions.add(parkAssembler.toAttractionVO(attraction, park, scenario, crowd,
                    queueByAttraction.get(attraction.getId())));
        }
        vo.setAttractions(attractions);
        return vo;
    }

    public List<AttractionVO> listAreaAttractions(long areaId) {
        ParkArea area = requireArea(areaId);
        ParkInfo park = requirePark();
        String scenario = park.getCurrentScenarioId();
        LocalDateTime asOf = LocalDateTime.now();
        CrowdData crowd = currentDataService.latestCrowd(
                areaId, scenario, park.getCurrentDataSource(), asOf);
        Map<Long, QueueRecord> queueByAttraction = currentDataService.latestQueueByAttraction(
                park, scenario, asOf);

        List<AttractionVO> result = new ArrayList<>();
        for (ParkAttraction attraction : parkAttractionMapper.selectByAreaId(areaId)) {
            enrichArea(attraction, area);
            result.add(parkAssembler.toAttractionVO(attraction, park, scenario, crowd,
                    queueByAttraction.get(attraction.getId())));
        }
        return result;
    }

    public PageResult<AttractionVO> listAttractions(AttractionQuery query) {
        ParkInfo park = requirePark();
        String scenario = park.getCurrentScenarioId();
        LocalDateTime asOf = LocalDateTime.now();
        Page<ParkAttraction> page = query.toPage(ATTRACTION_SORT_COLUMNS);
        if (query.getSortBy() == null || query.getSortBy().isBlank()) {
            page.addOrder(OrderItem.desc("sort_weight"));
            page.addOrder(OrderItem.asc("id"));
        }

        IPage<ParkAttraction> result = parkAttractionMapper.selectPage(
                page,
                query.getAreaId(),
                query.getCategory(),
                query.getStatus(),
                query.getKeyword()
        );

        Map<Long, CrowdData> crowdByArea = currentDataService.latestCrowdByArea(park, scenario, asOf);
        Map<Long, QueueRecord> queueByAttraction = currentDataService.latestQueueByAttraction(
                park, scenario, asOf);
        List<AttractionVO> list = new ArrayList<>();
        Map<Long, ParkArea> areaById = activeAreaMap();
        for (ParkAttraction attraction : result.getRecords()) {
            enrichArea(attraction, areaById.get(attraction.getAreaId()));
            list.add(parkAssembler.toAttractionVO(attraction, park, scenario,
                    crowdByArea.get(attraction.getAreaId()),
                    queueByAttraction.get(attraction.getId())));
        }
        return new PageResult<>(result.getTotal(), list, result.getCurrent(), result.getSize(), result.getPages());
    }

    public List<String> listCategories() {
        return parkAttractionMapper.selectCategories();
    }

    public AttractionDetailVO getAttractionDetail(long attractionId) {
        ParkInfo park = requirePark();
        ParkAttraction attraction = parkAttractionMapper.findById(attractionId);
        if (attraction == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "项目不存在");
        }
        enrichArea(attraction, parkAreaMapper.findById(attraction.getAreaId()));
        String scenario = park.getCurrentScenarioId();
        LocalDateTime asOf = LocalDateTime.now();
        CrowdData crowd = currentDataService.latestCrowd(
                attraction.getAreaId(), scenario, park.getCurrentDataSource(), asOf);
        QueueRecord queue = currentDataService.latestQueue(
                attractionId, scenario, park.getCurrentDataSource(), asOf);
        return parkAssembler.toAttractionDetailVO(attraction, park, scenario, crowd, queue);
    }

    public AttractionStatusVO getAttractionStatus(long attractionId) {
        ParkAttraction attraction = parkAttractionMapper.findById(attractionId);
        if (attraction == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "项目不存在");
        }
        AttractionStatusVO vo = new AttractionStatusVO();
        vo.setAttractionId(Long.toString(attraction.getId()));
        vo.setStatus(attraction.getStatus());
        vo.setStatusText(Integer.valueOf(1).equals(attraction.getStatus()) ? "开放" : "关闭");
        vo.setUpdatedAt(parkAssembler.format(attraction.getUpdateTime()));
        return vo;
    }

    public ParkInfo requirePark() {
        ParkInfo park = parkInfoMapper.findCurrent();
        if (park == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "园区信息未初始化");
        }
        return park;
    }

    public MapCanvas canvas() {
        ParkInfo park = requirePark();
        Map<?, ?> config = parseMapConfig(park);
        if (config == null) {
            return new MapCanvas(DEFAULT_MAP_WIDTH, DEFAULT_MAP_HEIGHT);
        }
        return new MapCanvas(
                positiveInt(config.get("width"), DEFAULT_MAP_WIDTH),
                positiveInt(config.get("height"), DEFAULT_MAP_HEIGHT)
        );
    }

    private ParkArea requireArea(long areaId) {
        ParkArea area = parkAreaMapper.findById(areaId);
        if (area == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "区域不存在");
        }
        return area;
    }

    private Map<Long, ParkArea> activeAreaMap() {
        Map<Long, ParkArea> areaById = new HashMap<>();
        for (ParkArea area : parkAreaMapper.selectAllActive()) {
            areaById.put(area.getId(), area);
        }
        return areaById;
    }

    private void enrichArea(ParkAttraction attraction, ParkArea area) {
        if (area != null) {
            attraction.setAreaCode(area.getAreaCode());
            attraction.setAreaName(area.getAreaName());
        }
    }

    private Map<?, ?> parseMapConfig(ParkInfo park) {
        String json = park.getMapConfig();
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, Map.class);
        } catch (Exception ex) {
            throw new IllegalStateException("地图配置解析失败", ex);
        }
    }

    private static List<?> asList(Object value) {
        return value instanceof List<?> list ? list : List.of();
    }

    private static Map<?, ?> asMap(Object value) {
        return value instanceof Map<?, ?> map ? map : Map.of();
    }

    private static String asString(Object value) {
        return value instanceof String text ? text : null;
    }

    private static Long asLong(Object value) {
        return value instanceof Number number ? number.longValue() : null;
    }

    private static double asDouble(Object value, double fallback) {
        return value instanceof Number number ? number.doubleValue() : fallback;
    }

    private static int positiveInt(Object value, int fallback) {
        if (value instanceof Number number) {
            int parsed = number.intValue();
            return parsed > 0 ? parsed : fallback;
        }
        return fallback;
    }
}
