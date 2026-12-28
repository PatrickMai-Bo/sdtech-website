package com.sdtech.website.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** 第一方访问统计。随机浏览器标识只以摘要保存，不采集设备指纹。 */
@Service
public class TrafficService {
    private static final Set<String> PAGES = Set.of("/", "/index.html", "/web.html", "/design.html",
            "/video.html", "/office.html", "/cases.html", "/pricing.html", "/contact.html");
    private final JdbcTemplate db;
    public TrafficService(JdbcTemplate db) { this.db = db; }

    @Transactional
    public void record(String id, String path, String ip, boolean view) {
        if (id == null || !id.matches("[0-9a-fA-F-]{36}") || !PAGES.contains(path)) return;
        if (path.equals("/index.html")) path = "/";
        String hash = hash(id.toLowerCase(java.util.Locale.ROOT));
        if (!view) {
            db.update("UPDATE site_visitor SET last_seen=NOW(), last_ip=?, last_path=? WHERE visitor_hash=?",
                    ip, path, hash);
            return;
        }
        db.update("INSERT INTO site_visitor(visitor_hash,last_ip,last_path) VALUES (?,?,?) " +
                "ON DUPLICATE KEY UPDATE last_seen=NOW(),last_ip=VALUES(last_ip),last_path=VALUES(last_path)",
                hash, ip, path);
        int fresh = db.update("INSERT IGNORE INTO site_daily_visitor(visit_day,visitor_hash) VALUES (CURDATE(),?)", hash);
        db.update("INSERT INTO site_daily_traffic(visit_day,page_views,unique_visitors) VALUES (CURDATE(),1,?) " +
                "ON DUPLICATE KEY UPDATE page_views=page_views+1,unique_visitors=unique_visitors+VALUES(unique_visitors)", fresh);
        db.update("INSERT INTO site_daily_page(visit_day,page_path,page_views) VALUES (CURDATE(),?,1) " +
                "ON DUPLICATE KEY UPDATE page_views=page_views+1", path);
    }

    public Map<String,Object> overview() {
        Map<String,Object> out = new LinkedHashMap<>();
        out.put("totalVisitors", number("SELECT COUNT(*) FROM site_visitor"));
        out.put("totalViews", number("SELECT COALESCE(SUM(page_views),0) FROM site_daily_traffic"));
        out.put("todayVisitors", number("SELECT COALESCE(SUM(unique_visitors),0) FROM site_daily_traffic WHERE visit_day=CURDATE()"));
        out.put("todayViews", number("SELECT COALESCE(SUM(page_views),0) FROM site_daily_traffic WHERE visit_day=CURDATE()"));
        out.put("online", number("SELECT COUNT(*) FROM site_visitor WHERE last_seen >= DATE_SUB(NOW(), INTERVAL 5 MINUTE)"));
        out.put("firstDay", db.queryForObject("SELECT COALESCE(CAST(MIN(visit_day) AS CHAR),'') FROM site_daily_traffic", String.class));
        out.put("daily", db.queryForList("SELECT CAST(visit_day AS CHAR) AS day,page_views AS views,unique_visitors AS visitors " +
                "FROM site_daily_traffic WHERE visit_day>=DATE_SUB(CURDATE(),INTERVAL 29 DAY) ORDER BY visit_day"));
        out.put("pages", db.queryForList("SELECT page_path AS path,SUM(page_views) AS views FROM site_daily_page " +
                "WHERE visit_day>=DATE_SUB(CURDATE(),INTERVAL 29 DAY) GROUP BY page_path ORDER BY views DESC LIMIT 10"));
        out.put("ips", db.queryForList("SELECT last_ip AS ip,DATE_FORMAT(MAX(last_seen),'%Y-%m-%d %H:%i:%s') AS lastSeen, " +
                "COUNT(*) AS browsers FROM site_visitor WHERE last_ip IS NOT NULL AND last_seen>=DATE_SUB(NOW(),INTERVAL 30 DAY) " +
                "GROUP BY last_ip ORDER BY MAX(last_seen) DESC LIMIT 50"));
        return out;
    }
    private long number(String sql) {
        Long n = db.queryForObject(sql, Long.class);
        return n == null ? 0 : n;
    }
    private static String hash(String id) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(id.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
    /** IP 明细保留 30 天，日去重明细保留 35 天，汇总数据继续保留。 */
    @Scheduled(cron="0 20 3 * * *", zone="Asia/Shanghai")
    public void cleanup() {
        db.update("UPDATE site_visitor SET last_ip=NULL WHERE last_seen<DATE_SUB(NOW(),INTERVAL 30 DAY) AND last_ip IS NOT NULL");
        db.update("DELETE FROM site_daily_visitor WHERE visit_day<DATE_SUB(CURDATE(),INTERVAL 35 DAY)");
    }
}
