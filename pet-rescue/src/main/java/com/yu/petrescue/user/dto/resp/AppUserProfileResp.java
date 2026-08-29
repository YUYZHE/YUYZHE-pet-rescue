package com.yu.petrescue.user.dto.resp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * App 当前用户画像响应。
 */
@Data
public class AppUserProfileResp {

    private Long id;

    private Long userId;

    private String avatar;

    private String avatarObjectName;

    private String nickname;

    private String realName;

    private String gender;

    private LocalDate birthDate;

    private String occupation;

    private String province;

    private String city;

    private String address;

    private String preferredSpecies;

    private String preferredSize;

    private Integer activityLevel;

    private Integer petExperienceLevel;

    private Integer housingType;

    private Integer careTimeLevel;

    private String homeSize;

    private String petExperience;

    private String dailyActivity;

    private Integer hasChildren;

    private Integer hasElderly;

    private String hobbies;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
