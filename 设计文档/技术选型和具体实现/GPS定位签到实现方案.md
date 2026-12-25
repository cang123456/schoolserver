# GPS 定位签到实现方案

- **目标**：在现有「人脸识别打卡」基础上补齐 GPS 定位校验，做到「人在校区围栏内 + 人脸是本人」双重核验，打卡记录留存真实坐标。
- **现状盘点**（已读代码）：
  - `t_attendance_rule` 已有 `address`（地点描述）、`radius`（定位半径，米）字段，但**没有中心点经纬度**，目前是纯展示字段；
  - `CheckDTO` 只接收 `location` 字符串，前端上报的是文字地点，后端没有真实距离计算；
  - `t_attendance` 只存 `location` 字符串，没有打卡坐标；
  - 前端目前没有任何 `uni.getLocation` / `navigator.geolocation` 调用。
- **版本**：v1.0 · 2026-12-25 · 方案定稿，待实施

---

## 1. 总体链路

```text
H5 前端（打卡页/一键打卡）
  ├─ 1. 调浏览器定位：navigator.geolocation.getCurrentPosition()
  │      └─ 拿到 { latitude, longitude, accuracy }
  ├─ 2. 调用 POST /attendance/check，上报 checkType + lat + lng + imageUrl + livenessFrames
  ▼
Spring Boot AttendanceService.check()
  ├─ 3. 人脸核验（现有 FaceService.verifyForCheck）
  ├─ 4. 定位校验（新增）：Haversine 计算用户坐标 ↔ 规则中心点坐标
  │      └─ 距离 ≤ radius → 通过；超出 → 按 location.mode 决定拒绝或降级
  └─ 5. 写 t_attendance：status / lat / lng / location 文字 / device / photo
```

与现有开关风格保持一致：通过 `campus.location.enabled` 控制，默认关闭时行为与改造前完全一致。

---

## 2. 数据库改动（DDL 草案，实施时执行）

```sql
-- 考勤规则表：增加校区中心点坐标
ALTER TABLE t_attendance_rule
  ADD COLUMN longitude DECIMAL(10,6) NULL COMMENT '考勤中心经度' AFTER radius,
  ADD COLUMN latitude  DECIMAL(10,6) NULL COMMENT '考勤中心纬度' AFTER longitude,
  ADD COLUMN location_mode VARCHAR(16) NOT NULL DEFAULT 'loose'
    COMMENT '定位模式：strict 超半径拒绝 / loose 超半径仅提示';

-- 考勤记录表：留存打卡坐标
ALTER TABLE t_attendance
  ADD COLUMN latitude  DECIMAL(10,6) NULL COMMENT '打卡纬度' AFTER location,
  ADD COLUMN longitude DECIMAL(10,6) NULL COMMENT '打卡经度' AFTER latitude,
  ADD COLUMN geo_distance_m INT NULL COMMENT '距考勤中心点距离(米)' AFTER longitude;
```

> 注意：执行 DDL 前需用户明确授权；现有演示基线数据（400 条考勤记录）不回填坐标，新增记录才写入。

---

## 3. 后端改动

### 3.1 CheckDTO 扩展

```java
public record CheckDTO(String checkType, String location, String imageUrl,
                       List<String> livenessFrames,
                       Double lat, Double lng, Float accuracy) {
}
```

- `lat / lng`：前端 GPS 坐标，未开启定位开关或定位失败时可为空；
- `accuracy`：浏览器返回的定位精度（米），精度过差（>100m）时后端可直接判为低质量。

### 3.2 配置项（application.yml）

```yaml
campus:
  location:
    enabled: ${CAMPUS_LOCATION_ENABLED:false}        # 总开关，默认 false
    default-radius: 200                              # 规则未配 radius 时的兜底半径
    max-accuracy-m: 150                              # 超过此精度视为定位质量差
```

### 3.3 AttendanceService.check() 定位校验

在现有「人脸核验」之后、写库之前插入一段：

