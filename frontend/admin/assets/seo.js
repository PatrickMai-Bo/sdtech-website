(function (window, document) {
  'use strict';
  var el = window.ui.el;
  var box = window.common.mountShell('seo');
  box.textContent = '';
  var status = el('p', {class:'mt-2 text-sm text-inkMid', text:'正在读取检测报告…'});
  var run = el('button', {type:'button',class:'sd-btn-primary',text:'立即检测'});
  var results = el('div', {class:'mt-6'});
  box.appendChild(el('div', {class:'flex flex-wrap items-start justify-between gap-4'}, [
    el('div', {}, [
      el('h1', {class:'text-[20px] font-semibold text-ink',text:'SEO 优化建议'}),
      el('p', {class:'mt-1 text-sm text-inkMid',text:'每周一 03:00（北京时间）检测百度与 Google 通用技术项。'}),
      status
    ]), run
  ]));
  box.appendChild(results);
  var timer;
  function render(data) {
    clearTimeout(timer);
    var state = data.status;
    run.disabled = state === 'running';
    status.textContent = state === 'running' ? '检测进行中…' :
      state === 'complete' ? '最近完成 ' + (data.finishedAt || '') :
      state === 'failed' ? '上次检测失败，请重试。' : '暂无检测报告';
    if (state === 'running') { timer = setTimeout(load, 5000); return; }
    results.textContent = '';
    if (!data.report) return;
    var report = data.report;
    results.appendChild(el('p', {class:'mb-4 text-sm text-inkWeak',text:report.note}));
    results.appendChild(el('h2', {class:'mb-3 text-[18px] font-semibold text-ink',text:'优化建议'}));
    (report.issues || []).forEach(function (issue) {
      results.appendChild(el('div', {class:'sd-card mb-3 p-5'}, [
        el('p', {class:'text-sm text-inkWeak',text:issue.priority + '优先级 · ' + issue.engine + ' · ' + issue.page}),
        el('p', {class:'mt-2 text-[15px] text-inkDeep',text:issue.advice})
      ]));
    });
    results.appendChild(el('h2', {class:'mt-6 mb-3 text-[18px] font-semibold text-ink',text:'页面响应检查'}));
    (report.pages || []).forEach(function (p) {
      results.appendChild(el('p', {class:'border-b border-line py-2 text-sm text-inkDeep',
        text:p.path + ' · HTTP ' + (p.status || '请求失败') + ' · ' + p.milliseconds + ' ms'}));
    });
    results.appendChild(el('div', {class:'mt-5 flex flex-wrap gap-4'}, [
      el('a', {href:'https://ziyuan.baidu.com/',target:'_blank',rel:'noopener noreferrer',class:'text-primary',text:'百度搜索资源平台'}),
      el('a', {href:'https://search.google.com/search-console',target:'_blank',rel:'noopener noreferrer',class:'text-primary',text:'Google Search Console'})
    ]));
  }
  function load() {
    window.adminApi.get('/admin/seo/latest').then(render).catch(function () {
      status.textContent = '报告加载失败，请刷新重试。'; run.disabled = false;
    });
  }
  run.addEventListener('click', function () {
    run.disabled = true; status.textContent = '正在启动检测…';
    window.adminApi.post('/admin/seo/run').then(render).catch(function () {
      status.textContent = '启动失败，请稍后重试。'; run.disabled = false;
    });
  });
  load();
})(window, document);
