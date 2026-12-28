const ICON_SPRITE = `
<svg width="0" height="0" style="position:absolute;overflow:hidden" aria-hidden="true">
  <symbol id="i-calendar-check" viewBox="0 0 24 24">
    <rect x="3.5" y="5" width="17" height="15.5" rx="3.5"/>
    <path d="M8 3v4M16 3v4M3.5 10h17"/>
    <path d="m8.3 15 2.4 2.3 4.8-4.9"/>
  </symbol>
  <symbol id="i-chat" viewBox="0 0 24 24">
    <path d="M4 6.5A2.5 2.5 0 0 1 6.5 4h11A2.5 2.5 0 0 1 20 6.5v6A2.5 2.5 0 0 1 17.5 15H11l-4.8 3.3 1-3.3H6.5A2.5 2.5 0 0 1 4 12.5z"/>
    <path d="M8 8.4h8M8 11.4h5"/>
  </symbol>
  <symbol id="i-play-box" viewBox="0 0 24 24">
    <rect x="3.5" y="6" width="17" height="14" rx="4"/>
    <path d="m8 3 2.4 3M16 3l-2.4 3"/>
    <path d="m10.2 10.3 4.6 2.7-4.6 2.7z"/>
  </symbol>
  <symbol id="i-box" viewBox="0 0 24 24">
    <path d="M21 16V8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16z"/>
    <path d="m3.3 7 8.7 5 8.7-5M12 22V12"/>
    <path d="m7.5 6.3 9 4.9"/>
  </symbol>
  <symbol id="i-settings" viewBox="0 0 24 24">
    <path d="M4 7h9M17 7h3M4 17h3M11 17h9"/>
    <circle cx="15" cy="7" r="2.2"/>
    <circle cx="9" cy="17" r="2.2"/>
  </symbol>
  <symbol id="i-pin" viewBox="0 0 24 24">
    <path d="M20 10c0 5.3-8 11-8 11S4 15.3 4 10a8 8 0 1 1 16 0Z"/>
    <circle cx="12" cy="10" r="2.6"/>
  </symbol>
  <symbol id="i-clock" viewBox="0 0 24 24">
    <circle cx="12" cy="12" r="8.6"/>
    <path d="M12 7.3v5.2l3.3 1.9"/>
  </symbol>
  <symbol id="i-refresh" viewBox="0 0 24 24">
    <path d="M3 12a9 9 0 0 1 9-9 9.75 9.75 0 0 1 6.74 2.74L21 8"/>
    <path d="M21 3v5h-5"/>
    <path d="M21 12a9 9 0 0 1-9 9 9.75 9.75 0 0 1-6.74-2.74L3 16"/>
    <path d="M8 16H3v5"/>
  </symbol>
  <symbol id="i-download" viewBox="0 0 24 24">
    <path d="M12 3v12m0 0 4-4m-4 4-4-4"/>
    <path d="M4 17v2a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-2"/>
  </symbol>
  <symbol id="i-log-out" viewBox="0 0 24 24">
    <path d="M10 4H6a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h4"/>
    <path d="m15 16 4-4-4-4M19 12H9"/>
  </symbol>
  <symbol id="i-chevron" viewBox="0 0 24 24">
    <path d="m9 5 7 7-7 7"/>
  </symbol>
  <symbol id="i-doc" viewBox="0 0 24 24">
    <path d="M14 3H6.5A1.5 1.5 0 0 0 5 4.5v15A1.5 1.5 0 0 0 6.5 21h11a1.5 1.5 0 0 0 1.5-1.5V8z"/>
    <path d="M14 3v5h5M9 12.5h6M9 16h4.5"/>
  </symbol>
  <symbol id="i-check" viewBox="0 0 24 24">
    <path d="m5 12.5 4.2 4.2L19 7"/>
  </symbol>
  <symbol id="i-circle" viewBox="0 0 24 24">
    <circle cx="12" cy="12" r="7.6"/>
  </symbol>
  <symbol id="i-zap" viewBox="0 0 24 24">
    <path d="m13 2-8.5 12.2H11l-1 7.8 8.5-12.2H12z"/>
  </symbol>
  <symbol id="i-radio" viewBox="0 0 24 24">
    <circle cx="12" cy="12" r="2"/>
    <path d="M7.8 7.8a6 6 0 0 0 0 8.4M16.2 7.8a6 6 0 0 1 0 8.4M4.9 4.9a10 10 0 0 0 0 14.2M19.1 4.9a10 10 0 0 1 0 14.2"/>
  </symbol>
  <symbol id="i-book-open" viewBox="0 0 24 24">
    <path d="M2.5 4.5H8a4 4 0 0 1 4 4v12a3 3 0 0 0-3-3H2.5zM21.5 4.5H16a4 4 0 0 0-4 4v12a3 3 0 0 1 3-3h6.5z"/>
  </symbol>
  <symbol id="i-crown" viewBox="0 0 24 24">
    <path d="M3.5 7.5 7.8 11 12 4.8 16.2 11l4.3-3.5-1.7 10H5.2z"/>
    <path d="M5.5 20h13"/>
  </symbol>
  <symbol id="i-star" viewBox="0 0 24 24">
    <path d="m12 3.2 2.7 5.6 6.1.9-4.4 4.3 1 6.1-5.4-2.9-5.4 2.9 1-6.1-4.4-4.3 6.1-.9z"/>
  </symbol>
  <symbol id="i-share" viewBox="0 0 24 24">
    <circle cx="18" cy="5" r="2.5"/>
    <circle cx="6" cy="12" r="2.5"/>
    <circle cx="18" cy="19" r="2.5"/>
    <path d="m8.2 10.8 7.6-4.5M8.2 13.2l7.6 4.5"/>
  </symbol>
  <symbol id="i-list" viewBox="0 0 24 24">
    <path d="M8.5 6h11M8.5 12h11M8.5 18h11"/>
    <path d="m3.5 6 1.1 1.1 2-2M3.5 12l1.1 1.1 2-2M3.5 18l1.1 1.1 2-2"/>
  </symbol>
  <symbol id="i-warning" viewBox="0 0 24 24">
    <path d="M12 3 2.8 19a1.4 1.4 0 0 0 1.2 2h16a1.4 1.4 0 0 0 1.2-2z"/>
    <path d="M12 9v5M12 17.5v.1"/>
  </symbol>
</svg>`;

