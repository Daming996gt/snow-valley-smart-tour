/**
 * 环境配置：DEV / DEMO / PROD 三套地址集中在当前文件。
 * 页面与服务不得自行拼接域名，统一从 services/request.js 读取 baseUrl。
 */
const ENV_CONFIG = {
  DEV: {
    key: 'DEV',
    name: '开发环境',
    baseUrl: 'http://localhost:8080/api/v1'
  },
  DEMO: {
    key: 'DEMO',
    name: '演示环境',
    baseUrl: 'https://demo-api.example.com/api/v1'
  },
  PROD: {
    key: 'PROD',
    name: '生产环境',
    baseUrl: 'https://api.example.com/api/v1'
  }
}

// 微信开发者工具与真机通过 envVersion 区分 develop / trial / release。
const VERSION_TO_ENV = {
  develop: 'DEV',
  trial: 'DEMO',
  release: 'PROD'
}

const DEFAULT_ENV_KEY = 'DEV'

function resolveEnvVersion() {
  try {
    const info = wx.getAccountInfoSync()
    return (info && info.miniProgram && info.miniProgram.envVersion) || 'develop'
  } catch (error) {
    return 'develop'
  }
}

const envVersion = resolveEnvVersion()
const envKey = VERSION_TO_ENV[envVersion] || DEFAULT_ENV_KEY
const current = ENV_CONFIG[envKey]

module.exports = {
  ENV_CONFIG,
  envVersion,
  envKey,
  envName: current.name,
  baseUrl: current.baseUrl,
  timeout: 10000
}
