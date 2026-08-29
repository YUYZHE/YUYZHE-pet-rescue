<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import {
  ArrowLeft, CalendarDays, CheckCircle2, ClipboardList, Clock,
  Eye, FileText, MapPin, MessageSquareText, PawPrint, Star, Upload, User
} from 'lucide-vue-next';
import { getAdoptionDetailApi, updateAdoptionStatusApi } from '@/api/adoption';
import { createChatConsultationApi } from '@/api/chat';
import { uploadFileApi } from '@/api/file';
import type { AdoptionDetail, AdoptionStatusUpdatePayload } from '@/types/adoption';
import { adoptionStatusMap } from '@/constants/status';

const route = useRoute();
const router = useRouter();
const loading = ref(false);
const detail = ref<AdoptionDetail | null>(null);

const applicationId = computed(() => Number(route.params.id));
const organizationId = computed(() => Number(route.query.orgId) || 0);

const fetchDetail = async () => {
  if (!organizationId.value) {
    ElMessage.error('缺少机构信息，请从列表页进入');
    router.replace('/adoptions');
    return;
  }
  loading.value = true;
  try {
    const res = await getAdoptionDetailApi(applicationId.value, organizationId.value);
    detail.value = res.data as unknown as AdoptionDetail;
  } catch {
    ElMessage.error('加载失败');
    router.replace('/adoptions');
  } finally {
    loading.value = false;
  }
};

onMounted(fetchDetail);

