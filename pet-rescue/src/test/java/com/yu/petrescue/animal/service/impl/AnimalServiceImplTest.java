package com.yu.petrescue.animal.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.yu.petrescue.animal.dto.req.AppAnimalPageReq;
import com.yu.petrescue.animal.entity.AnimalEntity;
import java.lang.reflect.Method;
import java.util.Collections;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class AnimalServiceImplTest {

    @Test
    void buildAppPageWrapperIncludesMobileFilterConditions() throws Exception {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), AnimalEntity.class);
        AppAnimalPageReq req = new AppAnimalPageReq();
        req.setGender("m");
        req.setSize("小");
        req.setSterilized(1);
        req.setVaccinationStatus("疫苗齐全");

        LambdaQueryWrapper<AnimalEntity> wrapper = buildAppPageWrapper(req);

        assertThat(wrapper.getSqlSegment()).contains("gender", "size", "sterilized", "vaccination_status");
        assertThat(wrapper.getParamNameValuePairs().values())
                .contains("M", "小", 1, "疫苗齐全");
    }

    @Test
    void buildAppPageWrapperIgnoresEmptyOptionalFilters() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), AnimalEntity.class);
        AppAnimalPageReq req = new AppAnimalPageReq();

        assertThatCode(() -> buildAppPageWrapper(req)).doesNotThrowAnyException();
    }

    @SuppressWarnings("unchecked")
    private LambdaQueryWrapper<AnimalEntity> buildAppPageWrapper(AppAnimalPageReq req) throws Exception {
        Method method = AnimalServiceImpl.class.getDeclaredMethod("buildAppPageWrapper", AppAnimalPageReq.class, java.util.List.class);
        method.setAccessible(true);
        return (LambdaQueryWrapper<AnimalEntity>) method.invoke(nullService(), req, Collections.emptyList());
    }

    private AnimalServiceImpl nullService() {
        return new AnimalServiceImpl(null, null, null, null, null, null, null, null, null);
    }
}
