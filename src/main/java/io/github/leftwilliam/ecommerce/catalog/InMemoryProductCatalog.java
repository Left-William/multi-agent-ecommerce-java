package io.github.leftwilliam.ecommerce.catalog;

import io.github.leftwilliam.ecommerce.domain.Product;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

/** Demo catalog boundary; replace this adapter without changing agent orchestration. */
@Repository
public class InMemoryProductCatalog implements ProductCatalog {

    private static final List<Product> PRODUCTS = List.of(
            product("P001", "iPhone 16 Pro", "手机", "7999", "Apple", "S01", 500,
                    List.of("旗舰", "新品"), 0.97),
            product("P002", "华为 Mate 70", "手机", "5999", "华为", "S02", 300,
                    List.of("旗舰", "国产"), 0.95),
            product("P003", "AirPods Pro 3", "耳机", "1899", "Apple", "S01", 1_000,
                    List.of("降噪", "无线"), 0.93),
            product("P004", "Sony WH-1000XM6", "耳机", "2499", "Sony", "S03", 200,
                    List.of("头戴", "降噪"), 0.89),
            product("P005", "iPad Air M3", "平板", "4799", "Apple", "S01", 400,
                    List.of("学习", "办公"), 0.91),
            product("P006", "小米平板 7 Pro", "平板", "2499", "小米", "S04", 600,
                    List.of("性价比", "娱乐"), 0.87),
            product("P007", "Anker 140W 充电器", "配件", "399", "Anker", "S05", 2_000,
                    List.of("快充", "便携"), 0.85),
            product("P008", "机械革命极光 X", "笔记本", "6999", "机械革命", "S06", 0,
                    List.of("游戏", "高性能"), 0.88),
            product("P009", "戴尔 U2724D 显示器", "显示器", "3299", "Dell", "S07", 80,
                    List.of("高分辨率", "办公"), 0.82),
            product("P010", "罗技 MX Master 3S", "配件", "749", "罗技", "S08", 500,
                    List.of("无线", "办公"), 0.86)
    );

    @Override
    public List<Product> findAll() {
        return PRODUCTS;
    }

    private static Product product(
            String id,
            String name,
            String category,
            String price,
            String brand,
            String seller,
            int stock,
            List<String> tags,
            double popularity) {
        return new Product(id, name, category, new BigDecimal(price), brand, seller, stock, tags, popularity, 0.0);
    }
}