const statusLabel = (s: number) => (adoptionStatusMap as Record<number, string>)[s] || '—';
const statusTagType = (s: number): 'success' | 'warning' | 'danger' | 'primary' | 'info' => {
  const map: Record<number, 'success' | 'warning' | 'danger' | 'primary' | 'info'> = {
    0: 'warning', 1: 'primary', 2: 'primary', 3: 'info', 4: 'warning', 5: 'success', 6: 'danger', 7: 'info'
  };
  return map[s] || 'info';
};
const formatDate = (v: string | null | undefined) => v ? v.replace('T', ' ').slice(0, 16) : '—';
const genderLabel = (g: string | null | undefined) => g === 'M' ? '公' : g === 'F' ? '母' : '—';
const apiBaseUrl = (import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api').replace(/\/$/, '');

const agreementPreviewUrl = (fileUrl: string | null | undefined) => {
  if (!fileUrl) return '';
  const value = fileUrl.trim();
  if (!value) return '';
  if (/^https?:\/\//i.test(value)) return value;
  return `${apiBaseUrl}/file/preview?objectName=${encodeURIComponent(value)}&hours=24`;
};

const applicantLabel = computed(() => {
  if (!detail.value) return '—';
  return detail.value.applicantName || detail.value.applicantPhone || `用户 #${detail.value.userId || '—'}`;
});
const matchPercent = computed(() => {
  const score = detail.value?.matchScore;
  return score === null || score === undefined ? '—' : `${(score * 100).toFixed(0)}%`;
});
const terminalStatusText = computed(() => {
  if (!detail.value) return '';
  if (detail.value.currentStatus === 6) return '申请已拒绝';
  if (detail.value.currentStatus === 7) return '申请已取消';
  return '';
});

const statusSteps = [
  { status: 0, name: '待审核', desc: '用户提交申请' },
  { status: 1, name: '已预约', desc: '安排沟通' },
  { status: 2, name: '面谈中', desc: '面谈审核' },
  { status: 3, name: '试养中', desc: '试养观察' },
  { status: 4, name: '待确认', desc: '最终确认' },
  { status: 5, name: '已通过', desc: '领养完成' }
];

const currentStepIndex = computed(() => {
  const s = detail.value?.currentStatus ?? 0;
  if (s === 6 || s === 7) return -1;
  return statusSteps.findIndex(step => step.status === s);
});

const statusActions: Record<number, { label: string; target: number; type: string }[]> = {
  0: [
    { label: '安排预约', target: 1, type: 'primary' },
    { label: '拒绝', target: 6, type: 'danger' }
  ],
  1: [
    { label: '进入面谈', target: 2, type: 'primary' },
    { label: '取消', target: 7, type: 'warning' }
  ],
  2: [
    { label: '安排试养', target: 3, type: 'primary' },
    { label: '拒绝', target: 6, type: 'danger' }
  ],
  3: [
    { label: '试养完成', target: 4, type: 'primary' },
    { label: '拒绝', target: 6, type: 'danger' }
  ],
  4: [
    { label: '确认通过', target: 5, type: 'success' },
    { label: '取消', target: 7, type: 'warning' }
  ]
};

const actionLoading = ref(false);
const chatLoading = ref(false);

/* ===== 状态推进弹窗 ===== */
const actionDialogVisible = ref(false);
const actionDialogTarget = ref(0);
const actionDialogLabel = ref('');
const actionForm = reactive({
  operationNote: '',
  trialStartAt: '',
  trialEndAt: '',
  trialEvaluation: '',
  agreementFileUrl: '',
  _agreementUploading: false
});

const needsTrial = computed(() => actionDialogTarget.value === 3);
const needsAgreement = computed(() => actionDialogTarget.value === 4 || actionDialogTarget.value === 5);

const openActionDialog = (target: number, label: string) => {
  actionDialogTarget.value = target;
  actionDialogLabel.value = label;
  actionForm.operationNote = '';
  actionForm.trialStartAt = '';
  actionForm.trialEndAt = '';
  actionForm.trialEvaluation = '';
  actionForm.agreementFileUrl = '';
  // 默认试养时间：今天起14天
  if (target === 3) {
    const now = new Date();
    actionForm.trialStartAt = now.toISOString().slice(0, 10);
    actionForm.trialEndAt = new Date(now.getTime() + 14 * 24 * 3600 * 1000).toISOString().slice(0, 10);
  }
  actionDialogVisible.value = true;
};

const handleAgreementUpload = async (e: Event) => {
  const file = (e.target as HTMLInputElement).files?.[0];
  if (!file) return;
  actionForm._agreementUploading = true;
  try {
    const res = await uploadFileApi(file, 'CONTRACT_FILE');
    actionForm.agreementFileUrl = res.data.objectName;
    ElMessage.success('协议文件已上传');
  } catch {
    ElMessage.error('上传失败');
  } finally {
    actionForm._agreementUploading = false;
    (e.target as HTMLInputElement).value = '';
  }
};

const submitAction = async () => {
  if (!detail.value) return;

  // 试养必须有起止时间
  if (needsTrial.value && (!actionForm.trialStartAt || !actionForm.trialEndAt)) {
    ElMessage.warning('请填写试养起止时间');
    return;
  }

  actionLoading.value = true;
  try {
    const payload: AdoptionStatusUpdatePayload = {
      organizationId: detail.value.organizationId,
      targetStatus: actionDialogTarget.value,
      operationNote: actionForm.operationNote || undefined
    };

    if (needsTrial.value) {
      payload.trialStartAt = actionForm.trialStartAt + 'T00:00:00';
      payload.trialEndAt = actionForm.trialEndAt + 'T23:59:59';
      payload.trialEvaluation = actionForm.trialEvaluation || undefined;
    }

    if (needsAgreement.value && actionForm.agreementFileUrl) {
      payload.agreementFileUrl = actionForm.agreementFileUrl;
      payload.agreementType = 1; // 正式领养协议
    }

    await updateAdoptionStatusApi(detail.value.applicationId, payload);
    ElMessage.success('操作成功');
    actionDialogVisible.value = false;
    fetchDetail();
  } catch {
    ElMessage.error('操作失败');
  } finally {
    actionLoading.value = false;
  }
};

const goAnimalDetail = () => {
  if (!detail.value) return;
  router.push(`/animals/${detail.value.animalId}`);
};

const contactApplicant = async () => {
  if (!detail.value) return;
  if (!detail.value.userId) {
    ElMessage.warning('当前申请缺少用户编号，无法创建会话');
    return;
  }
  chatLoading.value = true;
  try {
    const res = await createChatConsultationApi({
      organizationId: detail.value.organizationId,
      applicationId: detail.value.applicationId,
      userId: detail.value.userId,
      animalId: detail.value.animalId
    });
    router.push(`/chats/${res.data.sessionId}?orgId=${detail.value.organizationId}`);
  } catch {
    ElMessage.error('创建会话失败');
  } finally {
    chatLoading.value = false;
  }
};
</script>

<template>
  <div v-loading="loading" class="page-surface adoption-detail-page">
    <div class="topbar">
      <div class="topbar__left">
        <el-button text @click="router.push('/adoptions')"><ArrowLeft :size="16" /> 返回列表</el-button>
        <el-divider direction="vertical" />
        <span class="topbar__title">领养申请 #{{ applicationId }}</span>
      </div>
    </div>

    <template v-if="detail">
      <section class="section-panel hero-panel">
        <div class="hero-panel__cover" @click="goAnimalDetail">
          <img v-if="detail.animalCoverUrl" :src="detail.animalCoverUrl" :alt="detail.animalName" />
          <div v-else class="cover-empty"><PawPrint :size="28" /></div>
        </div>

        <div class="hero-panel__main">
          <div class="hero-panel__title-row">
            <div>
              <p class="hero-panel__eyebrow">当前申请</p>
              <h1>{{ detail.animalName || '未知动物' }}</h1>
              <p class="hero-panel__meta">
                {{ detail.animalSize || '未知体型' }} · {{ genderLabel(detail.animalGender) }}
                <template v-if="detail.animalSterilized === 1"> · 已绝育</template>
              </p>
            </div>
            <el-tag :type="statusTagType(detail.currentStatus)" size="large" round>
              {{ detail.currentStatusText || statusLabel(detail.currentStatus) }}
            </el-tag>
          </div>

          <div class="summary-grid">
            <div class="summary-item">
              <span>申请人</span>
              <strong>{{ applicantLabel }}</strong>
              <small v-if="detail.applicantPhone && detail.applicantName">{{ detail.applicantPhone }}</small>
            </div>
            <div class="summary-item">
              <span>申请时间</span>
              <strong>{{ formatDate(detail.applyAt) }}</strong>
              <small>更新 {{ formatDate(detail.updatedAt) }}</small>
            </div>
            <div class="summary-item">
              <span>匹配度</span>
              <strong>{{ matchPercent }}</strong>
              <small>{{ detail.checkinCount ?? 0 }} 条回访</small>
            </div>
          </div>

          <div class="hero-panel__note">
            <FileText :size="14" />
            <span>{{ detail.applyNote || '申请人未填写备注' }}</span>
          </div>

          <div class="hero-panel__actions">
            <el-button @click="goAnimalDetail"><Eye :size="14" /> 查看动物</el-button>
            <el-button :loading="chatLoading" @click="contactApplicant">
              <MessageSquareText :size="14" />
              联系申请人
            </el-button>
            <template v-if="statusActions[detail.currentStatus]?.length">
              <el-button
                v-for="action in statusActions[detail.currentStatus]"
                :key="action.target"
                :type="action.type as any"
                :loading="actionLoading"
                @click="openActionDialog(action.target, action.label)"
              >
                {{ action.label }}
              </el-button>
            </template>
          </div>
        </div>
      </section>

      <div class="detail-grid">
        <section class="section-panel progress-section">
          <h3 class="section-title"><PawPrint :size="15" /> 流程进度</h3>
          <div class="progress-steps">
            <div
              v-for="(step, index) in statusSteps"
              :key="step.status"
              class="progress-step"
              :class="{
                active: index <= currentStepIndex,
                current: step.status === detail.currentStatus
              }"
            >
              <div class="progress-step__dot">
                <CheckCircle2 v-if="index < currentStepIndex" :size="16" />
                <span v-else class="step-number">{{ index + 1 }}</span>
              </div>
              <div class="progress-step__body">
                <strong>{{ step.name }}</strong>
                <span>{{ step.desc }}</span>
              </div>
            </div>
          </div>
          <el-alert
            v-if="terminalStatusText"
            :type="detail.currentStatus === 6 ? 'error' : 'warning'"
            :closable="false"
            show-icon
            class="terminal-alert"
          >
            <template #title>{{ terminalStatusText }}</template>
          </el-alert>
        </section>

        <aside class="side-stack">
          <section class="section-panel side-card">
            <h3 class="section-title"><User :size="15" /> 申请信息</h3>
            <dl class="fact-list">
              <div><dt>申请人</dt><dd>{{ applicantLabel }}</dd></div>
              <div><dt>用户ID</dt><dd>{{ detail.userId || '—' }}</dd></div>
              <div><dt>所属机构</dt><dd>{{ detail.organizationName || '—' }}</dd></div>
              <div><dt>申请编号</dt><dd>#{{ detail.applicationId }}</dd></div>
            </dl>
          </section>

          <section class="section-panel side-card">
            <h3 class="section-title"><MapPin :size="15" /> 动物摘要</h3>
            <dl class="fact-list">
              <div><dt>动物ID</dt><dd>#{{ detail.animalId }}</dd></div>
              <div><dt>体型性别</dt><dd>{{ detail.animalSize || '—' }} / {{ genderLabel(detail.animalGender) }}</dd></div>
              <div><dt>绝育</dt><dd>{{ detail.animalSterilized === 1 ? '已绝育' : '未确认' }}</dd></div>
              <div><dt>匹配度</dt><dd>{{ matchPercent }}</dd></div>
            </dl>
          </section>
        </aside>
      </div>

      <section class="section-panel stage-section" v-if="detail.trial || detail.agreement">
        <h3 class="section-title"><CalendarDays :size="15" /> 阶段详情</h3>
        <div class="stage-grid">
          <div v-if="detail.trial" class="stage-card">
            <h4>试养安排</h4>
            <dl class="fact-list compact">
              <div><dt>开始时间</dt><dd>{{ formatDate(detail.trial.startAt) }}</dd></div>
              <div><dt>结束时间</dt><dd>{{ formatDate(detail.trial.endAt) }}</dd></div>
              <div><dt>试养状态</dt><dd>{{ detail.trial.statusText || '进行中' }}</dd></div>
            </dl>
            <p v-if="detail.trial.evaluation" class="stage-card__eval">{{ detail.trial.evaluation }}</p>
          </div>

          <div v-if="detail.agreement" class="stage-card">
            <h4>领养协议</h4>
            <dl class="fact-list compact">
              <div><dt>协议类型</dt><dd>{{ detail.agreement.agreementTypeText || '领养协议' }}</dd></div>
              <div><dt>签署状态</dt><dd>{{ detail.agreement.signStatusText || '待签署' }}</dd></div>
              <div><dt>签署时间</dt><dd>{{ formatDate(detail.agreement.signedAt) }}</dd></div>
            </dl>
            <a
              v-if="detail.agreement.fileUrl"
              :href="agreementPreviewUrl(detail.agreement.fileUrl)"
              target="_blank"
              rel="noopener"
              class="agreement-download"
            >
              <FileText :size="14" /> 查看/下载协议文件
            </a>
            <p v-else class="agreement-empty">协议文件暂未上传</p>
          </div>
        </div>
      </section>

      <div class="records-grid">
        <section class="section-panel records-section">
          <h3 class="section-title"><Star :size="15" /> 回访记录 <span>{{ detail.checkinList?.length || 0 }}</span></h3>
          <div v-if="detail.checkinList?.length" class="checkin-list">
            <div v-for="checkin in detail.checkinList" :key="checkin.id" class="checkin-item">
              <div class="checkin-item__header">
                <span>{{ formatDate(checkin.checkAt) }}</span>
                <span v-if="checkin.rating" class="checkin-item__rating">{{ checkin.rating }} 分</span>
              </div>
              <p>{{ checkin.contentText || '未填写文字内容' }}</p>
            </div>
          </div>
          <div v-else class="small-empty">暂无回访记录</div>
        </section>

        <section class="section-panel records-section">
          <h3 class="section-title"><Clock :size="15" /> 操作历史</h3>
          <el-timeline v-if="detail.historyList?.length">
            <el-timeline-item
              v-for="history in detail.historyList"
              :key="history.id"
              :timestamp="formatDate(history.operationAt)"
              placement="top"
            >
              <div class="history-item">
                <strong>{{ history.toStatusText }}</strong>
                <p>{{ history.operationNote || '状态已更新' }}</p>
              </div>
            </el-timeline-item>
          </el-timeline>
          <div v-else class="small-empty">暂无操作历史</div>
        </section>
      </div>
    </template>

    <div v-else-if="!loading" class="section-panel empty-detail">
      <ClipboardList :size="36" />
      <span>未找到申请详情</span>
    </div>

    <!-- 状态推进弹窗 -->
    <el-dialog v-model="actionDialogVisible" :title="actionDialogLabel" width="520px" destroy-on-close>
      <!-- 试养信息 -->
      <template v-if="needsTrial">
        <el-divider content-position="left">试养安排</el-divider>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="开始日期" label-width="80px">
              <el-date-picker v-model="actionForm.trialStartAt" type="date" value-format="YYYY-MM-DD" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="结束日期" label-width="80px">
              <el-date-picker v-model="actionForm.trialEndAt" type="date" value-format="YYYY-MM-DD" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="试养评价" label-width="80px">
          <el-input v-model="actionForm.trialEvaluation" type="textarea" :rows="2" placeholder="可选填写试养要求或评价" />
        </el-form-item>
      </template>

      <!-- 协议上传 -->
      <template v-if="needsAgreement">
        <el-divider content-position="left">领养协议</el-divider>
        <el-form-item label="协议文件" label-width="80px">
          <label v-if="!actionForm.agreementFileUrl" class="el-button el-button--default el-button--small">
            <Upload :size="14" /> {{ actionForm._agreementUploading ? '上传中...' : '上传协议PDF' }}
            <input type="file" accept=".pdf,.doc,.docx" hidden :disabled="actionForm._agreementUploading" @change="handleAgreementUpload" />
          </label>
          <div v-else class="uploaded-file">
            <FileText :size="14" />
            <span>已上传</span>
            <el-button text type="danger" size="small" @click="actionForm.agreementFileUrl = ''">移除</el-button>
          </div>
        </el-form-item>
        <p class="dialog-hint">协议文件为可选。上传后，用户可在领养详情中查看并签署。</p>
      </template>

      <!-- 操作备注 -->
      <el-divider content-position="left">操作备注</el-divider>
      <el-input v-model="actionForm.operationNote" type="textarea" :rows="2" placeholder="可选填写操作备注（将记录在时间线中）" />

      <template #footer>
        <el-button @click="actionDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="actionLoading" @click="submitAction">确认{{ actionDialogLabel }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.adoption-detail-page {
  display: flex;
  flex-direction: column;
  gap: 14px;
  height: 100%;
  min-height: 100%;
  overflow-y: auto;
  padding: 16px 20px 24px;
  box-sizing: border-box;
}

.topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 10px 16px;
  background: #fff;
  border: 1px solid #e5e9f2;
  border-radius: 8px;
  flex-shrink: 0;
}

.topbar__left {
  display: flex;
  align-items: center;
  gap: 4px;
}

.topbar__title {
  color: #64748b;
  font-size: 13px;
  font-weight: 700;
  margin-left: 4px;
}

.hero-panel {
  display: grid;
  grid-template-columns: 164px minmax(0, 1fr);
  gap: 20px;
  padding: 18px;
}

.hero-panel__cover {
  width: 164px;
  height: 164px;
  border: 1px solid #e5e9f2;
  border-radius: 8px;
  overflow: hidden;
  background: #f8fafc;
  cursor: pointer;
}

.hero-panel__cover img,
.cover-empty {
  width: 100%;
  height: 100%;
}

.hero-panel__cover img {
  object-fit: cover;
}

.cover-empty {
  display: grid;
  place-items: center;
  color: #94a3b8;
}

.hero-panel__main {
  display: flex;
  min-width: 0;
  flex-direction: column;
  gap: 14px;
}

.hero-panel__title-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}

.hero-panel__eyebrow {
  margin: 0 0 4px;
  color: #64748b;
  font-size: 11px;
  font-weight: 800;
  text-transform: uppercase;
}

