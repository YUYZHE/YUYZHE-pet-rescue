package com.yu.petrescue.user.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.stp.parameter.SaLoginParameter;
import cn.dev33.satoken.temp.SaTempUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import com.yu.petrescue.common.exception.enums.GlobalErrorCodeConstants;
import com.yu.petrescue.common.exception.util.ServiceExceptionUtil;
import com.yu.petrescue.common.util.captcha.AliyunCaptchaUtil;
import com.yu.petrescue.common.util.crypto.RsaCryptoHelper;
import com.yu.petrescue.config.auth.AuthProperties;
import com.yu.petrescue.organization.entity.OrganizationAdminEntity;
import com.yu.petrescue.organization.entity.OrganizationEntity;
import com.yu.petrescue.organization.service.OrganizationAdminService;
import com.yu.petrescue.organization.service.OrganizationService;
import com.yu.petrescue.user.dto.req.*;
import com.yu.petrescue.user.dto.resp.AppAuthTokenResp;
import com.yu.petrescue.user.dto.resp.AppAuthUserResp;
import com.yu.petrescue.user.dto.resp.AppLoginResp;
import com.yu.petrescue.user.dto.resp.AppSendAuthCodeResp;
import com.yu.petrescue.user.dto.resp.OrgLoginResp;
import com.yu.petrescue.user.dto.resp.OrgOrganizationResp;
import com.yu.petrescue.user.dto.resp.PlatformLoginResp;
import com.yu.petrescue.user.entity.RoleEntity;
import com.yu.petrescue.user.entity.UserEntity;
import com.yu.petrescue.user.entity.UserProfileEntity;
import com.yu.petrescue.user.entity.UserRoleEntity;
import com.yu.petrescue.user.service.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.regex.Pattern;

import static com.yu.petrescue.user.constant.AuthConstants.*;
import static com.yu.petrescue.user.constant.AuthRedisKeyConstants.*;
import static com.yu.petrescue.user.constant.RoleConstants.ADOPTER;
import static com.yu.petrescue.user.constant.RoleConstants.ORG_ADMIN;
import static com.yu.petrescue.user.constant.RoleConstants.PLATFORM_ADMIN;
import static com.yu.petrescue.user.enums.UserErrorCodeConstants.*;

