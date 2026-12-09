package cn.cheers.x.emergency.command.service;

import cn.cheers.x.framework.common.pojo.PageResult;
import cn.cheers.x.module.dynamicbusiness.api.datapermission.DataScopeRpcApi;
import cn.cheers.x.module.dynamicbusiness.api.datapermission.dto.ActiveHolderDTO;
import cn.cheers.x.module.dynamicbusiness.api.datapermission.dto.OwnershipDeclarationDTO;
import cn.cheers.x.module.dynamicbusiness.api.datapermission.dto.PostUnitDTO;
import cn.cheers.x.module.dynamicbusiness.api.entity.EntityRpcApi;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityCategoryMembershipDTO;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityFieldPageReqDTO;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityPageReqDTO;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityModelDTO;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityRespDTO;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityWriteReqDTO;
import cn.cheers.x.module.dynamicbusiness.api.operation.BusinessOperationRpcApi;
import cn.cheers.x.module.dynamicbusiness.api.operation.dto.BusinessOperationExecuteReqDTO;
import jakarta.annotation.Resource;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 应急指挥读写动态数据管理的唯一入口。事件、预案、资源、场站、单元都存在那边。
 *
 * <p>管什么：把指挥要做的读写翻成动态数据管理的窄接口调用。接口报错原样抛出，页面看到的就是那边的提示。
 * <p>不管什么：不判断指挥流程对不对，不改字段语义。状态与脉络只经业务操作写，不在这里直接写。
 * 应急事件的操作写成功后，通知这一起事件的动作主题。主题行不在时不发，也不另编主题。
 * <p>禁止：直连动态数据管理的表；接口失败后换一种读法或返回空对象假装成功。发送失败时不改已经写成的操作。
 */
@Component
public class DynamicRecordGateway {

    /** 动态数据管理记录上的启用状态。 */
    private static final int ENABLED = 1;

    @Resource
    private EntityRpcApi entityRpcApi;
    @Resource
    private BusinessOperationRpcApi businessOperationRpcApi;
    @Resource
    private DataScopeRpcApi dataScopeRpcApi;
    @Resource
    private EmergencyActionPublisher emergencyActions;
    @Resource
    @Lazy
    private EmergencyEventAccess eventAccess;

    /** 按编号读一条记录。没有返回 null。 */
    public EntityRespDTO get(Long id, String catalog) {
        return entityRpcApi.getEntity(id, catalog).getCheckedData();
    }

    /** 按记录编码读一条记录。没有返回 null。 */
    public EntityRespDTO getByCode(String code, String catalog) {
        return entityRpcApi.getEntityByCode(code, catalog).getCheckedData();
    }

    /** 按字段等值筛一页。fieldEquals 为空时就是整本目录分页。 */
    public PageResult<EntityRespDTO> pageByFields(
            String catalog, Map<String, Object> fieldEquals, Integer pageNo, Integer pageSize) {
        EntityFieldPageReqDTO req = new EntityFieldPageReqDTO();
        req.setEntityTypeCode(catalog);
        req.setFieldEquals(fieldEquals == null ? new LinkedHashMap<>() : new LinkedHashMap<>(fieldEquals));
        req.setPageNo(pageNo);
        req.setPageSize(pageSize);
        return entityRpcApi.pageEntitiesByFields(req).getCheckedData();
    }

    /** 整本目录的记录，带专用列。 */
    public List<EntityRespDTO> listAll(String catalog) {
        List<EntityRespDTO> rows = entityRpcApi.listEntities(catalog, null).getCheckedData();
        return rows == null ? List.of() : rows;
    }

    /** 某一型号下的记录。组织按型号分开列时用。 */
    public List<EntityRespDTO> listByModel(String catalog, Long modelId) {
        List<EntityRespDTO> rows = entityRpcApi.listEntities(catalog, modelId).getCheckedData();
        return rows == null ? List.of() : rows;
    }

    /** 这本目录下的型号。没有返回空列表，由调用方决定怎么报错。 */
    public List<EntityModelDTO> listModels(String catalog) {
        List<EntityModelDTO> models = entityRpcApi.listModels(catalog).getCheckedData();
        return models == null ? List.of() : models;
    }

    /** 这本目录的分类树和每条记录归在哪些分类下。没建分类时两项都是空的。 */
    public EntityCategoryMembershipDTO categoryMembership(String catalog) {
        EntityCategoryMembershipDTO membership = entityRpcApi.getEntityCategoryMembership(catalog).getCheckedData();
        return membership == null ? new EntityCategoryMembershipDTO() : membership;
    }

