package com.yu.petrescue.user.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yu.petrescue.common.service.MinioStorageService;
import com.yu.petrescue.donation.entity.DonationRecordEntity;
import com.yu.petrescue.donation.service.DonationRecordService;
import com.yu.petrescue.organization.entity.EventParticipantEntity;
import com.yu.petrescue.organization.service.EventParticipantService;
import com.yu.petrescue.recommendation.service.UserAnimalInteractionService;
import com.yu.petrescue.user.dto.req.AppUserProfileUpdateReq;
import com.yu.petrescue.user.dto.resp.AppUserCenterInfoResp;
import com.yu.petrescue.user.dto.resp.AppUserProfileResp;
import com.yu.petrescue.user.entity.UserEntity;
import com.yu.petrescue.user.entity.UserProfileEntity;
import com.yu.petrescue.user.mapper.UserMapper;
import com.yu.petrescue.user.service.UserProfileService;
import com.yu.petrescue.user.service.UserService;
import com.yu.petrescue.volunteer.entity.VolunteerEntity;
import com.yu.petrescue.volunteer.service.VolunteerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheConfig;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.Locale;

import static com.yu.petrescue.common.exception.enums.GlobalErrorCodeConstants.UNAUTHORIZED;
import static com.yu.petrescue.common.exception.util.ServiceExceptionUtil.exception;
import static com.yu.petrescue.user.enums.UserErrorCodeConstants.USER_NICKNAME_DUPLICATED;

/**
 * 用户主服务实现类
 * <p>
 * 提供用户信息管理、用户中心数据聚合、个人资料维护等核心功能。
 * 用户中心数据使用Spring Cache进行缓存，修改资料时自动失效缓存。
 * </p>
 * <p>
 * <b>数据聚合说明：</b>
 * 用户中心汇总了志愿者时长、捐款金额、参与活动数、收藏动物数等统计数据，
 * 这些数据来自多个关联模块（volunteer、donation、organization、recommendation）。
 * </p>
 *
 * @author YU
 */
