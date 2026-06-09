# OFD 转 PDF 在线工具

基于 Spring Boot + OFDRW 的 OFD 转 PDF 在线转换工具，支持网页拖拽上传 OFD 文件，一键转换为 PDF 下载。

## 技术方案

| 组件 | 说明 |
|------|------|
| Spring Boot 2.7.18 | Web 框架 |
| OFDRW 2.3.7 (ofdrw-full) | OFD 转 PDF 核心库，开源免费，无水印无广告 |
| iText 7 (OFDRW 内置) | PDF 生成引擎 |
| Docker | 容器化部署，预装中文字体 |

## 项目结构

```
ofd2pdf/
├── pom.xml                                          # Maven 依赖配置
├── Dockerfile                                       # Docker 多阶段构建
├── render.yaml                                      # Render 部署配置
├── docker-compose.yml                               # Docker Compose 编排
├── nginx.conf                                       # Nginx 反向代理配置
├── deploy.sh                                        # 本地 Docker 部署脚本
├── src/main/java/com/ofd2pdf/
│   ├── Ofd2PdfApplication.java                      # Spring Boot 启动类
│   ├── config/
│   │   ├── AppConfig.java                           # Spring 配置类
│   │   └── FontConfig.java                          # 字体映射配置（自适应环境）
│   └── controller/
│       └── OfdConvertController.java                # OFD 转换 REST 接口
├── src/main/resources/
│   ├── application.properties                       # 应用配置
│   ├── fonts/                                       # 字体目录（需自行准备，已gitignore）
│   └── static/
│       └── index.html                               # 前端拖拽上传页面
```

## 快速开始（本地开发）

### 环境要求

- JDK 11+
- Maven 3.6+
- Python 3 + fonttools（用于从 macOS 系统 TTC 字体提取 TTF）

### 准备字体文件

字体文件未包含在仓库中，需自行准备。在 `src/main/resources/fonts/` 目录下放置以下 TTF 字体文件：

| 文件名 | 来源 | 说明 |
|--------|------|------|
| SimSun.ttf | 从 macOS `/System/Library/Fonts/Supplemental/Songti.ttc` 提取 | 宋体，核心字体 |
| STSong.ttf | 从 macOS `/System/Library/Fonts/Supplemental/Songti.ttc` 提取 | 华文宋体 |

提取方法（需安装 fonttools：`pip3 install fonttools`）：

```python
from fontTools.ttLib import TTCollection

ttc = TTCollection('/System/Library/Fonts/Supplemental/Songti.ttc')
for i, font in enumerate(ttc.fonts):
    name = ''
    for record in font['name'].names:
        if record.nameID == 1:
            try:
                name = record.toUnicode()
                break
            except:
                pass
    if '宋体-简' in name and '常规体' in name:
        font.save('SimSun.ttf')
    elif '华文宋体' in name:
        font.save('STSong.ttf')
```

将提取的 `SimSun.ttf` 和 `STSong.ttf` 放入 `src/main/resources/fonts/` 目录。

> 也可直接使用 Windows 字体：将 `simsun.ttc` 放入字体目录，并修改 `FontConfig.java` 中的映射路径。

### 构建与运行

```bash
# 构建
cd ofd2pdf
mvn clean package -DskipTests

# 运行（默认端口 8080）
java -jar target/ofd2pdf-1.0.0.jar

# 指定端口和字体目录
java -jar target/ofd2pdf-1.0.0.jar --server.port=8088 --ofd.fonts.dir=/path/to/fonts
```

### 使用方式

1. 浏览器打开 `http://localhost:8080`
2. 拖入或选择 `.ofd` 文件
3. 点击"开始转换"，自动下载 PDF

### API 接口

```
POST /api/convert
Content-Type: multipart/form-data
参数: file - OFD 文件
返回: PDF 文件流

GET /api/health
返回: "OK"（健康检查）
```

## 部署到 Render（免费）

### 前置条件

- GitHub 账号
- 将代码推送到 GitHub 仓库

### 部署步骤