.hero-panel h1 {
  margin: 0;
  color: #0f172a;
  font-size: 24px;
  line-height: 32px;
  font-weight: 850;
}

.hero-panel__meta {
  margin: 4px 0 0;
  color: #64748b;
  font-size: 13px;
}

.summary-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
}

.summary-item {
  padding: 12px;
  border: 1px solid #edf1f7;
  border-radius: 8px;
  background: #f8fafc;
}

.summary-item span,
.summary-item small {
  display: block;
  color: #64748b;
  font-size: 12px;
}

.summary-item strong {
  display: block;
  margin-top: 4px;
  color: #0f172a;
  font-size: 15px;
  font-weight: 800;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.hero-panel__note {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  padding: 10px 12px;
  border: 1px solid #edf1f7;
  border-radius: 8px;
  background: #fff;
  color: #475569;
  font-size: 13px;
  line-height: 20px;
}

.hero-panel__actions {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.detail-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 320px;
  gap: 14px;
  align-items: start;
}

.progress-section,
.stage-section,
.records-section,
.side-card {
  padding: 16px;
}

.section-title {
  margin: 0 0 14px;
  display: flex;
  align-items: center;
  gap: 6px;
  color: #0f172a;
  font-size: 14px;
  font-weight: 800;
}

.section-title span {
  color: #64748b;
  font-size: 12px;
}

.progress-steps {
  display: grid;
  gap: 10px;
}

.progress-step {
  display: grid;
  grid-template-columns: 34px minmax(0, 1fr);
  gap: 10px;
  align-items: center;
  padding: 10px;
  border: 1px solid #edf1f7;
  border-radius: 8px;
  background: #fff;
}

.progress-step__dot {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  background: #f1f5f9;
  border: 2px solid #e5e9f2;
  color: #94a3b8;
}

.progress-step.active .progress-step__dot {
  background: #dcfce7;
  border-color: #16a34a;
  color: #16a34a;
}

.progress-step.current {
  border-color: #bfdbfe;
  background: #f8fbff;
}

.progress-step.current .progress-step__dot {
  background: #1d4ed8;
  border-color: #1d4ed8;
  color: #fff;
}

.step-number {
  font-size: 12px;
  font-weight: 800;
}

.progress-step__body strong {
  display: block;
  color: #0f172a;
  font-size: 13px;
  font-weight: 800;
}

.progress-step__body span {
  display: block;
  margin-top: 2px;
  color: #64748b;
  font-size: 12px;
}

.terminal-alert {
  margin-top: 12px;
}

.side-stack {
  display: grid;
  gap: 14px;
}

.fact-list {
  display: grid;
  gap: 10px;
  margin: 0;
}

.fact-list div {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 12px;
}

.fact-list dt {
  color: #64748b;
  font-size: 12px;
}

.fact-list dd {
  margin: 0;
  color: #0f172a;
  font-size: 13px;
  font-weight: 700;
  text-align: right;
  overflow-wrap: anywhere;
}

.fact-list.compact {
  grid-template-columns: repeat(3, minmax(0, 1fr));
}

.fact-list.compact div {
  display: block;
}

.fact-list.compact dd {
  margin-top: 4px;
  text-align: left;
}

.stage-grid,
.records-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
}

