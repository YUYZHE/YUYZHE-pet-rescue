import { ElMessageBox } from 'element-plus';

export function useConfirm() {
  const confirmDelete = (title = '确定删除该记录？') => {
    return ElMessageBox.confirm(title, '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    });
  };

  const confirmAction = (message: string, title = '提示') => {
    return ElMessageBox.confirm(message, title, {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'info'
    });
  };

  return { confirmDelete, confirmAction };
}
