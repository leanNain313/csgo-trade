<template>
  <app-shell title="饰品交易与资产管理" public-page hide-header>
    <view class="auth-stage">
      <view class="auth-art" aria-hidden="true"><image src="/static/art/vault.webp" mode="aspectFill"/><view class="art-shade"/></view>
      <view class="auth-brand"><view class="brand-mark"><view/><view/><view/></view><text>ITEM RECORD</text></view>
      <view class="auth-intro"><text class="kicker">饰品交易与资产管理</text><text class="headline">{{ headline }}</text><text class="auth-description">{{ description }}</text></view>
      <view class="stack glass auth-form">
      <filter-segments v-model="mode" :options="options" label="账号操作" />
      <form-field v-if="mode !== 'forgot'" v-model="username" label="用户名" placeholder="请输入用户名" />
      <template v-if="mode !== 'login'">
        <form-field v-model="email" label="邮箱" placeholder="name@example.com" />
        <form-field v-model="code" label="邮箱验证码" type="number" :maxlength="12"><button class="ghost code-btn" :disabled="sending || seconds>0" @click="send">{{seconds ? `${seconds}s 后重发` : sending ? '发送中…' : '获取验证码'}}</button></form-field>
      </template>
      <form-field :key="mode" v-model="password" :label="mode === 'forgot' ? '新密码' : '密码'" placeholder="请输入密码" secret />
      <text v-if="error" class="error-text" role="alert">{{error}}</text><text v-else-if="note" class="subtle" role="status">{{note}}</text>
      <button class="btn btn-primary" :disabled="busy" @click="submit">{{busy ? '处理中…' : button}}</button>
      </view>
      <text class="auth-footer">移动端与 PC 端共用账号和业务数据</text>
    </view>
  </app-shell>
</template>
<script setup>
import {computed,onMounted,onUnmounted,ref,watch} from 'vue'
import AppShell from '../../components/app-shell.vue'
import FormField from '../../components/form-field.vue'
import FilterSegments from '../../components/filter-segments.vue'
import {api} from '../../lib/api.js'
import {startSession,signedIn,token} from '../../lib/session.js'
import {ensureSession} from '../../lib/request.js'
const options=[{label:'登录',value:'login'},{label:'注册',value:'register'},{label:'忘记密码',value:'forgot'}]
const mode=ref('login'), username=ref(''), email=ref(''), code=ref(''), password=ref(''), note=ref(''), error=ref(''), busy=ref(false), sending=ref(false)
const headline=computed(()=>({login:'登录管理系统',register:'创建系统账号',forgot:'找回账号密码'})[mode.value])
const description=computed(()=>({login:'随时查看库存、交易与收益。',register:'注册后可在移动端和 PC 端登录。',forgot:'通过注册邮箱验证身份并设置新密码。'})[mode.value])
const deadlines={}; const now=ref(Date.now()); let timer
const type=computed(() => mode.value === 'register' ? 'REGISTER':'RESET_PASSWORD')
const seconds=computed(() => Math.max(0,Math.ceil(((deadlines[type.value] || 0)-now.value)/1000)))
const button=computed(() => mode.value==='forgot' ? '重置密码' : mode.value==='register' ? '注册账号' : '登录')
onMounted(async () => {timer=setInterval(() => {now.value=Date.now()},250); if(token.value && await ensureSession()) signedIn()})
onUnmounted(() => clearInterval(timer))
watch(mode,() => {code.value='';password.value='';error.value='';note.value=''},{flush:'sync'})
const validEmail=() => /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.value.trim())
async function send() {
  if(sending.value || busy.value || seconds.value || mode.value==='login') return
  if(!validEmail()) {error.value='请输入有效邮箱';return}
  sending.value=true;error.value='';note.value='';const use=type.value
  try {await api.sendCode(email.value.trim(),use);deadlines[use]=Date.now()+60000;now.value=Date.now();if(mode.value!=='login' && use===type.value) note.value='验证码已发送，请查收邮件。'}
  catch(e) {if(mode.value!=='login' && use===type.value) error.value=e.message} finally {sending.value=false}
}
async function submit() {
  if(busy.value || sending.value) return
  const action=mode.value
  error.value='';note.value=''
  if(action!=='forgot' && !username.value.trim()) {error.value='请输入用户名';return}
  if(action!=='login' && (!validEmail() || !code.value.trim())) {error.value='请输入有效邮箱和验证码';return}
  if(!password.value) {error.value='请输入密码';return}
  busy.value=true
  try {
    const form={username:username.value.trim(),password:password.value,email:email.value.trim(),verificationCode:code.value.trim()}
    if(action==='forgot') { await api.resetPassword({email:form.email,verificationCode:form.verificationCode,newPassword:form.password}); mode.value='login';note.value='密码重置成功，请重新登录。' }
    else { const result=await (action==='login' ? api.login({username:form.username,password:form.password}) : api.register(form)); startSession(result);password.value='';code.value='';signedIn() }
  } catch(e) {error.value=e.message} finally {busy.value=false}
}
</script>
<style scoped>
.auth-stage { position:relative; max-width:470px; margin:0 auto; padding-top:23px; }
.auth-art { position:absolute; left:-18px; right:-18px; top:0; height:435px; pointer-events:none; }
.auth-art image,.art-shade { position:absolute; inset:0; width:100%; height:100%; }
.auth-art image { opacity:.74; }
.art-shade { background-image:linear-gradient(0deg,#101217 1%,#10121761 44%,#10121708 88%),linear-gradient(90deg,#101217e0,transparent 97%); }
.auth-brand,.auth-intro,.auth-form,.auth-footer { position:relative; }
.auth-brand { display:flex; align-items:center; gap:10px; color:#dbe9ed; font-size:11px; letter-spacing:.22em; font-weight:700; }
.brand-mark { display:flex; gap:3px; align-items:center; justify-content:center; width:36px; height:36px; border:1px solid #a6eaf371; border-radius:11px; background:#152a34; }
.brand-mark view { height:14px; width:3px; background:#8ae3ef; transform:skewX(-22deg); border-radius:2px; }
.brand-mark view:nth-child(2) { height:18px; }.brand-mark view:nth-child(3) { height:10px; }
.auth-intro { padding:57px 4px 23px; }
.headline { display:block; font-size:34px; font-weight:750; letter-spacing:-.06em; line-height:1.14; margin:9px 0; }
.auth-description { color:#c4d4dc; font-size:13px; }
.auth-form { padding:16px; gap:14px; }
.auth-form .btn-primary { min-height:48px; margin-top:3px; }
.code-btn { flex-shrink:0; }
.auth-footer { display:block; text-align:center; color:var(--quiet); font-size:11px; padding:17px 6px 4px; }
@media (max-width:350px) { .auth-art { left:-12px; right:-12px; } .headline { font-size:30px; } }
</style>
