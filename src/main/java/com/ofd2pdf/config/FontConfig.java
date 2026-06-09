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
 * 支持两种环境：
 * 1. macOS本地开发：从classpath:fonts/ 加载SimSun.ttf/STSong.ttf
 * 2. Docker/Linux部署：从/app/fonts/ 加载AR PL UMing字体（SimSun.ttf/STSong.ttf）
 *
 * macOS系统中文字体为TTC格式，OFDRW无法加载，需提取为TTF格式。
 * macOS提取的SimHei.ttf存在兼容性问题（标题乱码），因此黑体也使用宋体替代。
 * Docker中默认也使用宋体/明体风格字体，避免票面文字过粗。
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

            // macOS提取的SimHei.ttf有兼容性问题（标题乱码），不能用于黑体映射。
            // Render/Docker默认不生成SimHei.ttf，黑体也映射到宋体/明体风格字体。
            boolean isDockerEnv = Files.exists(Path.of("/app/fonts"));
            boolean hasSimHei = isDockerEnv && Files.exists(fontPath.resolve("SimHei.ttf"));
            boolean hasSimSun = Files.exists(fontPath.resolve("SimSun.ttf"));
            boolean hasSTSong = Files.exists(fontPath.resolve("STSong.ttf"));

            // Docker里的开源字体可以整目录扫描；macOS本地不要扫描整目录，
            // 避免OFDRW自动匹配到不兼容的SimHei.ttf。
            File dir = fontPath.toFile();
            if (isDockerEnv && dir.exists() && dir.isDirectory()) {
                fontLoader.scanFontDir(dir);
                log.info("已扫描字体目录: {}", dir.getAbsolutePath());
            }

            // 主字体：如果显式提供了可用SimHei则使用，否则用SimSun保持较细的票面效果
            String heitiPath = hasSimHei
                    ? fontPath.resolve("SimHei.ttf").toAbsolutePath().toString()
                    : fontPath.resolve("SimSun.ttf").toAbsolutePath().toString();
            String songtiPath = fontPath.resolve("SimSun.ttf").toAbsolutePath().toString();
            String stSongPath = hasSTSong
                    ? fontPath.resolve("STSong.ttf").toAbsolutePath().toString()
                    : songtiPath;

            log.info("字体文件: SimHei={}, SimSun={}, STSong={}", hasSimHei, hasSimSun, hasSTSong);

            // 黑体
            fontLoader.addSystemFontMapping("黑体", heitiPath);
            fontLoader.addSystemFontMapping("SimHei", heitiPath);
            fontLoader.addSystemFontMapping("黑体-简", heitiPath);
            fontLoader.addSystemFontMapping("STHeiti", heitiPath);

            // 宋体
            fontLoader.addSystemFontMapping("宋体", songtiPath);
            fontLoader.addSystemFontMapping("SimSun", songtiPath);
            fontLoader.addSystemFontMapping("宋体-简", songtiPath);

            // 楷体
            fontLoader.addSystemFontMapping("楷体", songtiPath);
            fontLoader.addSystemFontMapping("KaiTi", songtiPath);
            fontLoader.addSystemFontMapping("KaiTi_GB2312", songtiPath);
            fontLoader.addSystemFontMapping("STKaiti", songtiPath);

            // 仿宋
            fontLoader.addSystemFontMapping("仿宋", songtiPath);
            fontLoader.addSystemFontMapping("FangSong", songtiPath);
            fontLoader.addSystemFontMapping("FangSong_GB2312", songtiPath);
            fontLoader.addSystemFontMapping("STFangsong", songtiPath);

            // 华文宋体
            fontLoader.addSystemFontMapping("小标宋体", stSongPath);
            fontLoader.addSystemFontMapping("STSong", stSongPath);
            fontLoader.addSystemFontMapping("华文宋体", stSongPath);

            // 别名映射
            fontLoader.addAliasMapping("黑体", hasSimHei ? "黑体-简" : "宋体-简");
            fontLoader.addAliasMapping("SimHei", hasSimHei ? "黑体-简" : "宋体-简");
            fontLoader.addAliasMapping("宋体", "宋体-简");
            fontLoader.addAliasMapping("SimSun", "宋体-简");
            fontLoader.addAliasMapping("楷体", "宋体-简");
            fontLoader.addAliasMapping("KaiTi", "宋体-简");
            fontLoader.addAliasMapping("STSong", "华文宋体");

            // 相似字体替换正则映射
            fontLoader.addSimilarFontReplaceRegexMapping(".*黑.*", hasSimHei ? "黑体-简" : "宋体-简");
            fontLoader.addSimilarFontReplaceRegexMapping(".*宋.*", "宋体-简");
            fontLoader.addSimilarFontReplaceRegexMapping(".*楷.*", "宋体-简");
            fontLoader.addSimilarFontReplaceRegexMapping(".*仿.*", "宋体-简");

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
