const TOKEN_KEY = 'eatnow_admin_token'
const SHOP_KEY = 'eatnow_admin_shop'

export function getToken(): string {
  return localStorage.getItem(TOKEN_KEY) || ''
}

export function setToken(token: string) {
  localStorage.setItem(TOKEN_KEY, token)
}

export function removeToken() {
  localStorage.removeItem(TOKEN_KEY)
}

/** 当前门店 id（SUPER 切换器选中值；请求头 X-Shop-Id 来源） */
export function getShopId(): string {
  return localStorage.getItem(SHOP_KEY) || ''
}

export function setShopId(id: string) {
  if (id) {
    localStorage.setItem(SHOP_KEY, String(id))
  } else {
    localStorage.removeItem(SHOP_KEY)
  }
}

export function removeShopId() {
  localStorage.removeItem(SHOP_KEY)
}