1. **登录 Render**：访问 [render.com](https://render.com)，用 GitHub 账号登录

2. **创建 Web Service**：
   - 点击 "New" → "Web Service"
   - 连接你的 GitHub 仓库
   - Render 会自动识别 `render.yaml` 配置

3. **确认配置**：
   - Runtime: Docker
   - Plan: Free
   - Region: Oregon（或新加坡）

4. **部署**：点击 "Create Web Service"，Render 自动构建并部署

5. **访问**：部署完成后，访问 `https://xxx.onrender.com`

### 冷启动处理

Render 免费版 15 分钟无请求会休眠，冷启动需 30-60 秒。解决方案：

1. 注册 [UptimeRobot](https://uptimerobot.com)（免费）
2. 添加 HTTP 监控，URL 填 `https://xxx.onrender.com/api/health`
3. 监控间隔设为 5 分钟
4. 这样服务会保持活跃，避免冷启动

### render.yaml 说明

```yaml
services:
  - type: web
    name: ofd2pdf
    runtime: docker
    plan: free
    region: oregon
    branch: main
    healthCheckPath: /api/health
```

## Docker 部署（自有服务器）

### 使用 Docker Compose

```bash
# 启动（包含 Nginx 反向代理）
docker compose up -d

# 仅启动应用
docker compose up -d ofd2pdf
```

### 手动 Docker 部署

```bash
# 构建镜像
docker build -t ofd2pdf .

# 运行容器
docker run -d \
  --name ofd2pdf \
  -p 8080:8080 \
  --memory=768m \
  --restart unless-stopped \
  ofd2pdf
```

### 一键部署脚本

```bash
./deploy.sh
```

## 字体配置说明

### 多环境自适应

FontConfig 会自动检测字体目录中的文件，适配不同环境：

| 环境 | SimHei.ttf | SimSun.ttf | STSong.ttf | 黑体映射 |
|------|-----------|-----------|-----------|---------|
| macOS 本地 | 不存在（兼容性问题） | 存在 | 存在 | 用宋体替代 |
| Docker/Linux | 不生成 | 存在（AR PL UMing） | 存在（AR PL UMing） | 用宋体/明体替代 |

### Docker 中的字体处理

Dockerfile 使用三阶段构建：
1. **Maven 构建**：编译 Java 项目
2. **字体提取**：安装 `fonts-arphic-uming`，用 fonttools 从 TTC 提取 TTF
3. **运行时**：仅包含 JRE + 提取的字体文件，镜像精简

### 字体映射关系

| OFD 字体名 | macOS 映射 | Docker 映射 |
|------------|-----------|------------|
| 黑体 / SimHei | SimSun.ttf | SimSun.ttf（AR PL UMing） |
| 宋体 / SimSun | SimSun.ttf | SimSun.ttf（AR PL UMing） |
| 楷体 / KaiTi | SimSun.ttf | SimSun.ttf |
| 仿宋 / FangSong | SimSun.ttf | SimSun.ttf |
| 小标宋体 / STSong | STSong.ttf | STSong.ttf（AR PL UMing） |

## 安全特性

- 请求限流：60 次/分钟
- 文件大小限制：50MB
- 文件类型校验：仅接受 .ofd 文件
- 临时文件自动清理
- Docker 以非 root 用户运行
- 健康检查接口：`/api/health`

## 测试记录

### 测试用例

| 测试项 | 输入 | 预期结果 | 实际结果 |
|--------|------|---------|---------|
| 基本转换 | 航空运输电子客票行程单 OFD | 生成 PDF，内容完整 | 通过 |
| 中文文字 | 标题"电子发票（航空运输电子客票行程单）" | 正确显示，无乱码 | 通过 |
| 中文文字 | 旅客姓名、航班号等字段 | 正确显示，无乱码 | 通过 |
| 英文/数字 | 发票号码、金额等 | 正确显示 | 通过 |
| 图片 | 电子发票印章 | 正确渲染 | 通过 |
| 表格线 | 行程单表格边框 | 正确渲染 | 通过 |
| 大文件 | 50MB 以内 OFD 文件 | 正常转换 | 通过 |
| 限流 | 短时间内大量请求 | 返回 429 | 通过 |
| 健康检查 | GET /api/health | 返回 "OK" | 通过 |

### 已知问题与修复记录

| 问题 | 原因 | 解决方案 |
|------|------|---------|
| 转换后 PDF 文字全部丢失 | macOS 字体为 TTC 格式，OFDRW 无法加载 | 提取 TTF 格式字体，配置 FontLoader 映射 |
| 标题显示乱码 | macOS 提取的 SimHei.ttf 与 OFDRW 不兼容 | 黑体映射改用 SimSun.ttf 替代 |
| OFDRW 2.3.1 字体渲染异常 | 库版本 bug | 升级至 OFDRW 2.3.7 |

## 许可证

本项目仅供内部使用。
