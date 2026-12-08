-- ============================================================
-- 雪谷智游 数据库初始化脚本（手工执行版）
-- 用法：mysql -u <user> -p --default-character-set=utf8mb4 < schema.sql
-- 本文件由 V1__init_schema.sql 加数据库头生成，表结构以迁移文件为准
-- ============================================================

CREATE DATABASE IF NOT EXISTS snow_valley
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_general_ci;

USE snow_valley;
-- ============================================================
-- 雪谷智游 数据库迁移 V1：初始表结构（14 张业务表）
-- 适用：MySQL 8.4 LTS，utf8mb4
-- 约定：BIGINT 主键；DATETIME；公共审计字段 create_time/update_time/deleted
-- 说明：本文件不含 CREATE DATABASE，由 schema.sql 包裹后手工执行
-- ============================================================

SET NAMES utf8mb4;

-- 1. 游客用户
CREATE TABLE IF NOT EXISTS sys_user (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    openid        VARCHAR(64)  NULL COMMENT '微信 openid，匿名会话为 NULL',
    nickname      VARCHAR(64)  NOT NULL DEFAULT '游客' COMMENT '昵称',
    avatar_url    VARCHAR(255) NULL COMMENT '头像地址',
    is_anonymous  TINYINT      NOT NULL DEFAULT 1 COMMENT '是否匿名 1 是 0 否',
    is_demo       TINYINT      NOT NULL DEFAULT 0 COMMENT '演示数据标记',
    deleted       TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除 1 已删除',
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_openid (openid),
    KEY idx_user_create (create_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '游客用户';

-- 2. 管理员
CREATE TABLE IF NOT EXISTS sys_admin (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    username      VARCHAR(64)  NOT NULL COMMENT '登录名',
    password_hash VARCHAR(100) NOT NULL COMMENT 'BCrypt 密码哈希',
    role          VARCHAR(32)  NOT NULL DEFAULT 'ADMIN' COMMENT 'ADMIN / ADMIN_MANAGE',
    status        TINYINT      NOT NULL DEFAULT 1 COMMENT '1 启用 0 停用',
    token_version INT          NOT NULL DEFAULT 0 COMMENT '令牌版本，资料变更后递增',
    deleted       TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_admin_username (username),
    CONSTRAINT ck_admin_role CHECK (role IN ('ADMIN', 'ADMIN_MANAGE')),
    CONSTRAINT ck_admin_status CHECK (status IN (0, 1))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '管理员';

-- 3. 园区信息（单行配置）
CREATE TABLE IF NOT EXISTS park_info (
    id                  BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键，固定 1',
    park_name           VARCHAR(64)  NOT NULL COMMENT '园区名称',
    description         VARCHAR(500) NULL COMMENT '园区简介',
    cover_url           VARCHAR(255) NULL COMMENT '封面图',
    open_status         TINYINT      NOT NULL DEFAULT 1 COMMENT '1 开放 0 闭园',
    current_scenario_id VARCHAR(32)  NOT NULL DEFAULT 'NORMAL' COMMENT '当前场景',
    current_data_source VARCHAR(16)  NOT NULL DEFAULT 'MOCK' COMMENT '当前数据来源',
    threshold_yellow    INT          NOT NULL DEFAULT 61 COMMENT '预警黄色阈值',
    threshold_red       INT          NOT NULL DEFAULT 80 COMMENT '预警红色阈值',
    scenario_revision   INT          NOT NULL DEFAULT 1 COMMENT '场景修订号',
    map_config_version  VARCHAR(32)  NOT NULL DEFAULT 'map-v1' COMMENT '地图配置版本',
    map_config          JSON         NULL COMMENT '地图配置快照',
    is_demo             TINYINT      NOT NULL DEFAULT 0 COMMENT '演示数据标记',
    deleted             TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    create_time         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT ck_park_open CHECK (open_status IN (0, 1)),
    CONSTRAINT ck_park_scenario CHECK (current_scenario_id IN ('NORMAL', 'WEEKEND_PEAK', 'HOLIDAY_JAM')),
    CONSTRAINT ck_park_source CHECK (current_data_source IN ('MOCK', 'MANUAL', 'DEVICE')),
    CONSTRAINT ck_park_threshold CHECK (threshold_yellow > 0 AND threshold_red > threshold_yellow AND threshold_red <= 100)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '园区信息与系统配置';

-- 4. 园区区域
CREATE TABLE IF NOT EXISTS park_area (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    area_code    VARCHAR(16)  NOT NULL COMMENT '区域编码 R01—R06',
    area_name    VARCHAR(64)  NOT NULL COMMENT '区域名称',
    center_x     DECIMAL(10, 4) NULL COMMENT '示意坐标 X',
    center_y     DECIMAL(10, 4) NULL COMMENT '示意坐标 Y',
    capacity     INT          NOT NULL COMMENT '演示容量，必须大于 0',
    is_open      TINYINT      NOT NULL DEFAULT 1 COMMENT '1 开放 0 关闭',
    description  VARCHAR(255) NULL COMMENT '区域说明',
    is_demo      TINYINT      NOT NULL DEFAULT 0 COMMENT '演示数据标记',
    deleted      TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_area_code (area_code),
    CONSTRAINT ck_area_capacity CHECK (capacity > 0),
    CONSTRAINT ck_area_open CHECK (is_open IN (0, 1))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '园区区域';

-- 5. 游玩项目
CREATE TABLE IF NOT EXISTS attraction (
    id           BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    area_id      BIGINT        NOT NULL COMMENT '所属区域',
    name         VARCHAR(64)   NOT NULL COMMENT '项目名称',
    category     VARCHAR(32)   NULL COMMENT '分类',
    image_url    VARCHAR(255)  NULL COMMENT '图片地址',
    description  TEXT          NULL COMMENT '项目介绍',
    pos_x        DECIMAL(10, 4) NULL COMMENT '示意坐标 X',
    pos_y        DECIMAL(10, 4) NULL COMMENT '示意坐标 Y',
    status       TINYINT       NOT NULL DEFAULT 1 COMMENT '1 开放 0 关闭',
    sort_weight  INT           NOT NULL DEFAULT 0 COMMENT '热门排序权重',
    is_demo      TINYINT       NOT NULL DEFAULT 0 COMMENT '演示数据标记',
    deleted      TINYINT       NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    create_time  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_attraction_area_status (area_id, status),
    KEY idx_attraction_sort (sort_weight),
    CONSTRAINT fk_attraction_area FOREIGN KEY (area_id) REFERENCES park_area (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT ck_attraction_status CHECK (status IN (0, 1)),
    CONSTRAINT ck_attraction_weight CHECK (sort_weight >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '游玩项目';

-- 6. 客流记录
CREATE TABLE IF NOT EXISTS crowd_data (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    area_id       BIGINT       NOT NULL COMMENT '区域',
    visitor_count INT          NOT NULL COMMENT '区域人数',
    crowd_index   DECIMAL(5, 2) NOT NULL COMMENT '客流指数 0—100',
    crowd_level   VARCHAR(16)  NOT NULL COMMENT 'SMOOTH / MODERATE / CROWDED / HIGHLY_CROWDED',
    data_source   VARCHAR(16)  NOT NULL COMMENT 'MOCK / MANUAL / DEVICE',
    scenario_id   VARCHAR(32)  NOT NULL COMMENT '场景',
    record_time   DATETIME     NOT NULL COMMENT '采集时间',
    created_by    VARCHAR(64)  NULL COMMENT '录入人',
    is_demo       TINYINT      NOT NULL DEFAULT 0 COMMENT '演示数据标记',
    deleted       TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_crowd_area_scenario_time (area_id, scenario_id, data_source, record_time),
    KEY idx_crowd_scenario_time (scenario_id, record_time),
    CONSTRAINT fk_crowd_area FOREIGN KEY (area_id) REFERENCES park_area (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT ck_crowd_visitors CHECK (visitor_count >= 0),
    CONSTRAINT ck_crowd_index CHECK (crowd_index >= 0 AND crowd_index <= 100),
    CONSTRAINT ck_crowd_level CHECK (crowd_level IN ('SMOOTH', 'MODERATE', 'CROWDED', 'HIGHLY_CROWDED')),
    CONSTRAINT ck_crowd_source CHECK (data_source IN ('MOCK', 'MANUAL', 'DEVICE')),
    CONSTRAINT ck_crowd_scenario CHECK (scenario_id IN ('NORMAL', 'WEEKEND_PEAK', 'HOLIDAY_JAM'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '区域客流快照';

-- 7. 排队记录
CREATE TABLE IF NOT EXISTS queue_record (
    id                BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    attraction_id     BIGINT      NOT NULL COMMENT '项目',
    waiting_minutes   INT         NOT NULL COMMENT '等待分钟',
    data_source       VARCHAR(16) NOT NULL COMMENT 'MOCK / MANUAL / DEVICE',
    scenario_id       VARCHAR(32) NOT NULL COMMENT '场景',
    record_time       DATETIME    NOT NULL COMMENT '采集时间',
    created_by        VARCHAR(64) NULL COMMENT '录入人',
    is_demo           TINYINT     NOT NULL DEFAULT 0 COMMENT '演示数据标记',
    deleted           TINYINT     NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    create_time       DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time       DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_queue_attraction_scenario_time (attraction_id, scenario_id, data_source, record_time),
    KEY idx_queue_scenario_time (scenario_id, record_time),
    CONSTRAINT fk_queue_attraction FOREIGN KEY (attraction_id) REFERENCES attraction (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT ck_queue_minutes CHECK (waiting_minutes >= 0),
    CONSTRAINT ck_queue_source CHECK (data_source IN ('MOCK', 'MANUAL', 'DEVICE')),
    CONSTRAINT ck_queue_scenario CHECK (scenario_id IN ('NORMAL', 'WEEKEND_PEAK', 'HOLIDAY_JAM'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '项目排队快照';

-- 8. 路线快照
CREATE TABLE IF NOT EXISTS route_record (
    id                  BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id             BIGINT       NOT NULL COMMENT '所属游客',
    route_name          VARCHAR(64)  NOT NULL COMMENT '方案名称',
    preference          VARCHAR(16)  NOT NULL COMMENT 'BALANCED / LESS_QUEUE / LESS_WALK / AVOID_CROWD',
    start_area_id       BIGINT       NOT NULL COMMENT '起点区域快照',
    max_duration        INT          NOT NULL COMMENT '时长预算 30—480 分钟',
    total_wait_minutes  INT          NOT NULL COMMENT '等待分钟合计',
    total_walk_minutes  INT          NOT NULL COMMENT '步行分钟合计',
    crowd_cost          DECIMAL(6, 4) NOT NULL COMMENT '归一化拥挤成本 0—1',
    total_cost          DECIMAL(6, 4) NOT NULL COMMENT '归一化综合成本 0—1',
    computed_at         DATETIME     NOT NULL COMMENT '算法计算时刻',
    algorithm_version   VARCHAR(32)  NOT NULL DEFAULT 'route-v1' COMMENT '算法版本',
    graph_version       VARCHAR(32)  NOT NULL DEFAULT 'park-graph-v1' COMMENT '路网版本',
    scenario_id         VARCHAR(32)  NOT NULL COMMENT '场景快照',
    data_source         VARCHAR(16)  NOT NULL COMMENT '数据来源快照',
    save_token_hash     CHAR(64)     NULL COMMENT '推荐凭据 SHA-256 指纹，用于重复保存幂等',
    is_demo             TINYINT      NOT NULL DEFAULT 0 COMMENT '演示数据标记',
    deleted             TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    create_time         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_route_user_create (user_id, create_time),
    KEY idx_route_user_computed (user_id, computed_at),
    UNIQUE KEY uk_route_user_token (user_id, save_token_hash),
    CONSTRAINT fk_route_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT ck_route_preference CHECK (preference IN ('BALANCED', 'LESS_QUEUE', 'LESS_WALK', 'AVOID_CROWD')),
    CONSTRAINT ck_route_duration CHECK (max_duration >= 30 AND max_duration <= 480),
    CONSTRAINT ck_route_minutes CHECK (total_wait_minutes >= 0 AND total_walk_minutes >= 0),
    CONSTRAINT ck_route_cost CHECK (crowd_cost >= 0 AND crowd_cost <= 1 AND total_cost >= 0 AND total_cost <= 1)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '路线快照';

-- 9. 路线明细
CREATE TABLE IF NOT EXISTS route_item (
    id                       BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    route_id                 BIGINT      NOT NULL COMMENT '路线',
    attraction_id            BIGINT      NOT NULL COMMENT '项目',
    `sequence`               INT         NOT NULL COMMENT '访问顺序',
    wait_minutes             INT         NULL COMMENT '快照等待分钟，未知为 NULL',
    crowd_level              VARCHAR(16) NULL COMMENT '快照拥挤等级',
    walk_minutes_from_previous INT       NOT NULL DEFAULT 0 COMMENT '从上一站步行分钟',
    data_quality             VARCHAR(16) NOT NULL DEFAULT 'KNOWN' COMMENT 'KNOWN / UNKNOWN',
    create_time              DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time              DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_route_sequence (route_id, `sequence`),
    KEY idx_route_item_attraction (attraction_id),
    CONSTRAINT fk_route_item_route FOREIGN KEY (route_id) REFERENCES route_record (id) ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_route_item_attraction FOREIGN KEY (attraction_id) REFERENCES attraction (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT ck_route_item_seq CHECK (`sequence` >= 1),
    CONSTRAINT ck_route_item_wait CHECK (wait_minutes IS NULL OR wait_minutes >= 0),
    CONSTRAINT ck_route_item_walk CHECK (walk_minutes_from_previous >= 0),
    CONSTRAINT ck_route_item_quality CHECK (data_quality IN ('KNOWN', 'UNKNOWN'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '路线明细快照';

-- 10. 收藏
CREATE TABLE IF NOT EXISTS user_favorite (
    id            BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id       BIGINT   NOT NULL COMMENT '游客',
    attraction_id BIGINT   NOT NULL COMMENT '项目',
    is_demo       TINYINT  NOT NULL DEFAULT 0 COMMENT '演示数据标记',
    deleted       TINYINT  NOT NULL DEFAULT 0 COMMENT '逻辑删除，恢复时置 0',
    create_time   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_favorite_user_attraction (user_id, attraction_id),
    KEY idx_favorite_attraction (attraction_id),
    CONSTRAINT fk_favorite_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_favorite_attraction FOREIGN KEY (attraction_id) REFERENCES attraction (id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '游客收藏';

-- 11. 预警记录
CREATE TABLE IF NOT EXISTS warning_record (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    area_id       BIGINT       NOT NULL COMMENT '区域',
    level         VARCHAR(16)  NOT NULL COMMENT 'YELLOW / RED',
    crowd_index   DECIMAL(5, 2) NOT NULL COMMENT '触发时客流指数',
    status        TINYINT      NOT NULL DEFAULT 0 COMMENT '0 未处理 1 已处理',
    trigger_time  DATETIME     NOT NULL COMMENT '触发时间',
    last_over_time DATETIME    NULL COMMENT '最近一次超限时间',
    handled_by    BIGINT       NULL COMMENT '处理人 sys_admin.id',
    handled_time  DATETIME     NULL COMMENT '处理时间',
    handle_reason VARCHAR(255) NULL COMMENT '处理原因',
    notice        VARCHAR(500) NULL COMMENT '关联公告摘要',
    resolved_time DATETIME     NULL COMMENT '指数恢复时间',
    scenario_id   VARCHAR(32)  NOT NULL COMMENT '场景',
    data_source   VARCHAR(16)  NOT NULL COMMENT '数据来源',
    is_demo       TINYINT      NOT NULL DEFAULT 0 COMMENT '演示数据标记',
    deleted       TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_warning_area_status_scenario (area_id, status, scenario_id),
    KEY idx_warning_status_trigger (status, trigger_time),
    CONSTRAINT fk_warning_area FOREIGN KEY (area_id) REFERENCES park_area (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT ck_warning_level CHECK (level IN ('YELLOW', 'RED')),
    CONSTRAINT ck_warning_status CHECK (status IN (0, 1)),
    CONSTRAINT ck_warning_index CHECK (crowd_index >= 0 AND crowd_index <= 100),
    CONSTRAINT ck_warning_source CHECK (data_source IN ('MOCK', 'MANUAL', 'DEVICE')),
    CONSTRAINT ck_warning_scenario CHECK (scenario_id IN ('NORMAL', 'WEEKEND_PEAK', 'HOLIDAY_JAM'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '客流预警';

-- 12. 系统公告
CREATE TABLE IF NOT EXISTS system_notice (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    title        VARCHAR(128) NOT NULL COMMENT '标题',
    content      VARCHAR(2000) NOT NULL COMMENT '正文',
    status       TINYINT      NOT NULL DEFAULT 0 COMMENT '0 草稿 1 发布',
    publish_time DATETIME     NULL COMMENT '发布时间',
    created_by   VARCHAR(64)  NULL COMMENT '创建人',
    warning_id   BIGINT       NULL COMMENT '关联预警，自动引导公告',
    is_demo      TINYINT      NOT NULL DEFAULT 0 COMMENT '演示数据标记',
    deleted      TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_notice_status_publish (status, publish_time),
    KEY idx_notice_warning (warning_id),
    CONSTRAINT fk_notice_warning FOREIGN KEY (warning_id)
        REFERENCES warning_record (id) ON DELETE SET NULL ON UPDATE RESTRICT,
    CONSTRAINT ck_notice_status CHECK (status IN (0, 1))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '系统公告';

-- 13. 意见反馈
CREATE TABLE IF NOT EXISTS feedback (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id     BIGINT       NULL COMMENT '游客，用户删除后置 NULL',
    content     VARCHAR(500) NOT NULL COMMENT '反馈内容',
    contact     VARCHAR(64)  NULL COMMENT '联系方式',
    status      TINYINT      NOT NULL DEFAULT 0 COMMENT '0 待处理 1 已处理',
    is_demo     TINYINT      NOT NULL DEFAULT 0 COMMENT '演示数据标记',
    deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_feedback_user_create (user_id, create_time),
    KEY idx_feedback_status (status, create_time),
    CONSTRAINT fk_feedback_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE SET NULL ON UPDATE RESTRICT,
    CONSTRAINT ck_feedback_status CHECK (status IN (0, 1))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '意见反馈';

-- 14. 操作日志
CREATE TABLE IF NOT EXISTS operation_log (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    admin_id     BIGINT       NOT NULL COMMENT '管理员',
    operation    VARCHAR(64)  NOT NULL COMMENT '操作类型',
    target_type  VARCHAR(32)  NOT NULL COMMENT '目标类型',
    target_id    VARCHAR(64)  NULL COMMENT '目标主键',
    result       VARCHAR(16)  NOT NULL DEFAULT 'SUCCESS' COMMENT 'SUCCESS / FAILURE',
    ip           VARCHAR(64)  NULL COMMENT '来源 IP',
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_log_admin_time (admin_id, create_time),
    KEY idx_log_target (target_type, target_id),
    CONSTRAINT fk_log_admin FOREIGN KEY (admin_id) REFERENCES sys_admin (id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT ck_log_result CHECK (result IN ('SUCCESS', 'FAILURE'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '管理员操作日志';
