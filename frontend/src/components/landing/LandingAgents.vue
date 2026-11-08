<template>
  <section id="agents" class="landing-section agents">
    <div class="landing-wrap">
      <header class="landing-head" data-reveal>
        <p class="landing-kicker">差异化能力</p>
        <h2 class="landing-title">让多个 AI 智能体，<span>协同理解饰品市场</span></h2>
        <p class="landing-lead">从行情感知到策略分析，再到风险评估，把分散的数据整理成可以核对的决策参考。</p>
        <p class="agent-note">这四类角色来自产品规划，用来说明分析时各自负责的问题。当前版本没有运行中的智能体，不会自动交易，也不保证收益。</p>
      </header>
      <div data-reveal>
        <div class="agent-stage">
          <svg class="agent-links" viewBox="0 0 100 100" preserveAspectRatio="none" aria-hidden="true">
            <path d="M22 24 L40 42" />
            <path d="M78 24 L60 42" />
            <path d="M22 76 L40 58" />
            <path d="M78 76 L60 58" />
          </svg>
          <article class="agent-node node-market">
            <h3>市场分析 Agent</h3>
            <p>阅读大盘指数、成交额、成交量和价格趋势，标出整体变化与异常波动。</p>
          </article>
          <article class="agent-node node-strategy">
            <h3>策略决策 Agent</h3>
            <p>结合行情、持仓成本和目标，整理关注、观望或风险提示。不直接下单。</p>
          </article>
          <svg class="agent-core" viewBox="0 0 240 240" role="img" aria-label="中央决策核心，四条轨道通向不同智能体">
            <defs>
              <radialGradient id="landingAgentGlow" cx="50%" cy="50%" r="50%">
                <stop offset="0%" stop-color="#f4fbff" />
                <stop offset="26%" stop-color="#8ec9f5" />
                <stop offset="68%" stop-color="#1a4f73" />
                <stop offset="100%" stop-color="#0c2233" />
              </radialGradient>
            </defs>
            <g class="orbits">
              <ellipse cx="120" cy="120" rx="108" ry="36" />
              <ellipse cx="120" cy="120" rx="108" ry="36" transform="rotate(60 120 120)" />
              <ellipse cx="120" cy="120" rx="108" ry="36" transform="rotate(120 120 120)" />
            </g>
            <circle class="ring" cx="120" cy="120" r="78" />
            <circle class="ring ring-dashed" cx="120" cy="120" r="54" />
            <path class="ticks" d="M120 18v16 M120 206v16 M18 120h16 M206 120h16" />
            <circle class="sat" cx="120" cy="12" r="4.5" />
            <circle class="sat" cx="214" cy="78" r="4" />
            <circle class="sat" cx="168" cy="214" r="4" />
            <circle class="sat" cx="28" cy="162" r="4" />
            <circle class="disc" cx="120" cy="120" r="34" />
            <circle class="disc-line" cx="120" cy="120" r="34" />
            <circle class="disc-line" cx="120" cy="120" r="18" />
            <circle class="spark" cx="120" cy="120" r="4.5" />
          </svg>
          <article class="agent-node node-risk">
            <h3>风险控制 Agent</h3>
            <p>查看波动、流动性、持仓集中和可能的回撤。只提示风险，不保证收益。</p>
          </article>
          <article class="agent-node node-data">
            <h3>数据分析 Agent</h3>
            <p>汇总 SteamDT 与 CSQAQ 的行情，保留来源和时间。数据不足时不补造价格。</p>
          </article>
        </div>
        <article class="agent-report">
          <header>
            <h3>分析面板</h3>
            <span>界面示意</span>
          </header>
          <p class="report-flag">功能规划中，不是实时分析结果，也不构成交易建议。</p>
          <dl>
            <div>
              <dt>当前市场环境</dt>
              <dd>示意 · 指数处于窄幅波动，成交没有明显放大</dd>
            </div>
            <div>
              <dt>价格趋势判断</dt>
              <dd>示意 · 短线方向尚不明确</dd>
            </div>
            <div>
              <dt>关注饰品</dt>
              <dd>示例条目，只说明报告会写分析理由，不是真实建议</dd>
            </div>
            <div>
              <dt>持仓风险提示</dt>
              <dd>示意 · 仅提示波动与流动性</dd>
            </div>
            <div>
              <dt>数据来源</dt>
              <dd>正式报告将标注 SteamDT、CSQAQ 与更新时间</dd>
            </div>
            <div>
              <dt>更新时间</dt>
              <dd>界面示例，非实时</dd>
            </div>
          </dl>
          <p class="report-foot">示例没有读取你的库存，也没有接入分析服务。</p>
        </article>
      </div>
    </div>
  </section>
