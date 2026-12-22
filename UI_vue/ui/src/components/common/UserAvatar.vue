<template>
  <span
    class="cb-avatar"
    :style="style"
    :title="name"
  >
    <img v-if="src && !imgError" :src="src" :alt="name" @error="imgError = true" />
    <template v-else>{{ initial }}</template>
  </span>
</template>

<script>
const PALETTE = [
  { bg: '#e8f0ff', fg: '#1d4ed8' },
  { bg: '#e7f7ef', fg: '#15803d' },
  { bg: '#f3edff', fg: '#6d28d9' },
  { bg: '#fff4e5', fg: '#b45309' },
  { bg: '#e6f6fb', fg: '#0369a1' },
  { bg: '#fdeef2', fg: '#be123c' }
]

export default {
  name: 'UserAvatar',
  props: {
    name: { type: String, default: '访客' },
    src: { type: String, default: '' },
    size: { type: [Number, String], default: 36 }
  },
  data() {
    return { imgError: false }
  },
  watch: {
    src() { this.imgError = false }
  },
  computed: {
    initial() {
      const n = (this.name || '访客').trim()
      return n ? n.slice(0, 1).toUpperCase() : '访'
    },
    style() {
      let hash = 0
      const n = this.name || ''
      for (let i = 0; i < n.length; i++) hash = (hash * 31 + n.charCodeAt(i)) % 9973
      const c = PALETTE[hash % PALETTE.length]
      const s = typeof this.size === 'number' ? this.size + 'px' : this.size
      return {
        width: s,
        height: s,
        fontSize: Math.max(11, Math.round(parseInt(s, 10) * 0.42)) + 'px',
        background: c.bg,
        color: c.fg
      }
    }
  }
}
</script>

<style scoped>
.cb-avatar {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  font-weight: 600;
  flex-shrink: 0;
  overflow: hidden;
  user-select: none;
  letter-spacing: 0;
}
.cb-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
</style>
