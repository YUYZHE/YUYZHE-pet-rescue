package com.yu.petrescue.common.dto.resp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 平台工作台最近动态项。
 */
@Data
public class PlatformDashboardRecentItemResp {

    private Long id;

    private String type;

    private String title;

    private String subtitle;

    private Integer status;

    private String statusText;

    private BigDecimal amount;

    private LocalDateTime occurredAt;

    private String targetPath;
}
