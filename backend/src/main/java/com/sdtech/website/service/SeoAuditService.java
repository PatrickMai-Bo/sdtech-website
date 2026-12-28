package com.sdtech.website.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.sql.Statement;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 检查本站公开 HTML 的技术 SEO。不会访问外部链接或伪造搜索排名数据。 */
@Service
public class SeoAuditService {
    private static final Logger log = LoggerFactory.getLogger(SeoAuditService.class);
    private static final List<String> PAGES = List.of("/", "/web.html", "/design.html", "/video.html",
            "/office.html", "/cases.html", "/pricing.html", "/contact.html");
    private static final Pattern TAG = Pattern.compile("(?is)<(meta|link|img)\\b[^>]*>");
    private static final Pattern ATTR = Pattern.compile("(?is)([\\w:-]+)\\s*=\\s*[\"']([^\"']*)[\"']");
    private final JdbcTemplate db;
    private final ObjectMapper json;
    private final String base;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6))
            .followRedirects(HttpClient.Redirect.NEVER).build();

    public SeoAuditService(JdbcTemplate db, ObjectMapper json,
                           @Value("${sdtech.seo.base-url:https://patrickmai.cn}") String base) {
        this.db = db; this.json = json; this.base = base.replaceAll("/+$", "");
    }
    @EventListener(ApplicationReadyEvent.class)
    public void recover() {
        db.update("UPDATE site_seo_audit SET status='failed',finished_at=NOW() WHERE status='running'");
    }
    /** 每周一北京时间凌晨三点执行。 */
    @Scheduled(cron="0 0 3 * * MON", zone="Asia/Shanghai")
    public void weekly() { start(); }
    /** 首次启动或停机错过周检时补检。 */
    @Scheduled(initialDelay=20000, fixedDelay=3600000)
    public void catchUp() {
        Long recent = db.queryForObject("SELECT COUNT(*) FROM site_seo_audit WHERE status='complete' " +
                "AND started_at>=DATE_SUB(NOW(),INTERVAL 7 DAY)", Long.class);
        if (recent != null && recent == 0) start();
    }
    public void start() {
        if (!running.compareAndSet(false, true)) return;
        try {
            var key = new GeneratedKeyHolder();
            db.update(c -> c.prepareStatement("INSERT INTO site_seo_audit(status) VALUES ('running')",
                    Statement.RETURN_GENERATED_KEYS), key);
            long id = Objects.requireNonNull(key.getKey()).longValue();
            Thread worker = new Thread(() -> {
                try {
                    String report = json.writeValueAsString(audit());
                    db.update("UPDATE site_seo_audit SET status='complete',finished_at=NOW(),report_json=? WHERE id=?", report, id);
                } catch (Exception e) {
                    log.warn("SEO 检测失败", e);
                    db.update("UPDATE site_seo_audit SET status='failed',finished_at=NOW() WHERE id=?", id);
                } finally { running.set(false); }
            }, "site-seo-audit");
            worker.setDaemon(true); worker.start();
        } catch (RuntimeException e) { running.set(false); throw e; }
    }
    public Map<String,Object> latest() {
        List<Map<String,Object>> rows = db.queryForList("SELECT id,DATE_FORMAT(started_at,'%Y-%m-%d %H:%i:%s') AS startedAt," +
                "DATE_FORMAT(finished_at,'%Y-%m-%d %H:%i:%s') AS finishedAt,status,report_json AS reportJson " +
                "FROM site_seo_audit ORDER BY id DESC LIMIT 1");
        if (rows.isEmpty()) return Map.of("status", "pending");
        Map<String,Object> result = new LinkedHashMap<>(rows.get(0));
        Object raw = result.remove("reportJson");
        if (raw != null) {
            try { result.put("report", json.readValue(raw.toString(), new TypeReference<Map<String,Object>>() {})); }
            catch (Exception e) { log.warn("SEO 报告解析失败", e); }
        }
        return result;
    }
    private record Fetch(int status, String body, long millis) {}
    private Fetch fetch(String path) throws Exception {
        long start = System.nanoTime();
        HttpRequest req = HttpRequest.newBuilder(URI.create(base + path)).timeout(Duration.ofSeconds(10))
                .header("User-Agent","SDTech-Site-Audit/1.0").GET().build();
        HttpResponse<java.io.InputStream> res = http.send(req, HttpResponse.BodyHandlers.ofInputStream());
        try (var stream = res.body()) {
            String body = new String(stream.readNBytes(1_000_000), StandardCharsets.UTF_8);
            return new Fetch(res.statusCode(), body, (System.nanoTime()-start)/1_000_000);
        }
    }
    private static Map<String,String> attributes(String tag) {
        Map<String,String> attrs = new HashMap<>();
        Matcher m = ATTR.matcher(tag);
        while (m.find()) attrs.put(m.group(1).toLowerCase(Locale.ROOT), m.group(2));
        return attrs;
    }
    private static String title(String html) {
        Matcher m = Pattern.compile("(?is)<title[^>]*>(.*?)</title>").matcher(html);
        return m.find() ? m.group(1).replaceAll("\\s+", " ").trim() : "";
    }
    private static void issue(List<Map<String,String>> issues, String page, String priority, String engine, String advice) {
        issues.add(Map.of("page",page,"priority",priority,"engine",engine,"advice",advice));
    }
    private Map<String,Object> audit() {
        List<Map<String,Object>> pages = new ArrayList<>();
        List<Map<String,String>> issues = new ArrayList<>();
        Map<String,String> titles = new HashMap<>();
        for (String path : PAGES) {
            try {
                Fetch f = fetch(path);
                pages.add(Map.of("path",path,"status",f.status(),"milliseconds",f.millis()));
                if (f.status() != 200) {
                    issue(issues,path,"高","百度 / Google","检查公开页面的 HTTP 状态与重定向，目标页面应可正常访问。");
                    continue;
                }
                String t = title(f.body());
                if (t.isEmpty()) issue(issues,path,"高","百度 / Google","为页面设置描述内容的独立 title。");
                else if (titles.containsKey(t)) issue(issues,path,"中","百度 / Google","标题与 " + titles.get(t) + " 重复，请按页面主题区分。");
                else titles.put(t,path);
                if (t.equals("官网首页") || t.equals("业务详情") || t.equals("案例作品") || t.equals("联系我们"))
                    issue(issues,path,"中","百度","当前标题较笼统。根据实际服务补充企业名称、业务主题和适用地域，避免堆砌关键词。");
                Map<String,String> meta = new HashMap<>();
                boolean canonical = false; int missingAlt=0, h1=0;
                Matcher tags = TAG.matcher(f.body());
                while (tags.find()) {
                    String type=tags.group(1).toLowerCase(Locale.ROOT);
                    Map<String,String> a=attributes(tags.group());
                    if (type.equals("meta")) meta.put(a.getOrDefault("name","").toLowerCase(Locale.ROOT), a.getOrDefault("content",""));
                    if (type.equals("link") && "canonical".equalsIgnoreCase(a.get("rel")) && !a.getOrDefault("href","").isBlank()) canonical=true;
                    if (type.equals("img") && !a.containsKey("alt")) missingAlt++;
                }
                if (meta.getOrDefault("robots","").toLowerCase(Locale.ROOT).contains("noindex"))
                    issue(issues,path,"高","百度 / Google","检查公开页面的 noindex 设置是否符合预期。");
                if (meta.getOrDefault("description","").isBlank())
                    issue(issues,path,"中","百度 / Google","补充与页面服务内容一致的独立 description。");
                if (!meta.containsKey("viewport")) issue(issues,path,"中","百度 / Google","检查移动端 viewport 与响应式显示。");
                if (!canonical) issue(issues,path,"中","Google / 百度","按首选域名设置页面 canonical，核对重复 URL。");
                if (missingAlt>0) issue(issues,path,"低","百度 / Google","为有信息的图片补充准确替代文本，装饰图可留空 alt。");
                Matcher headings=Pattern.compile("(?i)<h1(?:\\s|>)").matcher(f.body());
                while (headings.find()) h1++;
                if (h1==0) issue(issues,path,"高","百度 / Google","原始 HTML 未发现 H1。检查动态渲染内容，建议将核心标题与正文直接输出到 HTML。");
                if (!Pattern.compile("(?is)<a\\b[^>]*href\\s*=").matcher(f.body()).find())
                    issue(issues,path,"中","百度 / Google","原始 HTML 未发现可抓取的导航链接，建议输出带 href 的服务页链接。");
                if (f.millis()>2500) issue(issues,path,"中","百度 / Google","本次响应较慢，复测服务器、缓存与图片加载表现。");
            } catch (Exception e) {
                pages.add(Map.of("path",path,"status",0,"milliseconds",0));
                issue(issues,path,"高","百度 / Google","检测请求失败，请检查域名、证书及服务可用性后重试。");
            }
        }
        for (String path : List.of("/robots.txt","/sitemap.xml")) {
            try {
                Fetch f=fetch(path);
                boolean valid=f.status()==200 && (path.equals("/robots.txt")
                        ? f.body().toLowerCase(Locale.ROOT).contains("user-agent")
                        : f.body().contains("<urlset") || f.body().contains("<sitemapindex"));
                if (!valid) issue(issues,path,"中","百度 / Google","检查文件是否存在且格式正确，站点地图可在搜索资源平台提交。");
            } catch (Exception e) { issue(issues,path,"中","百度 / Google","文件请求失败，请检查访问状态。"); }
        }
        issue(issues,"站点运营","提示","百度","在百度搜索资源平台验证站点并查看抓取、索引与搜索流量。");
        issue(issues,"站点运营","提示","Google","在 Google Search Console 验证站点，查看页面索引、效果及网站地图。");
        issue(issues,"站点运营","提示","百度","核对简体中文服务内容与实际业务一致，持续补充真实案例和顺德服务信息。");
        issue(issues,"站点运营","提示","Google","使用 Search Console 的页面体验与索引报告复核移动端表现，必要时用 Lighthouse 排查。");
        return Map.of("pages",pages,"issues",issues,"checkedPages",PAGES.size(),
                "note","本报告检查公开 HTML 和文件响应，不测量真实排名、索引数量或搜索平台流量。");
    }
}
