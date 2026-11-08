<template>
  <section class="landing-section">
    <div class="landing-wrap">
      <header class="landing-head" data-reveal>
        <p class="landing-kicker">可以依靠什么</p>
        <h2 class="landing-title">把记录、行情和分析边界说清楚</h2>
        <p class="landing-lead">这些能力以当前已经实现的记账、库存和行情为准。没有取得的认证、没有签署的合作、没有上线的自动交易，都不会写在这里。</p>
      </header>
      <ol class="trust-list" data-reveal>
        <li>
          <span>01</span>
          <div>
            <h3>资产记录与交易流水统一管理</h3>
            <p>购入、持仓、卖出和手续费后盈亏留在同一账户下。</p>
          </div>
        </li>
        <li>
          <span>02</span>
          <div>
            <h3>多平台行情集中查看</h3>
            <p>SteamDT 提供大盘快照和成交额，CSQAQ 与 SteamDT 都可以作为大盘 K 线来源。登录后在行情和监控页查看。</p>
          </div>
        </li>
        <li>
          <span>03</span>
          <div>
            <h3>AI 辅助分析仍在规划</h3>
            <p>首页的智能体和报告是产品示意。当前版本不会根据持仓给出实时买卖建议。</p>
          </div>
        </li>
        <li>
          <span>04</span>
          <div>
            <h3>数据来源可以追溯</h3>
            <p>已接入的行情保留来源和更新时间。快照接口失败时，首页不会补造一套实时价格。</p>
          </div>
        </li>
        <li>
          <span>05</span>
          <div>
            <h3>持仓与市场可以对照着看</h3>
            <p>库存估值使用已记录的成本，以及能够获取到的当前价格。平台不承诺收益。</p>
          </div>
        </li>
      </ol>
      <div id="help" class="help" data-reveal>
        <header class="landing-head">
          <p class="landing-kicker">帮助</p>
          <h2 class="landing-title">帮助中心</h2>
        </header>
        <div class="faq">
          <details>
            <summary>如何注册并进入产品？</summary>
            <p>立即注册会打开现有登录页的注册标签，需要用户名、邮箱和验证码。注册由现有接口完成，这个首页不会模拟注册成功。</p>
          </details>
          <details>
            <summary>现在可以使用哪些功能？</summary>
            <p>登录后可以使用购入记账、库存管理、交易记录、资产统计、大盘行情和饰品监控。未登录只能浏览本页，以及在接口可用时看到大盘指数快照。</p>
          </details>
          <details>
            <summary>AI 多智能体现在可用吗？</summary>
            <p>还没有上线。首页的关系图和分析面板都是设计示意，不会读取你的库存做实时计算，也不会自动下单。</p>
          </details>
          <details>
            <summary>行情是实时的吗？</summary>
            <p>指数条在公开接口可用时展示 SteamDT 大盘快照和更新时间。未登录时，走势图、成交图和饰品 K 线是演示数据。登录后，指数走势会尝试读取 SteamDT 与 CSQAQ 日 K，成交图读取平台里的 SteamDT 每日成交额。</p>
          </details>
          <details>
            <summary>平台会自动买卖吗？</summary>
            <p>不会。无论是现在的记账功能，还是规划中的分析，都不会自动买入或卖出饰品。</p>
          </details>
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.trust-list {
  margin: 0;
  padding: 0;
  list-style: none;
}
.trust-list li {
  display: grid;
  grid-template-columns: 72px minmax(0, 1fr);
  gap: 8px 18px;
  padding: 26px 0;
  border-top: 1px solid var(--line);
}
.trust-list li:last-child {
  border-bottom: 1px solid var(--line);
}
.trust-list span {
  color: var(--ice);
  font-size: 14px;
  letter-spacing: 0.08em;
}
.trust-list h3 {
  font-size: 20px;
  font-weight: 600;
  line-height: 1.4;
}
.trust-list p {
  margin-top: 6px;
  color: var(--body);
  font-size: 16px;
}
.help {
  margin-top: 88px;
}
.faq details {
  border-top: 1px solid var(--line);
}
.faq details:last-child {
  border-bottom: 1px solid var(--line);
}
.faq summary {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 18px 0;
  color: var(--ink);
  font-size: 17px;
  cursor: pointer;
  list-style: none;
}
.faq summary::-webkit-details-marker {
  display: none;
}
.faq summary::after {
  content: "+";
  color: var(--ice);
  font-size: 20px;
}
.faq details[open] summary::after {
  content: "–";
}
.faq summary:hover {
  color: var(--ice);
}
.faq p {
  max-width: 46em;
  padding-bottom: 18px;
  color: var(--body);
  font-size: 16px;
  line-height: 1.75;
}
@media (max-width: 640px) {
  .trust-list li {
    grid-template-columns: 1fr;
    gap: 6px;
  }
}
</style>