.stage-card {
  padding: 14px;
  border: 1px solid #edf1f7;
  border-radius: 8px;
  background: #f8fafc;
}

.stage-card h4 {
  margin: 0 0 12px;
  color: #0f172a;
  font-size: 13px;
  font-weight: 800;
}

.stage-card__eval {
  margin: 12px 0 0;
  padding: 10px 12px;
  background: #fff;
  border-radius: 6px;
  color: #334155;
  font-size: 13px;
  line-height: 20px;
}

.agreement-download {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin-top: 12px;
  padding: 8px 14px;
  border-radius: 6px;
  background: #eff6ff;
  color: #1d4ed8;
  font-size: 13px;
  font-weight: 600;
  text-decoration: none;
  transition: background 0.15s;
}

.agreement-download:hover {
  background: #dbeafe;
}

.agreement-empty {
  display: inline-flex;
  margin: 0;
  color: #94a3b8;
  font-size: 13px;
  font-weight: 700;
}

.checkin-list {
  display: grid;
  gap: 10px;
}

.checkin-item {
  padding: 12px;
  border: 1px solid #edf1f7;
  border-radius: 8px;
  background: #f8fafc;
}

.checkin-item__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 8px;
}

.checkin-item__header span {
  color: #64748b;
  font-size: 12px;
}

