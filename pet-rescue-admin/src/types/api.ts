export interface ApiResponse<T> {
  code: number;
  msg: string;
  data: T;
}

/** MyBatis-Plus 分页结果 */
export interface PageResult<T> {
  records: T[];
  total: number;
  size: number;
  current: number;
  pages: number;
}

/** 简单分页结果 (list-based) */
export interface PageResponse<T> {
  list: T[];
  total: number;
  page: number;
  pageSize: number;
}
