<template>
  <div>
    <div class="job-toolbar">
      <a-alert
        type="info"
        show-icon
        message="任务说明"
        description="新任务要先写好执行代码并部署。点新增，把还没进任务表的新类型登记进来。每种类型只能登记一次，时间和名称在登记时确定。"
      />
      <a-button type="primary" @click="openCreate">新增</a-button>
    </div>
    <a-table
      :columns="jobColumns"
      :data-source="jobs"
      :loading="jobLoading"
      row-key="jobId"
      :pagination="false"
      :scroll="{ x: 900 }"
    >
      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'jobName'">
          <div>{{ record.jobName }}</div>
          <div class="job-handler">{{ record.handler }}</div>
        </template>
        <template v-if="column.key === 'enabled'">
          <a-switch :checked="record.enabled" @change="(v: boolean) => toggleJob(record, v)" />
        </template>
        <template v-if="column.key === 'cron'">
          <a-input v-model:value="record.cron" style="width: 180px" @blur="saveJobCron(record)" />
        </template>
        <template v-if="column.key === 'lastRun'">
          <div v-if="record.lastRunAt">
            <div>{{ record.lastRunAt }}</div>
            <a-tag :color="record.lastRunStatus === 'SUCCESS' ? 'green' : 'red'">
              {{ record.lastRunStatus }}
            </a-tag>
            <a-tooltip
              v-if="record.lastRunMessage"
              :title="record.lastRunMessage"
              :overlay-style="{ maxWidth: '480px', whiteSpace: 'pre-wrap', wordBreak: 'break-word' }"
            >
              <div class="job-msg">{{ record.lastRunMessage }}</div>
            </a-tooltip>
          </div>
          <span v-else>-</span>
        </template>
        <template v-if="column.key === 'action'">
          <a-button type="primary" size="small" :loading="runningJobId === record.jobId" @click="handleRunJob(record.jobId)">
            立即执行
          </a-button>
          <a-button size="small" danger style="margin-left: 8px" @click="handleDelete(record)">删除</a-button>
        </template>
      </template>
    </a-table>
    <a-modal
      v-model:open="createOpen"
      title="新增定时任务"
      :confirm-loading="creating"
      ok-text="保存"
      cancel-text="取消"
      @ok="submitCreate"
    >
      <a-form layout="vertical">
        <a-form-item label="新任务类型" required>
          <a-select
            v-model:value="form.handler"
            placeholder="选择代码里已完成、尚未登记的类型"
            :options="handlerOptions"
            @change="fillFromHandler"
          />
        </a-form-item>
        <a-form-item label="任务名称" required>
          <a-input v-model:value="form.jobName" :maxlength="100" />
        </a-form-item>
        <a-form-item label="Cron" required>
          <a-input v-model:value="form.cron" placeholder="0 0 * * * ?" />
        </a-form-item>
        <a-form-item label="说明">
          <a-textarea v-model:value="form.description" :maxlength="500" :rows="3" />
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { Modal, message } from 'ant-design-vue'
import { createJob, deleteJob, listJobHandlers, listJobs, runJob, updateJob, type JobHandlerVO } from '@/api/admin'
import type { JobConfigVO } from '@/types'

const jobLoading = ref(false)
const creating = ref(false)
const createOpen = ref(false)
const runningJobId = ref('')
const jobs = ref<JobConfigVO[]>([])
const handlers = ref<JobHandlerVO[]>([])
const form = reactive({
  jobName: '',
  handler: undefined as string | undefined,
  cron: '',
  description: ''
})

const handlerOptions = computed(() => handlers.value.map(item => ({
  value: item.code,
  label: `${item.name}（${item.code}）`
})))

const jobColumns = [
  { title: '任务', dataIndex: 'jobName', key: 'jobName', width: 140 },
  { title: '说明', dataIndex: 'description', key: 'description' },
  { title: 'Cron', key: 'cron', width: 200 },
  { title: '启用', key: 'enabled', width: 80 },
  { title: '上次执行', key: 'lastRun', width: 220 },
  { title: '操作', key: 'action', width: 180 }
]

const loadJobs = async () => {
  jobLoading.value = true
  try {
    jobs.value = await listJobs()
  } finally {
    jobLoading.value = false
  }
}

const openCreate = async () => {
  handlers.value = await listJobHandlers()
  if (!handlers.value.length) {
    message.info('还没有待登记的新任务。请先完成新任务类型的代码并重启服务，再回到这里登记。')
    return
  }
  form.jobName = ''
  form.handler = undefined
  form.cron = ''
  form.description = ''
  createOpen.value = true
}

const fillFromHandler = (code: string) => {
  const item = handlers.value.find(row => row.code === code)
  if (!item) {
    return
  }
  form.jobName = item.name
  form.description = item.description || ''
  form.cron = item.defaultCron
}

const submitCreate = async () => {
  if (!form.handler || !form.jobName.trim() || !form.cron.trim()) {
    message.warning('请选择新任务类型，并填写名称和 Cron')
    return Promise.reject(new Error('表单未填完'))
  }
  creating.value = true
  try {
    await createJob({
      jobName: form.jobName.trim(),
      handler: form.handler,
      cron: form.cron.trim(),
      description: form.description.trim() || undefined,
      enabled: true
    })
    message.success('新任务已登记')
    createOpen.value = false
    await loadJobs()
  } finally {
    creating.value = false
  }
}

const handleDelete = (record: JobConfigVO) => {
  Modal.confirm({
    title: '删除定时任务',
    content: `确定删除「${record.jobName}」吗？删除后不再调度。这种任务类型可以再从新增里登记回来。`,
    okText: '删除',
    okType: 'danger',
    cancelText: '取消',
    onOk: async () => {
      await deleteJob(record.jobId)
      message.success('已删除')
      await loadJobs()
    }
  })
}

const toggleJob = async (record: JobConfigVO, enabled: boolean) => {
  await updateJob(record.jobId, { enabled })
  record.enabled = enabled
  message.success(enabled ? '任务已启用' : '任务已停用')
  await loadJobs()
}

const saveJobCron = async (record: JobConfigVO) => {
  if (!record.cron?.trim()) {
    message.warning('Cron 不能为空')
    return
  }
  await updateJob(record.jobId, { cron: record.cron.trim() })
  message.success('Cron 已更新')
  await loadJobs()
}

const handleRunJob = async (jobId: string) => {
  runningJobId.value = jobId
  try {
    const res = await runJob(jobId)
    if (res.status === 'SUCCESS') {
      message.success(res.message)
    } else {
      message.error(res.message || '执行失败')
    }
    await loadJobs()
  } finally {
    runningJobId.value = ''
  }
}

onMounted(loadJobs)
</script>

<style scoped>
.job-toolbar {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 16px;
}

.job-toolbar :deep(.ant-alert) {
  flex: 1;
}

.job-handler {
  color: #8c8c8c;
  font-size: 12px;
}

.job-msg {
  font-size: 12px;
  color: #666;
  margin-top: 4px;
  max-width: 200px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  cursor: default;
}
</style>