</template>

<style scoped>
.agents {
  background:
    radial-gradient(ellipse at 72% 42%, rgba(142, 201, 245, 0.05), transparent 36%),
    transparent;
}
.agents .landing-title {
  max-width: none;
}
.agents .landing-title span {
  display: block;
}
.agent-note {
  max-width: 40em;
  margin-top: 22px;
  color: var(--muted);
  font-size: 15px;
  line-height: 1.75;
}
.agent-stage {
  position: relative;
  display: grid;
  grid-template-columns: minmax(0, 1fr) 280px minmax(0, 1fr);
  grid-template-areas:
    "market core strategy"
    "risk core data";
  gap: 22px 28px;
  align-items: center;
}
.agent-links {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  pointer-events: none;
}
.agent-links path {
  fill: none;
  stroke: rgba(142, 201, 245, 0.55);
  stroke-width: 1;
  vector-effect: non-scaling-stroke;
  stroke-dasharray: 4 7;
  animation: agent-flow 8s linear infinite;
}
.node-market { grid-area: market; }
.node-strategy { grid-area: strategy; }
.node-risk { grid-area: risk; }
.node-data { grid-area: data; }
.agent-core {
  grid-area: core;
  width: 280px;
  height: 280px;
  justify-self: center;
}
.orbits {
  fill: none;
  stroke: rgba(142, 201, 245, 0.72);
  stroke-width: 1.4;
  transform-box: fill-box;
  transform-origin: center;
  animation: agent-spin 42s linear infinite;
}
.ring {
  fill: none;
  stroke: rgba(142, 201, 245, 0.32);
  stroke-width: 1;
}
.ring-dashed {
  stroke-dasharray: 2 5;
}
.ticks {
  fill: none;
  stroke: rgba(142, 201, 245, 0.75);
  stroke-width: 1.2;
}
.sat {
  fill: #8ec9f5;
}
.disc {
  fill: url("#landingAgentGlow");
}
.disc-line {
  fill: none;
  stroke: rgba(255, 255, 255, 0.32);
  stroke-width: 1;
}
.spark {
  fill: #f7fcff;
}
.agent-node {
  position: relative;
  z-index: 1;
  padding: 16px;
  border: 1px solid var(--line);
  border-radius: 8px;
  background: rgba(16, 24, 38, 0.92);
}
.agent-node h3 {
  margin-bottom: 8px;
  font-size: 16px;
  font-weight: 600;
  line-height: 1.4;
}
.agent-node p {
  color: var(--body);
  font-size: 15px;
  line-height: 1.65;
}
.agent-node:hover {
  border-color: rgba(142, 201, 245, 0.45);
}
.agent-report {
  margin-top: 18px;
  padding: 22px 22px 8px;
  border: 1px solid var(--line);
  border-radius: 8px;
  background: rgba(12, 19, 32, 0.92);
}
.agent-report header {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 12px;
}
.agent-report h3 {
  font-size: 18px;
  font-weight: 600;
}
.agent-report header span,
.report-flag,
.report-foot {
  color: var(--muted);
  font-size: 14px;
}
.report-flag {
  margin: 8px 0 4px;
}
.agent-report dl > div {
  display: grid;
  grid-template-columns: minmax(108px, 148px) minmax(0, 1fr);
  gap: 12px;
  padding: 12px 0;
  border-top: 1px solid var(--line);
}
.agent-report dt {
  color: var(--muted);
  font-size: 14px;
}
.agent-report dd {
  font-size: 15px;
  line-height: 1.65;
}
.report-foot {
  padding: 4px 0 14px;
}
@keyframes agent-flow {
  to { stroke-dashoffset: -110; }
}
@keyframes agent-spin {
  to { transform: rotate(360deg); }
}
@media (prefers-reduced-motion: reduce) {
  .agent-links path,
  .orbits {
    animation: none;
  }
}
@media (max-width: 860px) {
  .agent-stage {
    display: flex;
    flex-direction: column;
  }
  .agent-links {
    display: none;
  }
  .agent-core {
    order: -1;
    width: min(240px, 72%);
    height: auto;
  }
}
@media (max-width: 640px) {
  .agent-report dl > div {
    grid-template-columns: 1fr;
    gap: 4px;
  }
}
</style>
