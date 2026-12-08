package com.snowvalley.vo;

import java.util.ArrayList;
import java.util.List;

/**
 * 首页概况聚合。区域与项目信息用批量查询后内存拼装，避免逐项目查询形成 N+1。
 * recommendedRoute 只有调用真实路线算法后才会返回，首版为 null；
 * routeEntry 仅提供引导入口，不展示硬编码的算法结果。
 */
public class HomeOverviewVO {

    private ParkInfoVO park;
    private CrowdSummaryVO crowd;
    private List<NoticeVO> notices = new ArrayList<>();
    private List<AttractionVO> hotAttractions = new ArrayList<>();
    private Object recommendedRoute;
    private RouteEntry routeEntry;

    public ParkInfoVO getPark() { return park; }
    public void setPark(ParkInfoVO park) { this.park = park; }
    public CrowdSummaryVO getCrowd() { return crowd; }
    public void setCrowd(CrowdSummaryVO crowd) { this.crowd = crowd; }
    public List<NoticeVO> getNotices() { return notices; }
    public void setNotices(List<NoticeVO> notices) { this.notices = notices; }
    public List<AttractionVO> getHotAttractions() { return hotAttractions; }
    public void setHotAttractions(List<AttractionVO> hotAttractions) {
        this.hotAttractions = hotAttractions;
    }
    public Object getRecommendedRoute() { return recommendedRoute; }
    public void setRecommendedRoute(Object recommendedRoute) { this.recommendedRoute = recommendedRoute; }
    public RouteEntry getRouteEntry() { return routeEntry; }
    public void setRouteEntry(RouteEntry routeEntry) { this.routeEntry = routeEntry; }

    /** 路线入口引导：[工程补充] 无用户选择时不返回算法卡片。 */
    public static class RouteEntry {
        private boolean available;
        private String title;
        private String actionText;
        private String note;

        public boolean getAvailable() { return available; }
        public void setAvailable(boolean available) { this.available = available; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getActionText() { return actionText; }
        public void setActionText(String actionText) { this.actionText = actionText; }
        public String getNote() { return note; }
        public void setNote(String note) { this.note = note; }
    }
}
