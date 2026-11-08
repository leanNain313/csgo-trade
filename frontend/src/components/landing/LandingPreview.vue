<template>
  <section id="preview" class="landing-section">
    <div class="landing-wrap">
      <header class="landing-head" data-reveal>
        <p class="landing-kicker">产品界面</p>
        <h2 class="landing-title">工作台长什么样</h2>
        <p class="landing-lead">下面三块按现有资产、行情监控，以及规划中的分析报告，做成了可排版的界面示意。数字和列表都不是真实账户。</p>
      </header>
      <div class="preview-grid" data-reveal>
        <article class="device">
          <div class="device-bar">
            <span class="dots" aria-hidden="true"><i></i><i></i><i></i></span>
            <span>资产 / 盈亏</span>
            <span class="badge">示例</span>
          </div>
          <div class="device-body">
            <div class="metric-grid">
              <p><span>总资产</span><strong>¥128,600.00</strong></p>
              <p><span>总成本</span><strong>¥119,400.00</strong></p>
              <p><span>已实现利润</span><strong class="is-up">+¥6,280.00</strong></p>
              <p><span>未实现盈亏</span><strong class="is-up">+¥2,920.00</strong></p>
            </div>
            <svg class="spark" viewBox="0 0 520 120" aria-hidden="true">
              <path d="M8 86 C40 84 70 70 96 72 S150 90 186 64 250 40 292 48 360 78 404 46 470 28 512 24" />
            </svg>
            <p class="device-note">示例数字，不代表任何账户。涨跌颜色沿用红涨绿跌，正负号同时标出方向。</p>
          </div>
        </article>
        <div class="preview-side">
          <article class="device">
            <div class="device-bar">
              <span class="dots" aria-hidden="true"><i></i><i></i><i></i></span>
              <span>AI 报告</span>
              <span class="badge">规划中</span>
            </div>
            <div class="device-body">
              <ol class="report-list">
                <li><span>市场环境</span><em>示意</em></li>
                <li><span>趋势判断</span><em>示意</em></li>
                <li><span>关注理由</span><em>示意</em></li>
                <li><span>风险提示</span><em>示意</em></li>
                <li><span>来源与时间</span><em>待正式报告填写</em></li>
              </ol>
              <p class="device-note">这不是已经生成的决策报告。</p>
            </div>
          </article>
          <article class="device">
            <div class="device-bar">
              <span class="dots" aria-hidden="true"><i></i><i></i><i></i></span>
              <span>饰品监控</span>
              <span class="badge">示例</span>
            </div>
            <div class="device-body">
              <p class="group-name">示例分组 · 演示</p>
              <ul class="watch-list">
                <li><span>示例饰品 A</span><strong>¥1,280.00</strong><em class="is-up">+1.20%</em></li>
                <li><span>示例饰品 B</span><strong>¥86.00</strong><em class="is-down">-0.40%</em></li>
                <li><span>示例饰品 C</span><strong>¥640.00</strong><em>0.00%</em></li>
              </ul>
              <p class="device-note">不是真实关注列表，也不是实时价格。</p>
            </div>
          </article>
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.preview-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.15fr) minmax(280px, 0.85fr);
  gap: 16px;
}
.preview-side {
  display: grid;
  gap: 16px;
}
.device {
  border: 1px solid var(--line);
  border-radius: 10px;
  background: #0c1320;
  overflow: hidden;
}
.device-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 46px;
  padding: 0 14px;
  border-bottom: 1px solid var(--line);
  color: var(--muted);
  font-size: 14px;
}
.dots {
  display: inline-flex;
  gap: 5px;
}
.dots i {
  display: block;
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: rgba(173, 208, 255, 0.35);
}
.badge {
  margin-left: auto;
  color: var(--ice);
  font-size: 13px;
}
.device-body {
  padding: 18px;
}
.metric-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 18px 16px;
}
.metric-grid span,
.group-name,
.device-note {
  color: var(--muted);
  font-size: 14px;
}
.metric-grid span {
  display: block;
  margin-bottom: 4px;
}
.metric-grid strong {
  font-size: 22px;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}
.spark {
  display: block;
  width: 100%;
  height: 96px;
  margin-top: 22px;
}
.spark path {
  fill: none;
  stroke: #8ec9f5;
  stroke-width: 2;
}
.device-note {
  margin-top: 12px;
  line-height: 1.6;
}
.report-list,
.watch-list {
  margin: 0;
  padding: 0;
  list-style: none;
}
.report-list li,
.watch-list li {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 12px;
  padding: 11px 0;
  border-bottom: 1px solid var(--line);
  font-size: 15px;
}
.report-list {
  counter-reset: report;
}
.report-list li::before {
  counter-increment: report;
  content: counter(report, decimal-leading-zero);
  margin-right: 10px;
  color: var(--ice);
  font-size: 13px;
}
.report-list span,
.watch-list span {
  margin-right: auto;
}
.report-list em,
.watch-list em,
.watch-list strong {
  font-style: normal;
  font-variant-numeric: tabular-nums;
}
.group-name {
  margin-bottom: 4px;
}
.is-up { color: var(--up); }
.is-down { color: var(--down); }
@media (max-width: 900px) {
  .preview-grid {
    grid-template-columns: 1fr;
  }
}
</style>
