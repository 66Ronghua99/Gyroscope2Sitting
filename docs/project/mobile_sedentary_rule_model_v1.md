# 手机 IMU 久坐监督器第一版规则模型

## 1. 目标与边界

本模型的目标不是直接识别“用户是否坐着”，而是识别：

> 手机处于稳定上下文，并且持续缺少有效离席运动；若同时存在桌面微震动，则认为用户很可能正在桌前工作。

第一版只使用手机 IMU 信号：

- 加速度计
- 陀螺仪

模型重点是状态机和行为语义。所有具体阈值、窗口长度、频段范围、累计权重均作为可标定参数，由后续实验数据确定。

## 2. 核心假设

第一版依赖三个主要观察：

1. 手机静置在桌面时，电脑操作、键盘敲击、鼠标移动、桌面触碰可能产生可检测的微小震动。
2. 用户携带手机走路时，加速度和陀螺仪会出现较大幅度且较规律的周期性波动。
3. 手机长时间完全静止时，只能说明“手机未移动”，不能直接说明“人仍在桌前”。

因此，规则模型应当区分：

- 高置信桌前活动：桌面稳定 + 微震动
- 低置信静止：手机稳定但无明显震动
- 明确非久坐：走路、携带、持续移动
- 不确定行为：手持使用、短暂拿起、放下、姿态变化

## 3. 模型分层

整体分为三层：

1. 短窗口观测层：从 IMU 数据中识别当前窗口的运动模式。
2. 事件聚合层：把连续多个窗口的观测转换成稳定事件，避免单个窗口噪声触发状态变化。
3. 久坐状态机层：根据事件进行状态转移，并维护久坐累计分数。

```mermaid
flowchart TD
    A["IMU 原始数据"] --> B["短窗口特征"]
    B --> C["观测标签"]
    C --> D["事件聚合"]
    D --> E["久坐状态机"]
    E --> F["久坐积分与提醒"]
```

## 4. 短窗口观测标签

短窗口观测层不直接决定久坐，只输出当前窗口更像哪种上下文。

| 观测标签 | 含义 | 典型信号语义 |
|---|---|---|
| `OBS_MOVING_PERIODIC` | 规律移动 | 走路、携带手机行走、明显人体移动 |
| `OBS_MOVING_IRREGULAR` | 非规律移动 | 拿起手机、手持使用、移动手机、放下手机 |
| `OBS_STABLE_MICRO_VIBRATION` | 稳定微震动 | 手机姿态稳定，存在桌面/电脑操作引起的细小震动 |
| `OBS_STABLE_STILL` | 稳定静止 | 手机姿态稳定，整体能量很低 |
| `OBS_UNCLEAR` | 不确定 | 信号质量差、短时异常、无法稳定归类 |

第一版可以用规则判断这些标签，但状态机不依赖具体实现方式。未来也可以把观测层替换成轻量分类器。

## 5. 事件定义

事件由多个连续观测窗口聚合得到。状态机只消费事件，不直接消费原始观测。

| 事件 | 触发语义 | 作用 |
|---|---|---|
| `EVT_MOTION_CONFIRMED` | 规律移动持续成立 | 用户大概率在走动或携带手机移动 |
| `EVT_HAND_USE_CONFIRMED` | 非规律移动持续或频繁出现 | 手机被拿起或手持使用，当前上下文不稳定 |
| `EVT_STABLE_CONFIRMED` | 手机稳定持续成立 | 用户可能坐下、手机可能在桌面或口袋中静止 |
| `EVT_DESK_ACTIVE_CONFIRMED` | 稳定微震动持续或密集出现 | 高置信桌前活动 |
| `EVT_STILL_CONFIRMED` | 稳定但缺少微震动 | 手机静止，但人是否在桌前不确定 |
| `EVT_ACTIVITY_LOST` | 从桌面微震动转为静止或不确定 | 桌前活动证据消失 |
| `EVT_BREAK_CONFIRMED` | 有效移动持续成立 | 用户完成一次有效离席或活动 break |
| `EVT_ALERT_DUE` | 久坐积分达到提醒条件 | 进入提醒状态 |

事件聚合需要有滞回机制。进入某个事件和退出某个事件应使用不同条件，避免在临界信号附近频繁跳转。

## 6. 状态定义

第一版状态机建议使用以下状态。

