'use strict';

const $ = id => document.getElementById(id);
const esc = value => String(value ?? '').replace(/[&<>"']/g, char => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[char]));
const statNames = {balanced:'Cân bằng',attack:'Sức đánh',hp:'HP',mp:'KI',def:'Giáp',off:'Tắt'};
const genderNames = ['Trái Đất','Namếc','Xayda'];
const statusNames = {running:'RUNNING',connecting:'CONNECTING',reconnecting:'RECONNECTING',stopped:'STOPPED',disconnected:'DISCONNECTED',error:'ERROR'};
let bots = [];
let selected = null;
let rendered = null;
let logVersion = null;
let aiVersion = null;
let aiConnectionVersion = null;
let aiBotModesVersion = null;
let createMode = 'single';
let view = 'manage';
let activeTab = 'overview';
let refreshing = false;
let inspectedItem = null;

async function request(path, options = {}) {
  const response = await fetch(path, {headers:{'Content-Type':'application/json'}, ...options});
  const data = await response.json();
  if (!response.ok) throw new Error(data.error || `HTTP ${response.status}`);
  return data;
}

function showView(next) {
  closeItemInspector();
  view = next;
  $('nav-manage').classList.toggle('active', next === 'manage');
  $('nav-create').classList.toggle('active', next === 'create');
  $('nav-ai').classList.toggle('active', next === 'ai');
  $('create-view').hidden = next !== 'create';
  $('ai-connection-view').hidden = next !== 'ai';
  $('overview-view').hidden = next !== 'manage' || !selected;
  $('empty-view').hidden = next !== 'manage' || !!selected;
  if (next === 'manage' && selected) loadDetail();
  if (next === 'ai') loadAiConnection();
}

function setCreateMode(mode) {
  createMode = mode;
  $('mode-single').classList.toggle('active', mode === 'single');
  $('mode-batch').classList.toggle('active', mode === 'batch');
  $('single-fields').hidden = mode !== 'single';
  $('batch-fields').hidden = mode !== 'batch';
  $('single-fields').querySelectorAll('input').forEach(input => input.disabled = mode !== 'single');
  $('batch-fields').querySelectorAll('input').forEach(input => input.disabled = mode !== 'batch');
  $('create-submit').textContent = mode === 'batch' ? '＋ Tạo và chạy hàng loạt' : '＋ Tạo và chạy bot';
  $('notice').textContent = '';
  previewBatch();
}

function previewBatch() {
  const form = $('create-form');
  const prefix = form.elements.username_prefix.value.trim() || 'abc';
  const first = Number(form.elements.start_number.value || 1);
  const count = Number(form.elements.count.value || 1);
  $('batch-preview').textContent = `Sẽ tự đặt nickname riêng cho từng bot (ví dụ: MiuMiu483, TuanAnh721); tài khoản: ${prefix}${first}` + (count > 1 ? ` → ${prefix}${first + count - 1}` : '');
}

function renderList() {
  $('bot-count').textContent = `(${bots.length})`;
  $('start-all').disabled = bots.length === 0 || bots.every(bot => ['running','connecting','reconnecting'].includes(bot.status));
  $('stop-all').disabled = bots.every(bot => ['stopped','disconnected','error'].includes(bot.status));
  $('delete-all').disabled = bots.length === 0;
  const list = $('bot-list');
  const scroll = list.scrollTop;
  const query = $('bot-search').value.trim().toLowerCase();
  const filtered = bots.filter(bot => [bot.name,bot.username,bot.character,bot.map_name,String(bot.map_id),bot.id].some(value => String(value ?? '').toLowerCase().includes(query)));
  list.innerHTML = filtered.length ? filtered.map(bot => `<button class="bot-row ${selected === bot.id ? 'active' : ''}" type="button" data-id="${esc(bot.id)}"><span class="dot ${esc(bot.status)}"></span><span class="row-text"><strong>${esc(bot.character || bot.name)} (ID: ${esc(bot.player_id || bot.id)})</strong><small>${esc(bot.name)} · ${esc(bot.action)}</small></span></button>`).join('') : `<div class="empty-small">${bots.length ? 'Không tìm thấy bot' : 'Chưa có bot'}</div>`;
  list.scrollTop = scroll;
}

function fill(id, value) { $(id).textContent = value ?? '—'; }
function mapLabel(bot) { return bot.map_id >= 0 ? `${bot.map_name || 'Map'} (ID: ${bot.map_id})` : '—'; }

function toggleFarmMap(form) {
  form.querySelector('[data-farm-map]').hidden = form.elements.mode.value !== 'farm';
}

async function loadFarmMaps() {
  try {
    const maps = await request('/api/maps');
    const options = '<option value="-1">Tự chọn theo sức mạnh</option>' + maps.map(map =>
      `<option value="${map.id}">${esc(map.name)} (ID: ${map.id})</option>`).join('');
    for (const id of ['create-form', 'config-form']) {
      const input = $(id).elements.farm_map;
      const previous = input.value;
      input.innerHTML = options;
      input.value = previous;
    }
  } catch (error) {
    document.querySelectorAll('[data-farm-map] small').forEach(hint => {
      hint.textContent = `Không tải được danh sách map: ${error.message}. Tải lại trang để thử lại.`;
    });
  }
}

function aiChoiceLabel(choice) {
  const [action, value] = String(choice || '').split(':');
  if (action === 'goal') return value === 'farm' ? 'Chọn luyện sức mạnh' : 'Chọn làm nhiệm vụ';
  if (action === 'stat') return `Chọn cộng ${statNames[value] || value}`;
  if (action === 'visit') return value === 'skill' ? 'Đến shop kỹ năng' : 'Đến shop trang bị';
  return ({buy:'Mua vật phẩm',equip:'Mặc trang bị',learn:'Học kỹ năng',skill:'Chọn kỹ năng',none:'Giữ hành động',error:'Lỗi ChatGPT'})[action] || 'Quyết định AI';
}

const aiStatusNames = {received:'Đã nhận',pending:'Chờ server',applied:'Đã áp dụng',completed:'Hoàn tất',no_change:'Không đổi',stale:'Đã lỗi thời',error:'Lỗi'};

function renderAiHistory(bot) {
  const botActive = ['running','connecting','reconnecting'].includes(bot.status);
  const status = bot.mode !== 'ai' ? 'AI đã tắt cho bot này' : !bot.ai_connected ? 'Chưa kết nối ChatGPT' : !botActive ? 'Bot đã dừng' : bot.ai_busy ? 'AI đang phân tích' : 'Đang dùng ChatGPT';
  fill('ai-mode-status', status);
  fill('ai-goal-status', `Mục tiêu: ${bot.ai_goal === 'farm' ? 'luyện sức mạnh' : 'làm nhiệm vụ'}`);
  fill('ai-stat-status', `Cộng chỉ số: ${statNames[bot.ai_stat_focus] || 'đang chọn'}`);
  const history = bot.ai_history || [];
  const version = JSON.stringify(history);
  if (version === aiVersion) return;
  aiVersion = version;
  $('ai-history').innerHTML = history.length ? [...history].reverse().map(entry => {
    const when = entry.at ? new Date(entry.at).toLocaleString('vi-VN') : 'Chưa ghi thời gian';
    const state = aiStatusNames[entry.status] || 'Đã ghi';
    return `<article class="ai-entry"><div class="ai-entry-head"><strong>${esc(aiChoiceLabel(entry.choice))}</strong><time>${esc(when)}</time></div><code>${esc(entry.choice)}</code><small class="ai-entry-status">${esc(state)}</small><p><b>Lý do:</b> ${esc(entry.reason || 'Không có')}</p><p><b>Kết quả:</b> ${esc(entry.outcome || 'Chưa có')}</p></article>`;
  }).join('') : '<div class="empty-small">Bot này chưa có quyết định AI. Chọn chế độ AI trong Cấu hình để bắt đầu.</div>';
}

async function loadAiConnection() {
  try {
    const status = await request('/api/ai/status');
    const version = JSON.stringify(status);
    if (version === aiConnectionVersion) return;
    fill('ai-provider-status', status.connected
      ? `Đã kết nối ChatGPT${status.email ? ` · ${status.email}` : ''}${status.model ? ` · ${status.model}` : ''}`
      : 'Chưa kết nối ChatGPT');
    $('ai-research').disabled = !status.model;
    fill('ai-research-result', status.research ? `GPT đã ghi nhớ: ${status.research}` : 'Chưa tìm hiểu tài liệu NRO.');
    $('ai-sign-in').textContent = status.connected ? 'Đăng nhập lại ChatGPT' : 'Kết nối ChatGPT';
    $('ai-new-account').hidden = !status.connected;
    if (status.connected) {
      const models = await request('/api/ai/models');
      $('ai-model').innerHTML = '<option value="">Chọn model</option>' + models.map(item => `<option value="${esc(item.slug)}">${esc(item.name)}</option>`).join('');
      $('ai-model').value = status.model || '';
    } else $('ai-model').innerHTML = '<option value="">Kết nối để xem model</option>';
    aiConnectionVersion = version;
  } catch (error) { fill('ai-connection-notice', error.message); }
}

function renderAiBotModes() {
  const version = JSON.stringify(bots.map(bot => [bot.id, bot.name, bot.mode, bot.status]));
  if (version === aiBotModesVersion) return;
  aiBotModesVersion = version;
  $('ai-bot-modes').innerHTML = bots.length ? bots.map(bot => `
    <div class="ai-bot-mode">
      <div><strong>${esc(bot.character || bot.name)}</strong><small>${esc(statusNames[bot.status] || bot.status)}</small></div>
      <select data-ai-bot-id="${esc(bot.id)}" aria-label="Chế độ ${esc(bot.name)}">
        <option value="auto" ${bot.mode === 'auto' ? 'selected' : ''}>Làm nhiệm vụ</option>
        <option value="farm" ${bot.mode === 'farm' ? 'selected' : ''}>Chỉ đánh quái</option>
        <option value="ai" ${bot.mode === 'ai' ? 'selected' : ''}>Dùng AI</option>
      </select>
    </div>`).join('') : '<div class="empty-small">Chưa có bot</div>';
}

function itemActions(item, location, running) {
  return location === 'box'
      ? `<button class="button" data-item-action="take" data-location="box" data-item="${esc(item.id)}" ${running ? '' : 'disabled'}>Chuyển vào túi</button>${(item.equippable ?? [0,1,2,3,4].includes(Number(item.type))) ? `<button class="button success" data-item-action="take_equip" data-location="box" data-item="${esc(item.id)}" ${running ? '' : 'disabled'}>Chuyển & mặc</button>` : `<button class="button success" data-item-action="take_use" data-location="box" data-item="${esc(item.id)}" ${running ? '' : 'disabled'}>Chuyển & dùng</button>`}<button class="button danger" data-item-action="take_throw" data-location="box" data-item="${esc(item.id)}" ${running ? '' : 'disabled'}>Chuyển & bỏ</button>`
      : location === 'worn'
        ? `<button class="button" data-item-action="unequip" data-location="worn" data-item="${esc(item.id)}" ${running ? '' : 'disabled'}>Tháo vào túi</button>`
      : `${(item.equippable ?? [0,1,2,3,4].includes(Number(item.type))) ? `<button class="button success" data-item-action="equip" data-location="bag" data-item="${esc(item.id)}" ${running ? '' : 'disabled'}>Mặc</button>` : `<button class="button success" data-item-action="use" data-location="bag" data-item="${esc(item.id)}" ${running ? '' : 'disabled'}>Dùng</button>`}<button class="button danger" data-item-action="throw" data-location="bag" data-item="${esc(item.id)}" ${running ? '' : 'disabled'}>Bỏ</button>`;
}

function itemIcon(item) {
  const icon = Number(item.icon_id);
  const fallback = `<span class="item-icon-fallback" ${Number.isSafeInteger(icon) && icon >= 0 ? 'hidden' : ''}>#${esc(item.id)}</span>`;
  return (Number.isSafeInteger(icon) && icon >= 0
    ? `<img class="item-icon" src="/assets/icon/${icon}.png" alt="" loading="lazy" onerror="this.hidden=true;this.nextElementSibling.hidden=false">` : '') + fallback;
}

function activationSet(item) {
  const option = (item.options || []).find(option => /^set\s/i.test((option.label || '').trim()));
  if (!option) return null;
  const ids = [127,128,129,130,131,132,133,134,135,210,211,212,213,214,215,216,217,218,251,255,259,263,265];
  const index = ids.indexOf(Number(option.id));
  const hue = ((index >= 0 ? index : Number(option.id)) * 137.508) % 360;
  return {name:option.label.trim(), style:`--set-color:hsl(${hue} 65% 29%);--set-background:hsl(${hue} 53% 88%)`};
}

function renderItems(container, items, location, running, capacity = 0) {
  const entries = Object.values(items || {}).filter(item => Number(item.count) > 0);
  const size = Math.max(Number(capacity) || 0, ...entries.map(item => Number(item.slot) + 1), location === 'worn' ? 13 : 0);
  const version = JSON.stringify([items, size, inspectedItem]);
  if (container.dataset.version === version) return;
  const focusSlot = container.contains(document.activeElement) ? document.activeElement.dataset.inspectSlot : null;
  container.dataset.version = version;
  container.innerHTML = Array.from({length:size}, (_, slot) => {
    const item = items?.[slot];
    const chosen = inspectedItem?.location === location && inspectedItem.slot === slot && inspectedItem.bot === selected;
    const labels = ['Áo','Quần','Găng','Giày','Rada','Cải trang','Giáp tập','Bông tai','Cờ / lưng','Thú cưỡi','Pet theo','Pet nhỏ','Hào quang'];
    if (!item || Number(item.count) <= 0) return `<div class="item-slot empty-slot" title="${esc(location === 'worn' ? labels[slot] || 'Trang bị' : `Ô ${slot + 1} trống`)}" aria-label="Ô ${slot + 1} trống"><span>${location === 'worn' ? esc(labels[slot] || '') : ''}</span></div>`;
    const stars = (item.options || []).find(option => Number(option.id) === 107)?.param || 0;
    const set = activationSet(item);
    return `<button type="button" class="item-slot ${set ? 'has-set' : ''} ${chosen ? 'selected' : ''}" ${set ? `style="${set.style}"` : ''} data-inspect-location="${location}" data-inspect-slot="${slot}" aria-label="${esc(item.name)}${set ? ` · ${esc(set.name)}` : ''} · Ô ${slot + 1} · Số lượng ${esc(item.count)}" aria-pressed="${chosen}" title="${esc(item.name)}${set ? ` · ${esc(set.name)}` : ''} · Ô ${slot + 1}"><span class="slot-art">${itemIcon(item)}${Number(item.count) > 1 ? `<span class="slot-count">${esc(item.count)}</span>` : ''}${stars > 0 ? `<span class="slot-stars">${esc(stars)}★</span>` : ''}</span><span class="slot-name">${esc(item.name || `Vật phẩm #${item.id}`)}</span>${set ? `<span class="slot-set">${esc(set.name)}</span>` : ''}</button>`;
  }).join('') || '<div class="inventory-empty">Chưa nhận dữ liệu vật phẩm từ server.</div>';
  if (focusSlot !== null) container.querySelector(`[data-inspect-slot="${focusSlot}"]`)?.focus({preventScroll:true});
}

function closeItemInspector(returnFocus = false) {
  const anchor = inspectedItem && document.querySelector(`[data-inspect-location="${inspectedItem.location}"][data-inspect-slot="${inspectedItem.slot}"]`);
  inspectedItem = null;
  $('item-inspector').hidden = true;
  $('item-inspector').dataset.version = '';
  document.querySelectorAll('.item-slot.selected').forEach(slot => {
    slot.classList.remove('selected');
    slot.setAttribute('aria-pressed', 'false');
    slot.parentElement.dataset.version = '';
  });
  if (returnFocus) anchor?.focus({preventScroll:true});
}

function positionItemInspector() {
  const panel = $('item-inspector');
  if (!inspectedItem || panel.hidden) return;
  const anchor = document.querySelector(`[data-inspect-location="${inspectedItem.location}"][data-inspect-slot="${inspectedItem.slot}"]`);
  if (!anchor || !anchor.getClientRects().length) { closeItemInspector(); return; }
  const rect = anchor.getBoundingClientRect();
  const grid = anchor.parentElement.getBoundingClientRect();
  const viewportWidth = document.documentElement.clientWidth;
  const viewportHeight = window.innerHeight;
  if (rect.bottom <= Math.max(0, grid.top) || rect.top >= Math.min(viewportHeight, grid.bottom)) {
    closeItemInspector();
    return;
  }
  const gap = 8, margin = 8;
  const width = panel.offsetWidth, height = panel.offsetHeight;
  let left, top = rect.top;
  if (rect.right + gap + width <= viewportWidth - margin) left = rect.right + gap;
  else if (rect.left - gap - width >= margin) left = rect.left - gap - width;
  else {
    left = rect.left;
    top = rect.bottom + gap + height <= viewportHeight - margin
      ? rect.bottom + gap : rect.top - gap - height;
  }
  panel.style.left = `${Math.max(margin, Math.min(left, viewportWidth - width - margin))}px`;
  panel.style.top = `${Math.max(margin, Math.min(top, viewportHeight - height - margin))}px`;
}

function renderItemInspector(bot) {
  const panel = $('item-inspector');
  const details = inspectedItem && ({bag:bot.bag_details, box:bot.box_details, worn:bot.worn_details})[inspectedItem.location];
  const item = details?.[inspectedItem?.slot];
  if (!item || inspectedItem.bot !== bot.id || item.token !== inspectedItem.token) {
    closeItemInspector();
    return;
  }
  panel.hidden = false;
  const version = JSON.stringify([item, inspectedItem, bot.status]);
  if (panel.dataset.version === version) return;
  panel.dataset.version = version;
  panel.dataset.itemSlot = item.slot;
  panel.dataset.itemToken = item.token;
  panel.innerHTML = `<button type="button" class="inspector-close" id="close-item" aria-label="Đóng thông tin vật phẩm">×</button><div class="inspector-heading">${itemIcon(item)}<div><strong id="item-popup-name">${esc(item.name)}</strong><small>${({bag:'Hành trang',box:'Rương đồ',worn:'Đang mặc'})[inspectedItem.location]} · Ô ${Number(item.slot) + 1} · ID ${esc(item.id)} · Số lượng ${esc(item.count)}</small></div></div><p>${esc(item.description || item.info || 'Không có mô tả')}</p><ul class="item-options">${(item.options || []).map(option => option.label ?? `Chỉ số ${option.id}: ${option.param}`).filter(Boolean).map(label => `<li>${esc(label)}</li>`).join('')}</ul><div class="item-actions">${itemActions(item, inspectedItem.location, bot.status === 'running')}</div>`;
}

function showInventoryTab(tab) {
  document.querySelectorAll('[data-inventory-tab]').forEach(button => {
    button.classList.toggle('active', button.dataset.inventoryTab === tab);
    button.setAttribute('aria-pressed', String(button.dataset.inventoryTab === tab));
  });
  for (const name of ['bag','box','auto']) $(`${name}-pane`).hidden = name !== tab;
  closeItemInspector();
  loadDetail();
}

function showTab(tab) {
  closeItemInspector();
  activeTab = tab;
  document.querySelectorAll('[data-tab]').forEach(button => button.classList.toggle('active', button.dataset.tab === tab));
  $('summary-section').hidden = tab !== 'overview';
  $('logs-section').hidden = !['overview','logs'].includes(tab);
  for (const name of ['config','character','quest','ai','trade']) $(`${name}-section`).hidden = tab !== name;
  $('main-panel')?.scrollTo?.({top:0});
}

function populateConfig(bot) {
  const form = $('config-form');
  if (bot.farm_map >= 0 && !Array.from(form.elements.farm_map.options).some(option => Number(option.value) === bot.farm_map)) {
    form.elements.farm_map.add(new Option(`${bot.farm_map_name || 'Map'} (ID: ${bot.farm_map})`, bot.farm_map));
  }
  for (const key of ['mode','gender','stat','farm_map','heal_item','shop_map','shop_npc','shop_menu','shop_item','shop_min','shop_target','trade_partner']) {
    const value = key === 'gender' ? bot.create_gender : bot[key];
    form.elements[key].value = value ?? (key === 'stat' ? 'balanced' : key === 'farm_map' ? -1 : 0);
  }
  toggleFarmMap(form);
  $('trade-form').elements.trade_partner.value = bot.trade_partner || '';
  $('config-notice').textContent = '';
  $('trade-notice').textContent = '';
}

function renderDetail(bot) {
  const changedBot = rendered !== bot.id;
  if (changedBot) { inspectedItem = null; rendered = bot.id; logVersion = aiVersion = null; $('event-log').scrollTop = 0; populateConfig(bot); showTab('overview'); }
  fill('detail-name', bot.name);
  const avatar = $('character-avatar');
  const avatarFallback = $('character-avatar-fallback');
  const avatarId = Number(bot.avatar_id);
  if (Number.isSafeInteger(avatarId) && avatarId >= 0) {
    const src = `/assets/icon/${avatarId}.png`;
    if (avatar.getAttribute('src') !== src) avatar.src = src;
    avatar.hidden = false;
    avatarFallback.hidden = true;
    avatar.onerror = () => { avatar.hidden = true; avatarFallback.hidden = false; };
  } else {
    avatar.hidden = true;
    avatarFallback.hidden = false;
    avatar.removeAttribute('src');
  }
  fill('detail-identity', `${bot.character || bot.name} (ID: ${bot.player_id || bot.id}) · bot ${bot.name}`);
  fill('detail-server', `${bot.host}:${bot.port}`);
  $('detail-status').textContent = statusNames[bot.status] || bot.status;
  $('detail-status').className = `status-pill ${bot.status}`;
  fill('detail-action', `${bot.character || bot.name}: ${bot.action}`);
  fill('detail-action-detail', bot.recovering
    ? `KI ${bot.mp}/${bot.max_mp} · Thể lực ${bot.stamina}/${bot.max_stamina} · Cây đậu ${bot.tree_peas >= 0 ? `${bot.tree_peas} hạt` : 'đang kiểm tra'}`
    : bot.character ? `Nhân vật ${bot.character} · Thể lực ${bot.stamina}/${bot.max_stamina} · ${bot.map_id >= 0 ? mapLabel(bot) : 'chưa vào map'}` : `Tài khoản ${bot.username}`);
  fill('activity-badge', bot.status === 'running' ? '● Đang hoạt động' : bot.status === 'connecting' ? '● Đang kết nối' : bot.status === 'reconnecting' ? '● Chờ kết nối lại' : bot.status === 'error' ? '● Có lỗi' : '● Đã dừng');
  $('activity-badge').className = `activity-badge ${bot.status}`;
  $('detail-error').hidden = !bot.error;
  fill('detail-error', bot.error);
  fill('stat-map', mapLabel(bot));
  fill('stat-hp', `${bot.hp} / ${bot.max_hp}`);
  fill('stat-mp', `${bot.mp} / ${bot.max_mp}`);
  fill('stat-stamina', `${bot.stamina} / ${bot.max_stamina}`);
  fill('stat-gold', Number(bot.gold).toLocaleString('vi-VN'));
  fill('stat-kills', bot.kills);
  fill('stat-picks', bot.picks);
  fill('stat-buys', bot.purchases);
  fill('stat-power', Number(bot.power || 0).toLocaleString('vi-VN'));
  fill('stat-potential', Number(bot.potential || 0).toLocaleString('vi-VN'));
  fill('info-name', bot.name);
  fill('info-account', bot.username);
  fill('info-host', bot.host);
  fill('info-port', bot.port);
  fill('info-stat', statNames[bot.stat] || bot.stat);
  fill('info-register', bot.auto_register ? 'Bật' : 'Tắt');
  fill('info-gender', genderNames[bot.player_id ? bot.gender : bot.create_gender] || '—');
  fill('info-task', bot.task_title || (bot.task ? `${bot.task} · bước ${bot.task_step + 1}` : 'Chưa có'));
  fill('character-name', bot.character || 'Chưa vào game');
  fill('character-power', Number(bot.power || 0).toLocaleString('vi-VN'));
  fill('character-potential', Number(bot.potential || 0).toLocaleString('vi-VN'));
  fill('character-damage', Number(bot.damage || 0).toLocaleString('vi-VN'));
  fill('character-defense', Number(bot.defense || 0).toLocaleString('vi-VN'));
  fill('character-location', bot.map_id >= 0 ? `${mapLabel(bot)} (${bot.x}, ${bot.y})` : 'Chưa vào map');
  fill('character-world', `${genderNames[bot.gender] || '—'} · Khu ${bot.zone >= 0 ? bot.zone : '—'}`);
  fill('character-gender', genderNames[bot.gender] || '—');
  fill('character-hp', `HP ${Number(bot.hp).toLocaleString('vi-VN')} / ${Number(bot.max_hp).toLocaleString('vi-VN')}`);
  fill('character-mp', `KI ${Number(bot.mp).toLocaleString('vi-VN')} / ${Number(bot.max_mp).toLocaleString('vi-VN')}`);
  $('character-hp-bar').style.width = `${Math.max(0, Math.min(100, bot.max_hp ? bot.hp / bot.max_hp * 100 : 0))}%`;
  $('character-mp-bar').style.width = `${Math.max(0, Math.min(100, bot.max_mp ? bot.mp / bot.max_mp * 100 : 0))}%`;
  fill('character-gold', Number(bot.gold || 0).toLocaleString('vi-VN'));
  fill('character-gems', Number(bot.gems || 0).toLocaleString('vi-VN'));
  const sprite = $('character-sprite');
  const layers = bot.character_layers || [];
  const spriteVersion = JSON.stringify([layers, bot.avatar_id]);
  if (sprite.dataset.version !== spriteVersion) {
    sprite.dataset.version = spriteVersion;
    sprite.innerHTML = layers.length ? layers.map(layer => `<img src="/assets/icon/${Number(layer.icon_id)}.png" alt="" style="left:${Number(layer.x)}px;top:${Number(layer.y)}px" onerror="this.hidden=true">`).join('') : Number(bot.avatar_id) >= 0 ? `<img class="sprite-avatar" src="/assets/icon/${Number(bot.avatar_id)}.png" alt="Ảnh đại diện nhân vật">` : '<span class="sprite-placeholder">Chưa vào game</span>';
  }
  renderItemInspector(bot);
  renderItems($('character-worn'), bot.worn_details, 'worn', bot.status === 'running');
  renderItems($('character-bag'), bot.bag_details, 'bag', bot.status === 'running', bot.bag_capacity);
  renderItems($('character-box'), bot.box_details, 'box', bot.status === 'running', bot.box_capacity);
  positionItemInspector();
  const bagUsed = Object.keys(bot.bag_details || {}).length;
  const boxUsed = Object.keys(bot.box_details || {}).length;
  fill('bag-count', bot.bag_capacity ? `${bagUsed} / ${bot.bag_capacity} ô đã dùng` : `${bagUsed} vật phẩm`);
  fill('box-count', bot.box_capacity ? `${boxUsed} / ${bot.box_capacity} ô đã dùng` : 'Chưa nhận dữ liệu rương');
  fill('item-notice', bot.item_feedback || '');
  $('filter-items').disabled = bot.status !== 'running' || Boolean(bot.filtering);
  fill('quest-name', bot.task || 'Chưa có nhiệm vụ');
  fill('quest-step', bot.task_title ? `Bước ${bot.task_step + 1}: ${bot.task_title}${bot.task_count ? ` · ${bot.task_count}` : ''}` : 'Chưa có bước nhiệm vụ');
  const powerGoal = /Đạt\s+([\d.,]+)\s+triệu\s+sức mạnh/i.exec(bot.task_title || '');
  if (bot.mode === 'farm') {
    $('quest-progress').hidden = true;
    fill('quest-hint', bot.farm_map >= 0
      ? `Bot up tại ${bot.farm_map_name || 'Map'} (ID: ${bot.farm_map}), chọn quái phù hợp sức mạnh và chờ hồi sinh tại đây.`
      : 'Chế độ chỉ đánh quái: bot tạm bỏ qua nhiệm vụ và chọn quái theo sức mạnh hiện tại.');
  } else if (powerGoal) {
    const target = Number(powerGoal[1].replace(',', '.')) * 1000000;
    $('quest-progress').hidden = false;
    $('quest-progress-bar').style.width = `${Math.min(100, (bot.power || 0) / target * 100)}%`;
    fill('quest-hint', `Sức mạnh: ${Number(bot.power || 0).toLocaleString('vi-VN')} / ${target.toLocaleString('vi-VN')}. Bot sẽ đổi bãi quái khi đủ sức đánh.`);
  } else if (/đi khám phá vật thể lạ/i.test(bot.task_title || '')) {
    $('quest-progress').hidden = true;
    fill('quest-hint', 'Bot ở vách núi trên hành tinh của nhân vật để tìm và nhặt vật thể nhiệm vụ; không chuyển sang hành tinh khác.');
  } else {
    $('quest-progress').hidden = true;
    fill('quest-hint', 'Bot ưu tiên quái của nhiệm vụ khi xác định được mục tiêu từ bước hiện tại.');
  }
  if (bot.mode === 'ai') {
    const goal = bot.ai_goal === 'farm' ? 'luyện sức mạnh' : 'làm nhiệm vụ';
    const stat = bot.ai_stat_focus || 'đang chọn';
    fill('quest-hint', `AI dùng ChatGPT · mục tiêu ${goal} · hướng cộng chỉ số ${stat}. ${$('quest-hint').textContent}`);
  }
  renderAiHistory(bot);
  fill('log-path', bot.log_file);
  $('log-path').title = bot.log_file;
  document.querySelectorAll('[data-command="start"]').forEach(button => button.disabled = ['running','connecting','reconnecting'].includes(bot.status));
  document.querySelectorAll('[data-command="stop"]').forEach(button => button.disabled = ['stopped','disconnected','error'].includes(bot.status));
  document.querySelectorAll('[data-command="trade"]').forEach(button => button.disabled = bot.status !== 'running');
  $('skip-quest').disabled = bot.status !== 'running' || bot.task_step < 0;
  const currentLogVersion = `${bot.log_seq}:${bot.logs?.length || 0}`;
  if (logVersion !== currentLogVersion) {
    const log = $('event-log');
    const previousTop = log.scrollTop;
    const nearBottom = log.scrollHeight - log.clientHeight - previousTop < 35;
    log.innerHTML = bot.logs?.length ? bot.logs.map(entry => `<div class="entry ${esc(entry.level)}"><time>${esc(entry.time)}</time><span class="level">${entry.level === 'error' ? 'ERROR' : 'INFO'}</span><span class="message">${esc(entry.message)}</span></div>`).join('') : '<div class="empty-small">Chưa có log</div>';
    if (changedBot || ($('auto-scroll').checked && nearBottom)) log.scrollTop = log.scrollHeight;
    else log.scrollTop = previousTop;
    logVersion = currentLogVersion;
  }
}

async function loadDetail() {
  if (!selected || view !== 'manage') return;
  const requested = selected;
  try {
    const bot = await request(`/api/bots/${encodeURIComponent(requested)}`);
    if (selected === requested && view === 'manage') renderDetail(bot);
  } catch (error) {
    if (selected === requested) { selected = null; rendered = null; showView('manage'); }
  }
}

async function refresh() {
  if (refreshing) return;
  refreshing = true;
  try {
    bots = await request('/api/bots');
    if (selected && !bots.some(bot => bot.id === selected)) { selected = null; rendered = null; }
    renderList();
    renderAiBotModes();
    $('overview-view').hidden = view !== 'manage' || !selected;
    $('empty-view').hidden = view !== 'manage' || !!selected;
    await loadDetail();
  } catch (error) { $('notice').textContent = `Mất kết nối Bot Manager: ${error.message}`; }
  finally { refreshing = false; }
}

async function command(action) {
  if (!selected) return;
  const bot = bots.find(item => item.id === selected);
  if (action === 'delete' && !confirm(`Xóa bot ${bot?.name || selected} khỏi danh sách đã lưu?`)) return;
  try {
    if (action === 'delete') {
      await request(`/api/bots/${selected}`, {method:'DELETE'});
      selected = null; rendered = null;
    } else {
      await request(`/api/bots/${selected}/${action}`, {method:'POST',body:'{}'});
    }
    await refresh();
  } catch (error) { alert(error.message); }
}

async function bulkCommand(action) {
  const button = $(action);
  if (action === 'delete-all' && !confirm(`Xóa toàn bộ ${bots.length} bot khỏi danh sách đã lưu và dừng bot đang chạy? Log cũ vẫn được giữ.`)) return;
  button.disabled = true;
  try {
    const result = await request(`/api/bots/${action}`, {method:'POST',body:'{}'});
    if (action === 'delete-all') {
      bots = []; selected = null; rendered = null; showView('manage');
      $('notice').textContent = `Đã xóa ${result.count} bot.`;
    } else {
      $('notice').textContent = action === 'start-all'
        ? `Đã xếp chạy ${result.count} bot, giãn cách 0,3 giây mỗi bot.`
        : `Đã gửi lệnh dừng ${result.count} bot.`;
    }
    await refresh();
  } catch (error) {
    $('notice').textContent = error.message;
    button.disabled = false;
  }
}

$('nav-manage').onclick = () => showView('manage');
$('nav-create').onclick = () => showView('create');
$('nav-ai').onclick = () => showView('ai');
$('roster-create').onclick = () => showView('create');
$('empty-create').onclick = () => showView('create');
$('mode-single').onclick = () => setCreateMode('single');
$('mode-batch').onclick = () => setCreateMode('batch');
$('bot-search').oninput = renderList;
$('start-all').onclick = () => bulkCommand('start-all');
$('stop-all').onclick = () => bulkCommand('stop-all');
$('delete-all').onclick = () => bulkCommand('delete-all');
$('bot-list').onclick = event => {
  const row = event.target.closest('[data-id]');
  if (!row) return;
  selected = row.dataset.id;
  rendered = null;
  showView('manage');
  renderList();
};
$('overview-view').onclick = event => {
  const button = event.target.closest('[data-command]');
  if (button) command(button.dataset.command);
};
$('character-section').onclick = async event => {
  const inventoryButton = event.target.closest('[data-inventory-tab]');
  if (inventoryButton) { showInventoryTab(inventoryButton.dataset.inventoryTab); return; }
  if (event.target.closest('#close-item')) {
    closeItemInspector(true);
    return;
  }
  const slotButton = event.target.closest('[data-inspect-slot]');
  if (slotButton && selected) {
    const bot = bots.find(item => item.id === selected);
    const location = slotButton.dataset.inspectLocation;
    const slot = Number(slotButton.dataset.inspectSlot);
    const item = ({bag:bot?.bag_details,box:bot?.box_details,worn:bot?.worn_details})[location]?.[slot];
    if (item) {
      inspectedItem = {bot:selected, location, slot, token:item.token};
      renderItemInspector(bot);
      for (const name of ['bag','box','worn']) renderItems($(`character-${name}`), ({bag:bot.bag_details,box:bot.box_details,worn:bot.worn_details})[name], name, bot.status === 'running', name === 'bag' ? bot.bag_capacity : name === 'box' ? bot.box_capacity : 0);
      positionItemInspector();
      if (event.detail === 0) $('item-inspector').focus({preventScroll:true});
    }
    return;
  }
  const filterButton = event.target.closest('#filter-items');
  if (filterButton && selected) {
    if (!confirm('Lọc túi: bỏ trang bị không có set kích hoạt và không có sao? Giữ đồ đang mặc, rương và các vật phẩm khác.')) return;
    filterButton.disabled = true;
    try {
      const result = await request(`/api/bots/${selected}/filter-items`, {method:'POST', body:'{}'});
      $('item-notice').textContent = result.item_feedback;
      await loadDetail();
    } catch (error) {
      $('item-notice').textContent = error.message;
      filterButton.disabled = false;
    }
    return;
  }
  if (event.target.closest('#load-box')) {
    if (!selected) return;
    try {
      await request(`/api/bots/${selected}/box`, {method:'POST',body:'{}'});
      $('item-notice').textContent = 'Đã yêu cầu mở rương; vật phẩm sẽ xuất hiện khi server gửi dữ liệu.';
    } catch (error) { $('item-notice').textContent = error.message; }
    return;
  }
  const button = event.target.closest('[data-item-action]');
  if (!button || !selected) return;
  const action = button.dataset.itemAction;
  const card = button.closest('[data-item-slot]');
  if (['throw','take_throw'].includes(action) && !confirm('Bỏ vật phẩm này?')) return;
  button.disabled = true;
  try {
    await request(`/api/bots/${selected}/item`, {method:'POST',body:JSON.stringify({
      action, location:button.dataset.location, item_id:Number(button.dataset.item),
      slot:Number(card.dataset.itemSlot), token:card.dataset.itemToken
    })});
    $('item-notice').textContent = ({take:'Đã yêu cầu chuyển vật phẩm vào túi.',use:'Đã gửi lệnh sử dụng vật phẩm.',throw:'Đã gửi lệnh bỏ vật phẩm.',take_use:'Sẽ chuyển vật phẩm vào túi rồi sử dụng.',take_throw:'Sẽ chuyển vật phẩm vào túi rồi bỏ.',take_equip:'Sẽ chuyển trang bị vào túi rồi mặc.',unequip:'Đã gửi lệnh tháo trang bị vào túi.',equip:'Đã gửi lệnh mặc trang bị.'})[action];
    setTimeout(loadDetail, 500);
  } catch (error) {
    $('item-notice').textContent = error.message;
    button.disabled = false;
  }
};
document.addEventListener('pointerdown', event => {
  if (!event.target.closest('#item-inspector, [data-inspect-slot]')) closeItemInspector();
});
document.addEventListener('keydown', event => {
  if (event.key === 'Escape' && inspectedItem) { event.preventDefault(); closeItemInspector(true); }
});
document.addEventListener('scroll', positionItemInspector, true);
window.addEventListener('resize', positionItemInspector);
document.querySelectorAll('[data-tab]').forEach(button => button.onclick = () => showTab(button.dataset.tab));
$('config-form').onsubmit = async event => {
  event.preventDefault();
  if (!selected) return;
  const payload = Object.fromEntries(new FormData(event.currentTarget).entries());
  const notice = $('config-notice');
  try {
    await request(`/api/bots/${selected}/config`, {method:'POST',body:JSON.stringify(payload)});
    notice.textContent = 'Đã lưu cấu hình'; notice.classList.remove('error');
    await refresh();
  } catch (error) { notice.textContent = error.message; notice.classList.add('error'); }
};
$('trade-form').onsubmit = async event => {
  event.preventDefault();
  if (!selected) return;
  const notice = $('trade-notice');
  try {
    await request(`/api/bots/${selected}/config`, {method:'POST',body:JSON.stringify({trade_partner:event.currentTarget.elements.trade_partner.value})});
    $('config-form').elements.trade_partner.value = event.currentTarget.elements.trade_partner.value;
    notice.textContent = 'Đã lưu đối tác'; notice.classList.remove('error');
    await refresh();
  } catch (error) { notice.textContent = error.message; notice.classList.add('error'); }
};
$('trade-invite').onclick = () => command('trade');
$('skip-quest').onclick = () => command('skip-quest');
async function beginAiSignIn(newAccount) {
  try {
    const result = await request('/api/ai/sign-in', {method:'POST',body:JSON.stringify({new_account:newAccount})});
    window.location.assign(result.url);
  } catch (error) { fill('ai-connection-notice', error.message); }
}
$('ai-sign-in').onclick = () => beginAiSignIn(false);
$('ai-new-account').onclick = () => beginAiSignIn(true);
$('ai-bot-modes').onchange = async event => {
  const input = event.target.closest('select[data-ai-bot-id]');
  if (!input) return;
  input.disabled = true;
  try {
    await request(`/api/bots/${encodeURIComponent(input.dataset.aiBotId)}/config`, {
      method:'POST', body:JSON.stringify({mode:input.value})
    });
    fill('ai-bot-modes-notice', 'Đã lưu chế độ bot.');
    aiBotModesVersion = null;
    await refresh();
  } catch (error) {
    fill('ai-bot-modes-notice', error.message);
    input.disabled = false;
  }
};
$('ai-research').onclick = async () => {
  const button = $('ai-research');
  button.disabled = true;
  fill('ai-connection-notice', 'GPT đang tìm hiểu tài liệu NRO…');
  try {
    const result = await request('/api/ai/research', {method:'POST',body:'{}'});
    fill('ai-research-result', `GPT đã ghi nhớ: ${result.research}`);
    fill('ai-connection-notice', 'Đã cập nhật kiến thức chung cho các bot AI.');
    aiConnectionVersion = null;
  } catch (error) { fill('ai-connection-notice', error.message); }
  finally { button.disabled = false; }
};
$('ai-model').onchange = async event => {
  if (!event.target.value) return;
  try {
    await request('/api/ai/model', {method:'POST',body:JSON.stringify({model:event.target.value})});
    await request('/api/ai/provider', {method:'POST',body:JSON.stringify({provider:'chatgpt'})});
    aiConnectionVersion = null;
    await loadAiConnection();
    await refresh();
  } catch (error) { fill('ai-connection-notice', error.message); }
};
$('auto-scroll').checked = localStorage.getItem('nro-bot-auto-scroll') !== 'false';
$('auto-scroll').onchange = event => localStorage.setItem('nro-bot-auto-scroll', String(event.target.checked));
['username_prefix','start_number','count'].forEach(name => $('create-form').elements[name].addEventListener('input', previewBatch));
$('create-form').onsubmit = async event => {
  event.preventDefault();
  const form = event.currentTarget;
  const payload = Object.fromEntries(new FormData(form).entries());
  payload.auto_register = form.elements.auto_register.checked;
  const firstUsername = createMode === 'batch' ? `${payload.username_prefix}${payload.start_number}` : payload.username;
  $('notice').textContent = '';
  if (payload.auto_register && (firstUsername.length < 4 || firstUsername.length > 18 || payload.password.length < 5 || payload.password.length > 18)) {
    $('notice').textContent = 'Tự tạo tài khoản yêu cầu tên đăng nhập 4–18 và mật khẩu 5–18 ký tự.';
    return;
  }
  const submit = $('create-submit');
  submit.disabled = true;
  try {
    const result = await request(createMode === 'batch' ? '/api/bots/batch' : '/api/bots', {method:'POST',body:JSON.stringify(payload)});
    selected = createMode === 'batch' ? result[0]?.id : result.id;
    rendered = null;
    form.elements.password.value = '';
    showView('manage');
    await refresh();
  } catch (error) { $('notice').textContent = error.message; }
  finally { submit.disabled = false; }
};

setCreateMode('single');
for (const id of ['create-form', 'config-form']) {
  const form = $(id);
  form.elements.mode.addEventListener('change', () => toggleFarmMap(form));
  toggleFarmMap(form);
}
loadFarmMaps();
showView('manage');
refresh();
setInterval(refresh, 1500);
