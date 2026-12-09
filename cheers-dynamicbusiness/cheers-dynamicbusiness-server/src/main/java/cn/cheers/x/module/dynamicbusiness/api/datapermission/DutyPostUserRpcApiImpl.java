package cn.cheers.x.module.dynamicbusiness.api.datapermission;

import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.module.dynamicbusiness.api.datapermission.dto.DutyPostBriefDTO;
import cn.cheers.x.module.dynamicbusiness.api.datapermission.dto.DutyPostHolderDTO;
import cn.cheers.x.module.dynamicbusiness.service.datapermission.DutyPostUserQueryService;
import jakarta.annotation.Resource;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

import static cn.cheers.x.framework.common.pojo.CommonResult.success;

/**
 * 职务上的人员窄接口。只转给查询，不另写挑选规则。
 */
@RestController
@Validated
public class DutyPostUserRpcApiImpl implements DutyPostUserRpcApi {

    @Resource
    private DutyPostUserQueryService dutyPostUserQueryService;

    @Override
    public CommonResult<List<DutyPostHolderDTO>> listHoldersOnCompany(Long organizationId, List<String> dutyNames) {
        List<DutyPostHolderDTO> rows = new ArrayList<>();
        for (DutyPostUserQueryService.CompanyDutyHolder holder
                : dutyPostUserQueryService.listOnCompany(organizationId, dutyNames)) {
            DutyPostHolderDTO dto = new DutyPostHolderDTO();
            dto.setDutyName(holder.dutyName());
            dto.setDutyCode(holder.dutyCode());
            dto.setUserId(holder.userId());
            rows.add(dto);
        }
        return success(rows);
    }

    @Override
    public CommonResult<List<DutyPostHolderDTO>> listHoldersOnCompanyByCode(Long organizationId, List<String> dutyCodes) {
        List<DutyPostHolderDTO> rows = new ArrayList<>();
        for (DutyPostUserQueryService.CompanyDutyHolder holder
                : dutyPostUserQueryService.listOnCompanyByDutyCode(organizationId, dutyCodes)) {
            DutyPostHolderDTO dto = new DutyPostHolderDTO();
            dto.setDutyName(holder.dutyName());
            dto.setDutyCode(holder.dutyCode());
            dto.setUserId(holder.userId());
            rows.add(dto);
        }
        return success(rows);
    }

    @Override
    public CommonResult<List<DutyPostBriefDTO>> listPostsOnDepartments(List<Long> departmentIds) {
        List<DutyPostBriefDTO> rows = new ArrayList<>();
        for (DutyPostUserQueryService.DepartmentDutyPost post
                : dutyPostUserQueryService.listOnDepartments(departmentIds)) {
            DutyPostBriefDTO dto = new DutyPostBriefDTO();
            dto.setDutyPostId(post.dutyPostId());
            dto.setName(post.name());
            dto.setDepartmentId(post.departmentId());
            rows.add(dto);
        }
        return success(rows);
    }

    @Override
    public CommonResult<List<DutyPostHolderDTO>> listHoldersByDutyPostIds(List<Long> dutyPostIds) {
        List<DutyPostHolderDTO> rows = new ArrayList<>();
        for (DutyPostUserQueryService.PostHolder holder
                : dutyPostUserQueryService.listHoldersOfPosts(dutyPostIds)) {
            DutyPostHolderDTO dto = new DutyPostHolderDTO();
            dto.setDutyPostId(holder.dutyPostId());
            dto.setUserId(holder.userId());
            dto.setUserName(holder.userName());
            rows.add(dto);
        }
        return success(rows);
    }
}