const icon = (name, extra = "") =>
  `<svg class="icon ${extra}" aria-hidden="true"><use href="#i-${name}"></use></svg>`;

const statusBar = () => `
  <div class="statusbar">
    <span>11:33</span>
    <span class="status-icons" aria-label="信号、无线网络与电量">
      <svg width="17" height="12" viewBox="0 0 17 12" aria-hidden="true">
        <rect x="0.5" y="8" width="2.4" height="3.5" rx="0.8" fill="currentColor"/>
        <rect x="4.7" y="6" width="2.4" height="5.5" rx="0.8" fill="currentColor"/>
        <rect x="8.9" y="3.5" width="2.4" height="8" rx="0.8" fill="currentColor"/>
        <rect x="13.1" y="1" width="2.4" height="10.5" rx="0.8" fill="currentColor"/>
      </svg>
      <svg width="16" height="12" viewBox="0 0 16 12" aria-hidden="true" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round">
        <path d="M1.3 4.4a9.6 9.6 0 0 1 13.4 0M3.7 6.9a6.2 6.2 0 0 1 8.6 0M6.1 9.3a2.8 2.8 0 0 1 3.8 0"/>
        <circle cx="8" cy="10.7" r="0.75" fill="currentColor" stroke="none"/>
      </svg>
      <svg width="25" height="12" viewBox="0 0 25 12" aria-hidden="true">
        <rect x="0.8" y="0.9" width="20.8" height="10.2" rx="3" fill="none" stroke="currentColor" stroke-width="1.35"/>
        <rect x="2.9" y="3" width="16.6" height="6" rx="1.5" fill="currentColor"/>
        <rect x="23" y="4" width="1.8" height="4" rx="0.9" fill="currentColor"/>
      </svg>
    </span>
  </div>`;

const nav = (active) => {
  const items = [
    ["checkin", "calendar-check", "上班打卡"],
    ["tieba", "chat", "贴吧签到"],
    ["bilibili", "play-box", "B站助手"],
    ["heybox", "box", "小黑盒"],
    ["settings", "settings", "设置"],
  ];
  return `
    <div class="bottom-nav">
      <div class="nav-items">
        ${items.map(([id, ico, label]) => `
          <div class="nav-item ${id === active ? "active" : ""}">
            <span class="nav-pill">${icon(ico)}</span>
            <span>${label}</span>
          </div>`).join("")}
      </div>
      <div class="gesture"></div>
    </div>`;
};

const page = (active, title, extraClass, content) => `
  <div class="screen ${extraClass}">
    ${statusBar()}
    <header class="appbar"><h1>${title}</h1></header>
    <main class="content">${content}</main>
    ${nav(active)}
  </div>`;

