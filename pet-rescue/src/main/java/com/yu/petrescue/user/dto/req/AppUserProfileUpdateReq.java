package com.yu.petrescue.user.dto.req;

import com.yu.petrescue.common.validation.StringIn;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import lombok.Data;

/**
 * App 当前用户画像保存请求。
 */
@Data
public class AppUserProfileUpdateReq {

    @Size(max = 50)
    private String nickname;

    @Size(max = 255)
    private String avatar;

    @Size(max = 255)
    private String avatarObjectName;

    @Size(max = 50)
    private String realName;

    @StringIn(values = {"M", "F", "O", "U"}, message = "性别取值不正确")
    private String gender;

    private LocalDate birthDate;

    @Size(max = 50)
    private String occupation;

    @Size(max = 50)
    private String province;

    @Size(max = 50)
    private String city;

    @Size(max = 255)
    private String address;

    @StringIn(values = {"cat", "dog", "any"}, message = "偏好物种取值不正确")
    private String preferredSpecies;

    @StringIn(values = {"small", "medium", "large", "any"}, message = "偏好体型取值不正确")
    private String preferredSize;

    @Min(1)
    @Max(3)
    private Integer activityLevel;

    @Min(0)
    @Max(2)
    private Integer petExperienceLevel;

    @Min(1)
    @Max(3)
    private Integer housingType;

    @Min(1)
    @Max(3)
    private Integer careTimeLevel;

    @Size(max = 20)
    private String homeSize;

    @Size(max = 50)
    private String petExperience;

    @Size(max = 50)
    private String dailyActivity;

    private Integer hasChildren;

    private Integer hasElderly;

    @Size(max = 200)
    private String hobbies;
}
