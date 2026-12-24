<template>
  <div v-if="total > 0" class="cb-pagination">
    <span class="cb-pagination__total">共 {{ total }} 条</span>
    <el-pagination
      background
      layout="prev, pager, next, sizes"
      :total="total"
      :page-size="pageSize"
      :current-page="page"
      :page-sizes="[6, 8, 12, 20, 50]"
      @current-change="$emit('change', $event)"
      @size-change="$emit('size-change', $event)"
    />
  </div>
</template>

<script>
export default {
  name: 'PaginationBar',
  props: {
    total: { type: Number, default: 0 },
    page: { type: Number, default: 1 },
    pageSize: { type: Number, default: 8 }
  },
  emits: ['change', 'size-change']
}
</script>

<style scoped>
.cb-pagination {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 18px;
  padding-top: 16px;
  border-top: 1px solid var(--cb-border);
  flex-wrap: wrap;
}
.cb-pagination__total { font-size: 12.5px; color: var(--cb-text-3); }
</style>
