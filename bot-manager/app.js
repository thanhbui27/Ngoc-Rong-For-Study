'use strict';

// Shared background layout from nro-web/src/background.ts (original client rules).
// GameCanvas.loadBG/getYBackground/paintBGGameScr. Coordinates are logical x2 pixels.
const sky = [1618168, 1938102, 43488, 16316528, 1628316, 3270903, 3576979, 6999725, 14594155, 8562616, 16026508, 1052688, 13952747, 15268088, 1628316, 2631752, 4079166];
const skyColor = (type) => `#${(sky[type] ?? sky[16]).toString(16).padStart(6, '0')}`;
const vertical = [[2,3,4,6], [1,2,3,6], [1,2,5,8,10], [0,0,2], [1,2,3,7], [4,6,10,15], [2,3,4,7,10], [3,4,5,6], [1,2,4,8], [2,3,5,8], [0,2], [2,3,6], [2,3,4], [5], [2,3,4,6], [2,3], [2,3,4,6]];
function backgroundLayout(type, height, h, mapId = -1) {
  const g = Math.trunc(height * 2 / 3), y = [];
  switch (type) {
    case 0: y[0]=g-h[0]+70; y[1]=y[0]-h[1]+20; y[2]=y[1]-h[2]+30; y[3]=y[2]-h[3]+50; break;
    case 1: y[0]=g-h[0]+120; y[1]=y[0]-h[1]+40; y[2]=y[1]-90; y[3]=y[2]-25; break;
    case 2: y[0]=g-h[0]+150; y[1]=y[0]-h[1]-60; y[2]=y[1]-h[2]-40; y[3]=y[2]-h[3]-10; y[4]=y[3]-h[4]; break;
    case 3: y[0]=g-h[0]+10; y[1]=y[0]+80; y[2]=y[1]-h[2]-10; break;
    case 4: y[0]=g-h[0]+130; y[1]=y[0]-h[1]; y[2]=y[1]-h[2]-20; y[3]=y[1]-h[2]-80; break;
    case 5: y[0]=g-h[0]+40; y[1]=y[0]-h[1]+10; y[2]=y[1]-h[2]+15; y[3]=y[2]-h[3]+50; break;
    case 6: y[0]=g-h[0]+100; y[1]=y[0]-h[1]-30; y[2]=y[1]-h[2]+10; y[3]=y[2]-h[3]+15; y[4]=y[3]-h[4]+15; break;
    case 7: y[0]=g-h[0]+20; y[1]=y[0]-h[1]+15; y[2]=y[1]-h[2]+20; y[3]=y[1]-h[2]-10; break;
    case 8: y[0]=g+47-(mapId===103?100:0); y[1]=y[0]-h[1]-10; y[2]=y[1]-h[2]+40; y[3]=y[2]-h[3]+10; break;
    case 9: y[0]=g-h[0]+100; y[1]=y[0]-h[1]+22; y[2]=y[1]-h[2]+50; y[3]=y[2]-h[3]; break;
    case 10: y[0]=g-h[0]-45; y[1]=y[0]-h[1]-10; break;
    case 11: y[0]=g-h[0]+60; y[1]=y[0]-h[1]+5; y[2]=y[1]-h[2]-15; break;
    case 12: y.push(g+40,g,g-40); break;
    case 13: y.push(g-80); break;
    case 15: y.push(g-20,g-100); break;
    default: y[0]=g-h[0]+75; y[1]=y[0]-h[1]+50; y[2]=y[1]-h[2]+50; y[3]=y[2]-h[3]+90;
  }
  return y;
}
function backgroundLayers(type) { return vertical[type] ?? vertical[16]; }
function backgroundPosition(type, layer, baseY, cameraX, cameraY, viewportHeight, width, tick) {
  const xShifts = type===0||type>=14 ? [1,3,5,7] : [1,2,3,7,8];
  if (type===11) xShifts[2]=0;
  const drift = (type===2&&layer===2||type===6&&layer===0||type===12&&layer===0) ? tick*2 : (type===4&&layer===1||type===12&&layer===1) ? tick : 0;
  const shift = backgroundLayers(type)[layer], xShift=xShifts[layer];
  const translate = type===3 ? -(cameraY-(325-Math.trunc(viewportHeight*2/3))) : type===10 ? -(cameraY-(380-Math.trunc(viewportHeight*2/3))) : 0;
  return { x: xShift ? -(((Math.trunc(cameraX)+drift)>>xShift)%width) : 0, y: baseY-(shift>0 ? Math.min(Math.trunc(cameraY),Math.trunc(viewportHeight))>>shift : 0)+translate };
}
function fillBackgroundBottom(type, layer) {
  const layers = {1:[0],2:[0,1,2,4],3:[0,2],4:[0,1,2],5:[],6:[0,1,3,4],7:[0,3],9:[0,3],10:[1]};
  return !layers[type] || layers[type].includes(layer);
}


class BotPreview {
  constructor(canvas) {
    this.canvas = canvas;
    this.ctx = canvas.getContext('2d');
    this.images = new Map();
    this.monsters = new Map();
    this.generation = 0;
    this.motion = new Map();
    this.hurt = new Map();
    this.paused = false;
    document.getElementById('preview-pause').onclick = () => {
      this.paused = !this.paused;
      const button = document.getElementById('preview-pause');
      button.textContent = this.paused ? 'Tiếp tục hình' : 'Tạm dừng hình';
      button.setAttribute('aria-pressed', String(this.paused));
      this.message(this.paused ? 'Đã tạm dừng hình · Bot vẫn hoạt động' : '');
    };
    document.addEventListener('visibilitychange', () => {
      if (!document.hidden) this.nextFetch = 0;
    });
    document.getElementById('preview-fullscreen')?.addEventListener('click', () => {
      const panel = document.getElementById('preview-section');
      if (document.fullscreenElement) void document.exitFullscreen();
      else void panel.requestFullscreen().catch(() => {});
    });
  }

