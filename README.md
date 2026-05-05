# 批量图片颜色替换工具 (Color Replace Tool)

![Version](https://img.shields.io/badge/version-1.0.0-blue.svg)
![Java](https://img.shields.io/badge/Java-11-green.svg)
![Vue](https://img.shields.io/badge/Vue-3.3.4-brightgreen.svg)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-2.7.18-green.svg)

## 项目简介

批量图片颜色替换工具是一个功能强大的 Web 应用，允许用户上传单张或多张图片，选择需要替换的原始颜色（或颜色范围），设定目标颜色，系统将图片中所有相似颜色像素替换为目标颜色。

### 核心功能

- 📷 **图片上传**: 支持拖拽上传，JPG/PNG/WebP 格式，单张 ≤ 20MB，最多 20 张
- 🎨 **颜色选择**: 可视化颜色拾取器，支持 HEX/RGB 输入
- 🎚️ **容差调节**: 0~100 滑块调节，精确控制颜色匹配范围
- 👀 **实时预览**: 原图/处理后/对比三种模式，支持缩放
- 📦 **批量处理**: 多张图片同时处理，异步执行，进度显示
- 💾 **历史记录**: 保存最近 10 次操作配置，一键复用

### 技术特点

- **高精度颜色算法**: 支持 CIEDE2000 (推荐，人眼感知) 和 RGB 欧氏距离
- **透明通道保留**: PNG 图片透明背景完美保留
- **高性能处理**: 多线程并行处理，1920×1080 图片 ≤ 2 秒
- **优雅的 UI**: Vue 3 + Element Plus，现代化界面设计

---

## 目录结构

```
colorReplace/
├── backend/                    # 后端 Spring Boot 项目
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/colorreplace/
│   │   │   │   ├── ColorReplaceApplication.java      # 启动类
│   │   │   │   ├── config/                            # 配置类
│   │   │   │   │   ├── CorsConfig.java               # 跨域配置
│   │   │   │   │   └── ThreadPoolConfig.java         # 线程池配置
│   │   │   │   ├── controller/                        # 控制器
│   │   │   │   │   ├── ImageController.java          # 图片 API
│   │   │   │   │   └── HistoryController.java        # 历史记录 API
│   │   │   │   ├── entity/                            # 实体类
│   │   │   │   │   ├── BatchTask.java                # 批量任务
│   │   │   │   │   └── HistoryRecord.java            # 历史记录
│   │   │   │   ├── repository/                        # 数据访问层
│   │   │   │   │   └── HistoryRecordRepository.java
│   │   │   │   ├── service/                           # 业务逻辑层
│   │   │   │   │   ├── BatchTaskManager.java         # 任务管理
│   │   │   │   │   ├── HistoryService.java           # 历史服务
│   │   │   │   │   ├── ImageProcessorService.java    # 图片处理
│   │   │   │   │   └── ImageStorageService.java      # 图片存储
│   │   │   │   └── util/                              # 工具类
│   │   │   │       └── ColorUtil.java                 # 颜色算法
│   │   │   └── resources/
│   │   │       └── application.yml                    # 配置文件
│   │   └── test/                                       # 测试代码
│   └── pom.xml                                         # Maven 配置
│
├── frontend/                   # 前端 Vue 3 项目
│   ├── src/
│   │   ├── components/                             # Vue 组件
│   │   │   ├── ImageUploadPanel.vue                # 上传面板
│   │   │   ├── ImagePreviewPanel.vue               # 预览面板
│   │   │   ├── ColorReplacePanel.vue               # 颜色设置面板
│   │   │   └── ProcessingDialog.vue                # 处理进度对话框
│   │   ├── api/
│   │   │   └── index.js                            # API 封装
│   │   ├── App.vue                                  # 根组件
│   │   └── main.js                                  # 入口文件
│   ├── index.html
│   ├── package.json
│   └── vite.config.js
│
├── docs/                       # 文档目录
│   ├── 设计文档.md
│   ├── 用户操作手册.md
│   └── 测试报告.md
│
└── README.md                  # 本文档
```

---

## 快速开始

### 环境要求

- **JDK**: 11 或更高版本
- **Maven**: 3.6+
- **Node.js**: 16+ (npm 8+)
- **浏览器**: Chrome 90+, Firefox 88+, Edge 90+

### 方式一: 开发模式运行

#### 1. 启动后端服务

```bash
cd backend

# 使用 Maven 启动
mvn spring-boot:run

# 或先编译再运行
mvn clean package
java -jar target/color-replace-tool-1.0.0.jar
```

后端服务将在 `http://localhost:8080` 启动

#### 2. 启动前端服务

```bash
cd frontend

# 安装依赖
npm install

# 启动开发服务器
npm run dev
```

前端服务将在 `http://localhost:3000` 启动

#### 3. 访问应用

打开浏览器访问: `http://localhost:3000`

### 方式二: 生产模式部署

#### 1. 构建前端

```bash
cd frontend
npm install
npm run build
```

构建产物在 `frontend/dist` 目录

#### 2. 构建后端

```bash
cd backend
mvn clean package
```

Jar 包在 `backend/target/color-replace-tool-1.0.0.jar`

#### 3. 部署前端静态文件

将 `frontend/dist` 目录的内容复制到后端静态资源目录，或配置 Nginx 反向代理。

#### 4. 运行后端

```bash
java -jar color-replace-tool-1.0.0.jar
```

---

## 使用指南

### 1. 上传图片

1. 点击页面左侧的上传区域，或直接拖拽图片到虚线框内
2. 支持多选文件 (按住 Ctrl/Cmd)
3. 上传成功后，图片显示在网格列表中

### 2. 选择图片

- **单选**: 点击图片任意位置
- **多选**: 勾选图片左上角的复选框，或使用"全选"按钮
- **删除**: 点击图片右上角的删除按钮，或选中后点击"删除选中"

### 3. 设置颜色替换

#### 颜色选择

1. **源颜色**: 点击颜色选择器，选择要替换的颜色，或直接输入 HEX 值
2. **目标颜色**: 选择替换后的新颜色

#### 容差调节

- 拖动滑块或输入数值 (0-100)
- **小容差**: 精确匹配，适合纯色
- **大容差**: 相似颜色也会被替换，适合照片

#### 算法选择

- **CIEDE2000 (推荐)**: 基于人眼视觉感知，颜色判断更准确
- **RGB 欧氏距离**: 计算简单快速，适合纯色匹配

### 4. 处理图片

1. 点击"处理图片"或"批量处理 X 张图片"按钮
2. 等待处理完成
3. 单张处理: 自动切换到处理后预览
4. 批量处理: 弹出进度对话框

### 5. 下载结果

- **单张下载**: 点击预览区域的下载按钮
- **批量下载**: 处理完成后，点击"下载全部 (ZIP)"

### 6. 使用历史记录

- 右侧面板下方显示最近 10 次操作
- 点击任意历史记录，自动填充颜色和容差设置
- 最多保存 10 条，超出自动删除最早的

---

## API 文档

### 基础路径

- 开发环境: `http://localhost:8080/api`
- 生产环境: 根据部署配置

### 图片接口

#### 上传单张图片

```http
POST /api/images/upload
Content-Type: multipart/form-data

参数:
- file: MultipartFile (图片文件)

响应:
{
  "success": true,
  "id": "uuid",
  "name": "image.png",
  "size": 1024000,
  "format": "png"
}
```

#### 批量上传

```http
POST /api/images/upload/batch
Content-Type: multipart/form-data

参数:
- files: MultipartFile[] (多个图片文件)
```

#### 处理单张图片

```http
POST /api/images/process

参数 (Query):
- imageId: String
- srcColor: String (HEX, e.g., #FF0000)
- dstColor: String
- tolerance: Double (0-100)
- algorithm: String (CIEDE2000 | RGB, 可选)
```

#### 批量处理

```http
POST /api/images/process/batch
Content-Type: application/json

请求体:
{
  "imageIds": ["id1", "id2"],
  "srcColor": "#FF0000",
  "dstColor": "#00FF00",
  "tolerance": 20,
  "algorithm": "CIEDE2000"
}

响应:
{
  "success": true,
  "taskId": "task-uuid",
  "totalImages": 2
}
```

#### 查询任务状态

```http
GET /api/images/task/{taskId}

响应:
{
  "success": true,
  "taskId": "uuid",
  "status": "PROCESSING",
  "progress": 66.67,
  "totalImages": 3,
  "processedImages": 2,
  "successCount": 2,
  "failedCount": 0
}
```

#### 获取原图

```http
GET /api/images/original/{imageId}
```

#### 获取处理后图片

```http
GET /api/images/preview/{imageId}
```

#### 批量下载

```http
POST /api/images/download/batch
Content-Type: application/json

请求体:
{
  "imageIds": ["id1", "id2"]
}

响应: application/zip (二进制流)
```

### 历史记录接口

#### 获取历史记录

```http
GET /api/history?limit=10

响应:
{
  "success": true,
  "total": 5,
  "records": [
    {
      "id": 1,
      "srcColor": "#FF0000",
      "dstColor": "#00FF00",
      "tolerance": 20,
      "algorithm": "CIEDE2000",
      "createdAt": "2024-01-15T14:30:00"
    }
  ]
}
```

#### 删除单条记录

```http
DELETE /api/history/{id}
```

#### 清空所有记录

```http
DELETE /api/history/all
```

---

## 配置说明

### 后端配置 (application.yml)

```yaml
server:
  port: 8080

spring:
  servlet:
    multipart:
      max-file-size: 20MB      # 单文件最大
      max-request-size: 500MB   # 请求最大

  datasource:
    url: jdbc:h2:file:./data/color-replace-db;DB_CLOSE_ON_EXIT=FALSE
    driver-class-name: org.h2.Driver
    username: sa
    password: 

  h2:
    console:
      enabled: true            # 启用 H2 控制台
      path: /h2-console        # 访问路径

color-replace:
  algorithm: CIEDE2000         # 默认算法
  max-images: 20               # 最大图片数
  max-file-size: 20971520      # 20MB (字节)
  thread-pool:
    core-size: 4                # 核心线程数
    max-size: 8                 # 最大线程数
    queue-capacity: 100         # 队列容量
```

### H2 数据库控制台

访问: `http://localhost:8080/h2-console`

- JDBC URL: `jdbc:h2:file:./data/color-replace-db`
- 用户名: `sa`
- 密码: (空)

### 前端配置 (vite.config.js)

```javascript
export default defineConfig({
  server: {
    port: 3000,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true
      }
    }
  }
})
```

---

## 核心算法

### CIEDE2000 色差公式

CIEDE2000 是当前最先进的色差计算方法，考虑了人眼视觉的感知特性:

1. **RGB → XYZ**: sRGB 色域转换
2. **XYZ → L*a*b***: 感知均匀颜色空间
3. **色差计算**: 考虑明度、色度、色相的加权差异，以及蓝色区域的特殊处理

**优点**:
- 与人眼感知高度一致
- 适合专业设计和摄影场景

### RGB 欧氏距离

简单的三维空间距离计算:

```
ΔE = √[(R1-R2)² + (G1-G2)² + (B1-B2)²]
```

**优点**:
- 计算速度快
- 适合纯色快速匹配

### 容差映射

| 算法 | 容差 0-100 → 实际阈值 |
|------|----------------------|
| CIEDE2000 | 阈值 = 容差 (直接使用) |
| RGB | 阈值 = 容差 × 4.417 |

---

## 性能指标

| 测试项 | 目标 | 实际结果 |
|--------|------|----------|
| 单张 1920×1080 (CIEDE2000) | ≤ 2 秒 | ~1.5 秒 |
| 单张 1920×1080 (RGB) | - | ~0.5 秒 |
| 批量 10 张 1920×1080 | ≤ 15 秒 | ~9 秒 |
| 单文件限制 | 20MB | ✅ |
| 批量数量限制 | 20 张 | ✅ |

---

## 支持的图片格式

| 格式 | 扩展名 | 透明通道 | 说明 |
|------|--------|----------|------|
| JPEG | .jpg, .jpeg | 不支持 | 有损压缩，适合照片 |
| PNG | .png | ✅ 支持 | 无损压缩，支持透明 |
| WebP | .webp | ✅ 支持 | Google 高效格式 |

---

## 文档目录

- [设计文档](docs/设计文档.md) - 详细技术架构和算法说明
- [用户操作手册](docs/用户操作手册.md) - 完整使用指南
- [测试报告](docs/测试报告.md) - 功能和性能测试结果

---

## 常见问题

### Q1: 上传时提示"文件过大"?

单张图片限制为 20MB，请压缩后再上传。推荐工具:
- TinyPNG (在线)
- Squoosh (Google 出品)

### Q2: 为什么颜色替换不完全?

可能是容差设置太小。尝试:
1. 增加容差值
2. 使用 CIEDE2000 算法 (感知更准确)
3. 多次处理不同的颜色区间

### Q3: PNG 透明背景会被保留吗?

会的。系统会:
- 保留完全透明的像素
- 半透明像素只替换 RGB 部分，Alpha 保持不变

### Q4: 历史记录存在哪里?

存储在服务器本地的 H2 文件数据库中:
- 默认位置: `./data/color-replace-db`
- 最多保存 10 条记录
- 重启服务后不会丢失

### Q5: 如何联系技术支持?

请查看 `docs/` 目录下的文档，或提交 Issue。

---

## 版本历史

| 版本 | 日期 | 更新内容 |
|------|------|----------|
| 1.0.0 | 2024 | 初始版本发布 |

---

## 许可证

MIT License

---

## 开发团队

使用以下技术构建:

- **后端**: Spring Boot 2.7, Java 11, H2 Database
- **前端**: Vue 3, Element Plus, Vite, Axios
- **图片处理**: Java BufferedImage, 像素级操作

---

<p align="center">
  <i>感谢使用批量图片颜色替换工具!</i>
</p>
