<template>
  <footer class="footer">
    <div class="landing-wrap">
      <div class="footer-top">
        <div>
          <a class="brand" href="#top">
            <span class="mark">CS</span>
            <span>饰品交易与资产管理</span>
          </a>
        </div>
        <nav aria-label="页脚">
          <a href="#capabilities">功能介绍</a>
          <a href="#agents">AI 智能决策</a>
          <a href="#market">市场行情</a>
          <a href="#help">帮助中心</a>
          <router-link to="/login">登录</router-link>
          <router-link :to="{ path: '/login', query: { tab: 'register' } }">立即注册</router-link>
        </nav>
      </div>
      <p class="copy">© 2026 饰品交易与资产管理。大盘快照与成交额来自 SteamDT，大盘 K 线可来自 SteamDT 或 CSQAQ，版权归相应平台。首页演示图不代表实时行情或收益。</p>
    </div>
  </footer>
</template>

<style scoped>
.footer {
  padding: 36px 0 28px;
  border-top: 1px solid var(--line);
}
.footer-top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 24px;
}
.brand {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  color: var(--ink);
  font-weight: 600;
  text-decoration: none;
}
.mark {
  display: grid;
  place-items: center;
  width: 32px;
  height: 32px;
  border: 1px solid rgba(142, 201, 245, 0.55);
  color: var(--ice);
  font-size: 12px;
}
.footer nav {
  display: flex;
  flex-wrap: wrap;
  gap: 12px 18px;
  justify-content: flex-end;
}
.footer a {
  color: var(--body);
  font-size: 15px;
  text-decoration: none;
}
.footer a:hover {
  color: var(--ice);
}
.copy {
  max-width: 62em;
  margin-top: 22px;
  color: var(--muted);
  font-size: 14px;
  line-height: 1.7;
}
@media (max-width: 720px) {
  .footer-top {
    flex-direction: column;
  }
  .footer nav {
    justify-content: flex-start;
  }
}
</style>