const compactLogs = () => `
  <button class="link-card">
    <span class="tool-icon">${icon("doc")}</span>
    <span class="link-label">运行日志</span>
    <span class="link-meta">最近一次运行</span>
    ${icon("chevron")}
  </button>`;

const compactEmptyResult = () => `
  <section class="card result-card">
    <div class="card-head">
      <h2>签到结果</h2>
      <span class="meta">尚未执行</span>
    </div>
    <div class="empty-inline">
      <span class="empty-icon">${icon("list")}</span>
      <div>
        <div class="empty-title">还没有任务结果</div>
        <div class="empty-sub">点击上方按钮开始，完成状态会汇总在这里</div>
      </div>
    </div>
  </section>`;

const SCREENS = {};

SCREENS.checkin = page("checkin", "自动打卡", "", `
  <header class="appbar" style="display:none"></header>
  <section class="card checkin-hero">
    <div class="hero-top">
      <div>
        <div class="eyebrow">当前时间</div>
        <div class="clock">11:33<span>:40</span></div>
      </div>
      <span class="soft-badge success">${icon("check")}今日已打卡</span>
    </div>
    <button class="btn-primary">${icon("clock")}手动打卡</button>
    <div class="loc-row">
      <span class="feature-icon">${icon("pin")}</span>
      <div class="loc-copy">
        <div class="loc-label">当前打卡地点</div>
        <div class="loc-address">浙江省杭州市西湖区文三路 478 号华星时代广场 A 座</div>
      </div>
    </div>
  </section>

  <section class="card records-card">
    <div class="card-head">
      <h2>今日记录</h2>
      <button class="text-action">${icon("refresh")}刷新</button>
    </div>
    <div class="record-row">
      <div class="record-time">09:02</div>
      <span class="record-dot"></span>
      <div class="record-body">
        <div class="record-title">上班打卡</div>
        <div class="badge-row">
          <span class="mini-badge jade">${icon("check")}范围内</span>
          <span class="mini-badge neutral">常用设备</span>
        </div>
      </div>
    </div>
  </section>

  <div class="section-label">工具</div>
  <section class="card tool-card">
    <button class="tool-row">
      <span class="tool-icon tint">${icon("download")}</span>
      <span class="tool-label">导出运行日志</span>
      ${icon("chevron")}
    </button>
    <div class="row-divider"></div>
    <button class="tool-row">
      <span class="tool-icon rose">${icon("log-out")}</span>
      <span class="tool-label">清除登录</span>
      ${icon("chevron")}
    </button>
  </section>
`);

// The status chip belongs only to the check-in header; replace the plain header cleanly.
SCREENS.checkin = SCREENS.checkin
  .replace('<header class="appbar"><h1>自动打卡</h1></header>',
           '<header class="appbar"><h1>自动打卡</h1><span class="status-chip"><span class="dot"></span>自动任务已开启</span></header>')
  .replace('<header class="appbar" style="display:none"></header>', "");

SCREENS.tieba = page("tieba", "贴吧签到", "", `
  <section class="card action-card">
    <div class="action-top">
      <span class="feature-icon">${icon("chat")}</span>
      <div>
        <div class="action-title">批量签到</div>
        <div class="action-desc">为已关注的贴吧一键签到</div>
      </div>
    </div>
    <button class="btn-primary">${icon("calendar-check")}一键签到</button>
  </section>

  <section class="card results-card">
    <div class="card-head">
      <h2>签到结果</h2>
      <span class="soft-badge success">${icon("check")}全部成功</span>
    </div>
    <div class="forum-list">
      <div class="forum-row">
        <span class="forum-avatar">摄</span>
        <div class="forum-copy">
          <div class="forum-name">摄影</div>
          <div class="forum-msg">已签到</div>
        </div>
        <div class="forum-points">+8 <small>积分</small></div>
      </div>
      <div class="forum-row">
        <span class="forum-avatar">A</span>
        <div class="forum-copy">
          <div class="forum-name">Android</div>
          <div class="forum-msg">已签到</div>
        </div>
        <div class="forum-points">+6 <small>积分</small></div>
      </div>
      <div class="forum-row">
        <span class="forum-avatar">跑</span>
        <div class="forum-copy">
          <div class="forum-name">跑步</div>
          <div class="forum-msg">已签到</div>
        </div>
        <div class="forum-points">+5 <small>积分</small></div>
      </div>
    </div>
  </section>

  ${compactLogs()}
`);