    /**
     * 新建一条记录。
     *
     * @param custom 型号上的字段
     * @param base 专用列（所属场站、中心点等）；不放类型、型号、名称、状态
     */
    public Long create(String catalog, String modelCode, String name,
                       Map<String, Object> custom, Map<String, Object> base) {
        EntityWriteReqDTO req = new EntityWriteReqDTO();
        req.setEntityTypeCode(catalog);
        req.setModelCode(modelCode);
        req.setName(name);
        req.setFields(custom);
        req.setBaseFields(base);
        return entityRpcApi.createEntity(req).getCheckedData();
    }

    /**
     * 按字段合并更新。没传的字段保持原值；要清空某个字段就传这个键、值为 null。
     *
     * @param name 改名时传新名称；不改名传 null
     */
    public void update(Long id, String catalog, String name,
                       Map<String, Object> custom, Map<String, Object> base) {
        EntityWriteReqDTO req = new EntityWriteReqDTO();
        req.setId(id);
        req.setEntityTypeCode(catalog);
        req.setName(name);
        req.setFields(custom);
        req.setBaseFields(base);
        entityRpcApi.updateEntityFields(req).getCheckedData();
    }

    /** 删除一条记录。只用于接报后业务操作失败时撤回刚建的那条。 */
    public void delete(Long id, String catalog) {
        entityRpcApi.deleteEntity(id, catalog).getCheckedData();
    }

    /**
     * 提交一次业务操作。状态和事件脉络都由操作上配置的效果写入。
     * 应急事件写成功后，再发这一次动作。发送失败不撤回操作。
     */
    public void runOperation(String catalog, Long id, String operationCode, Map<String, Object> inputs) {
        BusinessOperationExecuteReqDTO req = new BusinessOperationExecuteReqDTO();
        req.setEntityTypeCode(catalog);
        req.setEntityId(id);
        req.setOperationCode(operationCode);
        req.setInputs(inputs == null ? Map.of() : inputs);
        businessOperationRpcApi.executeInternal(req).getCheckedData();
        if (EmergencyCommandFields.EVENT_CATALOG.equals(catalog) && id != null && id > 0) {
            emergencyActions.publish(id, operationCode, req.getInputs());
        }
    }

    /**
     * 登录人看不到这条记录时抛出。
     * 应急事件按任职所在的集团、公司、所属单位判断，不走人员另存的范围，也不按场站开通收窄。
     * 其它目录仍交给动态数据管理。
     */
    public void assertVisible(String catalog, Long id) {
        if (EmergencyCommandFields.EVENT_CATALOG.equals(catalog)) {
            eventAccess.assertCanSee(id);
            return;
        }
        dataScopeRpcApi.assertVisible(catalog, id).getCheckedData();
    }

    /** 登录人今天的任职挂在哪些单元。 */
    public List<PostUnitDTO> myPostUnits() {
        List<PostUnitDTO> rows = dataScopeRpcApi.myPostUnits().getCheckedData();
        return rows == null ? List.of() : rows;
    }

    /** 这个管理单元今天在任的职务和人。目录或单元空着时返回空列表。 */
    public List<ActiveHolderDTO> listActiveHolders(String registryCode, Long unitId) {
        if (unitId == null || registryCode == null || registryCode.isBlank()) {
            return List.of();
        }
        List<ActiveHolderDTO> rows = dataScopeRpcApi.listActiveHolders(registryCode, unitId).getCheckedData();
        return rows == null ? List.of() : rows;
    }

    /** 这本目录当前租户声明的归属字段。没声明返回空列表。 */
    public List<OwnershipDeclarationDTO> ownershipDeclarations(String catalog) {
        List<OwnershipDeclarationDTO> rows = dataScopeRpcApi.listOwnershipDeclarations(catalog).getCheckedData();
        return rows == null ? List.of() : rows;
    }

    /** 按编号一次读多条。查不到的编号不在结果里，由调用方决定怎么提示。 */
    public List<EntityRespDTO> listByIds(String catalog, Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        List<EntityRespDTO> rows = entityRpcApi.listEntitiesByIds(new ArrayList<>(ids), catalog).getCheckedData();
        return rows == null ? List.of() : rows;
    }

    /** 按名称或编码关键字搜一页启用的记录。 */
    public List<EntityRespDTO> searchEnabled(String catalog, String keyword, int pageSize) {
        EntityPageReqDTO req = new EntityPageReqDTO();
        req.setEntityTypeCode(catalog);
        req.setKeyword(keyword);
        req.setStatus(ENABLED);
        req.setPageNo(1);
        req.setPageSize(pageSize);
        PageResult<EntityRespDTO> page = entityRpcApi.pageEntities(req).getCheckedData();
        return page == null || page.getList() == null ? List.of() : page.getList();
    }
}
