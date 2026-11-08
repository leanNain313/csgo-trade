<template>
  <section id="capabilities" class="landing-section">
    <div class="landing-wrap">
      <header class="landing-head" data-reveal>
        <p class="landing-kicker">产品能力</p>
        <h2 class="landing-title">记录资产，也看见市场</h2>
        <p class="landing-lead">购入、持仓、流水、统计、大盘和监控，是现在就能使用的基础能力。它们不是六张相同的卡片，而是同一套资产记录的不同入口。</p>
      </header>
      <div class="cap-top" data-reveal>
        <article class="cap-feature">
          <div class="cap-feature-copy">
            <span class="cap-index">01</span>
            <h3>库存管理</h3>
            <p>查看持仓数量、成本和当前价格，计算资产估值。卖出时按手续费后的盈亏入账。</p>
            <router-link class="text-link" to="/batch-sell">登录后管理库存</router-link>
          </div>
        </article>
        <div class="cap-stack">
          <article class="cap-card">
            <span class="cap-index">02</span>
            <h3>购入记账</h3>
            <p>可以单件记录，也可以批量录入。每笔记下成本、购入时间和相关交易信息。</p>
          </article>
          <article class="cap-card">
            <span class="cap-index">03</span>
            <h3>交易记录</h3>
            <p>买入和卖出流水放在一处查看，并按交易类型和时间筛选。</p>
          </article>
        </div>
      </div>
      <div class="cap-lower" data-reveal>
        <article class="cap-card cap-stats">
          <span class="cap-index">04</span>
          <h3>资产统计</h3>
          <p>汇总总资产、总成本、已实现利润和未实现盈亏，用趋势和结构看资产怎么变化。</p>
          <svg class="spark" viewBox="0 0 280 72" aria-hidden="true">
            <path d="M4 52 C28 50 36 46 52 44 S84 40 104 38 132 22 156 24 188 18 214 16 248 20 276 8" />
          </svg>
          <p class="spark-note">图形为示意，不是账户收益。</p>
          <router-link class="text-link" to="/statistics">登录后查看统计</router-link>
        </article>
        <article class="cap-card">
          <span class="cap-index">05</span>
          <h3>大盘行情</h3>
          <p>查看饰品市场指数、成交额和成交量。指数快照来自 SteamDT，大盘 K 线可看 SteamDT 与 CSQAQ。</p>
          <a class="text-link" href="#market">查看本页行情</a>
        </article>
        <article class="cap-card">
          <span class="cap-index">06</span>
          <h3>饰品监控</h3>
          <p>按分组管理关注饰品，跟踪当前价格、历史走势和价格变化。</p>
          <router-link class="text-link" to="/item-monitor">登录后进入监控</router-link>
        </article>
      </div>
    </div>
  </section>
</template>

<style scoped>
.cap-top {
  display: grid;
  grid-template-columns: minmax(0, 1.4fr) minmax(260px, 0.78fr);
  gap: 16px;
}
.cap-stack {
  display: grid;
  gap: 16px;
}
.cap-lower {
  display: grid;
  grid-template-columns: minmax(0, 1.25fr) minmax(0, 0.9fr) minmax(0, 0.9fr);
  gap: 16px;
  margin-top: 16px;
}
.cap-feature {
  display: flex;
  align-items: flex-end;
  min-height: 520px;
  padding: 36px;
  border: 1px solid var(--line);
  border-radius: 8px;
  background-color: #070b14;
  background-image:
    linear-gradient(90deg, rgba(7, 11, 20, 0.94) 0%, rgba(7, 11, 20, 0.72) 46%, rgba(7, 11, 20, 0.08) 100%),
    url('/images/landing/feature-armory.webp');
  background-position: center, right center;
  background-size: cover;
  background-repeat: no-repeat;
}
.cap-feature-copy {
  max-width: 420px;
}
.cap-feature h3 {
  margin: 12px 0;
  font-size: clamp(28px, 3vw, 40px);
  font-weight: 600;
  line-height: 1.2;
}
.cap-feature p,
.cap-card p {
  color: var(--body);
  font-size: 16px;
  line-height: 1.75;
}
.cap-card {
  padding: 24px;
  border: 1px solid var(--line);
  border-radius: 8px;
  background: rgba(16, 24, 38, 0.72);
}
.cap-card h3 {
  margin: 12px 0 10px;
  font-size: 22px;
  font-weight: 600;
}
.cap-index {
  color: var(--ice);
  font-size: 13px;
  letter-spacing: 0.14em;
}
.cap-card:hover,
.cap-feature:hover {
  border-color: rgba(142, 201, 245, 0.4);
}
.text-link {
  display: inline-block;
  margin-top: 16px;
  color: var(--ice);
  font-size: 15px;
  text-decoration: none;
}
.text-link:hover {
  text-decoration: underline;
}
.spark {
  display: block;
  width: min(280px, 100%);
  height: 72px;
  margin-top: 22px;
}
.spark path {
  fill: none;
  stroke: #8ec9f5;
  stroke-width: 2;
}
.spark-note {
  margin-top: 6px;
  color: var(--muted);
  font-size: 14px;
}
@media (max-width: 900px) {
  .cap-top,
  .cap-lower {
    grid-template-columns: 1fr;
  }
  .cap-feature {
    min-height: 460px;
    background-image:
      linear-gradient(180deg, rgba(7, 11, 20, 0.12) 0%, rgba(7, 11, 20, 0.9) 70%),
      url('/images/landing/feature-armory.webp');
    background-position: center;
  }
}
</style>
