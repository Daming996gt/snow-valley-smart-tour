package com.snowvalley.service;

import com.snowvalley.common.BusinessException;
import com.snowvalley.common.ResultCode;
import com.snowvalley.common.TimeFormats;
import com.snowvalley.dto.MapConfigUpdateRequest;
import com.snowvalley.entity.ParkArea;
import com.snowvalley.entity.ParkAttraction;
import com.snowvalley.entity.ParkInfo;
import com.snowvalley.mapper.ParkAreaMapper;
import com.snowvalley.mapper.ParkAttractionMapper;
import com.snowvalley.mapper.ParkInfoMapper;
import com.snowvalley.vo.MapConfigVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 管理端地图配置。
 *
 * <p>底图尚未提供上传服务，因此只接受部署包内 {@code /assets/} 下的受控资源路径：
 * 禁止外部 URL、绝对路径、目录穿越与任意扩展名；文件格式白名单为 png/jpg/jpeg/webp。
 * 文件大小由构建产物统一管控（建议单张不超过 2MB），接口不接收二进制内容。</p>
 *
 * <p>保存只写 {@code park_info.map_config} 与 {@code attraction.pos_x/pos_y}，
 * 不修改 {@code park-graph-*.json} 的分钟边权，拖动坐标不会改变路线推荐结果。</p>
 */
@Service
public class AdminMapConfigService {

    private static final int DEFAULT_CANVAS_WIDTH = 1200;
    private static final int DEFAULT_CANVAS_HEIGHT = 900;
    private static final double DEFAULT_AREA_WIDTH = 160;
    private static final double DEFAULT_AREA_HEIGHT = 120;
    private static final int MAX_CANVAS_SIDE = 5000;
    private static final Pattern BACKGROUND_PATH =
            Pattern.compile("^/assets/[A-Za-z0-9_-]{1,80}\\.(png|jpg|jpeg|webp)$");
    private static final String VERSION_PREFIX = "map-v";

    private final ParkInfoMapper parkInfoMapper;
    private final ParkAreaMapper parkAreaMapper;
    private final ParkAttractionMapper parkAttractionMapper;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;

    public AdminMapConfigService(ParkInfoMapper parkInfoMapper,
                                 ParkAreaMapper parkAreaMapper,
                                 ParkAttractionMapper parkAttractionMapper,
                                 AuditLogService auditLogService,
                                 ObjectMapper objectMapper) {
        this.parkInfoMapper = parkInfoMapper;
        this.parkAreaMapper = parkAreaMapper;
        this.parkAttractionMapper = parkAttractionMapper;
        this.auditLogService = auditLogService;
        this.objectMapper = objectMapper;
    }

    public MapConfigVO get() {
        ParkInfo park = requirePark();
        Map<?, ?> config = parseMapConfig(park);
        int width = positiveInt(config.get("width"), DEFAULT_CANVAS_WIDTH);
        int height = positiveInt(config.get("height"), DEFAULT_CANVAS_HEIGHT);

        List<ParkArea> areas = parkAreaMapper.selectAllActive();
        Map<Long, ParkArea> areaById = new HashMap<>();
        for (ParkArea area : areas) {
            areaById.put(area.getId(), area);
        }

        Map<Long, Map<?, ?>> savedAreas = new HashMap<>();
        for (Object item : asList(config.get("areas"))) {
            Map<?, ?> entry = asMap(item);
            Long areaId = asLong(entry.get("areaId"));
            if (areaId != null) {
                savedAreas.put(areaId, entry);
            }
        }

        List<MapConfigVO.MapAreaVO> areaVos = new ArrayList<>();
        for (ParkArea area : areas) {
            Map<?, ?> saved = savedAreas.get(area.getId());
            MapConfigVO.MapAreaVO vo = new MapConfigVO.MapAreaVO();
            vo.setAreaId(Long.toString(area.getId()));
            vo.setAreaCode(area.getAreaCode());
            if (saved != null) {
                vo.setX(asDouble(saved.get("x"), 0.0));
                vo.setY(asDouble(saved.get("y"), 0.0));
                vo.setWidth(asDouble(saved.get("width"), DEFAULT_AREA_WIDTH));
                vo.setHeight(asDouble(saved.get("height"), DEFAULT_AREA_HEIGHT));
            } else {
                vo.setX(asDouble(area.getCenterX(), 0.0));
                vo.setY(asDouble(area.getCenterY(), 0.0));
                vo.setWidth(DEFAULT_AREA_WIDTH);
                vo.setHeight(DEFAULT_AREA_HEIGHT);
            }
            areaVos.add(vo);
        }

        List<MapConfigVO.MapAttractionVO> attractionVos = new ArrayList<>();
        for (ParkAttraction attraction : parkAttractionMapper.selectAllActive()) {
            MapConfigVO.MapAttractionVO vo = new MapConfigVO.MapAttractionVO();
            vo.setAttractionId(Long.toString(attraction.getId()));
            vo.setMarkerIcon("default");
            if (attraction.getPosX() != null && attraction.getPosY() != null) {
                vo.setX(attraction.getPosX());
                vo.setY(attraction.getPosY());
            } else {
                ParkArea area = areaById.get(attraction.getAreaId());
                vo.setX(area == null ? 0.0 : asDouble(area.getCenterX(), 0.0));
                vo.setY(area == null ? 0.0 : asDouble(area.getCenterY(), 0.0));
            }
            attractionVos.add(vo);
        }

        MapConfigVO vo = new MapConfigVO();
        vo.setVersion(park.getMapConfigVersion());
        vo.setBackgroundUrl(asString(config.get("backgroundUrl")));
        vo.setWidth(width);
        vo.setHeight(height);
        vo.setIsAssumption(true);
        vo.setUpdatedAt(park.getUpdateTime() == null ? null
                : park.getUpdateTime().format(TimeFormats.DATE_TIME));
        vo.setAreas(areaVos);
        vo.setAttractions(attractionVos);
        return vo;
    }

