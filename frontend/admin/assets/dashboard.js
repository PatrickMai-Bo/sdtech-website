/**
 * dashboard.js — 后台概览
 *
 * 数据：GET /api/admin/cases（取 total）、/admin/services、/admin/quotes、
 *      /admin/messages/unread-count
 * 展示：案例数 / 业务数 / 未读留言 / 报价项 四张概览卡 + 快捷入口
 */
(function (window, document) {
  'use strict';

  var ui = window.ui;
  var adminApi = window.adminApi;
  var common = window.common;
  var el = ui.el;

  /** 概览卡片：valueNode 为可替换的数字节点 */
  function statCard(label, valueNode, hint, iconKey, href) {
    var valueBox = el('p', { class: 'mt-4 text-[30px] font-semibold text-ink leading-none' });
    valueBox.appendChild(valueNode);
    var body = el('div', { class: 'sd-card p-6' }, [
      el('div', { class: 'flex items-start justify-between' }, [
        el('p', { class: 'text-sm text-inkWeak', text: label }),
        el('span', { class: 'text-inkWeak', html: ui.icon(iconKey) })
      ]),
      valueBox,
      el('p', { class: 'mt-3 text-xs text-inkWeak', text: hint })
    ]);
    return href ? el('a', { href: href, class: 'block' }, [body]) : body;
  }

  function loadingText() {
    return el('span', { class: 'text-inkWeak text-[22px]', text: '—' });
  }

  /** 安全计数：接口失败时显示占位横线 */
  function countFrom(promise, extract) {
    return promise.then(extract).catch(function (err) {
      console.warn('[sdtech] dashboard 统计失败：', err && err.message);
      return el('span', { class: 'text-inkWeak text-[22px]', text: '—' });
    });
  }

  function table(headers, rows) {
    return el('div', { class: 'overflow-x-auto' }, [
      el('table', { class: 'w-full text-sm text-left' }, [
        el('thead', {}, [el('tr', { class: 'text-inkWeak' }, headers.map(function (h) {
          return el('th', { class: 'py-2 pr-4 font-medium', text: h });
        }))]),
        el('tbody', {}, rows.length ? rows.map(function (row) {
          return el('tr', { class: 'border-t border-line' }, row.map(function (v) {
            return el('td', { class: 'py-2 pr-4 text-inkDeep', text: String(v == null ? '—' : v) });
          }));
        }) : [el('tr', {}, [el('td', { colspan: String(headers.length), class: 'py-3 text-inkWeak', text: '暂无数据' })])])
      ])
    ]);
  }

  function trafficPanel(box) {
    var grid = el('div', { class: 'grid gap-4 sm:grid-cols-2 xl:grid-cols-4' });
    var nodes = [loadingText(), loadingText(), loadingText(), loadingText()];
    ['累计访客','累计浏览量','今日访客','在线人数'].forEach(function (label, i) {
      grid.appendChild(statCard(label, nodes[i], ['浏览器标识去重','公开页面访问次数','按自然日去重','近5分钟活跃浏览器'][i], 'chart'));
    });
    var info = el('p', { class: 'my-3 text-xs text-inkWeak', text: '统计从功能启用后开始。访客按浏览器标识估算。' });
    var details = el('div', { class: 'mt-4 grid gap-4 lg:grid-cols-2' });
    box.appendChild(el('section', { class: 'mb-8' }, [
      el('h2', { class: 'mb-4 text-[18px] font-semibold text-ink', text: '网站访问概况' }), grid, info, details
    ]));
    function refresh() {
      adminApi.get('/admin/traffic').then(function (data) {
        [data.totalVisitors,data.totalViews,data.todayVisitors,data.online].forEach(function (v,i) {
          var next = el('span', { text: Number(v || 0).toLocaleString('zh-CN') });
          nodes[i].replaceWith(next); nodes[i] = next;
        });
        info.textContent = '统计起始 ' + (data.firstDay || '暂无访问') + '。在线人数每分钟刷新，IP 明细保留最近30天。';
        details.textContent = '';
        details.appendChild(el('div', { class: 'sd-card p-5' }, [
          el('h3', { class: 'mb-3 font-semibold text-ink', text: '最近30天热门页面' }),
          table(['页面','浏览量'], (data.pages || []).map(function (p) { return [p.path,p.views]; }))
        ]));
        details.appendChild(el('div', { class: 'sd-card p-5' }, [
          el('h3', { class: 'mb-3 font-semibold text-ink', text: '最近访问 IP' }),
          table(['IP 地址','最后访问','浏览器数'], (data.ips || []).map(function (p) { return [p.ip,p.lastSeen,p.browsers]; }))
        ]));
        details.appendChild(el('details', { class: 'sd-card p-5 lg:col-span-2' }, [
          el('summary', { class: 'cursor-pointer font-semibold text-ink', text: '最近30天每日访问' }),
          table(['日期','浏览量','访客'], (data.daily || []).slice().reverse().map(function (d) { return [d.day,d.views,d.visitors]; }))
        ]));
      }).catch(function () { info.textContent = '访问统计暂时无法加载，请稍后刷新。'; });
    }
    refresh();
    setInterval(function () { if (!document.hidden) refresh(); }, 60000);
  }

  function seoPanel(box) {
    var summary = el('p', {class:'mt-2 text-sm text-inkMid',text:'正在读取最近一次检测…'});
    var list = el('div', {class:'mt-3'});
    box.appendChild(el('section', {class:'sd-card mb-8 p-5'}, [
      el('div', {class:'flex flex-wrap items-center justify-between gap-3'}, [
        el('h2', {class:'text-[18px] font-semibold text-ink',text:'SEO 优化建议'}),
        el('a', {href:'/admin/seo.html',class:'sd-btn-outline',text:'查看检测报告'})
      ]), summary, list
    ]));
    adminApi.get('/admin/seo/latest').then(function (data) {
      summary.textContent = data.status === 'complete' ? '最近检测 ' + data.finishedAt :
        data.status === 'running' ? '检测进行中' : '暂无完成的检测报告';
      var issues = data.report ? (data.report.issues || []).filter(function (x) { return x.priority === '高'; }) : [];
      issues.slice(0,3).forEach(function (x) {
        list.appendChild(el('p', {class:'mt-1 text-sm text-inkDeep',text:x.page + '  ' + x.advice}));
      });
    }).catch(function () { summary.textContent = 'SEO 报告暂时无法加载。'; });
  }

  function render() {
    var box = common.mountShell('dashboard');
    box.textContent = '';

    box.appendChild(el('div', { class: 'mb-6' }, [
      el('h1', { class: 'text-[20px] font-semibold text-ink', text: '概览' }),
      el('p', { class: 'mt-1 text-sm text-inkMid', text: '站点数据总览与常用入口' })
    ]));

    trafficPanel(box);
    seoPanel(box);

    var grid = el('div', { class: 'grid gap-4 sm:grid-cols-2 xl:grid-cols-4' });

    var caseNode = loadingText();
    var serviceNode = loadingText();
    var unreadNode = loadingText();
    var quoteNode = loadingText();

    grid.appendChild(statCard('案例数量', caseNode, '案例库中已发布与隐藏的案例总数', 'layers', '/admin/cases.html'));
    grid.appendChild(statCard('业务数量', serviceNode, '官网展示的业务条目数', 'grid', '/admin/services.html'));
    grid.appendChild(statCard('未读留言', unreadNode, '待处理的客户留言', 'message', '/admin/messages.html'));
    grid.appendChild(statCard('报价项', quoteNode, '合作报价页展示的报价条目数', 'quote', '/admin/pricing.html'));
    box.appendChild(grid);

    // 快捷入口
    var links = el('div', { class: 'mt-8 grid gap-3 sm:grid-cols-2 lg:grid-cols-3' });
    [
      { title: '首页内容', desc: '编辑导航、横幅、优势、流程、FAQ 等全站文案', url: '/admin/home.html' },
      { title: '案例管理', desc: '新增或编辑案例项目与图集', url: '/admin/cases.html' },
      { title: '留言管理', desc: '查看客户留言并标记已读', url: '/admin/messages.html' }
      ,{ title: 'SEO 优化建议', desc: '查看每周百度与 Google 技术检测报告', url: '/admin/seo.html' }
    ].forEach(function (item) {
      links.appendChild(el('a', {
        href: item.url,
        class: 'sd-card p-5 block hover:border-primary transition-colors duration-200'
      }, [
        el('p', { class: 'text-[15px] font-medium text-ink', text: item.title }),
        el('p', { class: 'mt-1 text-sm text-inkMid', text: item.desc })
      ]));
    });
    box.appendChild(links);

    // 填充数据
    countFrom(adminApi.get('/admin/cases', { params: { page: 1, size: 1 } }), function (page) {
      return el('span', { text: String((page && page.total) || 0) });
    }).then(function (node) { caseNode.replaceWith(node); });

    countFrom(adminApi.get('/admin/services'), function (list) {
      return el('span', { text: String((list || []).length) });
    }).then(function (node) { serviceNode.replaceWith(node); });

    countFrom(adminApi.get('/admin/messages/unread-count'), function (data) {
      var count = (data && data.count) || 0;
      return el('span', { class: count > 0 ? 'text-accent' : '', text: String(count) });
    }).then(function (node) { unreadNode.replaceWith(node); });

    countFrom(adminApi.get('/admin/quotes'), function (list) {
      return el('span', { text: String((list || []).length) });
    }).then(function (node) { quoteNode.replaceWith(node); });
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', render);
  } else {
    render();
  }
})(window, document);
