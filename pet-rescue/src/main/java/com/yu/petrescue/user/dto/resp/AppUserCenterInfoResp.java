package com.yu.petrescue.user.dto.resp;

import lombok.Data;

@Data
public class AppUserCenterInfoResp {
    /**
     * 头像
     */
    private String avatar;

    /**
     * 昵称
     */
    private String nickname;

    /**
     * 是否实名/完善资料
     */
    private Boolean isVerified;

    /**
     * 是否为通过审核的志愿者
     */
    private Boolean isVolunteer;

    private Stats stats;

    @Data
    public static class Stats {
        /**
         * 志愿时长累计
         */
        private Integer volunteerHours;

        /**
         * 捐助金额累计
         */
        private Integer donationAmount;

        /**
         * 参与的活动次数
         */
        private Integer eventCount;

        /**
         * Number of animals favorited by the current user.
         */
        private Integer favoriteCount;
    }
}
