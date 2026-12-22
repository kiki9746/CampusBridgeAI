<template>
  <component :is="layoutComponent">
    <router-view v-slot="{ Component }">
      <transition name="cb-fade" mode="out-in">
        <component :is="Component" />
      </transition>
    </router-view>
  </component>
</template>

<script>
import LegacyLayout from './components/Layout.vue'
import WorkspaceLayout from './layouts/WorkspaceLayout.vue'

export default {
  name: 'App',
  components: {
    LegacyLayout,
    WorkspaceLayout
  },
  computed: {
    layoutComponent() {
      const layout = this.$route.meta && this.$route.meta.layout
      return layout === 'workspace' ? 'WorkspaceLayout' : 'LegacyLayout'
    }
  }
}
</script>

<style>
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}
body {
  font-family: var(--cb-font);
  -webkit-font-smoothing: antialiased;
  -moz-osx-font-smoothing: grayscale;
  background-color: var(--cb-bg);
  color: var(--cb-text);
}
</style>