/**
 * App端认证服务实现类
 * <p>
 * 提供用户登录、注册、令牌管理、账号绑定等核心认证功能。
 * 遵循主流程的直观顺序：校验账号 → 校验验证码/密码 → 登录 → 组装响应。
 * 业务常量、Redis Key 和错误码统一管理在模块常量类中，避免魔法值散落。
 * </p>
 * <p>
 * <b>核心流程说明：</b>
 * <ul>
 *   <li>验证码登录：发送验证码 → 验证码登录（自动注册新用户）→ 分配默认角色</li>
 *   <li>密码登录：账号密码校验 → 登录</li>
 *   <li>令牌刷新：解析刷新令牌 → 校验设备ID → 生成新令牌</li>
 *   <li>密码重置：验证账号归属 → 验证码校验 → 更新密码</li>
 * </ul>
 * </p>
 *
 * @author YU
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    /**
     * 手机号正则：国际格式，以+开头，后续6-19位数字
     */
    private static final Pattern PHONE_PATTERN = Pattern.compile("^\\+\\d{6,19}$");
    /**
     * 邮箱正则：基本邮箱格式校验
     */
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    /**
     * 刷新令牌分布式锁的TTL，防止并发刷新同一令牌
     */
    private static final Duration REFRESH_TOKEN_LOCK_TTL = Duration.ofSeconds(10);
    /**
     * 机构管理员绑定状态：启用
     */
    private static final int ORG_ADMIN_STATUS_ACTIVE = 1;
    /**
     * 机构状态：已启用
     */
    private static final int ORGANIZATION_STATUS_ACTIVE = 1;

    private final UserService userService;
    private final RoleService roleService;
    private final UserRoleService userRoleService;
    private final UserProfileService userProfileService;
    private final OrganizationAdminService organizationAdminService;
    private final OrganizationService organizationService;
    private final AliyunCaptchaUtil aliyunCaptchaUtil;
    private final AuthProperties authProperties;
    private final StringRedisTemplate stringRedisTemplate;
    private final PasswordEncoder passwordEncoder;
    private final RsaCryptoHelper rsaCryptoHelper;

    /**
     * 发送验证码
     * <p>
     * 根据场景发送验证码至用户手机或邮箱，并进行腾讯云验证码校验。
     * 验证码有效期和发送间隔由配置文件控制。
     * </p>
     *
     * @param req      发送验证码请求，包含账号、类型、场景等信息
     * @param clientIp 客户端IP地址，用于IP频率限制
     * @return 发送结果响应，包含验证码有效期和重发间隔
     */
    @Override
    public AppSendAuthCodeResp sendCode(AppSendAuthCodeReq req, String clientIp) {
        // 步骤1：标准化账号格式（手机号添加国际区号、邮箱转为小写）
        NormalizedAccount account = normalizeAccount(req.getAccountType(), req.getAccount(), req.getCountryCode());
        // 步骤2：标准化场景值（login/bind/password/reset_password）
        String scene = normalizeScene(req.getScene());

        // 步骤3：校验腾讯云验证码（未开启或验证失败则抛出异常）
        verifyCaptcha(req.getCaptchaVerifyParam());

        // 步骤4：根据不同场景进行业务校验
        if (SCENE_RESET_PASSWORD.equals(scene)) {
            // 重置密码场景：必须是用已验证账号
            assertResetPasswordAccountReady(account);
        } else if (!SCENE_LOGIN.equals(scene)) {
            // 其他需要登录态的场景（绑定/修改密码）：校验账号归属
            StpUtil.checkLogin();
            if (SCENE_BIND.equals(scene)) {
                // 绑定场景：账号不能已被其他用户使用
                assertAccountAvailableForBinding(account, StpUtil.getLoginIdAsLong());
            } else {
                // 修改密码场景：验证账号必须属于当前用户
                assertVerificationAccountBelongsToUser(account, getCurrentActiveUser());
            }
        }

        // 步骤5：校验发送频率（防止恶意刷接口）
        assertSendAllowed(account, scene, clientIp);

        // 步骤6：生成6位数字验证码并存储到Redis（Hash后存储，防日志泄露）
        String code = RandomUtil.randomNumbers(6);
        stringRedisTemplate.opsForValue().set(codeKey(scene, account), codeHash(code),
                Duration.ofSeconds(authProperties.getCodeTtlSeconds()));
        // 设置发送间隔标记
        stringRedisTemplate.opsForValue().set(sendIntervalKey(scene, account), "1",
                Duration.ofSeconds(authProperties.getCodeSendIntervalSeconds()));
        // 清除之前的失败计数
        stringRedisTemplate.delete(failKey(scene, account));

        // 步骤7：调用短信/邮件服务发送验证码（当前为TODO，待接入第三方服务）
        // 开发调试模式：直接打印验证码到日志
        if (authProperties.isCodeDebugEnabled()) {
            log.info("开发调试验证码已生成，account={}，scene={}，code={}", maskAccount(account.value()), scene, code);
        } else {
            log.info("登录验证码已生成，account={}，scene={}，ttl={}s",
                    maskAccount(account.value()), scene, authProperties.getCodeTtlSeconds());
        }

        // 步骤8：构建响应（调试模式返回原始验证码）
        AppSendAuthCodeResp resp = new AppSendAuthCodeResp();
        resp.setExpiresIn(authProperties.getCodeTtlSeconds());
        resp.setResendAfter(authProperties.getCodeSendIntervalSeconds());
        if (authProperties.isCodeDebugEnabled()) {
            resp.setDebugCode(code);
        }
        return resp;
    }

    /**
     * 验证码登录
     * <p>
     * 使用手机号/邮箱和验证码进行登录，支持自动注册新用户。
     * 登录成功后将自动分配默认角色（ adopter）。
     * </p>
     *
     * @param req 验证码登录请求，包含账号、验证码、客户端信息
     * @return 登录结果响应，包含用户信息、访问令牌和刷新令牌
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public AppLoginResp loginByCode(AppCodeLoginReq req) {
        // 步骤1：标准化账号格式
        NormalizedAccount account = normalizeAccount(req.getAccountType(), req.getAccount(), req.getCountryCode());

        // 步骤2：校验验证码（不匹配或过期则抛异常）
        verifyCode(account, SCENE_LOGIN, req.getCode());

        // 步骤3：查询用户，不存在则自动注册
        boolean newUser = false;
        UserEntity user = findByAccount(account);
        if (user == null) {
            user = registerByVerifiedAccount(account, req);
            newUser = true;
        }

        // 步骤4：校验用户状态必须为正常
        assertUserActive(user);

        // 步骤5：标记账号已验证（手机号/邮箱）
        markVerified(user, account);

        // 步骤6：分配默认角色（adopter）
        assignDefaultRole(user.getId());

        // 步骤7：登录并构建响应
        return loginAndBuildResp(user, newUser, req.getClientType(), req.getDeviceId(), req.getDeviceName());
    }

    /**
     * 密码登录
     * <p>
     * 使用手机号/邮箱和密码进行登录验证，需通过腾讯云验证码反爬校验。
     * 密码错误或账号不存在均返回统一错误码，防止账号枚举攻击。
     * </p>
     *
     * @param req 密码登录请求，包含账号、密码、验证码、客户端信息
     * @return 登录结果响应，包含用户信息、访问令牌和刷新令牌
     */
    @Override
    public AppLoginResp loginByPassword(AppPasswordLoginReq req) {
        // 步骤1：标准化账号格式
        NormalizedAccount account = normalizeAccount(req.getAccountType(), req.getAccount(), req.getCountryCode());

        // 步骤2：校验腾讯云验证码（防止暴力破解）
        verifyCaptcha(req.getCaptchaVerifyParam());

        // 步骤2.5：若前端使用 RSA 公钥加密了密码，先解密再校验
        String password = resolvePassword(req.getPassword(), req.isEncrypted());

        // 步骤3：查询用户并校验密码（包括密码是否已设置）
        UserEntity user = findByAccount(account);
        if (user == null || !Objects.equals(user.getPasswordSet(), FLAG_YES)
                || !passwordEncoder.matches(password, user.getPasswordHash())) {
            // 统一返回凭证错误，防止账号枚举
            throw ServiceExceptionUtil.exception(AUTH_BAD_CREDENTIALS);
        }

        // 步骤4：校验用户状态必须为正常
        assertUserActive(user);

        // 步骤5：登录并构建响应（非新用户）
        return loginAndBuildResp(user, false, req.getClientType(), req.getDeviceId(), req.getDeviceName());
    }

    /**
     * 机构端密码登录
     * <p>
     * 机构端不提供自助注册。账号必须已存在、已设置密码、拥有 org_admin 角色，
     * 且至少绑定一个启用中的机构。
     * </p>
     *
     * @param req 机构端密码登录请求
     * @return 机构端登录结果，包含可管理机构列表
     */
    @Override
    public OrgLoginResp loginByOrgPassword(OrgPasswordLoginReq req) {
        // 步骤1：标准化账号格式
        NormalizedAccount account = normalizeAccount(req.getAccountType(), req.getAccount(), req.getCountryCode());

        // 步骤2：校验腾讯云验证码（防止暴力破解）
        verifyCaptcha(req.getCaptchaVerifyParam());

        // 步骤2.5：若前端使用 RSA 公钥加密了密码，先解密再校验
        String password = resolvePassword(req.getPassword(), req.isEncrypted());

        // 步骤3：查询用户并校验密码。无密码账号给出明确处理建议。
        UserEntity user = findByAccount(account);
        if (user == null) {
            throw ServiceExceptionUtil.exception(AUTH_BAD_CREDENTIALS);
        }
        if (!Objects.equals(user.getPasswordSet(), FLAG_YES)) {
            throw ServiceExceptionUtil.exception(AUTH_PASSWORD_NOT_SET);
        }
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw ServiceExceptionUtil.exception(AUTH_BAD_CREDENTIALS);
        }

        // 步骤4：校验账号、角色和机构绑定
        assertUserActive(user);
        if (!hasRole(user.getId(), ORG_ADMIN)) {
            throw ServiceExceptionUtil.exception(AUTH_ORG_ROLE_REQUIRED);
        }
        List<OrgOrganizationResp> organizations = listManageableOrganizations(user.getId());
        if (organizations.isEmpty()) {
            throw ServiceExceptionUtil.exception(AUTH_ORG_BINDING_MISSING);
        }

        // 步骤5：复用通用登录流程，并附加机构上下文
        AppLoginResp appResp = loginAndBuildResp(user, false, req.getClientType(), req.getDeviceId(), req.getDeviceName());
        return buildOrgLoginResp(appResp, organizations);
    }

    /**
     * 平台端密码登录。
     * <p>
     * 平台端不提供自助注册，登录账号必须已存在、已设置密码且拥有 platform_admin 角色。
     * </p>
     *
     * @param req 平台端密码登录请求
     * @return 平台端登录结果
     */
    @Override
    public PlatformLoginResp loginByPlatformPassword(PlatformPasswordLoginReq req) {
        NormalizedAccount account = normalizeAccount(req.getAccountType(), req.getAccount(), req.getCountryCode());
        // 平台端当前没有接入阿里云验证码组件；这里保留账号密码与平台角色校验，避免前端传假票据导致必然登录失败。
        String password = resolvePassword(req.getPassword(), req.isEncrypted());

        UserEntity user = findByAccount(account);
        if (user == null) {
            throw ServiceExceptionUtil.exception(AUTH_BAD_CREDENTIALS);
        }
        if (!Objects.equals(user.getPasswordSet(), FLAG_YES)) {
            throw ServiceExceptionUtil.exception(AUTH_PASSWORD_NOT_SET);
        }
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw ServiceExceptionUtil.exception(AUTH_BAD_CREDENTIALS);
        }

        assertUserActive(user);
        if (!hasRole(user.getId(), PLATFORM_ADMIN)) {
            throw ServiceExceptionUtil.exception(AUTH_PLATFORM_ROLE_REQUIRED);
        }

        AppLoginResp appResp = loginAndBuildResp(user, false, req.getClientType(), req.getDeviceId(), req.getDeviceName());
        return buildPlatformLoginResp(appResp);
    }

    /**
     * 刷新访问令牌
     * <p>
     * 使用刷新令牌获取新的访问令牌，支持单设备登录校验。
     * 使用分布式锁防止并发刷新，刷新成功后旧刷新令牌立即失效。
     * </p>
     *
     * @param req 刷新令牌请求，包含刷新令牌和设备ID
     * @return 新的认证令牌响应，包含新的访问令牌和刷新令牌
     */
    @Override
    public AppAuthTokenResp refreshToken(AppRefreshTokenReq req) {
        // 步骤1：获取并标准化刷新令牌
        String refreshToken = nullToEmpty(req.getRefreshToken()).trim();
        String tokenHash = refreshTokenHash(refreshToken);
        String tokenFingerprint = tokenFingerprint(tokenHash);
        String lockKey = refreshLockKey(tokenHash);

        // 步骤2：获取分布式锁，防止并发刷新同一令牌
        // 使用 setIfAbsent 原子操作，确保只有一个请求能获得锁
        Boolean locked = stringRedisTemplate.opsForValue().setIfAbsent(lockKey, "1", REFRESH_TOKEN_LOCK_TTL);
        if (!Boolean.TRUE.equals(locked)) {
            log.warn("刷新令牌正在被并发刷新，拒绝重复请求，tokenHash={}", tokenFingerprint);
            throw ServiceExceptionUtil.exception(AUTH_REFRESH_TOKEN_CONCURRENT);
        }

        try {
            // 步骤3：解析刷新令牌并校验
            RefreshTokenRecord record = parseRefreshToken(refreshToken, tokenHash);

            // 步骤4：刷新前重新校验账号状态，避免禁用/锁定账号通过刷新令牌续期。
            UserEntity user = userService.getById(record.userId());
            if (user == null) {
                throw ServiceExceptionUtil.exception(GlobalErrorCodeConstants.UNAUTHORIZED);
            }
            assertUserActive(user);

            // 步骤5：校验设备ID一致性（单设备登录场景）
            String requestDeviceId = normalizeOptionalText(req.getDeviceId());
            if (StringUtils.hasText(requestDeviceId)
                    && StringUtils.hasText(record.deviceId())
                    && !Objects.equals(requestDeviceId, record.deviceId())) {
                log.warn("刷新令牌设备 ID 不匹配，拒绝刷新，userId={}，tokenHash={}，tokenDeviceId={}，requestDeviceId={}",
                        record.userId(), tokenFingerprint, record.deviceId(), requestDeviceId);
                throw ServiceExceptionUtil.exception(AUTH_REFRESH_TOKEN_DEVICE_MISMATCH);
            }

            // 步骤6：删除旧的刷新令牌（防止刷新令牌重用攻击）
            stringRedisTemplate.delete(refreshKeyFromHash(tokenHash));
            deleteTempTokenQuietly(refreshToken, tokenFingerprint);

            // 步骤7：生成新的访问令牌和刷新令牌
            String clientType = normalizeClientType(firstText(req.getClientType(), record.clientType(), CLIENT_TYPE_APP));
            String accessToken = StpUtil.createLoginSession(record.userId(), loginParameter(clientType, record.deviceId(), null));
            String newRefreshToken = createRefreshToken(record.userId(), record.deviceId(), clientType);

            // 步骤8：构建并返回新的令牌响应
            return buildTokenResp(accessToken, newRefreshToken);
        } finally {
            // finally块：确保锁必须被释放
            stringRedisTemplate.delete(lockKey);
        }
    }

    /**
     * 获取当前登录用户信息
     * <p>
     * 返回当前认证用户的详细信息，包括基本信息、角色列表、权限列表等。
     * </p>
     *
     * @return 当前用户登录响应，包含用户信息和令牌状态
     */
    @Override
    public AppLoginResp me() {
        // 步骤1：获取当前登录用户ID
        Long userId = StpUtil.getLoginIdAsLong();
        UserEntity user = userService.getById(userId);
        if (user == null) {
            // 用户被删除但会话仍存在
            throw ServiceExceptionUtil.exception(GlobalErrorCodeConstants.UNAUTHORIZED);
        }

        // 步骤2：校验用户状态必须为正常
        assertUserActive(user);

        // 步骤3：构建用户登录响应
        AppLoginResp resp = new AppLoginResp();
        resp.setTokenName(TOKEN_NAME);
        resp.setTokenPrefix(TOKEN_PREFIX);
        resp.setAccessToken(StpUtil.getTokenValue());
        resp.setExpiresIn(StpUtil.getTokenTimeout());
        resp.setUser(buildUserResp(user, false));
        resp.setRoles(StpUtil.getRoleList(userId));
        resp.setPermissions(StpUtil.getPermissionList(userId));
        return resp;
    }

    /**
     * 用户登出
     * <p>
     * 清除当前用户的登录状态，使访问令牌和刷新令牌失效。
     * 如果提供了刷新令牌，则只销毁该令牌对应的会话。
     * </p>
     *
     * @param req 登出请求，包含可选的刷新令牌
     */
    @Override
    public void logout(AppLogoutReq req) {
        // 获取并标准化刷新令牌
        String refreshToken = normalizeOptionalText(req.getRefreshToken());
        if (StringUtils.hasText(refreshToken)) {
            // 如果提供了刷新令牌，只删除该令牌的会话
            String tokenHash = refreshTokenHash(refreshToken);
            stringRedisTemplate.delete(refreshKeyFromHash(tokenHash));
            deleteTempTokenQuietly(refreshToken, tokenFingerprint(tokenHash));
        }
        // 登出当前会话（使访问令牌失效）
        StpUtil.logout();
    }

    @Override
    public OrgLoginResp orgMe() {
        AppLoginResp base = me();
        List<OrgOrganizationResp> organizations = listManageableOrganizations(
                StpUtil.getLoginIdAsLong());
        return buildOrgLoginResp(base, organizations);
    }

    @Override
    public PlatformLoginResp platformMe() {
        Long userId = StpUtil.getLoginIdAsLong();
        if (!hasRole(userId, PLATFORM_ADMIN)) {
            throw ServiceExceptionUtil.exception(AUTH_PLATFORM_ROLE_REQUIRED);
        }
        return buildPlatformLoginResp(me());
    }

    @Override
    public String getPublicKey() {
        return rsaCryptoHelper.getPublicKey();
    }

    /**
     * 解析登录密码：若前端使用 RSA 公钥加密，则先解密。
     *
     * @param rawPassword 前端传来的密码（可能是密文也可能是明文）
     * @param encrypted   前端是否标识已加密
     * @return 解密后的明文密码；若加密标识为 true 但解密失败，返回 null
     */
    private String resolvePassword(String rawPassword, boolean encrypted) {
        if (!encrypted) {
            return rawPassword;
        }
        String decrypted = rsaCryptoHelper.decrypt(rawPassword);
        if (decrypted == null) {
            log.warn("RSA 密码解密失败，账号已标识 encrypted=true");
        }
        return decrypted;
    }

    /**
     * 绑定第三方账号
     * <p>
     * 将手机号或邮箱绑定到当前登录用户，实现账号合并。
     * 绑定前需验证验证码，确保操作是账号所有者发起。
     * </p>
     *
     * @param req 绑定账号请求，包含要绑定的账号和验证码
     * @return 绑定后的用户信息响应
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public AppLoginResp bindAccount(AppBindAccountReq req) {
        // 步骤1：获取当前登录用户
        UserEntity currentUser = getCurrentActiveUser();

        // 步骤2：标准化账号格式
        NormalizedAccount account = normalizeAccount(req.getAccountType(), req.getAccount(), req.getCountryCode());

        // 步骤3：校验账号可绑定（未被其他用户使用）
        assertAccountAvailableForBinding(account, currentUser.getId());

        // 步骤4：校验验证码
        verifyCode(account, SCENE_BIND, req.getCode());

        // 步骤5：构建更新对象
        UserEntity update = new UserEntity();
        update.setId(currentUser.getId());
        if (ACCOUNT_TYPE_PHONE.equals(account.type())) {
            update.setPhone(account.value());
            update.setPhoneVerified(FLAG_YES);
        } else {
            update.setEmail(account.value());
            update.setEmailVerified(FLAG_YES);
        }

        try {
            // 步骤6：执行更新（可能因并发导致主键冲突）
            userService.updateById(update);
        } catch (DuplicateKeyException ex) {
            // 账号已被其他用户绑定，抛出重复账号异常
            throwDuplicateAccount(account);
        }

        log.info("用户绑定账号成功，userId={}，accountType={}，account={}",
                currentUser.getId(), account.type(), maskAccount(account.value()));
        return me();
    }

    /**
     * 修改密码
     * <p>
     * 已登录用户修改自身账号密码。根据是否有原密码分为两种模式：
     * <ul>
     *   <li>有原密码：验证原密码后直接修改</li>
     *   <li>无原密码：通过已验证的账号+验证码方式修改</li>
     * </ul>
     * </p>
     *
     * @param req 修改密码请求，包含原密码、新密码或验证码
     * @return 修改后的用户信息响应
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public AppLoginResp changePassword(AppChangePasswordReq req) {
        // 步骤1：获取当前登录用户
        UserEntity currentUser = getCurrentActiveUser();

        // 步骤2：校验腾讯云验证码
        verifyCaptcha(req.getCaptchaVerifyParam());

        // 步骤2.5：解密密码（若前端 RSA 加密）
        final boolean encrypted = req.isEncrypted();
        String oldPassword = resolvePassword(req.getOldPassword(), encrypted && StringUtils.hasText(req.getOldPassword()));
        String newPassword = resolvePassword(req.getNewPassword(), encrypted);

        // 步骤3：根据是否有原密码选择验证方式
        if (Objects.equals(currentUser.getPasswordSet(), FLAG_YES)) {
            // 模式A：有原密码，必须提供正确的原密码
            if (!StringUtils.hasText(oldPassword)) {
                throw ServiceExceptionUtil.exception(AUTH_OLD_PASSWORD_REQUIRED);
            }
            if (!passwordEncoder.matches(oldPassword, currentUser.getPasswordHash())) {
                throw ServiceExceptionUtil.exception(AUTH_BAD_CREDENTIALS);
            }
        } else {
            // 模式B：无原密码，通过已验证账号+验证码方式
            if (!StringUtils.hasText(req.getCode())) {
                throw ServiceExceptionUtil.exception(AUTH_VERIFICATION_CODE_REQUIRED);
            }
            // 校验验证码时使用的账号必须属于当前用户
            NormalizedAccount account = normalizeAccount(req.getVerificationAccountType(),
                    req.getVerificationAccount(), req.getCountryCode());
            assertVerificationAccountBelongsToUser(account, currentUser);
            verifyCode(account, SCENE_PASSWORD, req.getCode());
        }

        // 步骤4：更新密码
        UserEntity update = new UserEntity();
        update.setId(currentUser.getId());
        update.setPasswordHash(passwordEncoder.encode(newPassword));
        update.setPasswordSet(FLAG_YES);
        userService.updateById(update);

        log.info("用户密码已更新，userId={}，wasPasswordSet={}",
                currentUser.getId(), Objects.equals(currentUser.getPasswordSet(), FLAG_YES));
        return me();
    }

    /**
     * 重置密码
     * <p>
     * 通过验证码验证后重置账号密码，常用于用户忘记密码的场景。
     * 必须使用已验证过的手机号或邮箱进行重置。
     * </p>
     *
     * @param req 重置密码请求，包含账号、新密码和验证码
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resetPassword(AppResetPasswordReq req) {
        // 步骤1：校验腾讯云验证码
        verifyCaptcha(req.getCaptchaVerifyParam());

        // 步骤2：标准化账号格式并校验账号已验证
        NormalizedAccount account = normalizeAccount(req.getAccountType(), req.getAccount(), req.getCountryCode());
        UserEntity user = assertResetPasswordAccountReady(account);

        // 步骤3：校验验证码
        verifyCode(account, SCENE_RESET_PASSWORD, req.getCode());

        // 步骤3.5：解密密码（若前端 RSA 加密）
        String newPassword = resolvePassword(req.getNewPassword(), req.isEncrypted());

        // 步骤4：更新密码
        UserEntity update = new UserEntity();
        update.setId(user.getId());
        update.setPasswordHash(passwordEncoder.encode(newPassword));
        update.setPasswordSet(FLAG_YES);
        userService.updateById(update);

        log.info("用户通过已验证账号重置密码，userId={}，accountType={}，account={}",
                user.getId(), account.type(), maskAccount(account.value()));
    }

    /**
     * 执行登录并构建登录响应
     * <p>
     * 这是登录流程的核心方法，负责：
     * <ul>
     *   <li>创建Sa-Token会话</li>
     *   <li>更新最后登录时间</li>
     *   <li>生成刷新令牌</li>
     *   <li>组装完整的登录响应</li>
     * </ul>
     * </p>
     *
     * @param user       登录用户实体
     * @param newUser    是否为新注册用户
     * @param clientType 客户端类型
     * @param deviceId   设备ID
     * @param deviceName 设备名称
     * @return 登录结果响应
     */
    private AppLoginResp loginAndBuildResp(UserEntity user, boolean newUser, String clientType, String deviceId, String deviceName) {
        // 标准化客户端类型
        String actualClientType = normalizeClientType(clientType);

        // 创建Sa-Token登录会话
        StpUtil.login(user.getId(), loginParameter(actualClientType, deviceId, deviceName));

        // 更新最后登录时间
        LocalDateTime now = LocalDateTime.now();
        UserEntity update = new UserEntity();
        update.setId(user.getId());
        update.setLastLoginAt(now);
        userService.updateById(update);
        user.setLastLoginAt(now);

        // 生成刷新令牌（存储用户ID、设备信息到Redis）
        String refreshToken = createRefreshToken(user.getId(), deviceId, actualClientType);

        // 构建登录响应
        AppLoginResp resp = new AppLoginResp();
        resp.setAccessToken(StpUtil.getTokenValue());
        resp.setRefreshToken(refreshToken);
        resp.setTokenName(TOKEN_NAME);
        resp.setTokenPrefix(TOKEN_PREFIX);
        resp.setExpiresIn(StpUtil.getTokenTimeout());
        resp.setRefreshExpiresIn(authProperties.getRefreshTokenTtlSeconds());
        resp.setUser(buildUserResp(user, newUser));
        resp.setRoles(StpUtil.getRoleList(user.getId()));
        resp.setPermissions(StpUtil.getPermissionList(user.getId()));
        return resp;
    }

    /**
     * 构建Sa-Token登录参数
     * <p>
     * 配置设备类型、设备ID、设备名称等登录上下文信息。
     * </p>
     */
    private SaLoginParameter loginParameter(String clientType, String deviceId, String deviceName) {
        SaLoginParameter parameter = SaLoginParameter.create()
                .setDeviceType(firstText(clientType, CLIENT_TYPE_APP).toUpperCase(Locale.ROOT))
                .setIsWriteHeader(false);
        if (StringUtils.hasText(deviceId)) {
            parameter.setDeviceId(deviceId.trim());
        }
        if (StringUtils.hasText(deviceName)) {
            parameter.setTerminalExtra("deviceName", deviceName.trim());
        }
        return parameter;
    }

    /**
     * 构建令牌响应
     * <p>
     * 用于令牌刷新场景，仅返回令牌相关的信息，不包含用户详情。
     * </p>
     */
    private AppAuthTokenResp buildTokenResp(String accessToken, String refreshToken) {
        AppAuthTokenResp resp = new AppAuthTokenResp();
        resp.setAccessToken(accessToken);
        resp.setRefreshToken(refreshToken);
        resp.setTokenName(TOKEN_NAME);
        resp.setTokenPrefix(TOKEN_PREFIX);
        resp.setExpiresIn(StpUtil.getTokenTimeout(accessToken));
        resp.setRefreshExpiresIn(authProperties.getRefreshTokenTtlSeconds());
        return resp;
    }

    /**
     * 构建用户信息响应
     * <p>
     * 组装用户的公开信息，包括ID、账号、认证状态、注册来源等。
     * newUser标志用于前端判断是否需要引导用户完善资料。
     * </p>
     */
    private AppAuthUserResp buildUserResp(UserEntity user, boolean newUser) {
        AppAuthUserResp resp = new AppAuthUserResp();
        resp.setId(user.getId());
        resp.setUsername(user.getUsername());
        resp.setPhone(user.getPhone());
        resp.setPhoneVerified(user.getPhoneVerified());
        resp.setEmail(user.getEmail());
        resp.setEmailVerified(user.getEmailVerified());
        resp.setPasswordSet(user.getPasswordSet());
        resp.setStatus(user.getStatus());
        resp.setRegisteredFrom(user.getRegisteredFrom());
        resp.setAgreementVersion(user.getAgreementVersion());
        resp.setLastLoginAt(user.getLastLoginAt());
        resp.setCreatedAt(user.getCreatedAt());
        resp.setNewUser(newUser);
        // 判断用户是否已完善个人资料（通过查询是否有profile记录）
        resp.setProfileCompleted(userProfileService.lambdaQuery()
                .eq(UserProfileEntity::getUserId, user.getId())
                .count() > 0);
        return resp;
    }

    /**
     * 创建刷新令牌
     * <p>
     * 使用Sa-Token临时令牌机制创建刷新令牌，
     * 并将用户ID、设备信息存储到Redis用于后续验证。
     * </p>
     */
    private String createRefreshToken(Long userId, String deviceId, String clientType) {
        // 创建Sa-Token临时令牌（指定过期时间）
        String refreshToken = SaTempUtil.createToken(userId, authProperties.getRefreshTokenTtlSeconds());
        // 构建记录：用户ID|设备ID|客户端类型
        RefreshTokenRecord record = new RefreshTokenRecord(userId, normalizeOptionalText(deviceId), normalizeClientType(clientType));
        // 存储到Redis，key为令牌hash
        stringRedisTemplate.opsForValue().set(refreshKeyFromHash(refreshTokenHash(refreshToken)), record.toRedisValue(),
                Duration.ofSeconds(authProperties.getRefreshTokenTtlSeconds()));
        return refreshToken;
    }

    /**
     * 解析并校验刷新令牌
     * <p>
     * 多重校验机制：
     * <ul>
     *   <li>Sa-Token临时令牌是否存在/过期</li>
     *   <li>Redis业务记录是否存在</li>
     *   <li>记录格式是否正确</li>
     *   <li>用户ID两处存储是否一致</li>
     * </ul>
     * </p>
     *
     */
    private RefreshTokenRecord parseRefreshToken(String refreshToken, String tokenHash) {
        String tokenFingerprint = tokenFingerprint(tokenHash);

        // 校验点1：Sa-Token临时令牌是否存在
        Object parsed;
        try {
            parsed = SaTempUtil.parseToken(refreshToken);
        } catch (RuntimeException ex) {
            log.warn("刷新令牌在 Sa-Token 临时令牌存储中不存在或已过期，tokenHash={}，cause={}",
                    tokenFingerprint, ex.toString());
            throw ServiceExceptionUtil.exception(AUTH_REFRESH_TOKEN_EXPIRED);
        }
        if (parsed == null || !StringUtils.hasText(String.valueOf(parsed))) {
            log.warn("刷新令牌在 Sa-Token 临时令牌存储中解析为空，tokenHash={}", tokenFingerprint);
            throw ServiceExceptionUtil.exception(AUTH_REFRESH_TOKEN_EXPIRED);
        }

        // 解析Sa-Token中的用户ID
        Long userId;
        try {
            userId = Long.valueOf(String.valueOf(parsed));
        } catch (NumberFormatException ex) {
            log.error("刷新令牌携带的用户标识不是 Long，tokenHash={}，parsed={}", tokenFingerprint, parsed);
            throw ServiceExceptionUtil.exception(AUTH_REFRESH_TOKEN_MALFORMED);
        }

        // 校验点2：Redis业务记录是否存在
        String stored = stringRedisTemplate.opsForValue().get(refreshKeyFromHash(tokenHash));
        if (!StringUtils.hasText(stored)) {
            log.warn("刷新令牌业务记录不存在，可能已刷新、已登出或 Redis 数据被清理，userId={}，tokenHash={}",
                    userId, tokenFingerprint);
            throw ServiceExceptionUtil.exception(AUTH_REFRESH_TOKEN_REUSED);
        }

        // 校验点3：业务记录格式是否正确（userId|deviceId|clientType）
        String[] parts = stored.split("\\|", -1);
        if (parts.length != 3) {
            log.error("刷新令牌业务记录格式异常，userId={}，tokenHash={}，storedLength={}",
                    userId, tokenFingerprint, stored.length());
            throw ServiceExceptionUtil.exception(AUTH_REFRESH_TOKEN_MALFORMED);
        }

        // 校验点4：两处存储的用户ID是否一致（防伪造）
        if (!Objects.equals(String.valueOf(userId), parts[0])) {
            log.error("刷新令牌两处存储的用户标识不一致，saTokenUserId={}，redisUserId={}，tokenHash={}",
                    userId, parts[0], tokenFingerprint);
            throw ServiceExceptionUtil.exception(AUTH_REFRESH_TOKEN_MALFORMED);
        }

        return new RefreshTokenRecord(userId, normalizeOptionalText(parts[1]), normalizeClientType(parts[2]));
    }

    /**
     * 校验腾讯云验证码
     * <p>
     * 如果验证码功能未开启，则直接通过。
     * 验证失败时抛出验证码校验失败异常。
     * </p>
     */
    private void verifyCaptcha(String captchaVerifyParam) {
        // 验证码功能未开启时直接通过
        if (!authProperties.isCaptchaEnabled()) {
            return;
        }
        // 本地联调时前端默认返回 dev-captcha，配合验证码调试开关跳过真实阿里云校验。
        if (authProperties.isCodeDebugEnabled() && "dev-captcha".equals(captchaVerifyParam)) {
            log.debug("本地调试验证码通过");
            return;
        }
        // 调用腾讯云验证码SDK校验
        if (!aliyunCaptchaUtil.verify(captchaVerifyParam)) {
            throw ServiceExceptionUtil.exception(AUTH_CAPTCHA_FAILED);
        }
    }

    /**
     * 校验验证码发送频率
     * <p>
     * 两层频率限制：
     * <ul>
     *   <li>账号维度：同一账号发送间隔限制</li>
     *   <li>IP维度：同一IP每小时发送次数限制（上限30次）</li>
     * </ul>
     * </p>
     */
    private void assertSendAllowed(NormalizedAccount account, String scene, String clientIp) {
        // 校验点1：账号维度的发送间隔
        if (stringRedisTemplate.hasKey(sendIntervalKey(scene, account))) {
            throw ServiceExceptionUtil.exception(GlobalErrorCodeConstants.TOO_MANY_REQUESTS);
        }

        // 校验点2：IP维度的频率限制（使用SHA256哈希保护IP隐私）
        String ipKey = CODE_IP_LIMIT_PREFIX + DigestUtil.sha256Hex(scene + ":" + nullToEmpty(clientIp));
        Long count = stringRedisTemplate.opsForValue().increment(ipKey);
        // 首次访问设置1小时过期时间
        if (count != null && count == 1) {
            stringRedisTemplate.expire(ipKey, Duration.ofHours(1));
        }
        // 每小时上限30次
        if (count != null && count > 30) {
            throw ServiceExceptionUtil.exception(GlobalErrorCodeConstants.TOO_MANY_REQUESTS);
        }
    }

    /**
     * 校验验证码
     * <p>
     * 验证用户提交的验证码是否正确。
     * 错误次数超过阈值后将删除验证码并锁定。
     * </p>
     *
     * @param account 标准化后的账号
     * @param scene   验证码场景
     * @param code    用户提交的验证码
     */
    private void verifyCode(NormalizedAccount account, String scene, String code) {
        // 从Redis获取期望的验证码（已Hash）
        String expectedHash = stringRedisTemplate.opsForValue().get(codeKey(scene, account));
        if (!StringUtils.hasText(expectedHash)) {
            throw ServiceExceptionUtil.exception(AUTH_CODE_EXPIRED);
        }

        // 校验验证码，不匹配则记录失败次数
        if (!Objects.equals(expectedHash, codeHash(code))) {
            String failKey = failKey(scene, account);
            // 递增失败计数
            Long failCount = stringRedisTemplate.opsForValue().increment(failKey);
            // 首次失败设置过期时间
            if (failCount != null && failCount == 1) {
                stringRedisTemplate.expire(failKey, Duration.ofSeconds(authProperties.getCodeTtlSeconds()));
            }
            // 失败次数超限，删除验证码并重置计数
            if (failCount != null && failCount >= authProperties.getCodeMaxFailTimes()) {
                stringRedisTemplate.delete(codeKey(scene, account));
                stringRedisTemplate.delete(failKey);
            }
            throw ServiceExceptionUtil.exception(AUTH_CODE_INVALID);
        }

        // 验证成功后删除验证码和失败记录（防重复使用）
        stringRedisTemplate.delete(codeKey(scene, account));
        stringRedisTemplate.delete(failKey(scene, account));
    }

    /**
     * 通过已验证账号注册新用户
     * <p>
     * 自动注册流程：生成唯一用户名 → 设置临时密码（后续需设置真正密码）→ 存储注册来源。
     * 使用密码占位符前缀区分正式密码和临时密码。
     * </p>
     *
     * @param account 标准化后的账号（手机号或邮箱）
     * @param req     登录请求，包含协议版本等信息
     * @return 注册后的用户实体
     */
    private UserEntity registerByVerifiedAccount(NormalizedAccount account, AppCodeLoginReq req) {
        UserEntity user = new UserEntity();
        // 生成唯一用户名（12位随机字符串）
        user.setUsername(generateUsername());
        // 设置临时密码（占位符前缀+随机UUID），确保无原密码时无法登录
        user.setPasswordHash(passwordEncoder.encode(PASSWORD_PLACEHOLDER_PREFIX + UUID.randomUUID()));
        user.setPasswordSet(FLAG_NO);
        user.setStatus(USER_STATUS_ACTIVE);
        user.setRegisteredFrom(REGISTER_SOURCE_APP_CODE);
        user.setAgreementVersion(req.getAgreementVersion());

        // 根据账号类型设置手机号或邮箱，并标记为已验证
        if (ACCOUNT_TYPE_PHONE.equals(account.type())) {
            user.setPhone(account.value());
            user.setPhoneVerified(FLAG_YES);
            user.setEmailVerified(FLAG_NO);
        } else {
            user.setEmail(account.value());
            user.setEmailVerified(FLAG_YES);
            user.setPhoneVerified(FLAG_NO);
        }

        try {
            userService.save(user);
            return user;
        } catch (DuplicateKeyException ex) {
            // 并发注册同一账号，返回已存在的用户（极少发生）
            UserEntity existed = findByAccount(account);
            if (existed != null) {
                return existed;
            }
            throw ex;
        }
    }

    /**
     * 标记账号已验证
     * <p>
     * 当用户通过验证码登录后，将对应的手机号或邮箱标记为已验证状态。
     * 只有从未验证过的账号才会更新，已验证的不处理。
     * </p>
     */
    private void markVerified(UserEntity user, NormalizedAccount account) {
        UserEntity update = new UserEntity();
        update.setId(user.getId());
        boolean needUpdate = false;

        if (ACCOUNT_TYPE_PHONE.equals(account.type()) && !Objects.equals(user.getPhoneVerified(), FLAG_YES)) {
            update.setPhoneVerified(FLAG_YES);
            user.setPhoneVerified(FLAG_YES);
            needUpdate = true;
        }
        if (ACCOUNT_TYPE_EMAIL.equals(account.type()) && !Objects.equals(user.getEmailVerified(), FLAG_YES)) {
            update.setEmailVerified(FLAG_YES);
            user.setEmailVerified(FLAG_YES);
            needUpdate = true;
        }

        if (needUpdate) {
            userService.updateById(update);
        }
    }

    /**
     * 分配默认角色
     * <p>
     * 为新注册用户分配默认角色（adopter），确保用户有基本权限。
     * 已分配过默认角色的用户不会重复分配。
     * </p>
     *
     * @param userId 用户ID
     */
    private void assignDefaultRole(Long userId) {
        // 查询adopter角色
        RoleEntity role = roleService.lambdaQuery()
                .eq(RoleEntity::getCode, ADOPTER)
                .one();
        if (role == null) {
            throw ServiceExceptionUtil.exception(AUTH_DEFAULT_ROLE_MISSING);
        }

        // 检查是否已分配（防止重复分配）
        long count = userRoleService.lambdaQuery()
                .eq(UserRoleEntity::getUserId, userId)
                .eq(UserRoleEntity::getRoleId, role.getId())
                .count();
        if (count > 0) {
            return;
        }

        // 创建用户-角色关联记录
        UserRoleEntity userRole = new UserRoleEntity();
        userRole.setUserId(userId);
        userRole.setRoleId(role.getId());
        userRole.setAssignedAt(LocalDateTime.now());
        userRoleService.save(userRole);
    }

    /**
     * 判断用户是否拥有指定角色。
     */
    private boolean hasRole(Long userId, String roleCode) {
        RoleEntity role = roleService.lambdaQuery()
                .eq(RoleEntity::getCode, roleCode)
                .one();
        if (role == null) {
            return false;
        }
        return userRoleService.lambdaQuery()
                .eq(UserRoleEntity::getUserId, userId)
                .eq(UserRoleEntity::getRoleId, role.getId())
                .count() > 0;
    }

    /**
     * 查询机构端账号可管理的启用机构。
     */
    private List<OrgOrganizationResp> listManageableOrganizations(Long userId) {
        List<OrganizationAdminEntity> assignments = organizationAdminService.lambdaQuery()
                .eq(OrganizationAdminEntity::getUserId, userId)
                .eq(OrganizationAdminEntity::getStatus, ORG_ADMIN_STATUS_ACTIVE)
                .list();
        Map<Long, OrganizationAdminEntity> assignmentMap = assignments.stream()
                .filter(item -> item.getOrganizationId() != null)
                .collect(Collectors.toMap(OrganizationAdminEntity::getOrganizationId, Function.identity(), (first, second) -> first));
        List<Long> organizationIds = assignmentMap.keySet().stream().toList();
        if (organizationIds.isEmpty()) {
            return List.of();
        }

        Map<Long, OrganizationEntity> organizationMap = organizationService.lambdaQuery()
                .in(OrganizationEntity::getId, organizationIds)
                .eq(OrganizationEntity::getStatus, ORGANIZATION_STATUS_ACTIVE)
                .list()
                .stream()
                .collect(Collectors.toMap(OrganizationEntity::getId, Function.identity()));

        return organizationIds.stream()
                .map(organizationMap::get)
                .filter(Objects::nonNull)
                .map(organization -> buildOrgOrganizationResp(organization, assignmentMap.get(organization.getId())))
                .toList();
    }

    private OrgLoginResp buildOrgLoginResp(AppLoginResp appResp, List<OrgOrganizationResp> organizations) {
        OrgLoginResp resp = new OrgLoginResp();
        resp.setAccessToken(appResp.getAccessToken());
        resp.setRefreshToken(appResp.getRefreshToken());
        resp.setTokenName(appResp.getTokenName());
        resp.setTokenPrefix(appResp.getTokenPrefix());
        resp.setExpiresIn(appResp.getExpiresIn());
        resp.setRefreshExpiresIn(appResp.getRefreshExpiresIn());
        resp.setUser(appResp.getUser());
        resp.setRoles(appResp.getRoles());
        resp.setPermissions(appResp.getPermissions());
        resp.setOrganizations(organizations);
        resp.setCurrentOrganizationId(organizations.get(0).getId());
        return resp;
    }

    private PlatformLoginResp buildPlatformLoginResp(AppLoginResp appResp) {
        PlatformLoginResp resp = new PlatformLoginResp();
        resp.setAccessToken(appResp.getAccessToken());
        resp.setRefreshToken(appResp.getRefreshToken());
        resp.setTokenName(appResp.getTokenName());
        resp.setTokenPrefix(appResp.getTokenPrefix());
        resp.setExpiresIn(appResp.getExpiresIn());
        resp.setRefreshExpiresIn(appResp.getRefreshExpiresIn());
        resp.setUser(appResp.getUser());
        resp.setRoles(appResp.getRoles());
        resp.setPermissions(appResp.getPermissions());
        return resp;
    }

    private OrgOrganizationResp buildOrgOrganizationResp(OrganizationEntity organization, OrganizationAdminEntity assignment) {
        OrgOrganizationResp resp = new OrgOrganizationResp();
        resp.setId(organization.getId());
        resp.setName(organization.getName());
        resp.setType(organization.getType());
        resp.setProvince(organization.getProvince());
        resp.setCity(organization.getCity());
        resp.setStatus(organization.getStatus());
        String roleType = normalizeOrgRoleType(assignment == null ? null : assignment.getRoleType());
        resp.setRoleType(roleType);
        resp.setRoleTypeText(orgRoleTypeText(roleType));
        return resp;
    }

    private String normalizeOrgRoleType(String roleType) {
        if (OrganizationAdminService.ROLE_ADMIN.equals(roleType)
                || OrganizationAdminService.ROLE_STAFF.equals(roleType)
                || OrganizationAdminService.ROLE_OWNER.equals(roleType)) {
            return roleType;
        }
        // 兼容历史机构管理员绑定数据，未设置 role_type 时按创建人处理。
        return OrganizationAdminService.ROLE_OWNER;
    }

    private String orgRoleTypeText(String roleType) {
        return switch (roleType) {
            case OrganizationAdminService.ROLE_OWNER -> "创建人";
            case OrganizationAdminService.ROLE_ADMIN -> "管理员";
            case OrganizationAdminService.ROLE_STAFF -> "员工";
            default -> "未知";
        };
    }

    /**
     * 根据账号查询用户
     * <p>
     * 根据账号类型（手机号或邮箱）查询对应的用户。
     * </p>
     *
     * @param account 标准化后的账号
     * @return 用户实体，不存在则返回null
     */
    private UserEntity findByAccount(NormalizedAccount account) {
        if (ACCOUNT_TYPE_PHONE.equals(account.type())) {
            return userService.lambdaQuery().eq(UserEntity::getPhone, account.value()).one();
        }
        return userService.lambdaQuery().eq(UserEntity::getEmail, account.value()).one();
    }

    /**
     * 获取当前已登录且状态正常的用户
     * <p>
     * 从会话中获取用户ID，查询用户并校验状态。
     * </p>
     *
     * @return 当前登录用户实体
     */
    private UserEntity getCurrentActiveUser() {
        Long userId = StpUtil.getLoginIdAsLong();
        UserEntity user = userService.getById(userId);
        if (user == null) {
            throw ServiceExceptionUtil.exception(GlobalErrorCodeConstants.UNAUTHORIZED);
        }
        assertUserActive(user);
        return user;
    }

    /**
     * 校验账号可用于绑定
     * <p>
     * 账号必须满足以下条件之一：
     * <ul>
     *   <li>账号不存在（可注册新账号）</li>
     *   <li>账号已属于当前用户（重复绑定同一账号）</li>
     * </ul>
     * </p>
     *
     * @param account       标准化后的账号
     * @param currentUserId 当前用户ID
     */
    private void assertAccountAvailableForBinding(NormalizedAccount account, Long currentUserId) {
        UserEntity existed = findByAccount(account);
        // 账号不存在或已属于当前用户，都视为可用
        if (existed == null || Objects.equals(existed.getId(), currentUserId)) {
            return;
        }
        throwDuplicateAccount(account);
    }

    /**
     * 校验验证账号属于当前用户
     * <p>
     * 验证提交的账号必须与当前用户的已验证账号一致。
     * 用于修改密码等敏感操作的身份校验。
     * </p>
     *
     * @param account 标准化后的账号
     * @param user    当前用户实体
     */
    private void assertVerificationAccountBelongsToUser(NormalizedAccount account, UserEntity user) {
        if (ACCOUNT_TYPE_PHONE.equals(account.type())) {
            // 手机号必须与用户手机号一致且已验证
            if (Objects.equals(account.value(), user.getPhone()) && Objects.equals(user.getPhoneVerified(), FLAG_YES)) {
                return;
            }
        } else if (Objects.equals(account.value(), user.getEmail()) && Objects.equals(user.getEmailVerified(), FLAG_YES)) {
            // 邮箱必须与用户邮箱一致且已验证
            return;
        }
        throw ServiceExceptionUtil.exception(AUTH_VERIFICATION_ACCOUNT_MISMATCH);
    }

    /**
     * 校验重置密码账号就绪
     * <p>
     * 重置密码前必须满足：
     * <ul>
     *   <li>账号已存在</li>
     *   <li>用户状态正常</li>
     *   <li>对应账号类型（手机/邮箱）已验证</li>
     * </ul>
     * </p>
     *
     * @param account 标准化后的账号
     * @return 用户实体
     */
    private UserEntity assertResetPasswordAccountReady(NormalizedAccount account) {
        UserEntity user = findByAccount(account);
        if (user == null) {
            throw ServiceExceptionUtil.exception(AUTH_RESET_ACCOUNT_NOT_VERIFIED);
        }
        assertUserActive(user);
        // 校验对应账号类型已验证
        if (ACCOUNT_TYPE_PHONE.equals(account.type()) && Objects.equals(user.getPhoneVerified(), FLAG_YES)) {
            return user;
        }
        if (ACCOUNT_TYPE_EMAIL.equals(account.type()) && Objects.equals(user.getEmailVerified(), FLAG_YES)) {
            return user;
        }
        throw ServiceExceptionUtil.exception(AUTH_RESET_ACCOUNT_NOT_VERIFIED);
    }

    /**
     * 抛出重复账号异常
     * <p>
     * 根据账号类型抛出对应的重复错误码。
     * </p>
     */
    private void throwDuplicateAccount(NormalizedAccount account) {
        if (ACCOUNT_TYPE_PHONE.equals(account.type())) {
            throw ServiceExceptionUtil.exception(USER_PHONE_DUPLICATED);
        }
        throw ServiceExceptionUtil.exception(USER_EMAIL_DUPLICATED);
    }

    /**
     * 校验用户状态为正常
     * <p>
     * 用户状态必须为 {@link com.yu.petrescue.user.constant.AuthConstants}，
     * 否则抛出用户未激活异常。
     * </p>
     *
     * @param user 用户实体
     */
    private void assertUserActive(UserEntity user) {
        if (!Objects.equals(user.getStatus(), USER_STATUS_ACTIVE)) {
            throw ServiceExceptionUtil.exception(USER_STATUS_NOT_ACTIVE);
        }
    }

    /**
     * 标准化账号格式
     * <p>
     * 手机号：添加国际区号（默认+86）并去除分隔符。
     * 邮箱：转换为小写。
     * </p>
     *
     * @param accountType 账号类型（phone/email）
     * @param account     账号原始值
     * @param countryCode 国家代码（手机号专用）
     * @return 标准化后的账号
     */
    private NormalizedAccount normalizeAccount(String accountType, String account, String countryCode) {
        String type = nullToEmpty(accountType).trim().toLowerCase(Locale.ROOT);
        String value = nullToEmpty(account).trim();

        if (ACCOUNT_TYPE_PHONE.equals(type)) {
            String normalized = normalizePhone(value, countryCode);
            if (!PHONE_PATTERN.matcher(normalized).matches()) {
                throw ServiceExceptionUtil.exception(AUTH_ACCOUNT_FORMAT_INVALID);
            }
            return new NormalizedAccount(type, normalized);
        }
        if (ACCOUNT_TYPE_EMAIL.equals(type)) {
            String normalized = value.toLowerCase(Locale.ROOT);
            if (!EMAIL_PATTERN.matcher(normalized).matches()) {
                throw ServiceExceptionUtil.exception(AUTH_ACCOUNT_FORMAT_INVALID);
            }
            return new NormalizedAccount(type, normalized);
        }
        throw ServiceExceptionUtil.exception(AUTH_ACCOUNT_TYPE_INVALID);
    }

    /**
     * 标准化手机号
     * <p>
     * 去除手机号中的空格和短横线，
     * 如果没有国际区号则添加默认区号（+86）。
     * </p>
     */
    private String normalizePhone(String account, String countryCode) {
        String compact = account.replaceAll("[\\s-]", "");
        if (compact.startsWith("+")) {
            return compact;
        }
        String prefix = firstText(countryCode, "+86").replaceAll("[\\s-]", "");
        if (!prefix.startsWith("+")) {
            prefix = "+" + prefix;
        }
        return prefix + compact;
    }

    /**
     * 标准化场景值
     * <p>
     * 场景值用于区分验证码的用途：
     * <ul>
     *   <li>login：登录</li>
     *   <li>bind：绑定账号</li>
     *   <li>password：修改密码</li>
     *   <li>reset_password：重置密码</li>
     * </ul>
     * </p>
     */
    private String normalizeScene(String scene) {
        String normalized = nullToEmpty(scene).trim().toLowerCase(Locale.ROOT);
        if (!SCENE_LOGIN.equals(normalized)
                && !SCENE_BIND.equals(normalized)
                && !SCENE_PASSWORD.equals(normalized)
                && !SCENE_RESET_PASSWORD.equals(normalized)) {
            throw ServiceExceptionUtil.exception(AUTH_CODE_SCENE_INVALID);
        }
        return normalized;
    }

    /**
     * 生成唯一用户名
     * <p>
     * 尝试生成5次随机用户名，如果冲突则重试。
     * 极端情况下使用纳秒时间戳生成保证唯一性。
     * </p>
     */
    private String generateUsername() {
        for (int i = 0; i < 5; i++) {
            String username = "u_" + RandomUtil.randomString(12).toLowerCase(Locale.ROOT);
            if (userService.lambdaQuery().eq(UserEntity::getUsername, username).count() == 0) {
                return username;
            }
        }
        return "u_" + Long.toString(System.nanoTime(), 36);
    }

    // ==================== Redis Key 构建方法 ====================

    private String codeKey(String scene, NormalizedAccount account) {
        return CODE_PREFIX + scene + ":" + account.type() + ":" + DigestUtil.sha256Hex(account.value());
    }

    private String failKey(String scene, NormalizedAccount account) {
        return CODE_FAIL_PREFIX + scene + ":" + account.type() + ":" + DigestUtil.sha256Hex(account.value());
    }

    private String sendIntervalKey(String scene, NormalizedAccount account) {
        return CODE_INTERVAL_PREFIX + scene + ":" + account.type() + ":" + DigestUtil.sha256Hex(account.value());
    }

    private String refreshTokenHash(String refreshToken) {
        return DigestUtil.sha256Hex(refreshToken);
    }

    private String refreshKeyFromHash(String tokenHash) {
        return REFRESH_TOKEN_PREFIX + tokenHash;
    }

    private String refreshLockKey(String tokenHash) {
        return REFRESH_TOKEN_LOCK_PREFIX + tokenHash;
    }

    private String tokenFingerprint(String tokenHash) {
        return tokenHash.substring(0, Math.min(12, tokenHash.length()));
    }

    private String codeHash(String code) {
        return DigestUtil.sha256Hex(nullToEmpty(code).trim());
    }

    // ==================== 工具方法 ====================

    private String normalizeOptionalText(String value) {
        return StringUtils.hasText(value) ? value.trim() : "";
    }

    private String normalizeClientType(String clientType) {
        return firstText(clientType, CLIENT_TYPE_APP).toUpperCase(Locale.ROOT);
    }

    /**
     * 安全删除临时令牌
     * <p>
     * 捕获异常并记录日志，防止删除失败影响主流程。
     * </p>
     */
    private void deleteTempTokenQuietly(String refreshToken, String tokenFingerprint) {
        try {
            SaTempUtil.deleteToken(refreshToken);
        } catch (RuntimeException ex) {
            log.warn("删除 Sa-Token 临时刷新令牌失败，tokenHash={}，cause={}", tokenFingerprint, ex.toString());
        }
    }

    /**
     * 脱敏账号信息
     * <p>
     * 手机号显示前4位和后4位，邮箱显示@前的部分字符。
     * 用于日志输出，防止敏感信息泄露。
     * </p>
     */
    private String maskAccount(String account) {
        if (account.contains("@")) {
            return StrUtil.hide(account, 2, Math.max(2, account.indexOf("@") - 1));
        }
        return StrUtil.hide(account, 4, Math.max(4, account.length() - 4));
    }

    private String firstText(String... values) {
        for (String value : values) {
            if (StringUtils.hasText(value)) {
                return value.trim();
            }
        }
        return "";
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    /**
     * 标准化账号记录
     * <p>
     * 包含账号类型（phone/email）和标准化后的账号值。
     * </p>
     */
    private record NormalizedAccount(String type, String value) {
    }

    /**
     * 刷新令牌业务记录
     * <p>
     * 存储在Redis中的刷新令牌附加信息，格式：userId|deviceId|clientType
     * </p>
     */
    private record RefreshTokenRecord(Long userId, String deviceId, String clientType) {
        String toRedisValue() {
            return userId + "|" + nullToEmptyStatic(deviceId) + "|" + nullToEmptyStatic(clientType);
        }
    }

    private static String nullToEmptyStatic(String value) {
        return value == null ? "" : value;
    }
}
