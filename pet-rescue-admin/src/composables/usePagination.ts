import { reactive, ref } from 'vue';

export interface PaginationState {
  page: number;
  pageSize: number;
  total: number;
}

export function usePagination(initialPageSize = 10) {
  const pagination = reactive<PaginationState>({
    page: 1,
    pageSize: initialPageSize,
    total: 0
  });

  const loading = ref(false);

  const handlePageChange = (page: number) => {
    pagination.page = page;
  };

  const handleSizeChange = (size: number) => {
    pagination.pageSize = size;
    pagination.page = 1;
  };

  const resetPagination = () => {
    pagination.page = 1;
    pagination.total = 0;
  };

  return {
    pagination,
    loading,
    handlePageChange,
    handleSizeChange,
    resetPagination
  };
}
