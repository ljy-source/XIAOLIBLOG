<template>
  <div class="page site-settings">
    <div class="welcome">
      <div>
        <h2 class="title">站点设置</h2>
        <p class="subtitle">管理站点基本信息、联系方式等全局配置</p>
      </div>
      <el-button type="primary" :icon="Check" @click="onSave" :loading="saving">保存修改</el-button>
    </div>

    <!-- 基本信息 -->
    <div class="page-card">
      <h3 class="section-title">
        <el-icon><Setting /></el-icon> 基本信息
      </h3>
      <el-form label-width="120px" style="max-width: 680px">
        <el-form-item label="站点名称">
          <el-input v-model="form.siteName" placeholder="显示在前台页脚和标题" maxlength="50" />
        </el-form-item>
        <el-form-item label="站点标语">
          <el-input v-model="form.siteTag" placeholder="关于页 hero 区域的短标语" maxlength="80" />
        </el-form-item>
        <el-form-item label="站点描述">
          <el-input v-model="form.siteDesc" type="textarea" :rows="3" placeholder="前台页脚品牌区简介" maxlength="200" />
        </el-form-item>
        <el-form-item label="关于正文">
          <el-input v-model="form.aboutBody" type="textarea" :rows="4" placeholder="「关于」页面主体内容（支持纯文本）" maxlength="1000" />
        </el-form-item>
        <el-form-item label="SEO 关键词">
          <el-input v-model="form.keywords" placeholder="逗号分隔的关键词，用于 SEO meta" maxlength="200" />
        </el-form-item>
      </el-form>
    </div>

    <!-- 联系信息 -->
    <div class="page-card contact-card">
      <h3 class="section-title">
        <el-icon><Message /></el-icon> 联系信息
        <span class="section-hint">以下信息会展示在前台页脚「联系」列与「关于」页面</span>
      </h3>
      <el-form label-width="100px" style="max-width: 680px">
        <el-form-item label="邮箱">
          <el-input v-model="form.email" placeholder="your@email.com" maxlength="100">
            <template #prefix><el-icon><Message /></el-icon></template>
          </el-input>
        </el-form-item>
        <el-form-item label="GitHub">
          <el-input v-model="form.github" placeholder="https://github.com/yourname" maxlength="255">
            <template #prefix><el-icon><Link /></el-icon></template>
          </el-input>
        </el-form-item>
        <el-form-item label="微信号">
          <el-input v-model="form.wechat" placeholder="微信 ID 或二维码描述" maxlength="100">
            <template #prefix><el-icon><ChatDotRound /></el-icon></template>
          </el-input>
        </el-form-item>
        <el-divider content-position="left">备案信息</el-divider>
        <el-form-item label="ICP 备案号">
          <el-input v-model="form.icp" placeholder="例如：京ICP备xxxxxxxx号" maxlength="100">
            <template #prefix><el-icon><Postcard /></el-icon></template>
          </el-input>
        </el-form-item>
        <el-form-item label="备案链接">
          <el-input v-model="form.icpLink" placeholder="https://beian.miit.gov.cn" maxlength="255" />
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Check, Setting, Message, Link, ChatDotRound, Postcard } from '@element-plus/icons-vue'
import { getSiteConfig, saveBatchSiteConfig } from '@/api/site'

const saving = ref(false)

// 表单字段 → configKey 映射
const keyMap = {
  siteName: 'siteName',
  siteTag: 'siteTag',
  siteDesc: 'siteDesc',
  aboutBody: 'aboutBody',
  keywords: 'site.keywords',
  email: 'email',
  github: 'github',
  wechat: 'wechat',
  icp: 'icp',
  icpLink: 'icpLink'
}

const form = reactive({
  siteName: '',
  siteTag: '',
  siteDesc: '',
  aboutBody: '',
  keywords: '',
  email: '',
  github: '',
  wechat: '',
  icp: '',
  icpLink: ''
})

/** 将后端 Map 填充到表单 */
function fillForm(config) {
  form.siteName = config['siteName'] || ''
  form.siteTag = config['siteTag'] || ''
  form.siteDesc = config['siteDesc'] || ''
  form.aboutBody = config['aboutBody'] || ''
  form.keywords = config['site.keywords'] || ''
  form.email = config['email'] || ''
  form.github = config['github'] || ''
  form.wechat = config['wechat'] || ''
  form.icp = config['icp'] || ''
  form.icpLink = config['icpLink'] || ''
}

/** 将表单转为后端 Map */
function toPayload() {
  return {
    siteName: form.siteName,
    siteTag: form.siteTag,
    siteDesc: form.siteDesc,
    aboutBody: form.aboutBody,
    'site.keywords': form.keywords,
    email: form.email,
    github: form.github,
    wechat: form.wechat,
    icp: form.icp,
    icpLink: form.icpLink
  }
}

async function loadConfig() {
  try {
    const res = await getSiteConfig()
    fillForm(res || {})
  } catch (e) {
    // ignore
  }
}

async function onSave() {
  saving.value = true
  try {
    await saveBatchSiteConfig(toPayload())
    ElMessage.success('保存成功')
  } catch (e) {
    ElMessage.error('保存失败')
  } finally {
    saving.value = false
  }
}

onMounted(loadConfig)
</script>

<style lang="scss" scoped>
.site-settings {
  .welcome {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 20px;

    .title {
      margin: 0 0 6px;
      font-size: 20px;
      font-weight: 600;
    }

    .subtitle {
      margin: 0;
      color: #94a3b8;
      font-size: 13px;
    }
  }
}

.page-card {
  background: #fff;
  border-radius: 10px;
  padding: 24px 28px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.06);
  margin-bottom: 20px;

  .section-title {
    display: flex;
    align-items: center;
    gap: 8px;
    margin: 0 0 22px;
    font-size: 16px;
    font-weight: 600;
    color: #1e293b;

    .section-hint {
      margin-left: auto;
      font-size: 12px;
      font-weight: 400;
      color: #94a3b8;
    }
  }

  .el-divider {
    margin: 12px 0 18px;
  }
}

.contact-card {
  border-left: 3px solid #409eff;
}
</style>
