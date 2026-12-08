package com.snowvalley.vo;

/**
 * 健康检查公开视图，不包含数据库、环境变量或主机信息。
 */
public class HealthVO {

    private String status;
    private String serverTime;
    private String version;

    public HealthVO() {
    }

    public HealthVO(String status, String serverTime, String version) {
        this.status = status;
        this.serverTime = serverTime;
        this.version = version;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getServerTime() {
        return serverTime;
    }

    public void setServerTime(String serverTime) {
        this.serverTime = serverTime;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }
}
