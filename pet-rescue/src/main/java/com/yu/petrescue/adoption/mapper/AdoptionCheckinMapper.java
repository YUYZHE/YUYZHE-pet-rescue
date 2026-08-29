package com.yu.petrescue.adoption.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yu.petrescue.adoption.entity.AdoptionCheckinEntity;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 领养回访打卡 Mapper 接口
 */
@Mapper
public interface AdoptionCheckinMapper extends BaseMapper<AdoptionCheckinEntity> {

    @Select("""
            <script>
            SELECT application_id AS applicationId, COUNT(*) AS checkinCount
            FROM pr_adoption_checkin
            WHERE application_id IN
            <foreach collection="applicationIds" item="id" open="(" separator="," close=")">
                #{id}
            </foreach>
            GROUP BY application_id
            </script>
            """)
    List<Map<String, Object>> countByApplicationIds(@Param("applicationIds") List<Long> applicationIds);
}