  watch(id) {
    if (this.id === id) return;
    this.id = id;
    this.generation++;
    clearTimeout(this.timer);
    this.controller?.abort();
    this.scene = this.map = null;
    this.mapId = null;
    this.effects = [];
    this.motion.clear();
    this.hurt.clear();
    this.attack = null;
    this.camera = null;
    this.loading = false;
    this.nextFetch = 0;
    this.paused = false;
    const button = document.getElementById('preview-pause');
    button.textContent = 'Tạm dừng hình';
    button.setAttribute('aria-pressed', 'false');
    if (id) {
      this.animationPromise ||= fetch('/api/preview/animations').then(response => {
        if (!response.ok) throw new Error('animations');
        return response.json();
      }).then(data => { this.animations = data; }).catch(() => { this.animationPromise = null; });
      this.message('Đang tải preview…'); this.tick();
    }
  }

  message(text) {
    const node = document.getElementById('preview-message');
    node.textContent = text;
    node.hidden = !text;
  }

  tick() {
    if (!this.id) return;
    if (!document.hidden && !this.paused) {
      if (!this.loading && Date.now() >= this.nextFetch) void this.fetchScene();
      this.draw();
    }
    this.timer = setTimeout(() => this.tick(), document.hidden ? 1000 : 40);
  }

  async fetchScene() {
    const generation = this.generation;
    this.loading = true;
    const controller = this.controller = new AbortController();
    const timeout = setTimeout(() => controller.abort(), 4000);
    try {
      const response = await fetch(`/api/bots/${encodeURIComponent(this.id)}/preview`, {signal:controller.signal});
      if (response.status === 404) throw new Error('restart');
      if (!response.ok) throw new Error(`HTTP ${response.status}`);
      const scene = await response.json();
      if (generation !== this.generation || this.paused) return;
      const sameMap = this.scene?.map_id === scene.map_id && this.scene?.zone === scene.zone;
      const previous = new Map(sameMap ? this.scene.mobs.map(mob => [mob.mob_id, mob.hp]) : []);
      for (const mob of scene.mobs) {
        if (previous.has(mob.mob_id) && previous.get(mob.mob_id) > mob.hp) {
          this.effects.push({x:mob.x + 30, y:mob.y - 30, text:`−${previous.get(mob.mob_id) - mob.hp}`, until:performance.now() + 800});
          this.hurt.set(mob.mob_id, performance.now() + 200);
        }
      }
      if (sameMap && scene.hp < this.scene.hp) this.effects.push({x:scene.x - 28, y:scene.y - 50,
        text:`−${this.scene.hp - scene.hp}`, color:'#ffb1a3', until:performance.now() + 800});
      if (!sameMap) { this.attack = null; this.effects = []; this.motion.clear(); this.camera = null; }
      if ((!sameMap || scene.attack_seq !== this.scene.attack_seq) && scene.attack?.seq && scene.attack.age < 1 && scene.status === 'running' && scene.ready) {
        this.attack = {...scene.attack, started:performance.now() - Math.min(100, scene.attack.age * 1000)};
      }
      this.scene = scene;
      this.message(scene.map_id < 0 ? 'Bot chưa vào map' : scene.status !== 'running' || !scene.ready
        ? 'Bot chưa kết nối · Vị trí cuối đã nhận' : '');
      document.getElementById('preview-world').textContent = scene.map_id < 0 ? 'Chưa vào map'
        : `${scene.map_name || 'Map'} · ID ${scene.map_id} · Khu ${scene.zone} · (${scene.x}, ${scene.y})`;
      document.getElementById('preview-action').textContent = scene.action;
      const target = scene.mobs.find(mob => mob.mob_id === scene.target);
      document.getElementById('preview-target').textContent = target ? `${target.name} #${target.mob_id} · HP ${target.hp}/${target.max_hp}` : 'Chưa chọn quái';
      if (this.mapId !== scene.map_id) {
        this.mapId = scene.map_id;
        this.map = null;
        if (scene.map_id >= 0) void fetch(`/assets/map/${scene.map_id}`).then(response => {
          if (!response.ok) throw new Error('Thiếu địa hình');
          return response.json();
        }).then(map => {
          if (generation === this.generation && this.mapId === scene.map_id) this.map = map;
        }).catch(() => {});
      }
    } catch (error) {
      if (generation === this.generation && !this.paused) this.message(error.message === 'restart'
        ? 'Cần mở lại Bot Manager để nạp Preview. Các bot hiện tại vẫn đang hoạt động.'
        : 'Mất kết nối preview · Đang thử lại…');
    } finally {
      clearTimeout(timeout);
      if (generation === this.generation) {
        this.loading = false;
        this.nextFetch = Date.now() + 250;
      }
    }
  }

  image(url) {
    if (!this.images.has(url)) {
      if (this.images.size >= 256) this.images.delete(this.images.keys().next().value);
      const image = new Image();
      image.src = url;
      this.images.set(url, image);
    }
    const image = this.images.get(url);
    return image.complete && image.naturalWidth ? image : null;
  }

  monster(id) {
    if (!this.monsters.has(id)) {
      this.monsters.set(id, null);
      void fetch(`/assets/monster/${id}.json`).then(response => response.ok ? response.json() : null)
        .then(data => this.monsters.set(id, data)).catch(() => {});
    }
    return this.monsters.get(id);
  }

  label(text, x, y, color = '#fff8df') {
    const c = this.ctx;
    c.font = 'bold 9px Tahoma, sans-serif';
    c.textAlign = 'center';
    c.lineWidth = 2;
    c.strokeStyle = '#253c40';
    c.strokeText(text, x, y);
    c.fillStyle = color;
    c.fillText(text, x, y);
  }

  marker(x, y, color, radius = 6) {
    const c = this.ctx;
    c.fillStyle = color;
    c.beginPath(); c.arc(x, y - radius, radius, 0, Math.PI * 2); c.fill();
  }