```java
// 伪代码：定位校验
if (locationEnabled && rule != null && rule.getLatitude() != null) {
    if (dto.lat() == null || dto.lng() == null) {
        // 模式为 strict 时：拿不到坐标直接拒绝；loose 时仅记录
        if ("strict".equals(rule.getLocationMode())) {
            throw new BizException(400, "无法获取定位，请开启定位后重试");
        }
    } else {
        double distanceM = GeoUtils.haversineMeters(
            rule.getLatitude(), rule.getLongitude(), dto.lat(), dto.lng());
        int radius = rule.getRadius() != null ? rule.getRadius() : defaultRadius;
        if (distanceM > radius && "strict".equals(rule.getLocationMode())) {
            throw new BizException(400,
                String.format("当前位置距考勤点 %.0f 米，超出 %d 米围栏", distanceM, radius));
        }
        // 写库
        record.setLatitude(dto.lat());
        record.setLongitude(dto.lng());
        record.setGeoDistanceM((int) Math.round(distanceM));
    }
}
```

### 3.4 GeoUtils（新建工具类）

```java
public final class GeoUtils {
    private static final double EARTH_R = 6371000.0; // 米

    public static double haversineMeters(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                 + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                 * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return EARTH_R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
```

零新增依赖（纯 JDK），符合「server 零新增 Maven 依赖」约束。

### 3.5 管理端：考勤规则编辑

- `t_attendance_rule` 的管理端表单增加：**中心点经度 / 中心点纬度 / 定位模式** 三个字段；
- 可选体验增强：管理端加一个「地图选点」小组件（接高德/腾讯地图 JS SDK），但 v1 先用手填坐标，后续再升级；
- 提供「龙子湖校区」参考坐标：约 `lat=34.722, lng=113.836`（示例值，实施时实地校准）。

---

## 4. 前端改动

### 4.1 新增定位工具 `front/src/api/geo.js`

```js
/**
 * 获取当前 GPS 坐标；失败抛错
 * 返回 { lat, lng, accuracy }
 */
export async function getCurrentPosition(timeoutMs = 8000) {
  // 优先使用浏览器原生（H5）
  if (typeof navigator !== 'undefined' && navigator.geolocation) {
    return new Promise((resolve, reject) => {
      navigator.geolocation.getCurrentPosition(
        (pos) => resolve({
          lat: pos.coords.latitude,
          lng: pos.coords.longitude,
          accuracy: pos.coords.accuracy
        }),
        (err) => reject(new Error(mapError(err))),
        { enableHighAccuracy: true, timeout: timeoutMs, maximumAge: 0 }
      )
    })
  }
  // 兼容 App（uni-app 打包时）
  // #ifdef APP-PLUS
  return new Promise((resolve, reject) => {
    uni.getLocation({
      type: 'gcj02',
      success: (r) => resolve({ lat: r.latitude, lng: r.longitude, accuracy: r.accuracy }),
      fail: (e) => reject(new Error(e.errMsg || '定位失败'))
    })
  })
  // #endif
  throw new Error('当前环境不支持定位')
}

function mapError(err) {
  if (err.code === err.PERMISSION_DENIED) return '定位权限被拒绝，请在浏览器设置中允许定位'
  if (err.code === err.POSITION_UNAVAILABLE) return '暂时无法获取位置，请重试'
  if (err.code === err.TIMEOUT) return '定位超时，请走到开阔处重试'
  return '定位失败，请检查定位设置'
}
```

### 4.2 打卡提交时携带坐标

修改 `front/src/api/adapt.js` 的 `checkIn()`：

```js
// 在调用 POST /attendance/check 前
let geo = null
try {
  geo = await getCurrentPosition()
} catch (e) {
  // 后端 loose 模式下不阻断；strict 模式由后端返回 400 后前端弹出原因
}
return post('/attendance/check', {
  checkType: today.signedIn && !today.signedOut ? 'OUT' : 'IN',
  location: geo ? `距考勤中心 ${...} 米` : undefined,
  imageUrl, livenessFrames,
  lat: geo?.lat, lng: geo?.lng, accuracy: geo?.accuracy
})
```

### 4.3 人脸页 / 一键打卡页 UI 调整

- 进入打卡页时**预取一次定位**，顶部显示「已定位 · 距考勤点 120 米」或「未定位」；
- 定位精度差（>150m）时显示黄色提示「当前定位精度较差，建议走到窗边」；
- 严格模式下后端返回 400「超出围栏」，前端 toast 提示并显示用户当前位置与考勤点距离。

---

## 5. 关键安全/精度问题（必须讲清楚）

### 5.1 GPS 坐标的安全局限性GCJ