@CacheConfig(cacheNames = "user")
@Service
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl extends ServiceImpl<UserMapper, UserEntity> implements UserService {

    /**
     * 志愿者状态：正常/活跃
     */
    private static final int VOLUNTEER_STATUS_ACTIVE = 0;
    /**
     * 活动参与状态：已参与
     */
    private static final int EVENT_PARTICIPANT_STATUS_ATTENDED = 3;
    /**
     * 用户中心缓存Key：基于当前登录用户ID动态生成
     */
    private static final String USER_CENTER_CACHE_KEY =
            "T(com.yu.petrescue.user.constant.UserCacheKeyConstants).CENTER_INFO_PREFIX + T(cn.dev33.satoken.stp.StpUtil).getLoginIdAsLong()";

    private final UserProfileService userProfileService;
    private final VolunteerService volunteerService;
    private final EventParticipantService eventParticipantService;
    private final DonationRecordService donationRecordService;
    private final UserAnimalInteractionService userAnimalInteractionService;
    private final MinioStorageService minioStorageService;

    /**
     * 获取用户中心信息
     * <p>
     * 聚合当前用户的中心数据，包括头像、昵称、认证状态、志愿者状态，
     * 以及各类统计数据（志愿者时长、捐款金额、活动数、收藏数）。
     * 结果会被缓存，缓存Key基于用户ID。
     * </p>
     * <p>
     * <b>注意：</b>缓存未命中时会打印info日志，用于监控缓存命中率。
     * </p>
     *
     * @return 用户中心信息响应，包含用户基础信息和统计汇总
     */
    @Cacheable(
            key = USER_CENTER_CACHE_KEY,
            unless = "#result == null")
    @Override
    public AppUserCenterInfoResp getCenterInfo() {
        // 步骤1：获取当前登录用户ID
        Long userId = StpUtil.getLoginIdAsLong();
        log.info("用户中心缓存未命中，开始聚合数据库数据，userId={}", userId);

        // 步骤2：获取用户基础信息
        UserEntity user = getCurrentUser(userId);

        // 步骤3：获取用户扩展资料
        UserProfileEntity profile = userProfileService.lambdaQuery()
                .eq(UserProfileEntity::getUserId, userId)
                .one();

        // 步骤4：计算志愿者总时长（累加所有已完成的志愿时长）
        int volunteerHours = volunteerService.lambdaQuery()
                .eq(VolunteerEntity::getUserId, userId)
                .list()
                .stream()
                .map(VolunteerEntity::getTotalHours)
                .filter(hours -> hours != null && hours > 0)
                .reduce(0, Integer::sum);

        // 步骤5：判断是否为活跃志愿者
        boolean isVolunteer = volunteerService.lambdaQuery()
                .eq(VolunteerEntity::getUserId, userId)
                .eq(VolunteerEntity::getStatus, VOLUNTEER_STATUS_ACTIVE)
                .count() > 0;

        // 步骤6：统计已参与的活动次数
        int eventCount = Math.toIntExact(eventParticipantService.lambdaQuery()
                .eq(EventParticipantEntity::getUserId, userId)
                .eq(EventParticipantEntity::getStatus, EVENT_PARTICIPANT_STATUS_ATTENDED)
                .count());

        // 步骤7：累加捐款总金额
        BigDecimal donationTotal = donationRecordService.lambdaQuery()
                .eq(DonationRecordEntity::getUserId, userId)
                .list()
                .stream()
                .map(DonationRecordEntity::getAmount)
                .filter(amount -> amount != null && amount.compareTo(BigDecimal.ZERO) > 0)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 步骤8：获取收藏动物数量
        int favoriteCount = Math.toIntExact(userAnimalInteractionService.countFavorites(userId));

        // 步骤9：构建统计信息
        AppUserCenterInfoResp.Stats stats = new AppUserCenterInfoResp.Stats();
        stats.setVolunteerHours(volunteerHours);
        stats.setDonationAmount(donationTotal.intValue());
        stats.setEventCount(eventCount);
        stats.setFavoriteCount(favoriteCount);

        // 步骤10：构建完整响应
        AppUserCenterInfoResp resp = new AppUserCenterInfoResp();
        resp.setAvatar(resolveAvatar(profile));
        resp.setNickname(resolveNickname(user, profile));
        resp.setIsVerified(profile != null);
        resp.setIsVolunteer(isVolunteer);
        resp.setStats(stats);

        log.info("用户中心数据聚合完成，userId={}，hasProfile={}，isVolunteer={}，volunteerHours={}，donationAmount={}，eventCount={}",
                userId, profile != null, isVolunteer, volunteerHours, donationTotal, eventCount);
        return resp;
    }

    /**
     * 获取当前用户个人资料
     * <p>
     * 返回当前登录用户的详细个人资料，包括基本信息、偏好设置等。
     * </p>
     *
     * @return 用户个人资料响应
     */
    @Override
    public AppUserProfileResp getCurrentProfile() {
        Long userId = StpUtil.getLoginIdAsLong();
        log.debug("查询当前用户画像，userId={}", userId);
        UserEntity user = getCurrentUser(userId);
        UserProfileEntity profile = getProfileByUserId(userId);
        log.debug("当前用户画像查询完成，userId={}，profileExists={}", userId, profile != null);
        return buildProfileResp(user, profile);
    }

    /**
     * 保存当前用户个人资料
     * <p>
     * 创建或更新当前用户的个人资料。保存成功后会自动清除用户中心缓存。
     * 如果修改了昵称，会检查昵称是否与其他用户重复。
     * </p>
     * <p>
     * <b>更新逻辑：</b>
     * <ul>
     *   <li>昵称修改需要检查唯一性</li>
     *   <li>资料不存在时创建新记录</li>
     *   <li>资料存在时更新已有记录</li>
     * </ul>
     * </p>
     *
     * @param req 包含待保存资料的请求对象
     * @return 更新后的用户资料响应
     */
    @CacheEvict(key = USER_CENTER_CACHE_KEY)
    @Transactional(rollbackFor = Exception.class)
    @Override
    public AppUserProfileResp saveCurrentProfile(AppUserProfileUpdateReq req) {
        Long userId = StpUtil.getLoginIdAsLong();
        log.info("开始保存当前用户画像，userId={}，将清理用户中心缓存", userId);
        UserEntity user = getCurrentUser(userId);

        // 步骤1：处理昵称更新（需检查唯一性）
        String nickname = normalizeText(req.getNickname());
        if (StringUtils.hasText(nickname) && !nickname.equals(user.getUsername())) {
            // 检查昵称是否被其他用户使用
            boolean nicknameUsed = this.lambdaQuery()
                    .eq(UserEntity::getUsername, nickname)
                    .ne(UserEntity::getId, userId)
                    .count() > 0;
            if (nicknameUsed) {
                throw exception(USER_NICKNAME_DUPLICATED);
            }

            // 更新用户昵称
            UserEntity updateUser = new UserEntity();
            updateUser.setId(userId);
            updateUser.setUsername(nickname);
            this.updateById(updateUser);
            user.setUsername(nickname);
            log.info("当前用户昵称已更新，userId={}，nickname={}", userId, nickname);
        }

        // 步骤2：检查用户资料是否存在
        UserProfileEntity profile = getProfileByUserId(userId);
        if (profile == null) {
            // 资料不存在，创建新记录
            profile = new UserProfileEntity();
            profile.setUserId(userId);
            applyProfileUpdate(profile, req);
            userProfileService.save(profile);
            log.info("当前用户画像已创建，userId={}，profileId={}", userId, profile.getId());
        } else {
            // 资料存在，执行更新
            updateProfileById(profile.getId(), req);
            log.info("当前用户画像已更新，userId={}，profileId={}", userId, profile.getId());
            profile = userProfileService.getById(profile.getId());
        }

        log.info("当前用户画像保存完成，userId={}，用户中心缓存已失效", userId);
        return buildProfileResp(user, profile);
    }

    // ==================== 私有辅助方法 ====================

    /**
     * 获取当前登录用户
     * <p>
     * 根据用户ID查询用户，不存在则抛出未授权异常。
     * </p>
     *
     * @param userId 用户ID
     * @return 用户实体
     */
    private UserEntity getCurrentUser(Long userId) {
        UserEntity user = this.getById(userId);
        if (user == null) {
            throw exception(UNAUTHORIZED);
        }
        return user;
    }

    /**
     * 根据用户ID获取用户扩展资料
     *
     * @param userId 用户ID
     * @return 用户资料实体，不存在则返回null
     */
    private UserProfileEntity getProfileByUserId(Long userId) {
        return userProfileService.lambdaQuery()
                .eq(UserProfileEntity::getUserId, userId)
                .one();
    }

    /**
     * 应用资料更新到实体
     * <p>
     * 将请求中的字段应用到资料实体上，包括头像、基本信息、偏好设置等。
     * 空字符串会被转换为null，指针/级别字段会被规范化到有效范围内。
     * </p>
     *
     * @param profile 资料实体
     * @param req     更新请求
     */
    private void applyProfileUpdate(UserProfileEntity profile, AppUserProfileUpdateReq req) {
        // 处理头像：优先使用objectName，兼容legacy的avatar字段
        String avatarObjectName = normalizeAvatarObjectName(req);
        if (StringUtils.hasText(avatarObjectName)) {
            profile.setAvatar(avatarObjectName);
        }
        profile.setRealName(normalizeText(req.getRealName()));
        profile.setGender(normalizeGender(req.getGender()));
        profile.setBirthDate(req.getBirthDate());
        profile.setOccupation(normalizeText(req.getOccupation()));
        profile.setProvince(normalizeText(req.getProvince()));
        profile.setCity(normalizeText(req.getCity()));
        profile.setAddress(normalizeText(req.getAddress()));
        profile.setPreferredSpecies(normalizePreferredSpecies(req.getPreferredSpecies()));
        profile.setPreferredSize(normalizePreferredSize(req.getPreferredSize()));
        profile.setActivityLevel(level(req.getActivityLevel(), 1, 3, 2));
        profile.setPetExperienceLevel(level(req.getPetExperienceLevel(), 0, 2, 1));
        profile.setHousingType(level(req.getHousingType(), 1, 3, 2));
        profile.setCareTimeLevel(level(req.getCareTimeLevel(), 1, 3, 2));
        profile.setHomeSize(normalizeText(req.getHomeSize()));
        profile.setPetExperience(normalizeText(req.getPetExperience()));
        profile.setDailyActivity(normalizeText(req.getDailyActivity()));
        profile.setHasChildren(flag(req.getHasChildren()));
        profile.setHasElderly(flag(req.getHasElderly()));
        profile.setHobbies(normalizeText(req.getHobbies()));
    }

    /**
     * 根据资料ID更新资料
     * <p>
     * 使用MyBatis-Plus的lambdaUpdate进行条件更新，
     * 只更新请求中实际传入的字段。
     * </p>
     *
     * @param profileId 资料ID
     * @param req       更新请求
     */
    private void updateProfileById(Long profileId, AppUserProfileUpdateReq req) {
        var update = userProfileService.lambdaUpdate()
                .eq(UserProfileEntity::getId, profileId)
                .set(UserProfileEntity::getRealName, normalizeText(req.getRealName()))
                .set(UserProfileEntity::getGender, normalizeGender(req.getGender()))
                .set(UserProfileEntity::getBirthDate, req.getBirthDate())
                .set(UserProfileEntity::getOccupation, normalizeText(req.getOccupation()))
                .set(UserProfileEntity::getProvince, normalizeText(req.getProvince()))
                .set(UserProfileEntity::getCity, normalizeText(req.getCity()))
                .set(UserProfileEntity::getAddress, normalizeText(req.getAddress()))
                .set(UserProfileEntity::getPreferredSpecies, normalizePreferredSpecies(req.getPreferredSpecies()))
                .set(UserProfileEntity::getPreferredSize, normalizePreferredSize(req.getPreferredSize()))
                .set(UserProfileEntity::getActivityLevel, level(req.getActivityLevel(), 1, 3, 2))
                .set(UserProfileEntity::getPetExperienceLevel, level(req.getPetExperienceLevel(), 0, 2, 1))
                .set(UserProfileEntity::getHousingType, level(req.getHousingType(), 1, 3, 2))
                .set(UserProfileEntity::getCareTimeLevel, level(req.getCareTimeLevel(), 1, 3, 2))
                .set(UserProfileEntity::getHomeSize, normalizeText(req.getHomeSize()))
                .set(UserProfileEntity::getPetExperience, normalizeText(req.getPetExperience()))
                .set(UserProfileEntity::getDailyActivity, normalizeText(req.getDailyActivity()))
                .set(UserProfileEntity::getHasChildren, flag(req.getHasChildren()))
                .set(UserProfileEntity::getHasElderly, flag(req.getHasElderly()))
                .set(UserProfileEntity::getHobbies, normalizeText(req.getHobbies()));

        // 头像单独处理（有值才更新）
        String avatarObjectName = normalizeAvatarObjectName(req);
        if (StringUtils.hasText(avatarObjectName)) {
            update.set(UserProfileEntity::getAvatar, avatarObjectName);
        }
        update.update();
    }

    /**
     * 构建用户资料响应
     * <p>
     * 合并UserEntity和UserProfileEntity的数据，构建完整的个人资料响应。
     * 如果profile为null，使用默认值填充。
     * </p>
     *
     * @param user    用户基础信息
     * @param profile 用户扩展资料
     * @return 用户资料响应
     */
    private AppUserProfileResp buildProfileResp(UserEntity user, UserProfileEntity profile) {
        AppUserProfileResp resp = new AppUserProfileResp();
        resp.setUserId(user.getId());
        resp.setNickname(user.getUsername());

        // profile为null时使用默认值
        if (profile == null) {
            resp.setHasChildren(0);
            resp.setHasElderly(0);
            resp.setPreferredSpecies("any");
            resp.setPreferredSize("any");
            resp.setActivityLevel(2);
            resp.setPetExperienceLevel(1);
            resp.setHousingType(2);
            resp.setCareTimeLevel(2);
            return resp;
        }

        // 填充完整资料信息
        resp.setId(profile.getId());
        resp.setAvatar(resolveAvatar(profile));
        resp.setAvatarObjectName(profile.getAvatar());
        resp.setRealName(profile.getRealName());
        resp.setGender(profile.getGender());
        resp.setBirthDate(profile.getBirthDate());
        resp.setOccupation(profile.getOccupation());
        resp.setProvince(profile.getProvince());
        resp.setCity(profile.getCity());
        resp.setAddress(profile.getAddress());
        resp.setPreferredSpecies(profile.getPreferredSpecies());
        resp.setPreferredSize(profile.getPreferredSize());
        resp.setActivityLevel(profile.getActivityLevel());
        resp.setPetExperienceLevel(profile.getPetExperienceLevel());
        resp.setHousingType(profile.getHousingType());
        resp.setCareTimeLevel(profile.getCareTimeLevel());
        resp.setHomeSize(profile.getHomeSize());
        resp.setPetExperience(profile.getPetExperience());
        resp.setDailyActivity(profile.getDailyActivity());
        resp.setHasChildren(profile.getHasChildren());
        resp.setHasElderly(profile.getHasElderly());
        resp.setHobbies(profile.getHobbies());
        resp.setCreatedAt(profile.getCreatedAt());
        resp.setUpdatedAt(profile.getUpdatedAt());
        return resp;
    }

    /**
     * 解析头像URL
     * <p>
     * 头像存储可能有三种形式：
     * <ul>
     *   <li>null或空：返回null</li>
     *   <li>HTTP/HTTPS URL：直接返回</li>
     *   <li>MinIO objectName：转换为预签名URL（24小时有效）</li>
     * </ul>
     * 转换失败时降级返回null。
     * </p>
     *
     * @param profile 用户资料
     * @return 可访问的头像URL或null
     */
    private String resolveAvatar(UserProfileEntity profile) {
        if (profile == null || !StringUtils.hasText(profile.getAvatar())) {
            return null;
        }
        // 已经是HTTP URL，直接返回
        if (isHttpUrl(profile.getAvatar())) {
            return profile.getAvatar();
        }
        // MinIO objectName，生成预签名URL
        try {
            return minioStorageService.getPresignedUrl(profile.getAvatar(), 24);
        } catch (RuntimeException ex) {
            log.warn("用户头像 URL 生成失败，降级返回 null。objectName={}", profile.getAvatar());
            return null;
        }
    }

    /**
     * 解析昵称
     * <p>
     * 优先使用用户资料中的昵称，若无则使用用户实体中的username。
     * </p>
     */
    private String resolveNickname(UserEntity user, UserProfileEntity profile) {
        return user.getUsername();
    }

    /**
     * 标准化文本字段
     * <p>
     * 去除首尾空格，空字符串转为null。
     * </p>
     */
    private String normalizeText(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    /**
     * 标准化性别字段
     * <p>
     * 转为大写，空值默认为"U"（未知）。
     * </p>
     */
    private String normalizeGender(String gender) {
        if (!StringUtils.hasText(gender)) {
            return "U";
        }
        return gender.trim().toUpperCase(Locale.ROOT);
    }

    /**
     * 标准化偏好物种
     * <p>
     * 仅允许：cat、dog、any，其他值默认为any。
     * </p>
     */
    private String normalizePreferredSpecies(String value) {
        if (!StringUtils.hasText(value)) {
            return "any";
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "cat", "dog", "any" -> normalized;
            default -> "any";
        };
    }

    /**
     * 标准化偏好体型
     * <p>
     * 仅允许：small、medium、large、any，其他值默认为any。
     * </p>
     */
    private String normalizePreferredSize(String value) {
        if (!StringUtils.hasText(value)) {
            return "any";
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "small", "medium", "large", "any" -> normalized;
            default -> "any";
        };
    }

    /**
     * 规范化级别值到有效范围内
     * <p>
     * 如果值超出范围，返回最近的边界值；null时返回默认值。
     * </p>
     *
     * @param value        原始值
     * @param min          最小值
     * @param max          最大值
     * @param defaultValue 默认值
     * @return 规范化后的值
     */
    private Integer level(Integer value, int min, int max, int defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        if (value < min) {
            return min;
        }
        if (value > max) {
            return max;
        }
        return value;
    }

    /**
     * 标准化头像ObjectName
     * <p>
     * 优先使用avatarObjectName字段，同时兼容legacy的avatar字段（非HTTP URL时视为objectName）。
     * </p>
     *
     * @param req 更新请求
     * @return 标准化后的objectName或null
     */
    private String normalizeAvatarObjectName(AppUserProfileUpdateReq req) {
        // 优先使用新字段
        String avatarObjectName = normalizeText(req.getAvatarObjectName());
        if (StringUtils.hasText(avatarObjectName)) {
            return avatarObjectName;
        }

        // 兼容legacy字段
        String legacyAvatar = normalizeText(req.getAvatar());
        if (StringUtils.hasText(legacyAvatar) && !isHttpUrl(legacyAvatar)) {
            return legacyAvatar;
        }
        return null;
    }

    /**
     * 标准化布尔标志
     * <p>
     * 仅当值为1时返回1，其他情况返回0。
     * </p>
     */
    private Integer flag(Integer value) {
        return value != null && value == 1 ? 1 : 0;
    }

    /**
     * 判断是否为HTTP/HTTPS URL
     */
    private boolean isHttpUrl(String value) {
        if (!StringUtils.hasText(value)) {
            return false;
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        return normalized.startsWith("http://") || normalized.startsWith("https://");
    }
}
