package cn.cheers.x.module.dynamicbusiness.controller.admin.operation;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.framework.common.util.json.JsonUtils;
import cn.cheers.x.module.dynamicbusiness.controller.admin.operation.vo.BusinessOperationDefinitionRespVO;
import cn.cheers.x.module.dynamicbusiness.controller.admin.operation.vo.BusinessOperationDefinitionSaveReqVO;
import cn.cheers.x.module.dynamicbusiness.service.operation.BusinessOperationDefinition;
import cn.cheers.x.module.dynamicbusiness.service.operation.BusinessOperationDefinitionService;
import cn.cheers.x.module.dynamicbusiness.service.operation.BusinessOperationQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

import static cn.cheers.x.framework.common.pojo.CommonResult.success;

/**
 * 业务操作定义配置：数据管理「业务操作」页。
 *
 * 管什么：按目录列出、读一条、新建、修改、软删。
 * 不管什么：执行、available、角色授权。
 * 禁止：在这里按目录编码写死规则。
 * 权限：对本目录要有维护权（与型号/字段配置同级）。
 */
@Tag(name = "管理后台 - 业务操作定义")
@RestController
@RequestMapping("/dynamicbusiness/operation/definition")
@Validated
public class BusinessOperationDefinitionController {

    @Resource
    private BusinessOperationQueryService queryService;
    @Resource
    private BusinessOperationDefinitionService definitionService;

    @GetMapping("/list")
    @Operation(summary = "按目录列出业务操作定义（含默认操作可选行）")
    @PreAuthorize("@catalogAccess.allow(#entityTypeCode, #entityTypeCode, 'update')")
    public CommonResult<List<BusinessOperationDefinitionRespVO>> list(
            @RequestParam("entityTypeCode") String entityTypeCode) {
        List<BusinessOperationDefinitionRespVO> rows = new ArrayList<>();
        for (BusinessOperationQueryService.BusinessOperationDefinitionRow row :
                queryService.listDefinitionRows(entityTypeCode.trim())) {
            rows.add(toResp(row));
        }
        return success(rows);
    }

    @GetMapping("/get")
    @Operation(summary = "读一条业务操作定义")
    @PreAuthorize("@catalogAccess.allow(#entityTypeCode, #entityTypeCode, 'update')")
    public CommonResult<BusinessOperationDefinitionRespVO> get(
            @RequestParam("id") Long id,
            @RequestParam("entityTypeCode") String entityTypeCode) {
        BusinessOperationQueryService.BusinessOperationDefinitionRow row = definitionService.get(id)
                .orElseThrow(() -> new ServiceException(404, "业务操作定义不存在"));
        if (!entityTypeCode.trim().equals(row.definition().entityTypeCode())) {
            throw new ServiceException(404, "业务操作定义不存在");
        }
        return success(toResp(row));
    }

    @PostMapping("/create")
    @Operation(summary = "新建业务操作定义")
    @PreAuthorize("@catalogAccess.allow(#reqVO.entityTypeCode, #reqVO.entityTypeCode, 'update')")
    public CommonResult<Long> create(@Valid @RequestBody BusinessOperationDefinitionSaveReqVO reqVO) {
        return success(definitionService.create(toCommand(reqVO)));
    }

    @PutMapping("/update")
    @Operation(summary = "修改业务操作定义")
    @PreAuthorize("@catalogAccess.allow(#reqVO.entityTypeCode, #reqVO.entityTypeCode, 'update')")
    public CommonResult<Boolean> update(
            @RequestParam("id") Long id,
            @Valid @RequestBody BusinessOperationDefinitionSaveReqVO reqVO) {
        definitionService.update(id, toCommand(reqVO));
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "软删业务操作定义")
    @PreAuthorize("@catalogAccess.allow(#entityTypeCode, #entityTypeCode, 'update')")
    public CommonResult<Boolean> delete(
            @RequestParam("id") Long id,
            @RequestParam("entityTypeCode") String entityTypeCode) {
        BusinessOperationQueryService.BusinessOperationDefinitionRow row = definitionService.get(id)
                .orElseThrow(() -> new ServiceException(404, "业务操作定义不存在"));
        if (!entityTypeCode.trim().equals(row.definition().entityTypeCode())) {
            throw new ServiceException(404, "业务操作定义不存在");
        }
        definitionService.softDelete(id);
        return success(true);
    }

    private static BusinessOperationDefinitionService.BusinessOperationDefinitionSaveCommand toCommand(
            BusinessOperationDefinitionSaveReqVO reqVO) {
        return new BusinessOperationDefinitionService.BusinessOperationDefinitionSaveCommand(
                reqVO.getEntityTypeCode().trim(),
                reqVO.getOperationCode().trim(),
                reqVO.getOperationName().trim(),
                reqVO.getStateField(),
                reqVO.getFromStates(),
                reqVO.getToState(),
                reqVO.getEditableFields(),
                reqVO.getExtraInputs(),
                reqVO.getCriteria(),
                reqVO.getEffects(),
                reqVO.getLogTemplate(),
                reqVO.getPageCodes(),
                reqVO.getPageAction(),
                reqVO.getSortNo(),
                reqVO.getSharedShapeCode(),
                reqVO.getDeleteMode());
    }

    private static BusinessOperationDefinitionRespVO toResp(
            BusinessOperationQueryService.BusinessOperationDefinitionRow row) {
        BusinessOperationDefinition definition = row.definition();
        BusinessOperationDefinitionRespVO vo = new BusinessOperationDefinitionRespVO();
        vo.setId(row.id());
        vo.setEntityTypeCode(definition.entityTypeCode());
        vo.setOperationCode(definition.operationCode());
        vo.setOperationName(definition.operationName());
        vo.setStateField(definition.stateField());
        vo.setFromStates(String.join(",", definition.fromStates()));
        vo.setToState(definition.toState());
        vo.setEditableFields(JsonUtils.toJsonString(definition.editableFields()));
        vo.setExtraInputs(JsonUtils.toJsonString(definition.extraInputs()));
        vo.setCriteria(definition.criteria());
        vo.setEffects(definition.effects());
        vo.setLogTemplate(definition.logTemplate());
        vo.setPageCodes(String.join(",", definition.pageCodes()));
        vo.setPageAction(definition.pageAction());
        vo.setSortNo(row.sortNo());
        vo.setSharedShapeCode(row.sharedShapeCode());
        vo.setDeleteMode(definition.deleteMode());
        return vo;
    }
}