| 状态 | 含义 | 久坐计时策略 |
|---|---|---|
| `S_UNKNOWN` | 初始或上下文不明 | 不累计，等待稳定事件 |
| `S_MOVING` | 明确移动或携带中 | 不累计；可用于确认 break |
| `S_STABLE_CANDIDATE` | 手机刚进入稳定状态 | 暂不强累计，等待桌面活动或持续静止证据 |
| `S_DESK_ACTIVE` | 高置信桌前活动 | 高权重累计久坐积分 |
| `S_STATIONARY_UNCERTAIN` | 手机稳定但缺少活动证据 | 暂停或低权重累计，取决于产品策略 |
| `S_HAND_USE_UNCERTAIN` | 手机被拿起或手持使用 | 暂停累计，等待重新稳定 |
| `S_ALERT_READY` | 已达到提醒条件，等待触发或合并提醒 | 不改变累计，只控制提醒节流 |
| `S_ALERTED` | 已提醒，等待有效 break | 维持提醒后状态，直到 break 确认 |

这里最重要的区分是：

- `S_DESK_ACTIVE`：用户很可能在电脑前工作。
- `S_STATIONARY_UNCERTAIN`：手机只是静止，不能强推断用户还在。

## 7. 状态转移

### 7.1 主状态转移表

| 当前状态 | 事件 | 下一个状态 | 说明 |
|---|---|---|---|
| `S_UNKNOWN` | `EVT_MOTION_CONFIRMED` | `S_MOVING` | 检测到明确运动 |
| `S_UNKNOWN` | `EVT_STABLE_CONFIRMED` | `S_STABLE_CANDIDATE` | 手机进入稳定状态 |
| `S_MOVING` | `EVT_STABLE_CONFIRMED` | `S_STABLE_CANDIDATE` | 运动结束，可能坐下或放下手机 |
| `S_MOVING` | `EVT_BREAK_CONFIRMED` | `S_MOVING` | 确认有效活动，重置久坐上下文 |
| `S_STABLE_CANDIDATE` | `EVT_DESK_ACTIVE_CONFIRMED` | `S_DESK_ACTIVE` | 进入高置信桌前活动 |
| `S_STABLE_CANDIDATE` | `EVT_STILL_CONFIRMED` | `S_STATIONARY_UNCERTAIN` | 手机稳定但缺少人的活动证据 |
| `S_STABLE_CANDIDATE` | `EVT_HAND_USE_CONFIRMED` | `S_HAND_USE_UNCERTAIN` | 手机被拿起或使用 |
| `S_DESK_ACTIVE` | `EVT_ACTIVITY_LOST` | `S_STATIONARY_UNCERTAIN` | 桌前活动证据消失，但不立刻判定离席 |
| `S_DESK_ACTIVE` | `EVT_HAND_USE_CONFIRMED` | `S_HAND_USE_UNCERTAIN` | 用户可能拿起手机 |
| `S_DESK_ACTIVE` | `EVT_MOTION_CONFIRMED` | `S_MOVING` | 可能离席，进入 break 判断 |
| `S_STATIONARY_UNCERTAIN` | `EVT_DESK_ACTIVE_CONFIRMED` | `S_DESK_ACTIVE` | 桌前活动恢复 |
| `S_STATIONARY_UNCERTAIN` | `EVT_HAND_USE_CONFIRMED` | `S_HAND_USE_UNCERTAIN` | 手机被拿起 |
| `S_STATIONARY_UNCERTAIN` | `EVT_MOTION_CONFIRMED` | `S_MOVING` | 用户或手机发生明显移动 |
| `S_HAND_USE_UNCERTAIN` | `EVT_STABLE_CONFIRMED` | `S_STABLE_CANDIDATE` | 手机重新稳定 |
| `S_HAND_USE_UNCERTAIN` | `EVT_MOTION_CONFIRMED` | `S_MOVING` | 进入明确移动 |
| 任意可累计状态 | `EVT_ALERT_DUE` | `S_ALERT_READY` | 久坐积分达到提醒条件 |
| `S_ALERT_READY` | 提醒已触发 | `S_ALERTED` | 已发出提醒 |
| `S_ALERTED` | `EVT_BREAK_CONFIRMED` | `S_MOVING` | 有效 break 后解除提醒并重置 |

### 7.2 推荐状态图

