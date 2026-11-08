<template>
  <div class="plans-admin">
    <div class="page-head">
      <div>
        <h2>会员权益管理</h2>
        <p>三档会员的额度在此统一维护，保存后立即生效；填 -1 表示不限制。</p>
      </div>
      <a-button :loading="loading" @click="loadPlans">刷新</a-button>
    </div>

    <a-spin :spinning="loading">
      <a-alert
        v-if="!loading && !plans.length"
        type="warning"
        show-icon
        style="margin-bottom: 12px"
        message="还没有会员档位数据"
        description="请在数据库执行 backend/src/main/resources/sql/member_rbac.sql，脚本会初始化 FREE / PLUS / PRO 三档默认额度，随后刷新本页即可编辑。"
      />
      <div class="plan-admin-grid">
        <a-card
          v-for="plan in plans"
          :key="plan.level"
          class="plan-admin-card"
          :class="{ 'is-pro': plan.level === 'PRO' }"
          :title="`${plan.levelName}（${plan.level}）`"
          size="small"
        >
          <a-form layout="vertical">
            <a-row :gutter="12">
              <a-col :span="12">
                <a-form-item label="等级名称">
                  <a-input v-model:value="plan.levelName" maxlength="32" />
                </a-form-item>
              </a-col>
              <a-col :span="12">
                <a-form-item label="每月价格（¥）">
                  <a-input-number v-model:value="plan.priceMonth" :min="0" :precision="2" style="width: 100%" />
                </a-form-item>
              </a-col>
            </a-row>
            <a-form-item label="一句话卖点">
              <a-input v-model:value="plan.description" maxlength="200" />
            </a-form-item>
            <a-row :gutter="12">
              <a-col :span="12">
                <a-form-item label="监控分组上限">
                  <a-input-number v-model:value="plan.monitorGroupLimit" :min="-1" style="width: 100%" />
                </a-form-item>
              </a-col>
              <a-col :span="12">
                <a-form-item label="监控饰品上限">
                  <a-input-number v-model:value="plan.monitorItemLimit" :min="-1" style="width: 100%" />
                </a-form-item>
              </a-col>
            </a-row>
            <a-row :gutter="12">
              <a-col :span="12">
                <a-form-item label="开放接口">
                  <a-switch
                    :checked="plan.openApiEnabled === 1"
                    checked-children="可用"
                    un-checked-children="不可用"
                    @change="(checked) => (plan.openApiEnabled = checked ? 1 : 0)"
                  />
                </a-form-item>
              </a-col>
              <a-col :span="12">
                <a-form-item label="可创建令牌数">
                  <a-input-number
                    v-model:value="plan.openApiTokenLimit"
                    :min="-1"
                    :disabled="plan.openApiEnabled !== 1"
                    style="width: 100%"
                  />
                </a-form-item>
              </a-col>
            </a-row>
            <a-row :gutter="12">
              <a-col :span="12">
                <a-form-item label="每令牌每分钟限流">
                  <a-input-number
                    v-model:value="plan.openApiRateLimitPerMinute"
                    :min="-1"
                    :disabled="plan.openApiEnabled !== 1"
                    style="width: 100%"
                  />
                </a-form-item>
              </a-col>
              <a-col :span="12">
                <a-form-item label="AI 每月次数（预留）">
                  <a-input-number v-model:value="plan.aiMonthlyLimit" :min="-1" style="width: 100%" />
                </a-form-item>
              </a-col>
            </a-row>
            <a-form-item label="上架状态">
              <a-switch
                :checked="plan.status === 1"
                checked-children="上架"
                un-checked-children="下架"
                @change="(checked) => (plan.status = checked ? 1 : 0)"
              />
            </a-form-item>
            <a-button type="primary" block :loading="savingLevel === plan.level" @click="handleSave(plan)">
              保存 {{ plan.levelName }}
            </a-button>
          </a-form>
        </a-card>
      </div>
    </a-spin>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { message } from 'ant-design-vue'
import { fetchAdminMemberPlans, updateAdminMemberPlan, type MemberPlanVO } from '@/api/member'

const loading = ref(false)
const savingLevel = ref<string>('')
const plans = ref<MemberPlanVO[]>([])

const loadPlans = async () => {
  loading.value = true
  try {
    plans.value = await fetchAdminMemberPlans()
  } finally {
    loading.value = false
  }
}

const handleSave = async (plan: MemberPlanVO) => {
  savingLevel.value = plan.level
  try {
    await updateAdminMemberPlan({
      level: plan.level,
      levelName: plan.levelName,
      description: plan.description,
      priceMonth: plan.priceMonth,
      monitorGroupLimit: plan.monitorGroupLimit,
      monitorItemLimit: plan.monitorItemLimit,
      openApiEnabled: plan.openApiEnabled,
      openApiTokenLimit: plan.openApiTokenLimit,
      openApiRateLimitPerMinute: plan.openApiRateLimitPerMinute,
      aiMonthlyLimit: plan.aiMonthlyLimit,
      sortOrder: plan.sortOrder,
      status: plan.status
    })
    message.success(`${plan.levelName} 已保存`)
    await loadPlans()
  } finally {
    savingLevel.value = ''
  }
}

onMounted(loadPlans)
</script>

<style scoped>
.plans-admin {
  padding: 4px;
}

.page-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}

.page-head h2 {
  margin: 0;
  font-size: 20px;
  font-weight: 600;
}

.page-head p {
  margin: 6px 0 0;
  font-size: 13px;
  color: #64748b;
}

.plan-admin-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

.plan-admin-card {
  border-radius: 14px;
}

.plan-admin-card.is-pro {
  border-color: rgba(212, 160, 23, 0.5);
  box-shadow: 0 12px 30px rgba(212, 160, 23, 0.12);
}

@media (max-width: 1200px) {
  .plan-admin-grid {
    grid-template-columns: 1fr;
  }
}
</style>