.checkin-item__rating {
  color: #d97706 !important;
  font-weight: 800;
}

.checkin-item p,
.history-item p {
  margin: 0;
  color: #475569;
  font-size: 13px;
  line-height: 20px;
}

.history-item strong {
  display: block;
  margin-bottom: 4px;
  color: #0f172a;
  font-size: 13px;
  font-weight: 800;
}

.small-empty,
.empty-detail {
  display: grid;
  place-items: center;
  min-height: 120px;
  color: #94a3b8;
  font-size: 13px;
}

.empty-detail {
  gap: 10px;
  min-height: 260px;
}

@media (max-width: 980px) {
  .hero-panel,
  .detail-grid,
  .records-grid {
    grid-template-columns: 1fr;
  }

  .hero-panel__cover {
    width: 100%;
    height: 220px;
  }

  .summary-grid,
  .stage-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 768px) {
  .adoption-detail-page {
    padding: 12px;
    gap: 12px;
  }

  .hero-panel__title-row {
    flex-direction: column;
  }

  .fact-list.compact {
    grid-template-columns: 1fr;
  }
}

/* ===== 弹窗内 ===== */
.uploaded-file {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  border: 1px solid #e5e9f2;
  border-radius: 6px;
  background: #f0fdf4;
  color: #166534;
  font-size: 13px;
}

.dialog-hint {
  margin: -4px 0 8px 80px;
  color: #94a3b8;
  font-size: 12px;
}
</style>
