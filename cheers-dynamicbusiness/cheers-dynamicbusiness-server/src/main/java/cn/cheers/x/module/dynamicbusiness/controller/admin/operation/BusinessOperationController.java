package cn.cheers.x.module.dynamicbusiness.controller.admin.operation;

import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.module.dynamicbusiness.controller.admin.operation.vo.BusinessOperationAvailableRespVO;
import cn.cheers.x.module.dynamicbusiness.controller.admin.operation.vo.BusinessOperationExecuteReqVO;
import cn.cheers.x.module.dynamicbusiness.controller.admin.operation.vo.OperationRuleCatalogRespVO;
import cn.cheers.x.module.dynamicbusiness.controller.admin.operation.vo.OperationRoleGrantItemRespVO;
import cn.cheers.x.module.dynamicbusiness.controller.admin.operation.vo.OperationRoleGrantSaveReqVO;
import cn.cheers.x.module.dynamicbusiness.service.datapermission.DataScopeQueryService;
import cn.cheers.x.module.dynamicbusiness.service.operation.BusinessOperationAvailableItem;
import cn.cheers.x.module.dynamicbusiness.service.operation.BusinessOperationDefinition;
import cn.cheers.x.module.dynamicbusiness.service.operation.BusinessOperationQueryService;
import cn.cheers.x.module.dynamicbusiness.service.operation.BusinessOperationService;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationRoleGrantService;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationRuleRegistry;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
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
 * 业务操作的入口：页面上的「受理」「派工」这类按钮，以及记录详情里的进度。
 *
 * 管什么：列出当前可做的操作、接收提交、返回业务操作记录、规则目录、角色操作授权。
 * 不管什么：定义配置 CRUD（见 BusinessOperationDefinitionController）。
 * 禁止：在这里写死某本目录能做什么、谁能做。
 * 权限：提交时按业务操作配置的页面与操作授权核对；读进度和看这条记录一样，要这本目录的查看授权和数据范围。
 */
@Tag(name = "管理后台 - 业务操作")
@RestController
@RequestMapping("/dynamicbusiness/operation")
@Validated
public class BusinessOperationController {

    @Resource
    private BusinessOperationService businessOperationService;
    @Resource
    private BusinessOperationQueryService businessOperationQueryService;
    @Resource
    private OperationRuleRegistry operationRuleRegistry;
    @Resource
    private OperationRoleGrantService operationRoleGrantService;
    @Resource
    private DataScopeQueryService dataScopeQueryService;

    @GetMapping("/available")
    @Operation(summary = "这条记录当前能做哪些业务操作（含不可用原因）")
    @PreAuthorize("@catalogAccess.allow(#entityTypeCode, #entityTypeCode, 'query')")
    public CommonResult<List<BusinessOperationAvailableRespVO>> available(
            @RequestParam("entityTypeCode") String entityTypeCode,
            @RequestParam("entityId") Long entityId) {
        dataScopeQueryService.assertVisibleInTarget(entityTypeCode, entityTypeCode, entityId);
        return success(toAvailable(businessOperationService.listAvailable(entityTypeCode.trim(), entityId)));
    }

    @PostMapping("/execute")
    @Operation(summary = "提交一个业务操作")
    @PreAuthorize("isAuthenticated()")
    public CommonResult<Boolean> execute(@Valid @RequestBody BusinessOperationExecuteReqVO reqVO) {
        businessOperationService.execute(reqVO.getEntityTypeCode(), reqVO.getEntityId(),
                reqVO.getOperationCode(), reqVO.getInputs());
        return success(true);
    }

    @GetMapping("/log")
    @Operation(summary = "这条记录已经发生的业务操作，每行「时间 句子」")
    @PreAuthorize("@catalogAccess.allow(#entityTypeCode, #entityTypeCode, 'query')")
    public CommonResult<List<String>> log(
            @RequestParam("entityTypeCode") String entityTypeCode,
            @RequestParam("entityId") Long entityId) {
        dataScopeQueryService.assertVisibleInTarget(entityTypeCode, entityTypeCode, entityId);
        return success(businessOperationQueryService.listLogLines(entityTypeCode.trim(), entityId));
    }

