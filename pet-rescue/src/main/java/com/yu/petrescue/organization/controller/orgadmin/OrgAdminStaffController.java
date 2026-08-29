package com.yu.petrescue.organization.controller.orgadmin;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yu.petrescue.common.api.ApiResponse;
import com.yu.petrescue.organization.dto.req.OrgStaffCreateReq;
import com.yu.petrescue.organization.dto.req.OrgStaffPageReq;
import com.yu.petrescue.organization.dto.req.OrgStaffUpdateReq;
import com.yu.petrescue.organization.dto.resp.OrgStaffResp;
import com.yu.petrescue.organization.entity.OrganizationAdminEntity;
import com.yu.petrescue.organization.service.OrganizationAdminService;
import com.yu.petrescue.user.entity.UserEntity;
import com.yu.petrescue.user.service.UserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.yu.petrescue.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static com.yu.petrescue.common.exception.util.ServiceExceptionUtil.exception;
import static com.yu.petrescue.organization.enums.OrganizationErrorCodeConstants.ORGANIZATION_STAFF_ACCOUNT_NOT_FOUND;
import static com.yu.petrescue.organization.enums.OrganizationErrorCodeConstants.ORGANIZATION_STAFF_NOT_FOUND;
import static com.yu.petrescue.organization.enums.OrganizationErrorCodeConstants.ORGANIZATION_STAFF_PERMISSION_DENIED;
import static com.yu.petrescue.user.constant.AuthConstants.ACCOUNT_TYPE_EMAIL;
import static com.yu.petrescue.user.constant.AuthConstants.ACCOUNT_TYPE_PHONE;