  bar(x, y, value, max, color) {
    const c = this.ctx;
    c.fillStyle = '#263938'; c.fillRect(x - 20, y, 40, 4);
    c.fillStyle = color; c.fillRect(x - 19, y + 1, 38 * Math.max(0, Math.min(1, max ? value / max : 0)), 2);
  }

  position(key, x, y, now) {
    let motion = this.motion.get(key);
    if (!motion) {
      motion = {x, y, fromX:x, fromY:y, toX:x, toY:y, started:now, duration:0, direction:1};
      this.motion.set(key, motion);
    }
    if (motion.toX !== x || motion.toY !== y) {
      const distance = Math.hypot(x - motion.x, y - motion.y);
      if (Math.abs(x - motion.x) > 1) motion.direction = x > motion.x ? 1 : -1;
      Object.assign(motion, {fromX:motion.x, fromY:motion.y, toX:x, toY:y, started:now,
        duration:Math.min(450, Math.max(120, distance * 2))});
    }
    const progress = motion.duration ? Math.min(1, (now - motion.started) / motion.duration) : 1;
    motion.x = motion.fromX + (motion.toX - motion.fromX) * progress;
    motion.y = motion.fromY + (motion.toY - motion.fromY) * progress;
    motion.moving = progress < 1;
    return motion;
  }

  ground(x, y) {
    if (!this.map || !this.animations?.collision) return y;
    const col = Math.max(0, Math.min(this.map.width - 1, Math.floor(x / 24)));
    const flags = this.animations.collision[this.scene.tile_set] || {};
    for (let row = Math.max(0, Math.floor(y / 24)); row < this.map.height; row++) {
      if ((flags[this.map.tiles[row * this.map.width + col]] || 0) & 2) return row * 24;
    }
    return this.map.height * 24;
  }

  shadow(x, y, size = 12) {
    const c = this.ctx;
    c.fillStyle = '#192c3038';
    c.beginPath(); c.ellipse(x, y + 2, size, 3, 0, 0, Math.PI * 2); c.fill();
  }

  character(parts, x, y, direction, pose) {
    const c = this.ctx, placements = this.animations?.poses[pose] || this.animations?.poses[0];
    if (!placements || !parts?.some(part => part.length)) return false;
    c.save(); c.translate(Math.round(x), Math.round(y)); c.scale(direction, 1);
    let drawn = false;
    parts.forEach((part, index) => {
      const placement = placements[index];
      const frame = part[placement[0]] || part[0];
      if (!frame || frame[0] <= 0) return;
      const image = this.image(`/assets/icon/${frame[0]}.png`);
      if (image) {
        c.drawImage(image, placement[1] + frame[1], -placement[2] + frame[2], image.naturalWidth / 3, image.naturalHeight / 3);
        drawn = true;
      }
    });
    c.restore();
    return drawn;
  }

  strip(name, x, y, direction, now, frame = null, bottom = true) {
    const count = this.scene.named?.[name] || this.animations?.named[name];
    if (!count) return;
    const image = this.image(`/assets/named/${name}.png`);
    if (!image) return;
    const height = image.naturalHeight / count, width = image.naturalWidth;
    const index = frame === null ? Math.floor(now / 80) % count : frame % count;
    const c = this.ctx;
    c.save(); c.translate(Math.round(x), Math.round(y)); c.scale(direction, 1);
    c.drawImage(image, 0, index * height, width, height, -width / 6, -height / (bottom ? 3 : 6), width / 3, height / 3);
    c.restore();
  }

  back(scene, x, y, direction, moving, airborne, now) {
    const frames = scene.back_frames || [];
    if (!frames.length) return;
    const dwarf = scene.back >= 125 && scene.back <= 131 && frames.length === 8;
    const frame = dwarf ? airborne ? 3 : moving ? 4 + Math.floor(now / 80) % 4 : Math.floor(now / 140) % 4
      : Math.floor(now / (moving ? 80 : 180)) % frames.length;
    const image = this.image(`/assets/icon/${frames[frame]}.png`);
    if (!image) return;
    const c = this.ctx;
    c.save(); c.translate(Math.round(x), Math.round(y)); c.scale(direction, 1);
    c.drawImage(image, -8 - image.naturalWidth / 6, -18 - image.naturalHeight / 6, image.naturalWidth / 3, image.naturalHeight / 3);
    c.restore();
  }

  background(width, height, cameraX, cameraY) {
    const type = this.scene.background || 0, c = this.ctx;
    c.fillStyle = skyColor(type); c.fillRect(0, 0, width, height);
    const images = backgroundLayers(type).map((_, index) => this.image(`/assets/background/b${type}${index}.png`));
    const heights = images.map(image => image ? image.naturalHeight / 3 : 0);
    const positions = backgroundLayout(type, height, heights, this.scene.map_id);
    this.backgroundColors ||= new WeakMap();
    for (let index = images.length - 1; index >= 0; index--) {
      const image = images[index]; if (!image) continue;
      const bw = image.naturalWidth / 3, bh = heights[index];
      const pos = backgroundPosition(type, index, positions[index], cameraX, cameraY, height, bw, Math.floor(performance.now() / 20));
      let colors = this.backgroundColors.get(image);
      if (!colors) {
        const sample = document.createElement('canvas'); sample.width = 1; sample.height = 2;
        const context = sample.getContext('2d');
        context.drawImage(image, Math.floor(image.naturalWidth / 2), 0, 1, 1, 0, 0, 1, 1);
        context.drawImage(image, Math.floor(image.naturalWidth / 2), image.naturalHeight - 1, 1, 1, 0, 1, 1, 1);
        const rgba = context.getImageData(0, 0, 1, 2).data;
        colors = [0, 4].map(offset => rgba[offset + 3] ? `rgb(${rgba[offset]},${rgba[offset + 1]},${rgba[offset + 2]})` : '');
        this.backgroundColors.set(image, colors);
      }
      if (index === images.length - 1 && colors[0]) { c.fillStyle = colors[0]; c.fillRect(0, 0, width, Math.max(0, pos.y)); }
      if (fillBackgroundBottom(type, index) && colors[1]) { c.fillStyle = colors[1]; c.fillRect(0, pos.y + bh, width, Math.max(0, height - pos.y - bh)); }
      for (let x = pos.x - bw; x < width; x += bw) c.drawImage(image, Math.round(x), Math.round(pos.y), bw, bh);
    }
  }

