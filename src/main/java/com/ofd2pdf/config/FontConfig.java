package com.ofd2pdf.config;

import org.ofdrw.converter.FontLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.util.StringUtils;

import javax.annotation.PostConstruct;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * 字体配置：启动时从中文字体目录加载字体并配置FontLoader
 *
 * macOS系统中文字体为TTC格式，OFDRW无法加载，需要提取为TTF格式。
 * 从macOS系统TTC中提取的SimHei.ttf存在兼容性问题（标题乱码），
 * 因此黑体也使用宋体字体文件替代，确保文字内容正确显示。
 */
public class FontConfig {

    private static final Logger log = LoggerFactory.getLogger(FontConfig.class);

    private final String fontsDir;

    public FontConfig(String fontsDir) {
        this.fontsDir = fontsDir;
    }

    @PostConstruct
    public void init() {
        try {
            Path fontPath = resolveFontsDir();
            log.info("字体目录: {}", fontPath);

            FontLoader fontLoader = FontLoader.getInstance();

            // 扫描字体目录，让FontLoader加载字体文件
            File dir = fontPath.toFile();
            if (dir.exists() && dir.isDirectory()) {
                fontLoader.scanFontDir(dir);
                log.info("已扫描字体目录: {}", dir.getAbsolutePath());
            }

            String simSunPath = fontPath.resolve("SimSun.ttf").toAbsolutePath().toString();
            String stSongPath = fontPath.resolve("STSong.ttf").toAbsolutePath().toString();

            // 黑体：使用宋体替代（macOS提取的SimHei.ttf存在兼容性问题）
            fontLoader.addSystemFontMapping("黑体", simSunPath);
            fontLoader.addSystemFontMapping("SimHei", simSunPath);
            fontLoader.addSystemFontMapping("黑体-简", simSunPath);
            fontLoader.addSystemFontMapping("STHeiti", simSunPath);

            // 宋体
            fontLoader.addSystemFontMapping("宋体", simSunPath);
            fontLoader.addSystemFontMapping("SimSun", simSunPath);
            fontLoader.addSystemFontMapping("宋体-简", simSunPath);

            // 楷体：使用宋体替代（macOS无楷体TTF）
            fontLoader.addSystemFontMapping("楷体", simSunPath);
            fontLoader.addSystemFontMapping("KaiTi", simSunPath);
            fontLoader.addSystemFontMapping("KaiTi_GB2312", simSunPath);
            fontLoader.addSystemFontMapping("STKaiti", simSunPath);

            // 仿宋：使用宋体替代
            fontLoader.addSystemFontMapping("仿宋", simSunPath);
            fontLoader.addSystemFontMapping("FangSong", simSunPath);
            fontLoader.addSystemFontMapping("FangSong_GB2312", simSunPath);
            fontLoader.addSystemFontMapping("STFangsong", simSunPath);

            // 华文宋体
            fontLoader.addSystemFontMapping("小标宋体", stSongPath);
            fontLoader.addSystemFontMapping("STSong", stSongPath);
            fontLoader.addSystemFontMapping("华文宋体", stSongPath);

            // 别名映射
            fontLoader.addAliasMapping("黑体", "宋体-简");
            fontLoader.addAliasMapping("SimHei", "宋体-简");
            fontLoader.addAliasMapping("宋体", "宋体-简");
            fontLoader.addAliasMapping("SimSun", "宋体-简");
            fontLoader.addAliasMapping("楷体", "宋体-简");
            fontLoader.addAliasMapping("KaiTi", "宋体-简");
            fontLoader.addAliasMapping("STSong", "华文宋体");

            // 相似字体替换正则映射
            fontLoader.addSimilarFontReplaceRegexMapping(".*黑.*", "宋体-简");
            fontLoader.addSimilarFontReplaceRegexMapping(".*宋.*", "宋体-简");
            fontLoader.addSimilarFontReplaceRegexMapping(".*楷.*", "宋体-简");
            fontLoader.addSimilarFontReplaceRegexMapping(".*仿.*", "宋体-简");

            // 启用相似字体替换
            FontLoader.setSimilarFontReplace(true);

            log.info("FontLoader字体配置完成");

        } catch (Exception e) {
            log.error("字体配置失败", e);
        }
    }

    private Path resolveFontsDir() throws IOException {
        if (StringUtils.hasText(fontsDir)) {
            Path path = Path.of(fontsDir);
            if (Files.isDirectory(path)) {
                return path;
            }
        }

        Path tempFontDir = Path.of(System.getProperty("java.io.tmpdir"), "ofd2pdf-fonts");
        if (!Files.exists(tempFontDir)) {
            Files.createDirectories(tempFontDir);
        }

        if (Files.list(tempFontDir).anyMatch(p -> p.toString().endsWith(".ttf"))) {
            return tempFontDir;
        }

        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        Resource[] resources = resolver.getResources("classpath:fonts/*.ttf");
        for (Resource resource : resources) {
            String filename = resource.getFilename();
            if (filename != null) {
                Path target = tempFontDir.resolve(filename);
                try (InputStream is = resource.getInputStream()) {
                    Files.copy(is, target, StandardCopyOption.REPLACE_EXISTING);
                    log.info("提取字体: {} -> {}", filename, target);
                }
            }
        }

        return tempFontDir;
    }
}
