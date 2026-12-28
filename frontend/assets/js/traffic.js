/* 第一方访问统计。仅记录公开页面，心跳用于估算在线浏览器数。 */
(function () {
  'use strict';
  var path = location.pathname;
  if (!/^\/(?:index|web|design|video|office|cases|pricing|contact)\.html$/.test(path) && path !== '/') return;
  try { if (localStorage.getItem('sdtech-analytics-optout') === '1') return; } catch (e) { return; }
  var id;
  try {
    id = localStorage.getItem('sdtech-visitor-id');
    if (!/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(id || '')) {
      if (crypto.randomUUID) id = crypto.randomUUID();
      else {
        var b = crypto.getRandomValues(new Uint8Array(16));
        b[6] = (b[6] & 15) | 64; b[8] = (b[8] & 63) | 128;
        var s = Array.from(b, function (v) { return v.toString(16).padStart(2, '0'); }).join('');
        id = s.slice(0,8)+'-'+s.slice(8,12)+'-'+s.slice(12,16)+'-'+s.slice(16,20)+'-'+s.slice(20);
      }
      localStorage.setItem('sdtech-visitor-id', id);
    }
  } catch (e) { return; }
  var counted = false;
  function send() {
    if (document.visibilityState !== 'visible') return;
    try { if (localStorage.getItem('sdtech-analytics-optout') === '1') return; } catch (e) { return; }
    var kind = counted ? 'heartbeat' : 'view';
    fetch('/api/public/traffic/visit', {
      method: 'POST', headers: {'Content-Type':'application/json'},
      body: JSON.stringify({visitorId:id,path:path,kind:kind}), keepalive:true, credentials:'same-origin'
    }).then(function (r) { return r.json(); }).then(function (r) {
      if (r.code === 0 && r.data) counted = true;
    }).catch(function () {});
  }
  send();
  document.addEventListener('visibilitychange', send);
  setInterval(send, 60000);
})();
