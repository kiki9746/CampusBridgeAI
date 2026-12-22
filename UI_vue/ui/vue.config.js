const { defineConfig } = require('@vue/cli-service')

module.exports = defineConfig({
  transpileDependencies: true,
  lintOnSave: false,
  // 跨域配置
  devServer: {                 // 设置本地默认端口（9876）
    port: 9876,
    proxy: {                  // 设置代理，必须填
      '/api': {              // 拦截 /api 前缀请求
        target: 'http://localhost:9090',  // 本地后端地址
        changeOrigin: true
      }
    },
    client: {
      overlay: false
    }
  }
})
