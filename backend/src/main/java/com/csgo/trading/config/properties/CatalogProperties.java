package com.csgo.trading.config.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import com.csgo.trading.config.CatalogStartupRunner;

/**
 * 饰品目录导入相关配置属性类。
 * 绑定 {@code catalog} 前缀的配置项，控制启动时是否自动导入及本地 JSON 文件路径。
 * 被 {@link CatalogStartupRunner} 与 {@link com.csgo.trading.service.item.ItemCatalogImportService} 使用。
 */
@Data
@Component
@ConfigurationProperties(prefix = "catalog")
public class CatalogProperties {
    /** 本地饰品目录 JSON/TXT 文件的相对或绝对路径，用于首次空库自动导入 */
    private String importPath = "../饰品id_20260423（后缀更新为json）.txt";
    /** 是否在应用启动时检测空库并自动执行目录导入，默认 true */
    private boolean autoImportOnStartup = true;
}