```mermaid
stateDiagram-v2
    [*] --> S_UNKNOWN

    S_UNKNOWN --> S_MOVING: EVT_MOTION_CONFIRMED
    S_UNKNOWN --> S_STABLE_CANDIDATE: EVT_STABLE_CONFIRMED

    S_MOVING --> S_STABLE_CANDIDATE: EVT_STABLE_CONFIRMED

    S_STABLE_CANDIDATE --> S_DESK_ACTIVE: EVT_DESK_ACTIVE_CONFIRMED
    S_STABLE_CANDIDATE --> S_STATIONARY_UNCERTAIN: EVT_STILL_CONFIRMED
    S_STABLE_CANDIDATE --> S_HAND_USE_UNCERTAIN: EVT_HAND_USE_CONFIRMED

    S_DESK_ACTIVE --> S_STATIONARY_UNCERTAIN: EVT_ACTIVITY_LOST
    S_DESK_ACTIVE --> S_HAND_USE_UNCERTAIN: EVT_HAND_USE_CONFIRMED
    S_DESK_ACTIVE --> S_MOVING: EVT_MOTION_CONFIRMED

    S_STATIONARY_UNCERTAIN --> S_DESK_ACTIVE: EVT_DESK_ACTIVE_CONFIRMED
    S_STATIONARY_UNCERTAIN --> S_HAND_USE_UNCERTAIN: EVT_HAND_USE_CONFIRMED
    S_STATIONARY_UNCERTAIN --> S_MOVING: EVT_MOTION_CONFIRMED

    S_HAND_USE_UNCERTAIN --> S_STABLE_CANDIDATE: EVT_STABLE_CONFIRMED
    S_HAND_USE_UNCERTAIN --> S_MOVING: EVT_MOTION_CONFIRMED

    S_DESK_ACTIVE --> S_ALERT_READY: EVT_ALERT_DUE
    S_STATIONARY_UNCERTAIN --> S_ALERT_READY: EVT_ALERT_DUE
    S_ALERT_READY --> S_ALERTED: alert emitted
    S_ALERTED --> S_MOVING: EVT_BREAK_CONFIRMED
```

## 8. 久坐积分策略

第一版不建议使用简单的连续计时器，而是维护一个 `sedentary_score`。

每次状态更新时，根据当前状态对 `sedentary_score` 做不同处理。

| 状态 | 积分行为 |
|---|---|
| `S_DESK_ACTIVE` | 以高置信方式累计 |
| `S_STATIONARY_UNCERTAIN` | 根据策略暂停累计或低权重累计 |
| `S_STABLE_CANDIDATE` | 可选择预累计，也可等待确认后再累计 |
| `S_HAND_USE_UNCERTAIN` | 通常暂停累计 |
| `S_MOVING` | 不累计；若形成有效 break，则重置 |
| `S_ALERTED` | 不重复增加提醒频率，等待 break |

可以将积分策略抽象为：

```text
sedentary_score += elapsed_time * accumulation_weight(current_state)
```

其中 `accumulation_weight` 不是固定写死值，而是由实验数据和产品取舍决定。

### 8.1 两种可选产品策略

#### 保守策略

`S_STATIONARY_UNCERTAIN` 不累计或极低权重累计。

优点：

- 手机放在桌上但人离开时，不容易误报。

缺点：

- 用户坐着看屏幕、不敲键盘、不碰桌面时，可能漏报。

#### 激进策略

`S_STATIONARY_UNCERTAIN` 低权重累计。

优点：

- 可以覆盖安静办公、阅读、视频会议等低动作场景。

缺点：

- 手机留在桌面、人离开时，可能继续积累久坐分数。

第一版可以同时记录两套分数：

- `active_sedentary_score`：只统计高置信桌前活动。
- `possible_sedentary_score`：包含低置信静止状态。

提醒时可以根据两者组合判断：

```text
if active_sedentary_score reaches alert condition:
    emit high-confidence alert
else if possible_sedentary_score reaches alert condition:
    emit soft alert
```

## 9. Break 判定

久坐提醒不应因为一次短暂拿起手机、桌面晃动、坐姿调整而重置。

第一版建议把 break 分成两类：

| 类型 | 含义 | 对久坐积分的影响 |
|---|---|---|
| `weak_break` | 短暂拿起、姿态变化、轻微移动 | 暂停累计，但不重置 |
| `effective_break` | 持续、明确的人体移动或走动 | 重置久坐积分，解除提醒 |

状态机中只有 `EVT_BREAK_CONFIRMED` 才能触发重置。`EVT_HAND_USE_CONFIRMED` 不应直接重置，因为用户可能只是坐着拿起手机。

## 10. 提醒策略

提醒逻辑应与状态识别解耦。

状态机只负责判断是否进入：

- `S_ALERT_READY`
- `S_ALERTED`

具体提醒由上层产品策略控制，例如：

- 第一次达到条件时轻提醒。
- 已提醒后进入冷却期，避免重复打扰。
- 如果用户没有形成有效 break，可以在更高等级条件下再次提醒。
- 一旦 `EVT_BREAK_CONFIRMED` 出现，解除提醒状态并重置积分。