  skillEffect(frame, x, y, direction, tick) {
    if (!frame) return;
    const c = this.ctx;
    c.save(); c.translate(x, y); c.scale(direction, 1);
    for (const [id, dx, dy] of frame.effects) {
      const effect = this.animations?.effects[id];
      const part = effect?.[tick % effect.length];
      if (!part) continue;
      const image = this.image(`/assets/icon/${part[0]}.png`);
      if (image) c.drawImage(image, dx + part[1] - image.naturalWidth / 6, dy + part[2] - image.naturalHeight / 6, image.naturalWidth / 3, image.naturalHeight / 3);
    }
    c.restore();
  }

  draw() {
    const scene = this.scene, c = this.ctx;
    const width = Math.round(this.canvas.clientWidth), height = Math.round(this.canvas.clientHeight);
    if (!width || !height) return;
    const ratio = Math.min(window.devicePixelRatio || 1, 2);
    if (this.canvas.width !== Math.round(width * ratio) || this.canvas.height !== Math.round(height * ratio)) {
      this.canvas.width = Math.round(width * ratio); this.canvas.height = Math.round(height * ratio);
    }
    c.setTransform(ratio, 0, 0, ratio, 0, 0);
    c.imageSmoothingEnabled = false;
    const sky = c.createLinearGradient(0, 0, 0, height);
    sky.addColorStop(0, '#8ebbc3'); sky.addColorStop(1, '#dae5b9');
    c.fillStyle = sky; c.fillRect(0, 0, width, height);
    if (!scene || scene.map_id < 0) return;
    const now = performance.now(), person = this.position('self', scene.x, scene.y, now);
    const target = scene.mobs.find(mob => mob.mob_id === scene.target && mob.hp > 0);
    const ground = this.ground(person.x, person.y), airborne = ground - person.y > 28;
    if (target && !person.moving) person.direction = target.x >= scene.x ? 1 : -1;
    const attackTick = this.attack ? Math.floor((now - this.attack.started) / 20) : -1;
    const frames = this.animations?.skills[this.attack?.skill]?.[airborne ? 1 : 0];
    const attacking = scene.ready && scene.status === 'running' && attackTick >= 0 && attackTick < (frames?.length || 18);
    const skillFrame = attacking ? frames?.[attackTick] : null;
    const pose = scene.hp <= 0 ? 23 : attacking ? skillFrame?.pose ?? (24 + Math.floor(attackTick / 6) % 3)
      : airborne ? person.toY < person.fromY ? 7 : 12 : person.moving ? 2 + Math.floor(now / 70) % 5 : Math.floor(now / 180) % 2;
    const points = [{x:scene.x, y:scene.y}, ...scene.mobs, ...scene.npcs, ...scene.items,
      ...scene.waypoints.map(point => ({x:point.bounds[2], y:point.bounds[3]}))];
    const mapWidth = this.map ? this.map.width * 24 : Math.max(600, ...points.map(point => point.x + 80));
    const mapHeight = this.map ? this.map.height * 24 : Math.max(300, ...points.map(point => point.y + 60));
    const follow = document.getElementById('preview-follow').checked;
    const zoom = follow ? (width < 550 ? 1.4 : 2) : Math.min(width / mapWidth, height / mapHeight);
    const wantedX = follow ? Math.max(0, Math.min(mapWidth - width / zoom, person.x - width / zoom / 2)) : 0;
    const wantedY = follow ? Math.max(0, Math.min(mapHeight - height / zoom, person.y - height / zoom * .66)) : 0;
    if (!this.camera || this.camera.follow !== follow) this.camera = {x:wantedX, y:wantedY, follow};
    this.camera.x += (wantedX - this.camera.x) * .22;
    this.camera.y += (wantedY - this.camera.y) * .22;
    const cameraX = this.camera.x, cameraY = this.camera.y;
    c.save();
    if (!follow) c.translate((width - mapWidth * zoom) / 2, (height - mapHeight * zoom) / 2);
    c.scale(zoom, zoom);
    this.background(width / zoom, height / zoom, cameraX, cameraY);
    c.translate(-Math.round(cameraX), -Math.round(cameraY));
    if (this.map) {
      const sheet = scene.tile_set >= 14 ? this.image(`/assets/tileset/${scene.tile_set}.png`) : null;
      for (let row = 0; row < this.map.height; row++) for (let col = 0; col < this.map.width; col++) {
        const tile = this.map.tiles[row * this.map.width + col];
        if (!tile || (follow && (col * 24 < cameraX - 24 || col * 24 > cameraX + width / zoom || row * 24 < cameraY - 24 || row * 24 > cameraY + height / zoom))) continue;
        if (sheet) c.drawImage(sheet, 0, (tile - 1) * 24, 24, 24, col * 24, row * 24, 24, 24);
        else {
          const image = scene.tile_set < 14 ? this.image(`/assets/tile/${scene.tile_set}/${tile}.png`) : null;
          if (image) c.drawImage(image, col * 24, row * 24, image.naturalWidth / 3, image.naturalHeight / 3);
          else { c.fillStyle = '#71865c'; c.fillRect(col * 24, row * 24, 24, 24); }
        }
      }
    } else {
      c.strokeStyle = '#597c6e33'; c.lineWidth = 1 / zoom;
      c.beginPath();
      for (let x = 0; x < mapWidth; x += 48) { c.moveTo(x, 0); c.lineTo(x, mapHeight); }
      for (let y = 0; y < mapHeight; y += 48) { c.moveTo(0, y); c.lineTo(mapWidth, y); }
      c.stroke();
      this.label('Sơ đồ tọa độ · Chưa có địa hình map', mapWidth / 2, 20);
    }
    for (const point of scene.waypoints) {
      const [x1, y1, x2, y2] = point.bounds;
      c.fillStyle = '#ffe28a44'; c.fillRect(x1, y1, Math.max(8, x2 - x1), Math.max(8, y2 - y1));
      this.label(`› ${point.name}`, (x1 + x2) / 2, y1 - 10, '#ffe28a');
    }
    for (const npc of scene.npcs) {
      this.shadow(npc.x, npc.y);
      if (!this.character(npc.parts, npc.x, npc.y, 1, Math.floor(now / 220) % 2)) this.marker(npc.x, npc.y, '#955cbe', 9);
      this.label(npc.name, npc.x, npc.y - 53, '#ffe6a1');
    }
    for (const item of scene.items) {
      this.shadow(item.x, item.y, 5);
      const image = item.icon_id >= 0 ? this.image(`/assets/icon/${item.icon_id}.png`) : null;
      if (image) c.drawImage(image, item.x - image.naturalWidth / 6, item.y - image.naturalHeight / 3 - 2 + Math.sin(now / 220 + item.map_id) * 2, image.naturalWidth / 3, image.naturalHeight / 3);
      else this.marker(item.x, item.y, '#ffc84d', 4);
    }
    for (const mob of scene.mobs) {
      const alive = mob.hp > 0 && ![0, 1].includes(mob.status);
      if (!alive) continue;
      const monster = this.monster(mob.template_id), image = this.image(`/assets/monster/${mob.template_id}.png`);
      this.shadow(mob.x, this.ground(mob.x, mob.y), 11);
      if (monster?.frames?.length && image) {
        const injured = (this.hurt.get(mob.mob_id) || 0) > now;
        const frame = monster.frames[injured ? Math.min(5, monster.frames.length - 1) : Math.floor(now / 180) % Math.min(4, monster.frames.length)];
        c.save(); c.translate(mob.x, mob.y); c.scale(person.x < mob.x ? -1 : 1, 1);
        for (const part of frame) {
          const sprite = monster.sprites.find(sprite => sprite.id === part.sprite_id);
          if (sprite) c.drawImage(image, sprite.x * 3, sprite.y * 3, sprite.w * 3, sprite.h * 3,
            part.dx, part.dy, sprite.w, sprite.h);
        }
        c.restore();
      } else this.marker(mob.x, mob.y, '#b65f46', 9);
      if (mob.mob_id === scene.target) {
        c.strokeStyle = '#ffdf51'; c.lineWidth = 2;
        c.beginPath(); c.ellipse(mob.x, mob.y + 2, 19, 6, 0, 0, Math.PI * 2); c.stroke();
      }
      if (mob.mob_id === scene.target || document.getElementById('preview-names')?.checked) {
        this.label(`${mob.name}`, mob.x, mob.y - 50, mob.mob_id === scene.target ? '#ffe28a' : '#fff8df');
        this.bar(mob.x, mob.y - 44, mob.hp, mob.max_hp, '#e57159');
      }
    }
    for (const actor of scene.actors || []) {
      const position = this.position(`actor:${actor.id}`, actor.x, actor.y, now);
      this.shadow(position.x, this.ground(position.x, position.y), actor.companion ? 9 : 12);
      const actorPose = actor.hp <= 0 ? 23 : position.moving ? 2 + Math.floor(now / 70) % 5 : Math.floor(now / 180) % 2;
      this.character(actor.parts, position.x, position.y, position.direction, actorPose);
      if (actor.companion) {
        const mini = scene.equipment?.find(item => item.slot === 11);
        this.label(mini?.name || actor.name.trim() || 'Pet', position.x, position.y - 50, '#d9c2ff');
      }
    }
    const direction = person.direction;
    const playerX = person.x + (target && Math.abs(target.x - person.x) < 24 ? -direction * 22 : 0);
    const playerY = person.y;
    if (ground - person.y < 250) this.shadow(playerX, ground, 13);
    const equipment = scene.equipment || [];
    const mount = equipment.find(item => [23,24].includes(item.type) && item.part >= 0);
    const mounted = mount && airborne && !attacking;
    const mountCount = scene.named?.[`mount_${mount?.part}_0`] || this.animations?.named[`mount_${mount?.part}_0`] || 1;
    const mountFrame = mountCount === 12 && mount.part >= 11 && mount.part <= 16 ? 4 + Math.floor(now / 80) % 4 : Math.floor(now / 80) % mountCount;
    const mountY = playerY + (mountCount === 12 ? mount?.part === 11 ? -17 : mount?.part === 12 ? 31 : 0 : 0);
    if (scene.aura >= 0) this.strip(`aura_${scene.aura}_0`, playerX, playerY, direction, now);
    if (scene.set_effect >= 0) this.strip(`set_eff_${scene.set_effect}_0`, playerX, playerY + 3, direction, now);
    if (mounted) this.strip(`mount_${mount.part}_0`, playerX, mountY, direction, now, mountFrame, false);
    this.back(scene, playerX, playerY, direction, person.moving, airborne, now);
    if (scene.hat >= 0) this.strip(`hat_sau_${scene.hat}`, playerX, playerY - 32, direction, now);
    let drewPlayer = this.character(scene.parts, playerX, playerY, direction, mounted ? 12 : pose);
    if (!drewPlayer) for (const layer of scene.character_layers) {
      const image = this.image(`/assets/icon/${layer.icon_id}.png`);
      if (image) {
        c.drawImage(image, playerX + (layer.x - 96) / 3, playerY + (layer.y - 168) / 3, image.naturalWidth / 3, image.naturalHeight / 3);
        drewPlayer = true;
      }
    }
    if (!drewPlayer) this.marker(playerX, playerY, '#2f8f65', 10);
    if (mounted) this.strip(`mount_${mount.part}_1`, playerX, mountY, direction, now, mountFrame, false);
    if (scene.hat >= 0) this.strip(`hat_truoc_${scene.hat}`, playerX, playerY - 32, direction, now);
    if (scene.set_effect >= 0) this.strip(`set_eff_${scene.set_effect}_1`, playerX, playerY + 8, direction, now);
    if (scene.aura >= 0) this.strip(`aura_${scene.aura}_1`, playerX, playerY + 2, direction, now);
    this.label(scene.name, playerX, playerY - 61, '#d0ffd3');
    if (attacking) {
      this.skillEffect(skillFrame, playerX, playerY, direction, attackTick);
      // The fallback arc is used only while the skill sprite data is unavailable.
      if (!skillFrame) {
        c.strokeStyle = '#fff3ae'; c.lineWidth = 2;
        c.beginPath(); c.arc(playerX + direction * 17, playerY - 23, 16, -1.1, 1.1); c.stroke();
      }
      const hit = scene.mobs.find(mob => mob.mob_id === this.attack.target);
      if (hit && attackTick >= 4 && attackTick < 9) {
        const radius = 8 + (attackTick - 4) * 3;
        c.strokeStyle = '#ffef9b'; c.lineWidth = 2;
        c.beginPath(); c.arc(hit.x, hit.y - 18, radius, 0, Math.PI * 2); c.stroke();
      }
    }
    if (scene.pet_follow) {
      const pet = scene.pet_follow, image = this.image(`/assets/icon/${pet.icon}.png`);
      const position = this.position('pet', playerX - direction * (Math.max(32, pet.width) / 2 + 20), playerY - 40, now);
      const frame = pet.frames[Math.floor(now / 60) % pet.frames.length] || 0;
      if (image && pet.width > 0 && pet.height > 0) {
        c.save(); c.translate(position.x, position.y + Math.sin(now / 180) * 2); c.scale(direction, 1);
        c.drawImage(image, 0, frame * pet.height * 3, pet.width * 3, pet.height * 3, -pet.width / 2, -pet.height / 2, pet.width, pet.height);
        c.restore();
      }
    }
    this.effects = this.effects.filter(effect => effect.until > performance.now());
    for (const effect of this.effects) this.label(effect.text, effect.x, effect.y - (800 - effect.until + performance.now()) / 35, effect.color || '#ffeb89');
    c.restore();
    const setText = (id, text) => { const node = document.getElementById(id); if (node && node.textContent !== text) node.textContent = text; };
    setText('preview-hud-name', scene.name);
    setText('preview-hud-hp', `HP ${scene.hp.toLocaleString('vi-VN')} / ${scene.max_hp.toLocaleString('vi-VN')}`);
    setText('preview-hud-ki', `KI ${scene.mp.toLocaleString('vi-VN')} / ${scene.max_mp.toLocaleString('vi-VN')}`);
    for (const [type,value,max] of [['hp',scene.hp,scene.max_hp],['ki',scene.mp,scene.max_mp]]) {
      const bar = document.getElementById(`preview-hud-${type}-fill`);
      if (bar) bar.style.width = `${Math.max(0, Math.min(100, max ? value / max * 100 : 0))}%`;
    }
    setText('preview-hud-motion', scene.hp <= 0 ? 'Đã ngã xuống' : attacking ? 'Đang ra đòn' : mounted ? 'Đang cưỡi thú' : airborne ? 'Đang bay' : person.moving ? 'Đang chạy' : 'Đang đứng');
    setText('preview-hud-equipment', equipment.filter(item => item.slot >= 8).map(item => item.name).join(' · '));
  }
}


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
let itemSelectionMode = false;
const selectedBagItems = new Map();
let discardingRequest = false;

