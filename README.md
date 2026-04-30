# 美食地图 (FoodMap)

北京美食打卡地图 App，用于在地图上标记和管理美食地点。

## 功能

- **地图标注** — 在高德地图上显示所有美食标记，点击查看详情
- **标记聚合** — 缩小地图时自动聚合邻近标记，避免重叠；点击聚合标记放大查看
- **自定义标记** — 圆形美食照片 + 彩色评价边框 + 指针定位 + 店名/评价文字
- **照片导入** — 从相册选择照片，自动提取 EXIF GPS 坐标
- **坐标转换** — WGS-84（GPS）→ GCJ-02（高德）自动转换
- **智能定位** — 根据照片 GPS 自动反向地理编码，填入北京区名和详细地址
- **五级评价** — 夯 > 顶级 > 人上人 > NPC > 拉完了
- **筛选系统** — 按北京16区、评价等级筛选
- **列表/地图切换** — 底部按钮一键切换两种视图
- **详情/编辑** — 查看美食详情、编辑信息、删除记录

## 技术栈

| 层级 | 技术 |
|------|------|
| 语言 | Kotlin |
| UI 框架 | Jetpack Compose + Material 3 |
| 架构 | MVVM (ViewModel + StateFlow) |
| 数据库 | Room (SQLite) |
| 地图 | 高德地图 3D SDK 10.0.600 |
| 地理编码 | 高德 REST API (Web Service Key) |
| 图片加载 | Coil (Compose) + ContentResolver (同步位图) |
| EXIF 解析 | AndroidX ExifInterface |
| 导航 | Navigation Compose |
| 异步 | Kotlin Coroutines + Flow |

## 项目结构

```
com.foodmap/
├── MainActivity.kt              # 入口，NavHost 路由定义
├── FoodMapApplication.kt        # Application 类
├── data/
│   ├── AppDatabase.kt           # Room 数据库配置
│   ├── entity/FoodEntry.kt      # 数据实体 + Rating/BeijingRegions 常量
│   └── repository/FoodRepository.kt  # 数据仓库层
├── ui/
│   ├── screen/
│   │   ├── MapScreen.kt         # 主页：地图视图 + 列表视图 + 底部栏 + FAB
│   │   ├── AddEditScreen.kt     # 添加/编辑美食（照片选择、GPS提取、表单）
│   │   └── DetailScreen.kt      # 美食详情页
│   ├── component/
│   │   ├── FilterSheet.kt       # 筛选底部弹窗（区域+评价）
│   │   └── RatingPicker.kt      # 评价选择器组件
│   ├── map/
│   │   ├── ClusterItem.kt       # 聚合项接口
│   │   ├── ClusterRenderer.kt   # 聚合渲染器接口
│   │   ├── ClusterManager.kt    # 网格聚类算法 + Marker 管理
│   │   ├── FoodClusterItem.kt   # 美食聚合项实现
│   │   └── FoodClusterRenderer.kt # 美食标记渲染（照片圆+指针+文字）
│   ├── viewmodel/
│   │   └── FoodViewModel.kt     # 核心 ViewModel（CRUD + 筛选 + GPS处理）
│   └── theme/
│       ├── Color.kt             # 颜色定义
│       └── Theme.kt             # Material 3 主题
└── util/
    ├── CoordinateUtil.kt        # WGS-84 → GCJ-02 坐标转换
    ├── ExifUtil.kt              # 照片 EXIF GPS 提取
    ├── GeocodeUtil.kt           # 高德 REST API 反向地理编码
    ├── ImageLoaderUtil.kt       # ContentResolver 同步位图加载
    └── LocationUtil.kt          # 定位工具
```

## 导航路由

| 路由 | 页面 | 参数 |
|------|------|------|
| `map` | 地图/列表主页 | — |
| `add` | 添加美食 | — |
| `detail/{entryId}` | 美食详情 | entryId: Long |
| `edit/{entryId}` | 编辑美食 | entryId: Long |

## 数据模型

```kotlin
FoodEntry(
    id: Long,           // 自增主键
    name: String,       // 店名
    photoPath: String,  // 照片 URI
    latitude: Double,   // 纬度 (GCJ-02)
    longitude: Double,  // 经度 (GCJ-02)
    rating: String,     // "夯" / "顶级" / "人上人" / "NPC" / "拉完了"
    region: String,     // 北京区名
    address: String,    // 详细地址
    note: String,       // 备注
    createdAt: Long     // 创建时间戳
)
```

## 关键实现

### 标记聚合 (Grid-based Clustering)

AMap SDK 不包含聚合库，采用自研网格聚类算法：

- 根据缩放级别计算网格单元大小（像素）
- 将屏幕划分为网格，同一格内的标记聚合为一个簇
- 聚合标记：橙色圆形 + 白色数字
- 单个标记：圆形食物照片 + 评价色边框 + 指针 + 店名/评价
- 相机移动/缩放变化时自动重新计算

### 照片 GPS 自动定位流程

```
选择照片 → ExifUtil 提取 GPS (WGS-84)
    → CoordinateUtil 转换为 GCJ-02
    → GeocodeUtil 反向地理编码 (高德 REST API)
    → 自动填入区名 + 详细地址
```

### 坐标系转换

GPS 原始坐标为 WGS-84，高德地图使用 GCJ-02（国测局坐标系）。`CoordinateUtil` 实现标准的偏移算法进行转换。

## 依赖版本

```
compileSdk = 34, minSdk = 26, targetSdk = 34
Kotlin 1.8.22, Compose BOM 2023.10.01, Compose Compiler 1.4.8
Room 2.5.2, Navigation 2.7.5, Coil 2.4.0
高德 3D Map 10.0.600, 高德 Search 9.7.0
```
