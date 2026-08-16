// 后端基础地址：H5 走 vite 代理(相对路径)，小程序/App 走绝对地址
// #ifdef H5
export const BASE_URL = '' // vite 代理
// #endif
// #ifndef H5
export const BASE_URL = 'http://localhost:8080'
// #endif

// 图片等静态资源基础地址（小程序不能用相对路径，真机改成局域网 IP）
export const STATIC_BASE = 'http://localhost:8080'