async function request(path, options = {}) {
  const response = await fetch(path, {headers:{'Content-Type':'application/json'}, ...options});
  const data = await response.json();
  if (!response.ok) throw new Error(data.error || `HTTP ${response.status}`);
  return data;
}

function showView(next) {
  closeItemInspector();
  view = next;
  syncPreview();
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

function weakerActivationItems(bot) {
  const chosen = $('activation-set-filter').value;
  const items = (bot.activation_sets || []).filter(group => !chosen || `${group.id}:${group.gender}` === chosen)
    .flatMap(group => group.weaker || []);
  return [...new Map(items.map(item => [`${item.location}:${item.slot}`, item])).values()];
}

function renderActivationSets(bot) {
  const container = $('activation-set-results'), select = $('activation-set-filter');
  const groups = bot.activation_sets || [];
  if (select.dataset.bot !== bot.id) { select.value = ''; select.dataset.bot = bot.id; }
  const key = group => `${group.id}:${group.gender}`;
  const races = ['Trái Đất', 'Namếc', 'Xayda'];
  const optionsVersion = JSON.stringify(groups.map(group => [key(group), group.name]));
  if (select.dataset.version !== optionsVersion) {
    const previous = select.value;
    select.innerHTML = '<option value="">Tất cả set</option>' + groups.map(group =>
      `<option value="${esc(key(group))}">${esc(group.name)} · ${esc(races[group.gender] || '')}</option>`).join('');
    select.value = groups.some(group => key(group) === previous) ? previous : '';
    select.dataset.version = optionsVersion;
  }
  select.disabled = !groups.length;
  const weaker = weakerActivationItems(bot), discard = $('discard-weaker-activation');
  discard.disabled = bot.status !== 'running' || Boolean(bot.discarding || bot.filtering || discardingRequest) || !weaker.length;
  discard.textContent = `Bỏ ${weaker.length} món kích hoạt yếu hơn`;
  fill('activation-set-status', Number(bot.box_capacity) > 0
    ? 'So sánh chỉ số chính từ đồ đang mặc, hành trang và dữ liệu rương đã tải. Không tính chỉ số phụ hoặc phần trăm cộng thêm.'
    : 'Chưa nhận dữ liệu rương: kết quả hiện xét đồ đang mặc và hành trang. Cho bot đứng gần rương trong nhà rồi bấm Tải lại rương.');
  const version = JSON.stringify([bot.id, groups, bot.bag_details, bot.box_details, bot.worn_details, select.value]);
  if (container.dataset.version === version) return;
  container.dataset.version = version;
  const types = ['Áo', 'Quần', 'Găng', 'Giày', 'Rada'];
  const stats = ['Giáp', 'HP', 'Sức đánh', 'KI', 'Chí mạng'];
  const sources = {bag:bot.bag_details, box:bot.box_details, worn:bot.worn_details};
  const locations = {bag:'Hành trang', box:'Rương', worn:'Đang mặc'};
  container.innerHTML = groups.filter(group => !select.value || key(group) === select.value).map(group => {
    const count = group.pieces.filter(Boolean).length;
    return `<section class="activation-set-group"><h4>${esc(group.name)} · ${esc(races[group.gender] || '')} <small>${count}/5 món</small></h4>${group.pieces.map((piece, type) => {
      const item = piece && sources[piece.location]?.[piece.slot];
      if (!item) return `<div class="activation-set-piece missing"><strong>${types[type]}</strong><span>Chưa có</span></div>`;
      return `<div class="activation-set-piece">${itemIcon(item)}<div><strong>${types[type]} · ${esc(item.name)}</strong><small>${locations[piece.location]} · Ô ${Number(piece.slot) + 1}</small></div><b>${stats[type]} ${Number(piece.stat).toLocaleString('vi-VN')}${type === 4 ? '%' : ''}</b></div>`;
    }).join('')}</section>`;
  }).join('') || '<div class="empty-small">Chưa có đồ kích hoạt trong dữ liệu đồ đang mặc, hành trang và rương đã tải.</div>';
}

function renderItems(container, items, location, running, capacity = 0) {
  const entries = Object.values(items || {}).filter(item => Number(item.count) > 0);
  const size = Math.max(Number(capacity) || 0, ...entries.map(item => Number(item.slot) + 1), location === 'worn' ? 13 : 0);
  const version = JSON.stringify([items, size, inspectedItem, location === 'bag' && itemSelectionMode, location === 'bag' ? [...selectedBagItems.keys()] : []]);
  if (container.dataset.version === version) return;
  const focusSlot = container.contains(document.activeElement) ? document.activeElement.dataset.inspectSlot : null;
  container.dataset.version = version;
  container.innerHTML = Array.from({length:size}, (_, slot) => {
    const item = items?.[slot];
    const multi = location === 'bag' && itemSelectionMode;
    const checked = multi && selectedBagItems.has(slot);
    const chosen = inspectedItem?.location === location && inspectedItem.slot === slot && inspectedItem.bot === selected;
    const labels = ['Áo','Quần','Găng','Giày','Rada','Cải trang','Giáp tập','Bông tai','Cờ / lưng','Thú cưỡi','Pet theo','Pet nhỏ','Hào quang'];
    if (!item || Number(item.count) <= 0) return `<div class="item-slot empty-slot" title="${esc(location === 'worn' ? labels[slot] || 'Trang bị' : `Ô ${slot + 1} trống`)}" aria-label="Ô ${slot + 1} trống"><span>${location === 'worn' ? esc(labels[slot] || '') : ''}</span></div>`;
    const stars = (item.options || []).find(option => Number(option.id) === 107)?.param || 0;
    const set = activationSet(item);
    return `<button type="button" class="item-slot ${set ? 'has-set' : ''} ${chosen ? 'selected' : ''} ${multi ? 'selectable-item' : ''} ${checked ? 'batch-selected' : ''}" ${set ? `style="${set.style}"` : ''} data-inspect-location="${location}" data-inspect-slot="${slot}" aria-label="${esc(item.name)}${set ? ` · ${esc(set.name)}` : ''} · Ô ${slot + 1} · Số lượng ${esc(item.count)}" aria-pressed="${multi ? checked : chosen}" title="${esc(item.name)}${set ? ` · ${esc(set.name)}` : ''} · Ô ${slot + 1}"><span class="slot-art">${multi ? `<span class="slot-check" aria-hidden="true">${checked ? '✓' : ''}</span>` : ''}${itemIcon(item)}${Number(item.count) > 1 ? `<span class="slot-count">${esc(item.count)}</span>` : ''}${stars > 0 ? `<span class="slot-stars">${esc(stars)}★</span>` : ''}</span><span class="slot-name">${esc(item.name || `Vật phẩm #${item.id}`)}</span>${set ? `<span class="slot-set">${esc(set.name)}</span>` : ''}</button>`;
  }).join('') || '<div class="inventory-empty">Chưa nhận dữ liệu vật phẩm từ server.</div>';
  if (focusSlot !== null) container.querySelector(`[data-inspect-slot="${focusSlot}"]`)?.focus({preventScroll:true});
}

function updateItemSelection(bot) {
  if (!bot) return;
  let changed = false;
  for (const [slot, entry] of selectedBagItems) {
    const item = bot.bag_details?.[slot];
    if (!item || item.id !== entry.item_id || item.token !== entry.token || item.count !== entry.count) {
      selectedBagItems.delete(slot);
      changed = true;
    }
  }
  if (changed) fill('item-notice', 'Một số ô đã thay đổi; đã bỏ chọn các ô đó.');
  $('bag-selection-tools').hidden = !itemSelectionMode;
  const busy = discardingRequest || Boolean(bot.discarding) || Boolean(bot.filtering);
  $('toggle-item-selection').textContent = itemSelectionMode ? 'Xong chọn' : 'Chọn nhiều';
  $('toggle-item-selection').setAttribute('aria-pressed', String(itemSelectionMode));
  $('toggle-item-selection').disabled = busy;
  fill('bag-selection-count', bot.discarding ? 'Đang bỏ các ô đã chọn…' : `Đã chọn ${selectedBagItems.size} ô`);
  $('discard-selected-items').disabled = busy || bot.status !== 'running' || selectedBagItems.size === 0;
  $('select-all-items').disabled = $('clear-item-selection').disabled = busy;
}

function selectBagItem(item) {
  selectedBagItems.set(Number(item.slot), {slot:Number(item.slot), item_id:item.id, token:item.token, count:item.count, name:item.name});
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
  $('preview-section').hidden = tab !== 'preview';
  syncPreview();
  document.querySelectorAll('[data-tab]').forEach(button => button.classList.toggle('active', button.dataset.tab === tab));
  $('summary-section').hidden = tab !== 'overview';
  $('logs-section').hidden = !['overview','logs'].includes(tab);
  for (const name of ['config','character','quest','ai','trade']) $(`${name}-section`).hidden = tab !== name;
  $('main-panel')?.scrollTo?.({top:0});
}

const botPreview = new BotPreview($('bot-preview'));
function syncPreview() {
  botPreview.watch(view === 'manage' && activeTab === 'preview' ? selected : null);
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
  if (changedBot) { selectedBagItems.clear(); itemSelectionMode = false; inspectedItem = null; rendered = bot.id; logVersion = aiVersion = null; $('event-log').scrollTop = 0; populateConfig(bot); showTab('overview'); }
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
  fill('item-notice', bot.item_feedback || '');
  updateItemSelection(bot);
  renderItemInspector(bot);
  renderItems($('character-worn'), bot.worn_details, 'worn', bot.status === 'running');
  renderItems($('character-bag'), bot.bag_details, 'bag', bot.status === 'running', bot.bag_capacity);
  renderItems($('character-box'), bot.box_details, 'box', bot.status === 'running', bot.box_capacity);
  renderActivationSets(bot);
  positionItemInspector();
  const bagUsed = Object.keys(bot.bag_details || {}).length;
  const boxUsed = Object.keys(bot.box_details || {}).length;
  fill('bag-count', bot.bag_capacity ? `${bagUsed} / ${bot.bag_capacity} ô đã dùng` : `${bagUsed} vật phẩm`);
  fill('box-count', bot.box_capacity ? `${boxUsed} / ${bot.box_capacity} ô đã dùng` : 'Chưa nhận dữ liệu rương');
  $('filter-items').disabled = bot.status !== 'running' || Boolean(bot.filtering) || Boolean(bot.discarding);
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
    syncPreview();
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
  if (event.target.closest('#discard-weaker-activation') && selected) {
    const botId = selected, bot = bots.find(item => item.id === botId);
    if (!bot || bot.discarding || bot.filtering || discardingRequest) return;
    const entries = weakerActivationItems(bot);
    if (!entries.length) return;
    const list = entries.map(entry => {
      const item = (entry.location === 'bag' ? bot.bag_details : bot.box_details)?.[entry.slot];
      return `${entry.location === 'bag' ? 'Túi' : 'Rương'} ô ${entry.slot + 1}: ${item?.name || entry.item_id} · Chỉ số chính ${entry.stat}`;
    }).join('\n');
    if (!confirm(`Bỏ ${entries.length} món kích hoạt có chỉ số chính thấp hơn, kể cả đồ có sao? Giữ món tốt nhất, đồ bằng chỉ số và đồ đang mặc.\nBot sẽ về nhà lấy đồ yếu trong rương rồi ra ngoài bỏ.\n\n${list}`)) return;
    discardingRequest = true;
    renderActivationSets(bot);
    try {
      const result = await request(`/api/bots/${encodeURIComponent(botId)}/discard-weaker-activation`,
        {method:'POST', body:JSON.stringify({items:entries})});
      if (selected === botId) fill('item-notice', result.item_feedback);
    } catch (error) { if (selected === botId) fill('item-notice', error.message); }
    finally { discardingRequest = false; }
    await refresh();
    return;
  }
  const selectionControl = event.target.closest('#toggle-item-selection, #select-all-items, #clear-item-selection, #discard-selected-items');
  if (selectionControl && selected) {
    const bot = bots.find(item => item.id === selected);
    if (!bot || bot.discarding || bot.filtering || discardingRequest) return;
    if (selectionControl.id === 'toggle-item-selection') {
      itemSelectionMode = !itemSelectionMode;
      closeItemInspector();
      if (!itemSelectionMode) selectedBagItems.clear();
    } else if (selectionControl.id === 'select-all-items') {
      for (const item of Object.values(bot.bag_details || {})) selectBagItem(item);
    } else if (selectionControl.id === 'clear-item-selection') selectedBagItems.clear();
    else {
      const botId = selected;
      const entries = [...selectedBagItems.values()];
      if (!entries.length || !confirm(`Bỏ toàn bộ số lượng trong ${entries.length} ô đã chọn? Bao gồm cả đồ có set/sao.\n\n${entries.map(item => `Ô ${item.slot + 1}: ${item.name} × ${item.count}`).join('\n')}`)) return;
      discardingRequest = true;
      updateItemSelection(bot);
      try {
        const result = await request(`/api/bots/${encodeURIComponent(botId)}/discard-items`, {method:'POST', body:JSON.stringify({items:entries.map(({name, ...item}) => item)})});
        if (selected === botId) {
          selectedBagItems.clear();
          fill('item-notice', result.item_feedback);
        }
      } catch (error) { if (selected === botId) fill('item-notice', error.message); }
      finally { discardingRequest = false; }
      await refresh();
      return;
    }
    updateItemSelection(bot);
    renderItems($('character-bag'), bot.bag_details, 'bag', bot.status === 'running', bot.bag_capacity);
    return;
  }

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
      if (location === 'bag' && itemSelectionMode) {
        if (bot.discarding || bot.filtering || discardingRequest) return;
        if (selectedBagItems.has(slot)) selectedBagItems.delete(slot);
        else selectBagItem(item);
        updateItemSelection(bot);
        renderItems($('character-bag'), bot.bag_details, 'bag', bot.status === 'running', bot.bag_capacity);
        return;
      }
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
  if (event.target.closest('#load-box, [data-load-box]')) {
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
$('activation-set-filter').onchange = () => {
  const bot = bots.find(item => item.id === selected);
  if (bot) renderActivationSets(bot);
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
