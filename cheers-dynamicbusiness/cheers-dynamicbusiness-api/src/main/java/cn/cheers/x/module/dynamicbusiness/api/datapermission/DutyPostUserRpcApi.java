package cn.cheers.x.module.dynamicbusiness.api.datapermission;

import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.module.dynamicbusiness.api.datapermission.dto.DutyPostBriefDTO;
import cn.cheers.x.module.dynamicbusiness.api.datapermission.dto.DutyPostHolderDTO;
import cn.cheers.x.module.dynamicbusiness.enums.ApiConstants;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * 职务管理里「这个人担任这个职务」的跨模块读取。
 * 不管什么：任职、数据范围。
 * 禁止：查不到人时另挑一个。
 */
@FeignClient(name = ApiConstants.NAME)
@Tag(name = "RPC 服务 - 职务上的人员")
public interface DutyPostUserRpcApi {

    String PREFIX = ApiConstants.DYNAMICBUSINESS_PREFIX + "/duty-post-user";

    /**
     * 这家公司上，这些职务名称各有哪些人。
     * 职务挂在这家公司上，或挂在这家公司的部门上，都算。
     * 同一职务有多人时都返回。
     */
    @GetMapping(PREFIX + "/holders-on-company")
    @Operation(summary = "列出这家公司上这些职务的人员")
    CommonResult<List<DutyPostHolderDTO>> listHoldersOnCompany(
            @RequestParam("organizationId") Long organizationId,
            @RequestParam("dutyNames") List<String> dutyNames);

    /**
     * 这家公司上，这些职务编号各有哪些人。
     * 编号是职务上的 code 末段，同一家公司里唯一。不按职务名称对文字。
     */
    @GetMapping(PREFIX + "/holders-on-company-by-code")
    @Operation(summary = "按职务编号列出这家公司上的人员")
    CommonResult<List<DutyPostHolderDTO>> listHoldersOnCompanyByCode(
            @RequestParam("organizationId") Long organizationId,
            @RequestParam("dutyCodes") List<String> dutyCodes);

    /**
     * 这些部门上已经建好的职务。不含人。
     * 部门编号为空时返回空列表。
     */
    @GetMapping(PREFIX + "/posts-on-departments")
    @Operation(summary = "列出这些部门上的职务")
    CommonResult<List<DutyPostBriefDTO>> listPostsOnDepartments(
            @RequestParam("departmentIds") List<Long> departmentIds);

    /**
     * 这些职务上已经任命的人。同一职务有几位就返回几位，按任命先后。
     * 职务编号为空时返回空列表。没有任命的职务不出现。
     */
    @GetMapping(PREFIX + "/holders-by-posts")
    @Operation(summary = "按职务编号列出任职人")
    CommonResult<List<DutyPostHolderDTO>> listHoldersByDutyPostIds(
            @RequestParam("dutyPostIds") List<Long> dutyPostIds);
}
