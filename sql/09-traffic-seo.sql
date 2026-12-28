-- 站点访问统计与 SEO 检测，仅为本官网使用。
SET NAMES utf8mb4;
USE sdtech;
CREATE TABLE IF NOT EXISTS site_visitor (
  visitor_hash CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL PRIMARY KEY,
  first_seen DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  last_seen DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  last_ip VARCHAR(45) NULL,
  last_path VARCHAR(255) NOT NULL,
  KEY idx_seen (last_seen)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS site_daily_visitor (
  visit_day DATE NOT NULL,
  visitor_hash CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  PRIMARY KEY (visit_day, visitor_hash)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS site_daily_traffic (
  visit_day DATE NOT NULL PRIMARY KEY,
  page_views BIGINT NOT NULL DEFAULT 0,
  unique_visitors BIGINT NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS site_daily_page (
  visit_day DATE NOT NULL,
  page_path VARCHAR(255) NOT NULL,
  page_views BIGINT NOT NULL DEFAULT 0,
  PRIMARY KEY (visit_day, page_path)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS site_seo_audit (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  started_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  finished_at DATETIME NULL,
  status VARCHAR(16) NOT NULL,
  report_json LONGTEXT NULL,
  KEY idx_started (started_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
