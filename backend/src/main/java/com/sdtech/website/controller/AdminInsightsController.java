package com.sdtech.website.controller;

import com.sdtech.website.common.Result;
import com.sdtech.website.service.SeoAuditService;
import com.sdtech.website.service.TrafficService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 访问统计与 SEO 报告仅通过现有管理员鉴权接口提供。 */
@RestController
@RequestMapping("/api/admin")
public class AdminInsightsController {
    private final TrafficService traffic;
    private final SeoAuditService seo;
    public AdminInsightsController(TrafficService traffic, SeoAuditService seo) {
        this.traffic = traffic; this.seo = seo;
    }
    @GetMapping("/traffic")
    public Result<Map<String,Object>> traffic() { return Result.ok(traffic.overview()); }
    @GetMapping("/seo/latest")
    public Result<Map<String,Object>> latest() { return Result.ok(seo.latest()); }
    @PostMapping("/seo/run")
    public Result<Map<String,Object>> run() { seo.start(); return Result.ok(seo.latest()); }
}
