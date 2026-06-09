# 阶段1: Maven构建
FROM maven:3.9-eclipse-temurin-11 AS builder
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn clean package -DskipTests -B

# 阶段2: 字体提取
FROM python:3.11-slim AS font-extractor
RUN pip install --no-cache-dir fonttools
RUN mkdir -p /output/fonts
# 安装中文字体包
RUN apt-get update && \
    apt-get install -y --no-install-recommends fonts-wqy-zenhei && \
    apt-get clean && rm -rf /var/lib/apt/lists/*
# 从TTC提取TTF
RUN python3 -c "\
from fontTools.ttLib import TTCollection; \
ttc = TTCollection('/usr/share/fonts/truetype/wqy/wqy-zenhei.ttc'); \
for i, font in enumerate(ttc.fonts): \
    name = ''; \
    for record in font['name'].names: \
        if record.nameID == 1: \
            try: name = record.toUnicode(); break; \
            except: pass; \
    print(f'Font {i}: {name}'); \
    if 'Micro Hei' in name: \
        font.save('/output/fonts/SimHei.ttf'); \
        print(f'  -> saved as SimHei.ttf'); \
    elif 'Zen Hei' in name and 'Sharp' not in name: \
        font.save('/output/fonts/SimSun.ttf'); \
        print(f'  -> saved as SimSun.ttf'); \
"

# 阶段3: 运行时镜像
FROM eclipse-temurin:11-jre-jammy

RUN apt-get update && \
    apt-get install -y --no-install-recommends fontconfig curl && \
    apt-get clean && rm -rf /var/lib/apt/lists/*

WORKDIR /app
COPY --from=builder /app/target/ofd2pdf-1.0.0.jar app.jar
COPY --from=font-extractor /output/fonts/ /app/fonts/

RUN groupadd -r appuser && useradd -r -g appuser appuser && \
    chown -R appuser:appuser /app
USER appuser

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=30s --retries=3 \
    CMD curl -f http://localhost:8080/api/health || exit 1

ENTRYPOINT ["java", \
    "-Xms256m", "-Xmx512m", \
    "-Djava.awt.headless=true", \
    "-jar", "app.jar", \
    "--ofd.fonts.dir=/app/fonts"]