SCREENS.bilibili = page("bilibili", "B站助手", "", `
  <section class="card profile-card">
    <div class="identity-row">
      <span class="avatar">满</span>
      <div class="identity-copy">
        <div class="name-line">
          <span class="user-name">小满同学</span>
          <span class="level-pill">LV6</span>
        </div>
        <div class="exp-line">
          ${icon("star")}
          <span>经验 56862</span>
          <span class="divider-dot">·</span>
          <span>已满级</span>
        </div>
        <div class="progress"><span style="width:100%"></span></div>
      </div>
      <button class="icon-button" aria-label="刷新账号信息">${icon("refresh")}</button>
    </div>
    <div class="soft-divider"></div>
    <div class="stats-row">
      <div class="stat">
        <span class="stat-label">硬币</span>
        <span class="stat-value">137</span>
      </div>
      <div class="stat">
        <span class="stat-label">B币</span>
        <span class="stat-value">2.6</span>
      </div>
      <div class="stat">
        <span class="stat-label">大会员</span>
        <span class="stat-value vip">${icon("crown")}年度</span>
      </div>
    </div>
    <div class="daily-head">
      <span class="daily-title">每日任务</span>
      <span class="daily-count"><b>2</b> / 4 已完成</span>
    </div>
    <div class="daily-grid">
      <span class="daily-item done">${icon("check")}登录</span>
      <span class="daily-item done">${icon("check")}观看</span>
      <span class="daily-item">${icon("circle")}投币</span>
      <span class="daily-item">${icon("circle")}分享</span>
    </div>
  </section>

  <section class="card tasks-card">
    <button class="btn-primary">${icon("zap")}执行全部任务</button>
    <div class="subhead">
      <span class="subhead-title">单项任务</span>
      <span class="subhead-note">按需执行</span>
    </div>
    <div class="task-grid">
      <button class="task-tile">${icon("zap")}每日经验</button>
      <button class="task-tile">${icon("radio")}直播签到</button>
      <button class="task-tile">${icon("book-open")}漫画签到</button>
      <button class="task-tile warm">${icon("crown")}大会员权益</button>
      <button class="task-tile warm wide">${icon("star")}大会员大积分</button>
    </div>
  </section>

  ${compactEmptyResult()}
`);

const heyboxProfile = () => `
  <section class="card profile-card heybox-profile">
    <div class="identity-row">
      <span class="avatar">野</span>
      <div class="identity-copy">
        <div class="name-line">
          <span class="user-name">阿野</span>
          <span class="level-pill">LV8</span>
        </div>
        <div class="exp-line">小黑盒账号</div>
      </div>
      <button class="icon-button" aria-label="刷新账号信息">${icon("refresh")}</button>
    </div>
    <div class="soft-divider"></div>
    <div class="stats-row">
      <div class="stat">
        <span class="stat-label">H币</span>
        <span class="stat-value">128</span>
      </div>
      <div class="stat">
        <span class="stat-label">连续签到</span>
        <span class="stat-value">7天</span>
      </div>
    </div>
    <div class="exp-block">
      <div class="exp-head">
        <span>经验值</span>
        <span class="exp-value"><b>320</b> / 500</span>
      </div>
      <div class="progress"><span style="width:64%"></span></div>
    </div>
  </section>`;

const heyboxTasks = () => `
  <section class="card tasks-card">
    <button class="btn-primary">${icon("zap")}执行全部任务</button>
    <div class="subhead">
      <span class="subhead-title">单项任务</span>
      <span class="subhead-note">按需执行</span>
    </div>
    <div class="task-grid">
      <button class="task-tile">${icon("calendar-check")}每日签到</button>
      <button class="task-tile">${icon("share")}分享任务</button>
    </div>
  </section>`;

SCREENS.heybox = page("heybox", "小黑盒", "", `
  ${heyboxProfile()}
  ${heyboxTasks()}
  ${compactEmptyResult()}
  ${compactLogs()}
`);

SCREENS["heybox-error"] = page("heybox", "小黑盒", "", `
  <section class="card error-card">
    <span class="error-icon">${icon("warning")}</span>
    <div class="error-copy">
      <div class="error-title">账号信息获取失败</div>
      <div class="error-desc">账号资料暂时未同步，可稍后重试</div>
    </div>
    <button class="retry-button">${icon("refresh")}重试</button>
  </section>
  ${heyboxTasks()}
  ${compactEmptyResult()}
  ${compactLogs()}
`);

const selected = (location.hash || "#checkin").slice(1);
document.getElementById("app").innerHTML =
  ICON_SPRITE + (SCREENS[selected] || SCREENS.checkin);
document.documentElement.dataset.screen = SCREENS[selected] ? selected : "checkin";