    @Transactional
    public MapConfigVO update(MapConfigUpdateRequest request, long adminId, String ip) {
        ParkInfo park = requirePark();
        if (!request.getVersion().equals(park.getMapConfigVersion())) {
            throw new BusinessException(ResultCode.BAD_REQUEST,
                    "地图配置已被更新，请刷新后重新编辑");
        }

        String backgroundUrl = normalizeBackgroundUrl(request.getBackgroundUrl());
        int width = clampCanvas(request.getWidth());
        int height = clampCanvas(request.getHeight());

        List<ParkArea> areas = parkAreaMapper.selectAllActive();
        Map<Long, ParkArea> areaById = new HashMap<>();
        for (ParkArea area : areas) {
            areaById.put(area.getId(), area);
        }
        List<ParkAttraction> attractions = parkAttractionMapper.selectAllActive();
        Map<Long, ParkAttraction> attractionById = new HashMap<>();
        for (ParkAttraction attraction : attractions) {
            attractionById.put(attraction.getId(), attraction);
        }

        Map<Long, MapConfigUpdateRequest.AreaItem> requestedAreas = new LinkedHashMap<>();
        for (MapConfigUpdateRequest.AreaItem item : request.getAreas()) {
            long areaId = parseId(item.getAreaId(), "areaId");
            if (!areaById.containsKey(areaId)) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "区域不存在：" + item.getAreaId());
            }
            if (requestedAreas.put(areaId, item) != null) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "区域坐标重复：" + item.getAreaId());
            }
        }

        Map<Long, MapConfigUpdateRequest.AttractionItem> requestedAttractions = new LinkedHashMap<>();
        for (MapConfigUpdateRequest.AttractionItem item : request.getAttractions()) {
            long attractionId = parseId(item.getAttractionId(), "attractionId");
            if (!attractionById.containsKey(attractionId)) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "项目不存在：" + item.getAttractionId());
            }
            if (requestedAttractions.put(attractionId, item) != null) {
                throw new BusinessException(ResultCode.BAD_REQUEST,
                        "项目坐标重复：" + item.getAttractionId());
            }
        }

        Map<?, ?> existing = parseMapConfig(park);
        Map<Long, Map<?, ?>> existingAreas = new HashMap<>();
        for (Object item : asList(existing.get("areas"))) {
            Map<?, ?> entry = asMap(item);
            Long areaId = asLong(entry.get("areaId"));
            if (areaId != null) {
                existingAreas.put(areaId, entry);
            }
        }

        List<Map<String, Object>> savedAreas = new ArrayList<>();
        for (ParkArea area : areas) {
            MapConfigUpdateRequest.AreaItem requested = requestedAreas.get(area.getId());
            Map<?, ?> old = existingAreas.get(area.getId());
            double x;
            double y;
            double areaWidth;
            double areaHeight;
            if (requested != null) {
                x = requireCoordinate(requested.getX(), "area.x", width);
                y = requireCoordinate(requested.getY(), "area.y", height);
                areaWidth = requireSize(requested.getWidth(), "area.width");
                areaHeight = requireSize(requested.getHeight(), "area.height");
            } else if (old != null) {
                x = clampSaved(asDouble(old.get("x"), 0.0), width);
                y = clampSaved(asDouble(old.get("y"), 0.0), height);
                areaWidth = Math.max(0, asDouble(old.get("width"), DEFAULT_AREA_WIDTH));
                areaHeight = Math.max(0, asDouble(old.get("height"), DEFAULT_AREA_HEIGHT));
            } else {
                x = clampSaved(asDouble(area.getCenterX(), 0.0), width);
                y = clampSaved(asDouble(area.getCenterY(), 0.0), height);
                areaWidth = DEFAULT_AREA_WIDTH;
                areaHeight = DEFAULT_AREA_HEIGHT;
            }
            if (x + areaWidth > width || y + areaHeight > height) {
                throw new BusinessException(ResultCode.BAD_REQUEST,
                        "区域 " + area.getAreaCode() + " 的矩形超出画布范围");
            }
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("areaId", area.getId());
            entry.put("x", round(x));
            entry.put("y", round(y));
            entry.put("width", round(areaWidth));
            entry.put("height", round(areaHeight));
            savedAreas.add(entry);
        }

        Map<String, Object> config = new LinkedHashMap<>();
        config.put("width", width);
        config.put("height", height);
        config.put("backgroundUrl", backgroundUrl);
        config.put("areas", savedAreas);

        String nextVersion = nextVersion(park.getMapConfigVersion());
        String json;
        try {
            json = objectMapper.writeValueAsString(config);
        } catch (Exception ex) {
            throw new IllegalStateException("地图配置序列化失败", ex);
        }

        parkInfoMapper.updateMapConfig(park.getId(), nextVersion, json);
        for (Map.Entry<Long, MapConfigUpdateRequest.AttractionItem> entry
                : requestedAttractions.entrySet()) {
            MapConfigUpdateRequest.AttractionItem item = entry.getValue();
            double x = requireCoordinate(item.getX(), "attraction.x", width);
            double y = requireCoordinate(item.getY(), "attraction.y", height);
            parkAttractionMapper.updateMapPosition(entry.getKey(), round(x), round(y));
        }

        auditLogService.recordSuccess(adminId, "MAP_CONFIG_UPDATE", "park_info",
                Long.toString(park.getId()), ip);
        return get();
    }

    private ParkInfo requirePark() {
        ParkInfo park = parkInfoMapper.findCurrent();
        if (park == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "园区信息未初始化");
        }
        return park;
    }

    private String normalizeBackgroundUrl(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        if (!BACKGROUND_PATH.matcher(trimmed).matches()) {
            throw new BusinessException(ResultCode.BAD_REQUEST,
                    "backgroundUrl 只允许 /assets/ 下 png、jpg、jpeg、webp 资源路径，"
                            + "不接受外部地址或任意文件路径");
        }
        return trimmed;
    }

    private int clampCanvas(Integer value) {
        if (value == null || value < 1 || value > MAX_CANVAS_SIDE) {
            throw new BusinessException(ResultCode.BAD_REQUEST,
                    "画布宽高必须在 1—" + MAX_CANVAS_SIDE + " 之间");
        }
        return value;
    }

    private double requireCoordinate(Double value, String field, int limit) {
        if (value == null || !Double.isFinite(value) || value < 0 || value > limit) {
            throw new BusinessException(ResultCode.BAD_REQUEST,
                    field + " 必须在 0—" + limit + " 之间");
        }
        return value;
    }

    private double requireSize(Double value, String field) {
        if (value == null) {
            return 0;
        }
        if (!Double.isFinite(value) || value < 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, field + " 不能为负数");
        }
        return value;
    }

    private double clampSaved(double value, int limit) {
        if (!Double.isFinite(value)) {
            return 0;
        }
        return Math.max(0, Math.min(value, limit));
    }

    private double round(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    private long parseId(String value, String field) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException ex) {
            throw new BusinessException(ResultCode.BAD_REQUEST, field + " 必须为数字字符串");
        }
    }

    private String nextVersion(String current) {
        int currentNumber = 0;
        if (current != null && current.startsWith(VERSION_PREFIX)) {
            try {
                currentNumber = Integer.parseInt(current.substring(VERSION_PREFIX.length()));
            } catch (NumberFormatException ignored) {
                currentNumber = 0;
            }
        }
        return VERSION_PREFIX + (currentNumber + 1);
    }

    private Map<?, ?> parseMapConfig(ParkInfo park) {
        String json = park.getMapConfig();
        if (json == null || json.isBlank()) {
            return Map.of();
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
