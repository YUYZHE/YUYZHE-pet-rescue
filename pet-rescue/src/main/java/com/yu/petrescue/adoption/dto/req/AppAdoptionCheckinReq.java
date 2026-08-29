package com.yu.petrescue.adoption.dto.req;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Data;

/**
 * Current user's adoption check-in request.
 */
@Data
public class AppAdoptionCheckinReq {

    @Size(max = 500, message = "打卡内容不能超过500字")
    private String contentText;

    @Size(max = 255, message = "照片地址不能超过255字")
    private String photoUrl;

    @Size(max = 9, message = "照片最多上传9张")
    private List<@Size(max = 255, message = "照片地址不能超过255字") String> photoUrls;

    @Size(max = 255, message = "视频地址不能超过255字")
    private String videoUrl;

    @Size(max = 3, message = "视频最多上传3个")
    private List<@Size(max = 255, message = "视频地址不能超过255字") String> videoUrls;

    @Min(value = 1, message = "评分最少为1分")
    @Max(value = 5, message = "评分最多为5分")
    private Integer rating;
}
