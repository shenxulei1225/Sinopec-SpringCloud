package cn.cheers.x.module.dynamicbusiness.api.datapermission;

import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.module.dynamicbusiness.api.datapermission.dto.ActiveHolderDTO;
import cn.cheers.x.module.dynamicbusiness.api.datapermission.dto.OwnershipDeclarationDTO;
import cn.cheers.x.module.dynamicbusiness.api.datapermission.dto.PostUnitDTO;
import cn.cheers.x.module.dynamicbusiness.framework.security.CatalogAccess;
import cn.cheers.x.module.dynamicbusiness.service.datapermission.CatalogOwnershipQueryService;
import cn.cheers.x.module.dynamicbusiness.service.datapermission.DataScopeQueryService;
import cn.cheers.x.module.dynamicbusiness.service.datapermission.PostAssignmentQueryService;
import jakarta.annotation.Resource;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

import static cn.cheers.x.framework.common.pojo.CommonResult.success;

/**
 * 数据范围与归属窄接口实现。只转给查询服务，不另写规则。
 */
@RestController
@Validated
public class DataScopeRpcApiImpl implements DataScopeRpcApi {

    @Resource
    private DataScopeQueryService dataScopeQueryService;
    @Resource
    private CatalogOwnershipQueryService catalogOwnershipQueryService;
    @Resource
    private CatalogAccess catalogAccess;
    @Resource
    private PostAssignmentQueryService postAssignmentQueryService;

    @Override
    public CommonResult<Boolean> allowCatalog(String registryCode, String operation) {
        return success(catalogAccess.allow(registryCode, operation));
    }

    @Override
    public CommonResult<Boolean> assertVisible(String registryCode, Long id) {
        dataScopeQueryService.assertVisible(registryCode, id);
        return success(true);
    }

    @Override
    public CommonResult<List<OwnershipDeclarationDTO>> listOwnershipDeclarations(String registryCode) {
        List<OwnershipDeclarationDTO> rows = new ArrayList<>();
        for (CatalogOwnershipQueryService.OwnershipDeclarationView view
                : catalogOwnershipQueryService.listDirectDeclarations(registryCode)) {
            OwnershipDeclarationDTO dto = new OwnershipDeclarationDTO();
            dto.setFieldCode(view.hop().fieldCode());
            dto.setFieldName(view.hop().fieldName());
            dto.setTargetRegistryCode(view.hop().targetRegistryCode());
            dto.setRequired(view.required());
            rows.add(dto);
        }
        return success(rows);
    }

    @Override
    public CommonResult<List<ActiveHolderDTO>> listActiveHolders(String registryCode, Long unitId) {
        List<ActiveHolderDTO> rows = new ArrayList<>();
        for (PostAssignmentQueryService.ActiveHolder holder
                : postAssignmentQueryService.listActiveHolders(registryCode, unitId)) {
            ActiveHolderDTO dto = new ActiveHolderDTO();
            dto.setPostName(holder.postName());
            dto.setUserId(holder.userId());
            rows.add(dto);
        }
        return success(rows);
    }

    @Override
    public CommonResult<List<PostUnitDTO>> myPostUnits() {
        List<PostUnitDTO> rows = new ArrayList<>();
        for (PostAssignmentQueryService.PostUnit unit : postAssignmentQueryService.activeUnitsOfLoginPerson()) {
            PostUnitDTO dto = new PostUnitDTO();
            dto.setRegistryCode(unit.registryCode());
            dto.setUnitId(unit.unitId());
            rows.add(dto);
        }
        return success(rows);
    }
}