| 风险 | 说明 | 应对 |
|---|---|---|
| **坐标伪造** | 用户可用虚拟定位 App / 开发者工具改 GPS 坐标 | v1 接受该限制；演示阶段靠人脸兜底；后续可加「设备指纹 + IP 归属地异常告警」 |
| **坐标漂移** | 城市峡谷、室内 GPS 漂移可达 50–200m | 默认半径 200m；`accuracy` 字段过滤精度差的样本；严格模式精度 >150m 直接拒绝 |
| **坐标系不一致** | 浏览器返回 WGS-84（GPS 原始坐标），国内地图是 GCJ-02（火星坐标） | v1 统一用 **WGS-84**；后续若接高德/腾讯地图展示，需做 WGS-84 ↔ -02 转换 |
| **HTTPS 强制** | `navigator.geolocation` 只在 HTTPS 或 localhost 下可用 | 与「人脸摄像头」同一限制；走 `http://117.72.112.211:18080` 时定位同样不可用，需走 Nginx + 自签 HTTPS（18443）或正式域名 |

### 5.2 严格 vs 宽松两种模式

| 模式 | 行为 | 适用场景 |
|---|---|---|
| `strict` | 拿不到坐标、精度差、超出围栏 → 一律拒绝 | 正式考勤、考试签到 |
| `loose` | 拿不到坐标、超围栏仅记录不阻断，记录里标 `geo_distance_m` 供管理端查看 | 演示、过渡期、室内信号差 |

v1 默认 `loose`，上线观察一周后再切 `strict`。

---

## 6. 接口契约

| 端 | 接口 | 变更 |
|---|---|---|
| POST | `/attendance/check` | 入参新增 `lat / lng / accuracy`；返回新增 `geoDistance / radius / geoMessage`（开启时） |
| GET | `/attendance/checkin-options` | 返回新增 `geoEnabled / defaultRadius / requiredAccuracy` |
| GET | `/attendance/today` | 返回新增 `geoDistance / radius / insideFence` |
| GET | `/admin/attendance/rules/{id}` | 返回新增 `longitude / latitude / locationMode` |
| PUT | `/admin/attendance/rules/{id}` | 入参新增同字段 |

未开启 `campus.location.enabled` 时，所有新增字段在响应中**不出现**，与现有前端契约逐字兼容。

---

## 7. 与现有功能的关系

| 功能 | 关系 |
|---|---|
| 人脸识别打卡 | **并存**：先验人脸，再验位置；任一失败按对应模式处理 |
| WiFi 名称（`wifiName`） | 现有字段仅展示，不做真实 SSID 校验；v1 不接入 |
| 一键打卡 | 与「一键打卡」合并：一键打卡 = 自动定位 + 自动人脸（若开启） |
| 人脸远程演示（frp HTTP） | 定位与人脸同样受 HTTPS 限制，走自签 HTTPS 18443 后两者都可用 |

---

## 8. 实施步骤（建议拆 4 个 PR）

1. **P1 · 数据库 + 后端骨架**：DDL、`GeoUtils`、`CheckDTO` 扩展、`AttendanceService.check` 接入，默认 `enabled=false`，行为不变。
2. **P2 · 后端规则配置**：管理端考勤规则表单加经纬度/模式字段，`/admin/attendance/rules` 接口契约扩展。
3. **P3 · 前端定位采集**：`geo.js` 新增、`checkIn` 携带坐标、打卡页 UI 显示当前定位与距离。
4. **P4 · 联调与 HTTPS 验证**：本地 5173 自测 → 切 `enabled=true, mode=loose` → 浏览器公网 HTTPS（18443）回归 → 最后切 `strict` 观察一周。

---

## 9. 待用户确认事项

1. 龙子湖校区考勤中心点的经纬度实测值（我可以先按公开地图近似填，但建议实地用手机 GPS 采一个）。
2. 默认围栏半径是否取 200 米？还是想更小（如 100 米，要求在教学楼内）？
3. 是否接受 v1 默认 `loose` 模式先跑数据，再切 `strict`？
4. 是否需要把「用户当前坐标 vs 考勤中心点」在管理端地图上可视化（需要接第三方地图 JS SDK，会增加前端复杂度）？
5. 是否同意执行第 2 节的 DDL（需明确授权）？