/**
 * 机构端人员管理接口。
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/org-admin/staff")
public class OrgAdminStaffController {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$");

    private final OrganizationAdminService organizationAdminService;
    private final UserService userService;

    /**
     * 分页查询机构人员。
     */
    @PostMapping("/page")
    public ApiResponse<IPage<OrgStaffResp>> page(@Valid @RequestBody OrgStaffPageReq req) {
        assertCanManageStaff(req.getOrganizationId());
        Page<OrganizationAdminEntity> page = organizationAdminService.lambdaQuery()
                .eq(OrganizationAdminEntity::getOrganizationId, req.getOrganizationId())
                .eq(req.getStatus() != null, OrganizationAdminEntity::getStatus, req.getStatus())
                .orderByAsc(OrganizationAdminEntity::getStatus)
                .orderByDesc(OrganizationAdminEntity::getAssignedAt)
                .page(Page.of(req.getPageNo(), req.getPageSize()));

        Map<Long, UserEntity> users = listUsers(page.getRecords());
        List<OrgStaffResp> records = page.getRecords().stream()
                .map(staff -> toResp(staff, users.get(staff.getUserId())))
                .filter(resp -> !StringUtils.hasText(req.getKeyword()) || matchKeyword(resp, req.getKeyword().trim()))
                .toList();
        Page<OrgStaffResp> result = Page.of(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(records);
        return ApiResponse.success(result);
    }

    /**
     * 添加已有用户为机构人员。
     */
    @PostMapping
    public ApiResponse<OrgStaffResp> create(@Valid @RequestBody OrgStaffCreateReq req) {
        assertCanManageStaff(req.getOrganizationId());
        UserEntity user = findUser(req.getAccountType(), req.getAccount(), req.getCountryCode());
        if (user == null) {
            throw exception(ORGANIZATION_STAFF_ACCOUNT_NOT_FOUND);
        }
        OrganizationAdminEntity staff = organizationAdminService.assignStaff(req.getOrganizationId(), user.getId(), req.getRoleType());
        return ApiResponse.success(toResp(staff, user));
    }

    /**
     * 更新机构人员角色或状态。
     */
    @PutMapping("/{id}")
    public ApiResponse<OrgStaffResp> update(@PathVariable("id") @NotNull @Positive Long id,
                                            @Valid @RequestBody OrgStaffUpdateReq req) {
        OrganizationAdminEntity staff = organizationAdminService.getById(id);
        if (staff == null) {
            throw exception(ORGANIZATION_STAFF_NOT_FOUND);
        }
        assertCanManageStaff(staff.getOrganizationId());
        staff = organizationAdminService.updateStaff(id, req.getRoleType(), req.getStatus());
        return ApiResponse.success(toResp(staff, userService.getById(staff.getUserId())));
    }

    private void assertCanManageStaff(Long organizationId) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        if (!organizationAdminService.canManageStaff(operatorId, organizationId)) {
            throw exception(ORGANIZATION_STAFF_PERMISSION_DENIED);
        }
    }

    private UserEntity findUser(String accountType, String account, String countryCode) {
        String type = accountType == null ? "" : accountType.trim().toLowerCase(Locale.ROOT);
        String value = account == null ? "" : account.trim();
        if (ACCOUNT_TYPE_PHONE.equals(type)) {
            String phone = normalizePhone(value, countryCode);
            return userService.lambdaQuery().eq(UserEntity::getPhone, phone).one();
        }
        if (ACCOUNT_TYPE_EMAIL.equals(type)) {
            String email = value.toLowerCase(Locale.ROOT);
            if (!EMAIL_PATTERN.matcher(email).matches()) {
                throw exception(BAD_REQUEST);
            }
            return userService.lambdaQuery().eq(UserEntity::getEmail, email).one();
        }
        throw exception(BAD_REQUEST);
    }

    private String normalizePhone(String account, String countryCode) {
        String phone = account.replace(" ", "").replace("-", "");
        if (phone.startsWith("+")) {
            return phone;
        }
        String prefix = StringUtils.hasText(countryCode) ? countryCode.trim() : "+86";
        return prefix.startsWith("+") ? prefix + phone : "+" + prefix + phone;
    }

    private Map<Long, UserEntity> listUsers(List<OrganizationAdminEntity> staffList) {
        List<Long> userIds = staffList.stream()
                .map(OrganizationAdminEntity::getUserId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (userIds.isEmpty()) {
            return Map.of();
        }
        return userService.listByIds(userIds).stream()
                .collect(Collectors.toMap(UserEntity::getId, Function.identity(), (a, b) -> a));
    }

    private boolean matchKeyword(OrgStaffResp resp, String keyword) {
        return contains(resp.getUsername(), keyword)
                || contains(resp.getPhone(), keyword)
                || contains(resp.getEmail(), keyword)
                || contains(resp.getRoleTypeText(), keyword);
    }

    private boolean contains(String value, String keyword) {
        return StringUtils.hasText(value) && value.contains(keyword);
    }

    private OrgStaffResp toResp(OrganizationAdminEntity staff, UserEntity user) {
        OrgStaffResp resp = new OrgStaffResp();
        resp.setId(staff.getId());
        resp.setOrganizationId(staff.getOrganizationId());
        resp.setUserId(staff.getUserId());
        resp.setUsername(user == null ? null : user.getUsername());
        resp.setPhone(user == null ? null : user.getPhone());
        resp.setEmail(user == null ? null : user.getEmail());
        resp.setRoleType(staff.getRoleType());
        resp.setRoleTypeText(roleTypeText(staff.getRoleType()));
        resp.setStatus(staff.getStatus());
        resp.setStatusText(Integer.valueOf(1).equals(staff.getStatus()) ? "启用" : "停用");
        resp.setAssignedAt(staff.getAssignedAt());
        return resp;
    }

    private String roleTypeText(String roleType) {
        if (OrganizationAdminService.ROLE_OWNER.equals(roleType)) {
            return "创建人";
        }
        if (OrganizationAdminService.ROLE_ADMIN.equals(roleType)) {
            return "管理员";
        }
        if (OrganizationAdminService.ROLE_STAFF.equals(roleType)) {
            return "员工";
        }
        return "未知";
    }
}
