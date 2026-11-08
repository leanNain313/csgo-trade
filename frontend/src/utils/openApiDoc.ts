import type { OpenApiParamDoc } from '@/api/openPlatform'

/** 把接口表里的参数 JSON 解析成可编辑、可展示的列表。非法内容当空列表。 */
export const parseOpenApiParamDoc = (raw?: string | null): OpenApiParamDoc[] => {
  if (!raw || !raw.trim()) {
    return []
  }
  try {
    const parsed = JSON.parse(raw) as unknown
    if (!Array.isArray(parsed)) {
      return []
    }
    return parsed.flatMap((item) => {
      if (!item || typeof item !== 'object') {
        return []
      }
      const row = item as Record<string, unknown>
      if (typeof row.name !== 'string' || !row.name.trim()) {
        return []
      }
      return [{
        name: row.name,
        in: typeof row.in === 'string' ? row.in : 'query',
        type: typeof row.type === 'string' ? row.type : 'string',
        required: row.required === true,
        description: typeof row.description === 'string' ? row.description : ''
      }]
    })
  } catch {
    return []
  }
}

/** 按当前页面来源拼一条带令牌头的 curl。查询参数用 {name} 占位。 */
export const buildOpenApiCurl = (origin: string, method: string, path: string, params: OpenApiParamDoc[]) => {
  const httpMethod = (method || 'GET').toUpperCase()
  const query = params
    .filter((item) => (item.in || 'query') === 'query')
    .map((item) => `${encodeURIComponent(item.name)}={${item.name}}`)
    .join('&')
  const url = `${origin}${path}${query ? `?${query}` : ''}`
  const methodFlag = httpMethod === 'GET' ? '' : `-X ${httpMethod} `
  return `curl ${methodFlag}-H "X-Open-Token: <令牌>" "${url}"`
}