提醒触发条件建议参数化：

```text
ALERT_CONDITION = f(
    active_sedentary_score,
    possible_sedentary_score,
    current_state,
    last_alert_time,
    break_status
)
```

## 11. 参数接口

具体数值由实验数据标定，第一版只定义参数接口。

| 参数 | 作用 |
|---|---|
| `SHORT_WINDOW_SIZE` | 短窗口特征提取长度 |
| `EVENT_AGG_WINDOW_SIZE` | 多窗口事件聚合长度 |
| `STABLE_CONFIRM_RULE` | 判断手机稳定的规则 |
| `MICRO_VIBRATION_RULE` | 判断桌面微震动的规则 |
| `PERIODIC_MOTION_RULE` | 判断走路或携带移动的规则 |
| `HAND_USE_RULE` | 判断手机被拿起或手持使用的规则 |
| `ACTIVITY_LOST_RULE` | 判断桌前活动证据消失的规则 |
| `BREAK_CONFIRM_RULE` | 判断有效 break 的规则 |
| `DESK_ACTIVE_ACCUMULATION_WEIGHT` | 高置信桌前活动累计权重 |
| `STATIONARY_ACCUMULATION_WEIGHT` | 静止不确定状态累计权重 |
| `HAND_USE_ACCUMULATION_WEIGHT` | 手持不确定状态累计权重 |
| `ALERT_SCORE_THRESHOLD` | 久坐提醒分数阈值 |
| `ALERT_COOLDOWN_RULE` | 提醒冷却与重复提醒规则 |

## 12. 第一版伪代码

```python
state = S_UNKNOWN
active_sedentary_score = 0
possible_sedentary_score = 0
alert_status = "none"

for imu_window in stream:
    features = extract_features(imu_window)
    observation = classify_observation(features)
    event = aggregate_event(observation)

    state = transition(state, event)

    active_sedentary_score = update_active_score(
        active_sedentary_score,
        state,
        event,
        elapsed_time,
    )

    possible_sedentary_score = update_possible_score(
        possible_sedentary_score,
        state,
        event,
        elapsed_time,
    )

    if is_effective_break(event):
        active_sedentary_score = 0
        possible_sedentary_score = 0
        alert_status = "none"

    if should_alert(
        state,
        active_sedentary_score,
        possible_sedentary_score,
        alert_status,
    ):
        emit_alert()
        state = S_ALERTED
        alert_status = "alerted"
```

## 13. 误判场景与状态机处理

| 场景 | 容易出现的问题 | 状态机处理 |
|---|---|---|
| 手机放桌上，人离开 | 静止被误判为久坐 | 进入 `S_STATIONARY_UNCERTAIN`，不高置信累计 |
| 用户坐着但不打字 | 桌面微震动缺失，可能漏判 | `S_STATIONARY_UNCERTAIN` 可低权重累计 |
| 用户坐着拿起手机 | 被误认为 break | 进入 `S_HAND_USE_UNCERTAIN`，暂停但不重置 |
| 用户短暂调整手机位置 | 状态频繁抖动 | 用事件聚合和滞回避免立刻转移 |
| 用户真正起身走动 | 需要解除提醒 | `EVT_BREAK_CONFIRMED` 触发重置 |
| 外部桌面震动 | 可能误判桌前活动 | `EVT_DESK_ACTIVE_CONFIRMED` 需依赖持续模式，而非单次震动 |

## 14. 第一版实现优先级

建议按以下顺序实现：

1. 实现短窗口观测标签：先区分 `moving`、`stable_micro_vibration`、`stable_still`、`hand_use`。
2. 实现事件聚合：把连续观测转换为稳定事件。
3. 实现状态机：只处理事件和状态转移。
4. 实现 `active_sedentary_score` 和 `possible_sedentary_score`。
5. 实现提醒与 break 重置。
6. 使用实验数据标定参数。
7. 对误判场景做回放测试，调整事件聚合和积分策略。

## 15. v1 设计原则

第一版规则模型应遵循以下原则：

1. 不把“手机静止”等同于“用户久坐”。
2. 把“桌面微震动”作为高置信桌前活动信号。
3. 把“走路或持续携带移动”作为有效 break 的核心证据。
4. 短暂拿起手机不重置久坐计时。
5. 用积分和置信度，而不是硬连续计时。
6. 阈值全部参数化，由实验数据驱动。
7. 状态机保持简单，先保证可解释和可调试，再考虑模型化。