    @GetMapping("/rules")
    @Operation(summary = "已登记的条件与效果编码（配置页选用）")
    @PreAuthorize("isAuthenticated()")
    public CommonResult<OperationRuleCatalogRespVO> rules() {
        OperationRuleCatalogRespVO vo = new OperationRuleCatalogRespVO();
        vo.setCriteria(toRuleItems(operationRuleRegistry.listCriterionCodes()));
        vo.setEffects(toRuleItems(operationRuleRegistry.listEffectCodes()));
        return success(vo);
    }

    @GetMapping("/role-grant")
    @Operation(summary = "读取角色已勾选的业务操作")
    @PreAuthorize("@ss.hasPermission('system:role:query')")
    public CommonResult<List<OperationRoleGrantItemRespVO>> listRoleGrants(@RequestParam("roleId") Long roleId) {
        List<OperationRoleGrantItemRespVO> rows = new ArrayList<>();
        for (OperationRoleGrantService.GrantItem item : operationRoleGrantService.listByRoleId(roleId)) {
            OperationRoleGrantItemRespVO row = new OperationRoleGrantItemRespVO();
            row.setEntityTypeCode(item.entityTypeCode());
            row.setOperationCode(item.operationCode());
            rows.add(row);
        }
        return success(rows);
    }

    @PutMapping("/role-grant")
    @Operation(summary = "整份替换角色的业务操作授权")
    @PreAuthorize("@ss.hasPermission('system:permission:assign-role-menu')")
    public CommonResult<Boolean> saveRoleGrants(@Valid @RequestBody OperationRoleGrantSaveReqVO reqVO) {
        List<OperationRoleGrantService.GrantItem> items = new ArrayList<>();
        if (reqVO.getItems() != null) {
            for (OperationRoleGrantSaveReqVO.OperationRoleGrantItemReqVO item : reqVO.getItems()) {
                items.add(new OperationRoleGrantService.GrantItem(item.getEntityTypeCode(), item.getOperationCode()));
            }
        }
        operationRoleGrantService.replaceRoleGrants(reqVO.getRoleId(), items);
        return success(true);
    }

    private static List<BusinessOperationAvailableRespVO> toAvailable(List<BusinessOperationAvailableItem> items) {
        List<BusinessOperationAvailableRespVO> rows = new ArrayList<>();
        for (BusinessOperationAvailableItem item : items) {
            BusinessOperationAvailableRespVO row = new BusinessOperationAvailableRespVO();
            row.setOperationCode(item.operationCode());
            row.setOperationName(item.operationName());
            row.setEnabled(item.enabled());
            row.setDisabledReason(item.disabledReason());
            row.setToState(item.toState());
            List<BusinessOperationAvailableRespVO.ExtraInputRespVO> extras = new ArrayList<>();
            for (BusinessOperationDefinition.ExtraInput input : item.extraInputs()) {
                BusinessOperationAvailableRespVO.ExtraInputRespVO e = new BusinessOperationAvailableRespVO.ExtraInputRespVO();
                e.setCode(input.code());
                e.setName(input.name());
                e.setRequired(input.required());
                extras.add(e);
            }
            row.setExtraInputs(extras);
            List<BusinessOperationAvailableRespVO.EditableFieldRespVO> fields = new ArrayList<>();
            for (BusinessOperationDefinition.EditableField field : item.editableFields()) {
                BusinessOperationAvailableRespVO.EditableFieldRespVO f =
                        new BusinessOperationAvailableRespVO.EditableFieldRespVO();
                f.setField(field.field());
                f.setRequired(field.required());
                fields.add(f);
            }
            row.setEditableFields(fields);
            rows.add(row);
        }
        return rows;
    }

    private static List<OperationRuleCatalogRespVO.RuleItemRespVO> toRuleItems(List<String> codes) {
        List<OperationRuleCatalogRespVO.RuleItemRespVO> rows = new ArrayList<>();
        for (String code : codes) {
            OperationRuleCatalogRespVO.RuleItemRespVO row = new OperationRuleCatalogRespVO.RuleItemRespVO();
            row.setCode(code);
            rows.add(row);
        }
        return rows;
    }
}
