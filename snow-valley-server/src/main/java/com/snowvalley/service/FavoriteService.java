package com.snowvalley.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.snowvalley.common.BusinessException;
import com.snowvalley.common.PageResult;
import com.snowvalley.common.ResultCode;
import com.snowvalley.common.TimeFormats;
import com.snowvalley.dto.FavoriteAddRequest;
import com.snowvalley.dto.PageQuery;
import com.snowvalley.entity.CrowdData;
import com.snowvalley.entity.ParkAttraction;
import com.snowvalley.entity.ParkInfo;
import com.snowvalley.entity.QueueRecord;
import com.snowvalley.entity.UserFavorite;
import com.snowvalley.mapper.ParkAttractionMapper;
import com.snowvalley.mapper.UserFavoriteMapper;
import com.snowvalley.vo.FavoriteItemVO;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 收藏服务。唯一键包含逻辑删除行：重复添加幂等，取消后再次添加恢复原记录。
 * 用户身份来自令牌，任何查询、删除都校验归属。
 */
@Service
public class FavoriteService {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private static final Set<String> SORT_COLUMNS = Set.of("create_time", "id");

    private final UserFavoriteMapper userFavoriteMapper;
    private final ParkAttractionMapper parkAttractionMapper;
    private final CurrentDataService currentDataService;

    public FavoriteService(UserFavoriteMapper userFavoriteMapper,
                           ParkAttractionMapper parkAttractionMapper,
                           CurrentDataService currentDataService) {
        this.userFavoriteMapper = userFavoriteMapper;
        this.parkAttractionMapper = parkAttractionMapper;
        this.currentDataService = currentDataService;
    }

    public PageResult<FavoriteItemVO> list(PageQuery query, long userId) {
        IPage<UserFavorite> page = userFavoriteMapper.selectPage(
                query.toPage(SORT_COLUMNS), userId);
        ParkInfo park = currentDataService.requirePark();
        LocalDateTime asOf = LocalDateTime.now(BUSINESS_ZONE);
        String scenario = park.getCurrentScenarioId();
        Map<Long, QueueRecord> queues = currentDataService.latestQueueByAttraction(park, scenario, asOf);
        Map<Long, CrowdData> crowds = currentDataService.latestCrowdByArea(park, scenario, asOf);
        List<FavoriteItemVO> list = new ArrayList<>();
        for (UserFavorite favorite : page.getRecords()) {
            list.add(toItem(favorite, queues.get(favorite.getAttractionId()),
                    favorite.getAreaId() == null ? null : crowds.get(favorite.getAreaId())));
        }
        return new PageResult<>(page.getTotal(), list, page.getCurrent(), page.getSize(),
                page.getPages());
    }

    public FavoriteItemVO add(FavoriteAddRequest request, long userId) {
        long attractionId = parseId(request.getAttractionId());
        ParkAttraction attraction = parkAttractionMapper.findById(attractionId);
        if (attraction == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "项目不存在或已下架");
        }

        UserFavorite favorite = userFavoriteMapper
                .findByUserAndAttractionIncludingDeleted(userId, attractionId);
        if (favorite != null) {
            if (Integer.valueOf(1).equals(favorite.getDeleted())) {
                userFavoriteMapper.restore(favorite.getId());
                favorite.setDeleted(0);
                favorite.setCreateTime(LocalDateTime.now(BUSINESS_ZONE));
            }
            return toItem(favorite, currentQueue(attractionId), currentCrowd(attraction.getAreaId()));
        }

        UserFavorite created = new UserFavorite();
        created.setUserId(userId);
        created.setAttractionId(attractionId);
        try {
            userFavoriteMapper.insert(created);
        } catch (DuplicateKeyException ex) {
            created = userFavoriteMapper
                    .findByUserAndAttractionIncludingDeleted(userId, attractionId);
            if (created == null) {
                throw ex;
            }
            if (Integer.valueOf(1).equals(created.getDeleted())) {
                userFavoriteMapper.restore(created.getId());
                created.setDeleted(0);
                created.setCreateTime(LocalDateTime.now(BUSINESS_ZONE));
            }
        }
        return toItem(created, currentQueue(attractionId), currentCrowd(attraction.getAreaId()));
    }

    public void remove(long favoriteId, long userId) {
        UserFavorite favorite = userFavoriteMapper.findByIdIncludingDeleted(favoriteId);
        if (favorite == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "收藏不存在");
        }
        if (!Objects.equals(favorite.getUserId(), userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权操作他人收藏");
        }
        if (Integer.valueOf(0).equals(favorite.getDeleted())) {
            userFavoriteMapper.logicDelete(favoriteId, userId);
        }
    }

    private FavoriteItemVO toItem(UserFavorite favorite, QueueRecord queue, CrowdData crowd) {
        FavoriteItemVO item = new FavoriteItemVO();
        item.setId(Long.toString(favorite.getId()));
        item.setAttractionId(Long.toString(favorite.getAttractionId()));
        item.setAttractionName(favorite.getAttractionName() == null
                ? "项目 " + favorite.getAttractionId() : favorite.getAttractionName());
        item.setImageUrl(favorite.getImageUrl());
        item.setAreaName(favorite.getAreaName());
        item.setWaitMinutes(queue == null ? null : queue.getWaitingMinutes());
        if (crowd == null) {
            item.setCrowdLevel(null);
            item.setCrowdLevelIndex(null);
        } else {
            Integer levelIndex = CrowdIndexCalculator.levelIndex(crowd.getCrowdIndex());
            item.setCrowdLevelIndex(levelIndex);
            item.setCrowdLevel(CrowdIndexCalculator.level(levelIndex));
        }
        item.setCreatedAt(favorite.getCreateTime() == null
                ? null : favorite.getCreateTime().format(TimeFormats.DATE_TIME));
        return item;
    }

    private QueueRecord currentQueue(long attractionId) {
        ParkInfo park = currentDataService.requirePark();
        return currentDataService.latestQueue(attractionId, park.getCurrentScenarioId(),
                park.getCurrentDataSource(), LocalDateTime.now(BUSINESS_ZONE));
    }

    private CrowdData currentCrowd(Long areaId) {
        if (areaId == null) {
            return null;
        }
        ParkInfo park = currentDataService.requirePark();
        return currentDataService.latestCrowd(areaId, park.getCurrentScenarioId(),
                park.getCurrentDataSource(), LocalDateTime.now(BUSINESS_ZONE));
    }

    private long parseId(String value) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException ex) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "attractionId 必须为数字字符串");
        }
    }
}
