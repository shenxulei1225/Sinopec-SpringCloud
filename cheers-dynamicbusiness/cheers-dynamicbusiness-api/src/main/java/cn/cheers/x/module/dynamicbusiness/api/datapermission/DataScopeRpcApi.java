package cn.cheers.x.module.dynamicbusiness.api.datapermission;

import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.module.dynamicbusiness.api.datapermission.dto.ActiveHolderDTO;
import cn.cheers.x.module.dynamicbusiness.api.datapermission.dto.OwnershipDeclarationDTO;
import cn.cheers.x.module.dynamicbusiness.api.datapermission.dto.PostUnitDTO;
import cn.cheers.x.module.dynamicbusiness.enums.ApiConstants;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * 数据范围与归属的跨模块窄接口。
 *
 * <p>管什么：按登录人核对目录授权、能否看见某条记录；列出一本目录声明的直接归属；列出某个管理单元今天在任的职务和人。</p>
 * <p>不管什么：数据范围怎么配置、任职怎么维护（都在数据管理页面）；不认识任何具体业务。</p>
 * <p>禁止：没登录的调用方拿它当后门；缺声明时补一份场站或管线声明。</p>
 */
@FeignClient(name = ApiConstants.NAME)
@Tag(name = "RPC 服务 - 数据范围与归属")
public interface DataScopeRpcApi {

    String PREFIX = ApiConstants.DYNAMICBUSINESS_PREFIX + "/data-scope";

    /**
     * 登录人在这本目录上有没有这项授权（query、create、update、delete）。和数据管理页面接口上的目录权限是同一套。
     * 没有登录人时返回 false，不放行。
     */
    @GetMapping(PREFIX + "/catalog-allow")
    @Operation(summary = "核对登录人在某目录上有没有某项授权")
    CommonResult<Boolean> allowCatalog(@RequestParam("registryCode") String registryCode,
                                       @RequestParam("operation") String operation);

    /**
     * 登录人看不见这条记录时返回 403 错误；看得见返回 true。
     * 服务内部调用（没有登录人）时不收窄，和动态数据管理自己的读一致。
     */
    @GetMapping(PREFIX + "/assert-visible")
    @Operation(summary = "核对登录人能否看见某条记录")
    CommonResult<Boolean> assertVisible(@RequestParam("registryCode") String registryCode,
                                        @RequestParam("id") Long id);

    /** 这本目录已经声明的直接归属。没有声明就返回空列表。 */
    @GetMapping(PREFIX + "/ownership-declarations")
    @Operation(summary = "列出一本目录的直接归属声明")
    CommonResult<List<OwnershipDeclarationDTO>> listOwnershipDeclarations(
            @RequestParam("registryCode") String registryCode);

    /**
     * 这个管理单元上今天仍在任的职务和人。
     * 目录或单元编号空着时返回空列表。已结束的任职不返回。职务名称为空的不返回。
     */
    @GetMapping(PREFIX + "/active-holders")
    @Operation(summary = "列出某个管理单元今天在任的职务和人")
    CommonResult<List<ActiveHolderDTO>> listActiveHolders(
            @RequestParam("registryCode") String registryCode,
            @RequestParam("unitId") Long unitId);

    /** 登录人今天的任职挂在哪些单元。没有登录人或没有任职时返回空列表。 */
    @GetMapping(PREFIX + "/my-post-units")
    @Operation(summary = "登录人今天的任职挂在哪些单元")
    CommonResult<List<PostUnitDTO>> myPostUnits();
}
