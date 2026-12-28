package com.sdtech.website.controller;

import com.sdtech.website.common.Result;
import com.sdtech.website.service.TrafficService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.InetAddress;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** 仅接收同源公开页面的访问及心跳，不提供访问明细查询。 */
@RestController
@RequestMapping("/api/public/traffic")
public class PublicTrafficController {
    public record Visit(String visitorId, String path, String kind) {}
    private final TrafficService traffic;
    private final Map<String, long[]> limits = new LinkedHashMap<>(256, .75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String,long[]> entry) { return size() > 10000; }
    };
    public PublicTrafficController(TrafficService traffic) { this.traffic = traffic; }

    @PostMapping("/visit")
    public Result<Boolean> visit(@RequestBody Visit visit, HttpServletRequest request) {
        String agent = request.getHeader("User-Agent");
        String origin = request.getHeader("Origin");
        if (agent == null || agent.toLowerCase(Locale.ROOT).matches(".*(bot|crawler|spider|slurp|headless).*"))
            return Result.ok(false);
        try {
            if (origin == null || !request.getServerName().equalsIgnoreCase(URI.create(origin).getHost()))
                return Result.ok(false);
        } catch (IllegalArgumentException e) { return Result.ok(false); }
        if (visit == null || !("view".equals(visit.kind()) || "heartbeat".equals(visit.kind()))) return Result.ok(false);
        String ip = clientIp(request);
        synchronized (limits) {
            long minute = System.currentTimeMillis() / 60000;
            long[] slot = limits.computeIfAbsent(ip, k -> new long[]{minute, 0});
            if (slot[0] != minute) { slot[0] = minute; slot[1] = 0; }
            if (++slot[1] > 120) return Result.ok(false);
        }
        traffic.record(visit.visitorId(), visit.path(), ip, "view".equals(visit.kind()));
        return Result.ok(true);
    }
    private String clientIp(HttpServletRequest request) {
        // 生产应用仅由本站 Nginx 代理，X-Real-IP 由代理覆盖。
        String value = request.getHeader("X-Real-IP");
        if (value != null && value.length() <= 45 && value.matches("[0-9a-fA-F:.]+")) {
            try { return InetAddress.getByName(value).getHostAddress(); }
            catch (Exception ignored) { }
        }
        return request.getRemoteAddr();
    }
}
