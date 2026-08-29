package com.yu.petrescue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CodeReviewFollowupTest {

    @Test
    void appRoutesKeepOnlyCanonicalMappings() throws IOException {
        String fileController = readSource("src/main/java/com/yu/petrescue/common/controller/file/FileController.java");
        String appUserController = readSource("src/main/java/com/yu/petrescue/user/controller/app/AppUserController.java");

        assertThat(fileController).contains("@RequestMapping(\"/file\")");
        assertThat(fileController).doesNotContain("@RequestMapping({");
        assertThat(appUserController).contains("@RequestMapping(\"/app/user\")");
        assertThat(appUserController).doesNotContain("@RequestMapping({");
        assertThat(appUserController).doesNotContain("@GetMapping({");
    }

    @Test
    void distancePagingDoesNotUseFixedCandidateCutoff() throws IOException {
        String animalService = readSource("src/main/java/com/yu/petrescue/animal/service/impl/AnimalServiceImpl.java");

        assertThat(animalService).doesNotContain("CANDIDATE_ANIMAL_LIMIT");
        assertThat(animalService).doesNotContain("wrapper.last(\"LIMIT \"");
    }

    @Test
    void recommendationRecomputeWritesBeforeCleaningStaleCache() throws IOException {
        String recommendationService = readSource("src/main/java/com/yu/petrescue/recommendation/service/impl/RecommendationServiceImpl.java");
        int candidateQueryIndex = recommendationService.indexOf("List<AnimalEntity> candidates = animalService.lambdaQuery()");
        int upsertIndex = recommendationService.indexOf("recommendationResultMapper::upsert");
        int cleanupIndex = recommendationService.indexOf("cleanupStaleRecommendationResults(userId, algorithmVersion, refreshedAnimalIds)");

        assertThat(recommendationService).contains("@Transactional(rollbackFor = Exception.class)\n    public void recompute");
        assertThat(candidateQueryIndex).isGreaterThanOrEqualTo(0);
        assertThat(upsertIndex).isGreaterThan(candidateQueryIndex);
        assertThat(cleanupIndex).isGreaterThan(upsertIndex);
    }

    @Test
    void agreementFileEntrancesUseStablePreviewAndDownloadApis() throws IOException {
        String fileController = readSource("src/main/java/com/yu/petrescue/common/controller/file/FileController.java");
        String adoptionConvert = readSource("src/main/java/com/yu/petrescue/adoption/convert/AppAdoptionRecordConvert.java");
        String authService = readSource("src/main/java/com/yu/petrescue/user/service/impl/AuthServiceImpl.java");
        String appDetail = readSource("../pet-rescue-mb/src/views/my/adoption/detail.vue");
        String orgDetail = readSource("../pet-rescue-admin/src/views/org/adoptions/detail.vue");
        String agreementFooter = readSource("../pet-rescue-mb/src/components/AgreementFooter.vue");
        String donationRecords = readSource("../pet-rescue-mb/src/views/my/donation/index.vue");
        String appMessage = readSource("../pet-rescue-mb/src/views/message/index.vue");

        assertThat(fileController).contains(
                "@GetMapping(\"/preview\")",
                "@GetMapping(\"/download\")",
                "ContentDisposition.attachment()",
                "minioService.download(normalizedObjectName)");
        assertThat(adoptionConvert).contains(
                "协议文件返回稳定 objectName",
                "resp.setFileUrl(entity.getFileUrl())");
        assertThat(authService).contains(
                "authProperties.isCodeDebugEnabled() && \"dev-captcha\".equals(captchaVerifyParam)",
                "本地调试验证码通过");
        assertThat(appDetail).contains(
                "agreementPreviewUrl",
                "/file/preview?objectName=",
                ":href=\"agreementPreviewUrl(detail.agreement.fileUrl)\"",
                "协议文件暂未上传");
        assertThat(orgDetail).contains(
                "agreementPreviewUrl",
                "/file/preview?objectName=",
                ":href=\"agreementPreviewUrl(detail.agreement.fileUrl)\"",
                "agreement-empty");
        assertThat(agreementFooter).doesNotContain("href=\"#\"");
        assertThat(donationRecords).doesNotContain("证明功能待接入", "requestDonationCertificate");
        assertThat(appMessage)
                .contains("消息互动", "totalUnreadCount", "newMessageNotice")
                .doesNotContain("activeTab", "notification", "暂无系统通知", "Bell");
    }

    @Test
    void reuploadedAgreementClearsStaleSignatureState() throws IOException {
        String adoptionService = readSource("src/main/java/com/yu/petrescue/adoption/service/impl/AdoptionApplicationServiceImpl.java");

        assertThat(adoptionService).contains(
                "LocalDateTime signedAt = Objects.equals(signStatus, AGREEMENT_SIGNED) ? req.getSignedAt() : null",
                ".set(AdoptionAgreementEntity::getSignedAt, signedAt)",
                ".set(!Objects.equals(signStatus, AGREEMENT_SIGNED), AdoptionAgreementEntity::getUserSignature, null)",
                ".set(!Objects.equals(signStatus, AGREEMENT_SIGNED), AdoptionAgreementEntity::getOrganizationSignature, null)");
        assertThat(adoptionService).doesNotContain("adoptionAgreementService.saveOrUpdate(agreement)");
    }

    @Test
    void organizationApplicationKeepsLocationUntilOrganizationCreated() throws IOException {
        String createReq = readSource("src/main/java/com/yu/petrescue/organization/dto/req/AppOrganizationApplicationCreateReq.java");
        String applicationEntity = readSource("src/main/java/com/yu/petrescue/organization/entity/OrganizationApplicationEntity.java");
        String applicationService = readSource("src/main/java/com/yu/petrescue/organization/service/impl/OrganizationApplicationServiceImpl.java");
        String initSchema = readSource("src/main/resources/db/init/pr_init_schema.sql");
        String appForm = readSource("../pet-rescue-mb/src/views/my/organization-application/index.vue");

        assertThat(createReq).contains("private BigDecimal latitude", "private BigDecimal longitude");
        assertThat(applicationEntity).contains("@TableField(\"latitude\")", "@TableField(\"longitude\")");
        assertThat(applicationService).contains(
                "application.setLatitude(req.getLatitude())",
                "application.setLongitude(req.getLongitude())",
                "organization.setLatitude(application.getLatitude())",
                "organization.setLongitude(application.getLongitude())");
        assertThat(initSchema).contains(
                "latitude DECIMAL(10,7) NULL COMMENT '机构纬度'",
                "longitude DECIMAL(10,7) NULL COMMENT '机构经度'");
        assertThat(appForm).contains("v-model.number=\"form.latitude\"", "v-model.number=\"form.longitude\"");
    }

    private String readSource(String path) throws IOException {
        return Files.readString(Path.of(path));
    }
}
