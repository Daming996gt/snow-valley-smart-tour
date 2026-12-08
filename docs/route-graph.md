# 步骤 11：路网、最短路径与路线成本计算

- 路网版本：`park-graph-v1`
- 配置文件：[park-graph-v1.json](file:///d:/bx/snow-valley-server/src/main/resources/config/park-graph-v1.json)
- 图模型：[ParkGraph.java](file:///d:/bx/snow-valley-server/src/main/java/com/snowvalley/algorithm/graph/ParkGraph.java)
- 最短路径结果：[ShortestPathResult.java](file:///d:/bx/snow-valley-server/src/main/java/com/snowvalley/algorithm/graph/ShortestPathResult.java)
- 成本计算器：[RouteCostCalculator.java](file:///d:/bx/snow-valley-server/src/main/java/com/snowvalley/algorithm/cost/RouteCostCalculator.java)
- 单元测试：[RouteGraphCostTest.java](file:///d:/bx/snow-valley-server/src/test/java/com/snowvalley/algorithm/RouteGraphCostTest.java)
- 设计依据：说明书 6.1—6.6、6.11；决策 D05、D06、D08、D09。

> 本步骤只实现可独立验证的路网与成本计算，不实现候选搜索、路线排序接口或前端搜索界面。所有结果只报告计算值，不承诺“少排队”或“全局最优避堵”。

## 1. 路网配置

### 1.1 节点

| 区域编码 | 区域名称 |
| --- | --- |
| R01 | 园区入口区 |
| R02 | 冰雪娱乐区 |
| R03 | 滑雪体验区 |
| R04 | 冰雕观赏区 |
| R05 | 亲子互动区 |
| R06 | 休息服务区 |

### 1.2 边权

边权单位固定为**分钟**，只用于演示，不是实测距离，也不从示意图像素换算。

| 起点 | 终点 | 分钟 | 方向 | 来源 |
| --- | --- | --- | --- | --- |
| R01 | R04 | 5 | 双向（显式声明） | 原设计示例 |
| R01 | R02 | 3 | 双向（显式声明） | 原设计示例 |
| R04 | R05 | 3 | 双向（显式声明） | 原设计示例 |
| R02 | R05 | 4 | 双向（显式声明） | 原设计示例 |
| R05 | R03 | 6 | 双向（显式声明） | 原设计示例 |
| R02 | R03 | 7 | 双向（显式声明） | 原设计示例 |
| R01 | R06 | 4 | 双向（显式声明） | **步骤 11 新增演示假设** |
| R05 | R06 | 5 | 双向（显式声明） | **步骤 11 新增演示假设** |

- 每条边在 JSON 中都有 `bidirectional` 字段；缺失时启动失败，不在代码中推断方向。
- R06 的两条连边带 `demoAssumption=true` 与说明文字，不能当作真实测绘结果。
- 同一区域内项目之间移动记 **0 分钟**；不生成米数。

## 2. 图模型与最短路径

- 节点：区域编码。
- 边：区域之间可通行路线，双向边展开为两条有向边。
- 算法：Dijkstra；优先队列按“距离升序、区域编码升序”稳定出队，同一配置下结果可复现。
- 结果同时保存：
  - `minutes`：最短步行分钟；
  - `areaSequence`：完整区域序列，包含起点、终点和所有中间区域；
  - `edgeMinutes`：与相邻节点一一对应的边权，用于拥挤暴露加权。
- **同区**：`reachable=true, minutes=0, areaSequence=[该区域]`。
- **不可达**：`reachable=false, minutes=-1, areaSequence=[]`，绝不写成 0 分钟。

手算校验：

| 起点 → 终点 | 最短路径 | 分钟 | 中间区域 |
| --- | --- | --- | --- |
| R01 → R03 | R01 → R02 → R03 | 3 + 7 = 10 | R02 |
| R02 → R04 | R02 → R05 → R04 | 4 + 3 = 7 | R05 |
| R04 → R02 | R04 → R05 → R02 | 3 + 4 = 7 | R05 |
| R01 → R06 | R01 → R06 | 4 | 无 |
| R06 → R03 | R06 → R05 → R03 | 5 + 6 = 11 | R05 |

## 3. 成本公式

原文 6.3—6.5：

```
C = α × T_norm + β × D_norm + γ × W_norm
T_norm = T / T_ref      （T_ref 为同一候选集内最大 T；为 0 时记 0）
D_norm = D / D_ref      （D_ref 为同一候选集内最大 D；为 0 时记 0）
W_norm = W / 100
```

### 3.1 原始分项（分钟与 0—100 指数）

| 分项 | 定义 |
| --- | --- |
| T | 各必选项目静态等待时间之和，单位分钟；缺失等待记 0 并写入 `unknownWaitAttractionIds` |
| D | 实际最短路径步行分钟之和；同区为 0；不可达为 `null` |
| W | 路线实际经过区域（含中间区域）的拥挤暴露，0—100 |
| C | `α×T_norm + β×D_norm + γ×W_norm`，0—1 评分，保留 2 位小数 |

### 3.2 W 的计算

1. 路线区域序列为实际经过的完整节点序列；每一段步行按边权分钟给两端区域各分配一半暴露时间。
2. `W_raw = Σ(区域暴露分钟 × 区域 crowd_index) / Σ(区域暴露分钟)`。
3. **零步行**（同区）时，对经过的不同区域等权平均；只有一个区域时 `W = 该区域 crowd_index`，不是 0。
4. 高拥挤加成：经过的不同区域中 `crowd_index > 80` 的区域每个 +10，总加成封顶 +20。
5. `W = min(100, W_raw + 加成)`，因此 `W_norm ∈ [0,1]`。
6. 缺失客流区域不补 0，排除出加权并写入 `unknownCrowdAreas`；全部缺失时 `W=null`。

### 3.3 原版权重（6.5）

| 偏好 | α 等待 | β 距离 | γ 拥挤 |
| --- | --- | --- | --- |
| BALANCED（综合体验） | 0.4 | 0.3 | 0.3 |
| LESS_QUEUE（少排队） | 0.6 | 0.1 | 0.3 |
| LESS_WALK（少走路） | 0.2 | 0.6 | 0.2 |
| AVOID_CROWD（避开拥挤） | 0.2 | 0.2 | 0.6 |

这些是项目初始设计值，不是真实用户实验结论。不同权重下的 `totalCost` 不可直接横向排名。

## 4. 固定数据手算样例

### 4.1 输入快照

- 场景：`NORMAL`，来源：`MOCK`，路网：`park-graph-v1`
- 起点：R01
- 项目：
  - 101 雪谷之门，R01，等待 5 分钟
  - 103 冰雪滑梯，R02，等待 12 分钟
  - 107 冰雕长廊，R04，等待 8 分钟
- 客流指数：R01=35、R02=50、R03=40、R04=25、R05=45、R06=30

### 4.2 顺序 A：101 → 103 → 107

- T = 5 + 12 + 8 = **25 分钟**
- D = R01→R01 0 + R01→R02 3 + R02→R05→R04 7 = **10 分钟**
- 区域序列：[R01, R02, R05, R04]
- 暴露权重：
  - R01：3/2 = 1.5
  - R02：3/2 + 4/2 = 3.5
  - R05：4/2 + 3/2 = 3.5
  - R04：3/2 = 1.5
- W = (1.5×35 + 3.5×50 + 3.5×45 + 1.5×25) / 10
  = (52.5 + 175 + 157.5 + 37.5) / 10 = **42.25**
- 无高拥挤区域，W_norm = **0.42**

### 4.3 顺序 B：107 → 103 → 101

- T = 8 + 12 + 5 = **25 分钟**（与顺序 A 相同）
- D = R01→R04 5 + R04→R05→R02 7 + R02→R01 3 = **15 分钟**
- 区域序列：[R01, R04, R05, R02, R01]
- 暴露权重：
  - R01：5/2 + 3/2 = 4
  - R04：5/2 + 3/2 = 4
  - R05：3/2 + 4/2 = 3.5
  - R02：4/2 + 3/2 = 3.5
- W = (4×35 + 4×25 + 3.5×45 + 3.5×50) / 15
  = (140 + 100 + 157.5 + 175) / 15 = 572.5 / 15 = 38.166… → **38.17**
- W_norm = **0.38**

### 4.4 同一候选集归一化（BALANCED）

T_ref = max(25, 25) = 25；D_ref = max(10, 15) = 15。

| 顺序 | T_norm | D_norm | W_norm | C = 0.4T + 0.3D + 0.3W |
| --- | --- | --- | --- | --- |
| A | 1.00 | 0.67 | 0.42 | 0.4 + 0.201 + 0.126 = **0.73** |
| B | 1.00 | 1.00 | 0.38 | 0.4 + 0.300 + 0.114 = **0.81** |

B 的拥挤暴露更低，但步行更多；BALANCED 下 A 的综合评分更低。这说明首版模型只做加权计算，不承诺全局最优避堵。

### 4.5 高拥挤加成样例（HOLIDAY_JAM）

输入：起点 R01，项目 105（R03，等待 15）；客流 R01=65、R02=92、R03=85.33、R04=70、R05=88、R06=60。

- 路径：R01 → R02 → R03，D = 10
- 暴露权重：R01=1.5、R02=5、R03=3.5
- W_raw = (1.5×65 + 5×92 + 3.5×85.33) / 10
  = (97.5 + 460 + 298.655) / 10 = 85.6155 → **85.62**
- 高拥挤区域：R02（92）、R03（85.33），加成 +20
- W = min(100, 85.62 + 20) = **100.00**，W_norm = **1.00**

### 4.6 同区零步行与全零等待

- 起点 R02，项目 103（R02，等待 12）：T=12、D=0、区域序列 [R02]、W=50.00、W_norm=0.50。
- 起点 R01，项目 101（R01，等待 0）：T=0、D=0、W=35.00；T_ref=0、D_ref=0 时 T_norm=D_norm=0.00，BALANCED 综合分 = 0.3×0.35 = 0.105 → **0.11**。

## 5. 不可达与同区区分

| 输入 | 结果 |
| --- | --- |
| R02 → R02 | `reachable=true, minutes=0, areaSequence=[R02]` |
| R01 → R99（R99 为孤立节点） | `reachable=false, minutes=-1, areaSequence=[]` |
| 含 R99 项目的路线成本 | `reachable=false`、`totalWalkMinutes=null`、`crowdExposureIndex=null`、`totalCost=null` |

不可达绝不当作 0 分钟，也不参与 T_ref/D_ref 归一化。

## 6. 单元测试

执行：

```powershell
cd d:\bx\snow-valley-server
mvn -B -Dtest=RouteGraphCostTest test
```

实测：**Tests run: 9, Failures: 0, Errors: 0, Skipped: 0**。

| 测试 | 证明点 |
| --- | --- |
| `loadsVersionedGraphFromJson` | JSON 可读取；6 区域、8 条无向边、16 条有向边；2 条 R06 演示边 |
| `shortestPathKeepsCompleteAreaSequenceWithIntermediateAreas` | 最短路径保留完整区域序列与中间区域 |
| `sameAreaIsZeroButUnreachableIsNotZero` | 同区 0 分钟；不可达 -1 且成本为 null |
| `sameAreaZeroWalkUsesThatAreaCrowdExposure` | 零步行时 W 取该区域拥挤指数，不是 0 |
| `crowdExposureIncludesIntermediateAreasAndHighCrowdBonusIsCapped` | W 计入中间区域；高拥挤加成封顶 100 |
| `reorderingKeepsStaticWaitUnchanged` | 相同项目重排时 T 恒为 25 分钟 |
| `normalizesOnSameCandidateSetAndKeepsMinutesSeparateFromScores` | T/D 保持分钟，归一化分项与总分 0—1；手算 0.73 / 0.81 |
| `allZeroWaitsAndZeroReferencesDoNotDivideByZero` | 全零等待与 T_ref/D_ref=0 不除零 |
| `preferenceWeightsMatchOriginalFourGroups` | 四组 α/β/γ 与原文 6.5 完全一致 |

## 7. 限制与后续

- 本步骤不生成候选路线、不排序、不返回前三方案；这些属于后续路线推荐服务。
- 最短路径只优化步行分钟，不保证全局最优避堵；W 只是经过区域的暴露评分。
- 等待时间与客流必须来自同一场景、同一来源、同一路网版本的快照；未来推荐服务必须先冻结快照再计算所有候选。
- 边权与 R06 连边均为演示假设；未提供真实测绘依据前不生成米数。
