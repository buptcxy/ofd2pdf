# OFD 转 PDF 工具

基于 Spring Boot + OFDRW 的 OFD 转 PDF 在线转换工具，支持网页拖拽上传 OFD 文件，一键转换为 PDF 下载。

## 技术方案

| 组件 | 说明 |
|------|------|
| Spring Boot 2.7.18 | Web 框架 |
| OFDRW 2.3.7 (ofdrw-full) | OFD 转 PDF 核心库，开源免费，无水印无广告 |
| iText 7 (OFDRW 内置) | PDF 生成引擎 |

## 项目结构

```
ofd2pdf/
├── pom.xml                                          # Maven 依赖配置
├── src/main/java/com/ofd2pdf/
│   ├── Ofd2PdfApplication.java                      # Spring Boot 启动类
│   ├── config/
│   │   ├── AppConfig.java                           # Spring 配置类
│   │   └── FontConfig.java                          # 字体映射配置
│   └── controller/
│       └── OfdConvertController.java                # OFD 转换 REST 接口
├── src/main/resources/
│   ├── application.properties                       # 应用配置
│   ├── fonts/
│   │   ├── SimSun.ttf                               # 宋体字体（从 macOS TTC 提取）
│   │   └── STSong.ttf                               # 华文宋体字体
│   └── static/
│       └── index.html                               # 前端拖拽上传页面
```

## 快速开始

### 环境要求

- JDK 11+
- Maven 3.6+
- Python 3 + fonttools（用于从系统 TTC 字体提取 TTF）

### 准备字体文件

字体文件未包含在仓库中，需自行准备。在 `src/main/resources/fonts/` 目录下放置以下 TTF 字体文件：

| 文件名 | 来源 | 说明 |
|--------|------|------|
| SimSun.ttf | 从 macOS `/System/Library/Fonts/Supplemental/Songti.ttc` 提取 | 宋体，核心字体 |
| STSong.ttf | 从 macOS `/System/Library/Fonts/Supplemental/Songti.ttc` 提取 | 华文宋体 |

提取方法（需安装 fonttools：`pip3 install fonttools`）：

```python
from fontTools.ttLib import TTCollection
import os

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
```

## 字体配置说明

### 问题背景

OFD 文件中引用的中文字体（黑体、宋体、楷体等）需要系统提供对应的字体文件。macOS 的中文字体为 TTC 格式，OFDRW 无法直接加载，需要提取为 TTF 格式。

### 解决方案

1. 使用 Python fonttools 从 macOS 系统 TTC 字体中提取 TTF 文件
2. 通过 `FontLoader.addSystemFontMapping()` 将 OFD 字体名映射到 TTF 文件路径
3. 启用相似字体替换机制作为兜底

### 字体映射关系

| OFD 字体名 | 映射字体文件 | 说明 |
|------------|-------------|------|
| 黑体 / SimHei / STHeiti | SimSun.ttf | macOS 提取的 SimHei.ttf 存在兼容性问题，暂用宋体替代 |
| 宋体 / SimSun | SimSun.ttf | 从 macOS Songti.ttc 提取 |
| 楷体 / KaiTi | SimSun.ttf | macOS 无楷体 TTF，用宋体替代 |
| 仿宋 / FangSong | SimSun.ttf | 用宋体替代 |
| 小标宋体 / STSong / 华文宋体 | STSong.ttf | 从 macOS 字体提取 |

### 自定义字体

如需使用更好的字体（如 Windows 的 simhei.ttf、simsun.ttc），可通过参数指定字体目录：

```bash
java -jar target/ofd2pdf-1.0.0.jar --ofd.fonts.dir=/path/to/fonts
```

将 simhei.ttf、simsun.ttc 等字体文件放入该目录，并修改 `FontConfig.java` 中的映射即可。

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

### 已知问题与修复记录

| 问题 | 原因 | 解决方案 |
|------|------|---------|
| 转换后 PDF 文字全部丢失 | macOS 字体为 TTC 格式，OFDRW 无法加载 | 提取 TTF 格式字体，配置 FontLoader 映射 |
| 标题显示乱码 | macOS 提取的 SimHei.ttf 与 OFDRW 不兼容 | 黑体映射改用 SimSun.ttf 替代 |
| OFDRW 2.3.1 字体渲染异常 | 库版本 bug | 升级至 OFDRW 2.3.7 |

## 许可证

本项目仅供内部使用。
