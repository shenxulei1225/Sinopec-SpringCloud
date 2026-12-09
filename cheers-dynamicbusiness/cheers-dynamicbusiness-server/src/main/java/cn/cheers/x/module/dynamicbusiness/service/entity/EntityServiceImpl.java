package cn.cheers.x.module.dynamicbusiness.service.entity;
import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.module.dynamicbusiness.controller.admin.entity.vo.*;
import cn.cheers.x.module.dynamicbusiness.convert.entity.EntityDoVoHelper;
import cn.cheers.x.module.dynamicbusiness.convert.entity.EntityFieldMapsSupport;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.category.CategoryDO;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.category.CategoryEntityLinkDO;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.entity.EntityRelationDO;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.entity.EntityDO;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.field.FieldDO;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.model.ModelDO;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.model.ModelFieldAssignmentDO;
import cn.cheers.x.module.dynamicbusiness.dal.mysql.category.CategoryMapper;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.entity.EntityCategoryRelationDO;
import cn.cheers.x.module.dynamicbusiness.dal.mysql.entity.EntityCategoryRelationMapper;
import cn.cheers.x.module.dynamicbusiness.dal.mysql.entity.EntityRelationMapper;
import cn.cheers.x.module.dynamicbusiness.dal.mysql.entitytypescope.EntityTypeScopeMapper;
import cn.cheers.x.module.dynamicbusiness.dal.mysql.entitytype.EntityTypeMapper;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.entitytype.EntityTypeDO;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.entitytype.EntityTypeBaseFieldDO;
import cn.cheers.x.module.dynamicbusiness.dal.mysql.field.FieldMapper;
import cn.cheers.x.module.dynamicbusiness.dal.mysql.model.ModelFieldAssignmentMapper;
import cn.cheers.x.module.dynamicbusiness.dal.mysql.model.ModelMapper;
import cn.cheers.x.module.dynamicbusiness.dal.mysql.entitytype.EntityTypeBaseFieldMapper;
import cn.cheers.x.module.dynamicbusiness.dal.repository.entity.EntityRepository;
import cn.cheers.x.module.dynamicbusiness.service.entity.core.EntityCoreService;
import cn.cheers.x.module.dynamicbusiness.service.entity.mount.PayloadMountParentSync;
import cn.cheers.x.module.dynamicbusiness.service.entity.mount.PayloadMounts;
import cn.cheers.x.module.dynamicbusiness.service.category.CategoryService;
import cn.cheers.x.module.dynamicbusiness.framework.hierarchy.IdTreeHierarchy;
import cn.cheers.x.module.dynamicbusiness.framework.entity.EntityTableNameHandler;
import cn.cheers.x.module.dynamicbusiness.service.field.CustomFieldValidationService;
import cn.cheers.x.module.dynamicbusiness.enums.field.FieldTypeEnum;
import cn.cheers.x.module.dynamicbusiness.enums.entity.EntityQueryScene;
import cn.cheers.x.module.dynamicbusiness.service.entity.relation.EntityCategoryRelationService;
import cn.cheers.x.module.dynamicbusiness.service.entity.refcategory.EntityRefCategoryProjectionService;
import cn.cheers.x.module.dynamicbusiness.service.entity.refdisplay.EntityRefDisplayEnrichService;
import cn.cheers.x.module.dynamicbusiness.service.entity.refroute.EntityInboundRefDeleteGuard;
import cn.cheers.x.module.dynamicbusiness.service.entity.refroute.EntityRefColumnRouteQueryService;
import cn.cheers.x.module.dynamicbusiness.service.entity.refroute.RefColumnRoute;
import cn.cheers.x.module.dynamicbusiness.service.category.CategoryEntityLinkService;
import cn.cheers.x.module.dynamicbusiness.service.sop.FlowFieldCodes;
import cn.cheers.x.module.dynamicbusiness.util.SparseSortUtils;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;
import jakarta.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;
import cn.cheers.x.module.dynamicbusiness.service.action.ActionDeletedChildQueryFilter;
import cn.cheers.x.module.dynamicbusiness.service.operation.DefaultOperationRules;
import cn.cheers.x.module.dynamicbusiness.service.action.ActionFieldCodes;
import cn.cheers.x.module.dynamicbusiness.service.action.CheckItemDeletedActionRemover;
import cn.cheers.x.module.dynamicbusiness.service.entity.scene.EntitySceneQueryService;
import cn.cheers.x.module.dynamicbusiness.service.datapermission.DataScopeQueryService;

/**
 * 实体服务实现：CRUD、关联块、批量与排序；按场景列表/树查询委托 {@link EntitySceneQueryService}。
 *
 * @author 基础服务模块
 */
@Service
@Validated
@Slf4j
public class EntityServiceImpl implements EntityService {

    private static final String ENTITY_NOT_EXISTS = "实体不存在";
    /**
     * SOP 受控字段（发布治理口径）。
     *
     * 说明：
     * - 发布状态由业务操作写入。通用保存不能改。业务操作回写可以改这一项。
     * - 版本号不能用通用保存改。标准文件地址随详情保存写入。
     * - 步骤编排字段 step_tree_json / flow_graph_json 允许在草稿态通过实体更新保存；
     * - 已发布版本若改动步骤，必须走「新建版本/重新发布」动作，避免覆盖已发布版本。
     */
    private static final List<String> SOP_SYSTEM_FIELD_CODES = List.of(
            FlowFieldCodes.VERSION_NO,
            FlowFieldCodes.PUBLISH_STATUS
    );
    @Resource
    private EntityCoreService entityCoreService;
    @Resource
    private cn.cheers.x.module.dynamicbusiness.service.category.hierarchy.AdvancedCategoryEntityHierarchyService advancedCategoryEntityHierarchyService;
    @Resource
    private EntityBusinessHelper entityBusinessHelper;
    /** 新建、修改、删除、详情按登录人在这次实际读写的目录上的数据范围核对。 */
    @Resource
    private DataScopeQueryService dataScopeQueryService;
    @Resource
    private EntityCacheEvictionService entityCacheEvictionService;
    @Resource
    private EntityLifecycleEventPublisher entityLifecycleEventPublisher;
    /** 告警记录删除前记下所属场站，保存完成后再推这座站的统计。不在这里重算别的目录。 */
    @Resource
    @Lazy
    private cn.cheers.x.module.dynamicbusiness.dataprocess.AlarmFacilityNotice alarmFacilityNotice;
    @Resource
    private GeneratedTaskUpdateHintNotifier generatedTaskUpdateHintNotifier;
    @Resource
    private CategoryMapper categoryMapper;
    @Resource
    private ModelMapper modelMapper;
    @Resource
    private EntityCategoryRelationMapper entityCategoryRelationMapper;
    @Resource
    private EntityRelationMapper entityRelationMapper;
    @Resource
    private EntityTableNameHandler entityTableNameHandler;
    @Resource
    private EntityRefColumnRouteQueryService entityRefColumnRouteQueryService;
    @Resource
    private EntityInboundRefDeleteGuard entityInboundRefDeleteGuard;
    @Resource
    private EntityRepository entityRepository;
    @Resource
    private EntityTypeBaseFieldMapper entityTypeBaseFieldMapper;
    @Resource
    private CustomFieldValidationService customFieldValidationService;
    @Resource
    private FieldMapper fieldMapper;
    @Resource
    private ModelFieldAssignmentMapper modelFieldAssignmentMapper;
    @Resource
    @Lazy
    private EntityCategoryRelationService entityCategoryRelationService;
    @Resource
    private EntityRelationSyncService entityRelationSyncService;
    @Resource
    private PayloadMountParentSync payloadMountParentSync;
    @Resource
    private EntityModelRelationSync entityModelRelationSync;
    @Resource
    private EntityRefCategoryProjectionService entityRefCategoryProjectionService;
    @Resource
    private EntityRefDisplayEnrichService entityRefDisplayEnrichService;
    @Resource
    private ActionDeletedChildQueryFilter actionDeletedChildQueryFilter;
    /** 默认操作：按目录注册编码查这本目录挂的条件和效果。本类不认识任何具体目录。 */
    @Resource
    private DefaultOperationRules defaultOperationRules;

    @Resource
    private CheckItemDeletedActionRemover checkItemDeletedActionRemover;
    @Resource
    private EntityDedicatedColumnService entityDedicatedColumnService;
    @Resource
    private CategoryEntityLinkService categoryEntityLinkService;
    @Resource
    private EntityTypeScopeMapper entityTypeScopeMapper;
    @Resource
    private EntityTypeMapper entityTypeMapper;
    @Resource
    @Lazy
    private CategoryService categoryService;

    @Resource
    private EntitySceneQueryService entitySceneQueryService;

    @Override
    public EntitySceneQueryRespVO queryEntities(EntityQueryScene scene, String resultShape, String resultDetail, String categoryTypeCode, String entityTypeCode,
            List<Long> modelIds, String modelEntityTypeCode, List<Long> categoryIds, List<CategoryIdGroupReqVO> categoryIdGroups, String categoryViaRefPathCode,
            String categoryFilterMode,
            Long entityId, Long rootEntityId, String entitySourceEntityType,
            Integer pageNo, Integer pageSize, String keyword, String domain,
            List<FieldFilterReqVO> filters, String orderByColumn, Boolean isAsc,
            List<String> searchFieldCodes,
            List<Long> relatedEntityIds, String relatedEntityTypeCode, String scopeRegistryCode) {
        return entitySceneQueryService.queryEntities(scene, resultShape, resultDetail, categoryTypeCode, entityTypeCode,
                modelIds, modelEntityTypeCode, categoryIds, categoryIdGroups, categoryViaRefPathCode,
                categoryFilterMode, entityId, rootEntityId, entitySourceEntityType,
                pageNo, pageSize, keyword, domain, filters, orderByColumn, isAsc, searchFieldCodes,
                relatedEntityIds, relatedEntityTypeCode, scopeRegistryCode);
    }

    @Override
    public EntityRespVO getCategoryLinkedEntity(Long categoryId, String entityTypeCode) {
        return entitySceneQueryService.getCategoryLinkedEntity(categoryId, entityTypeCode);
    }

    @Override
    public List<EntityRespVO> getEntityTreeByModelId(String entityTypeCode, Long modelId) {
        return entitySceneQueryService.getEntityTreeByModelId(entityTypeCode, modelId);
    }

    @Override
    public List<EntityRespVO> getVisibleEntityTree(String registryCode, String entityTypeCode, Long modelId) {
        List<EntityRespVO> roots = getEntityTreeByModelId(entityTypeCode, modelId);
        List<Long> all = new ArrayList<>();
        collectTreeIds(roots, all);
        List<Long> kept = dataScopeQueryService.retainVisible(
                dataScopeQueryService.scopeCatalogOf(registryCode, entityTypeCode), all);
        if (kept.size() == all.size()) {
            return roots;
        }
        return pruneTree(roots, new HashSet<>(kept));
    }

    private static void collectTreeIds(List<EntityRespVO> nodes, List<Long> out) {
        if (nodes == null) {
            return;
        }
        for (EntityRespVO node : nodes) {
            out.add(node.getId());
            collectTreeIds(node.getChildren(), out);
        }
    }

    /** 只留能看的节点。看不到的节点去掉，它下面能看的子树接到它原来的位置上。 */
    private static List<EntityRespVO> pruneTree(List<EntityRespVO> nodes, Set<Long> visible) {
        List<EntityRespVO> result = new ArrayList<>();
        if (nodes == null) {
            return result;
        }
        for (EntityRespVO node : nodes) {
            List<EntityRespVO> children = pruneTree(node.getChildren(), visible);
            if (visible.contains(node.getId())) {
                node.setChildren(children);
                result.add(node);
            } else {
                result.addAll(children);
            }
        }
        return result;
    }

    @Override
    public List<Long> listDistinctModelIdsByCategoryScope(String entityTypeCode,
                                                          List<Long> categoryIds,
                                                          List<CategoryIdGroupReqVO> categoryIdGroups,
                                                          String categoryTypeCode,
                                                          String domain) {
        return listDistinctModelIdsByCategoryScope(
                entityTypeCode, categoryIds, categoryIdGroups, categoryTypeCode, domain, true);
    }

    @Override
    public List<Long> listDistinctModelIdsByCategoryScope(String entityTypeCode,
                                                          List<Long> categoryIds,
                                                          List<CategoryIdGroupReqVO> categoryIdGroups,
                                                          String categoryTypeCode,
                                                          String domain,
                                                          Boolean includeDescendants) {
        return entitySceneQueryService.listDistinctModelIdsByCategoryScope(
                entityTypeCode, categoryIds, categoryIdGroups, categoryTypeCode, domain, includeDescendants);
    }

    /**
     * 创建实体（本体落库 + 关系同步 + 缓存失效 + 事件发布）。
     * 保存前核对数据范围：提交的归属字段（如所属场站）必须落在登录人的范围里。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(EntityCreateReqVO reqVO) {
        return insertEntity(reqVO);
    }

    private Long insertEntity(EntityCreateReqVO reqVO) {
        dataScopeQueryService.assertWritable(
                dataScopeQueryService.scopeCatalogOf(reqVO.getRegistryCode(), EntityFieldMapsSupport.getEntityTypeCode(reqVO.getBaseFields())),
                DataScopeQueryService.CREATE, null, reqVO.getBaseFields(), reqVO.getCustomFields());
        EntityDO data = entityBusinessHelper.prepareCreateEntity(reqVO);
        // prepare 后 customFields 已含全部非核心字段（含 REF）；抽固定列前先留下，供写关联表
        Map<String, Object> fieldValues = new LinkedHashMap<>(
                entityBusinessHelper.emptyIfNull(data.getCustomFields()));
        // 模型关联的名单在型号—型号表。这里留下提交值，落库的自定义字段不再带这个键。
        entityModelRelationSync.stripPersisted(data.getModelId(), data.getCustomFields());
        Map<String, Object> physicalColumns = entityDedicatedColumnService.extractPhysicalValuesAndStrip(
                data.getEntityTypeCode(), data.getCustomFields());
        // 默认「新建」：专用列 + 自定义字段一起交给规则；效果写回时按是否专用列分袋。
        defaultOperationRules.beforeCreate(data.getEntityTypeCode(), data.getModelId(), physicalColumns,
                data.getCustomFields(), dedicatedFieldCodes(data.getEntityTypeCode()));
        Long entityId;
        try {
            // 固定列与核心列同 INSERT，避免专用表 NOT NULL 列在「先插后更」时失败
            entityId = entityCoreService.create(data, physicalColumns);
        } catch (org.springframework.dao.DataIntegrityViolationException ex) {
            throw translateDataIntegrityError(ex, data.getEntityTypeCode());
        }
        data.setId(entityId);
        // 默认「新建」配了记录句子时留一行业务操作记录，例如报修的「上报 张三」。
        defaultOperationRules.afterCreate(data.getEntityTypeCode(), entityId);
        if (fieldValues.containsKey(PayloadMounts.FIELD_CODE)) {
            payloadMountParentSync.sync(
                    data.getEntityTypeCode(), entityId, null, fieldValues.get(PayloadMounts.FIELD_CODE));
        }
        entityModelRelationSync.syncSubmitted(data.getEntityTypeCode(), data.getModelId(), fieldValues);

        ModelDO model = modelMapper.selectById(EntityFieldMapsSupport.getRequiredModelId(reqVO.getBaseFields()));
        entityRelationSyncService.syncRelationsOnCreate(data, model, fieldValues);
        // REF 实体–实体同步之后：凡 REF 目标为分类即实体，投影分类–实体（场景 2）
        entityRefCategoryProjectionService.projectOnCreate(data, fieldValues);

        entityCacheEvictionService.evictEntityCaches(
                EntityFieldMapsSupport.getRequiredModelId(reqVO.getBaseFields()),
                EntityFieldMapsSupport.getRequiredEntityTypeCode(reqVO.getBaseFields()));
        entityLifecycleEventPublisher.publishEntityCreatedEvent(
                EntityFieldMapsSupport.getRequiredModelId(reqVO.getBaseFields()),
                entityId,
                EntityFieldMapsSupport.getRequiredEntityTypeCode(reqVO.getBaseFields()),
                data);
        return entityId;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long cloneEntity(EntityCloneReqVO reqVO) {
        String entityTypeCode = reqVO.getEntityTypeCode() == null ? "" : reqVO.getEntityTypeCode().trim();
        if (!StringUtils.hasText(entityTypeCode)) {
            throw new ServiceException(400, "业务类型编码不能为空");
        }
        dataScopeQueryService.assertVisibleInTarget(reqVO.getRegistryCode(), entityTypeCode, reqVO.getSourceEntityId());
        EntityRespVO source = get(reqVO.getSourceEntityId(), entityTypeCode);
        if (source == null) {
            throw new ServiceException(404, "源实体不存在");
        }

        Map<String, Object> baseFields = new LinkedHashMap<>(
                EntityFieldMapsSupport.normalizeMap(source.getBaseFields()));
        Map<String, Object> customFields = source.getCustomFields() == null
                ? new LinkedHashMap<>()
                : new LinkedHashMap<>(source.getCustomFields());

        // 生成新实例：清掉身份字段，强制沿用源型号与类型
        for (String key : List.of("id", "code", "guid", "createTime", "updateTime", "creator", "updater")) {
            baseFields.remove(key);
            customFields.remove(key);
        }
        baseFields.put("entityTypeCode", entityTypeCode);
        baseFields.put("modelId", source.getModelId());
        baseFields.put("name", reqVO.getName().trim());
        if (reqVO.getDescription() != null) {
            baseFields.put("description", reqVO.getDescription());
        } else if (!baseFields.containsKey("description") && customFields.containsKey("description")) {
            // 保持源描述在 custom 侧不动
        }
        if (baseFields.get("status") == null) {
            baseFields.put("status", source.getStatus() != null ? source.getStatus() : 1);
        }

        EntityCreateReqVO createReq = new EntityCreateReqVO();
        createReq.setRegistryCode(reqVO.getRegistryCode());
        createReq.setBaseFields(baseFields);
        createReq.setCustomFields(customFields.isEmpty() ? null : customFields);
        Long newId = create(createReq);

        LinkedHashSet<Long> categoryIds = new LinkedHashSet<>();
        List<EntityCategoryRelationDO> sourceRels =
                entityCategoryRelationMapper.selectByEntityId(reqVO.getSourceEntityId());
        if (sourceRels != null) {
            for (EntityCategoryRelationDO rel : sourceRels) {
                if (rel != null && rel.getCategoryId() != null && rel.getCategoryId() > 0) {
                    categoryIds.add(rel.getCategoryId());
                }
            }
        }
        if (reqVO.getCategoryIds() != null) {
            for (Long categoryId : reqVO.getCategoryIds()) {
                if (categoryId != null && categoryId > 0) {
                    categoryIds.add(categoryId);
                }
            }
        }
        for (Long categoryId : categoryIds) {
            if (entityCategoryRelationService.existsRelation(newId, categoryId, entityTypeCode)) {
                continue;
            }
            entityCategoryRelationService.associate(newId, categoryId, entityTypeCode);
        }

        log.info("[cloneEntity][sourceId={}][newId={}][name={}][categories={}]",
                reqVO.getSourceEntityId(), newId, reqVO.getName().trim(), categoryIds.size());
        return newId;
    }

    /**
     * 更新实体（本体更新 + 关系差异同步 + 缓存失效 + 更新事件）。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(EntityUpdateReqVO reqVO) {
        doUpdate(reqVO, false, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateIncludingModelChange(EntityUpdateReqVO reqVO) {
        doUpdate(reqVO, true, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateByOperation(EntityUpdateReqVO reqVO) {
        doUpdate(reqVO, false, true);
    }

    /**
     * @param byOperation 业务操作已经按自己的配置核对过，并负责推进状态；为 true 时不再走默认「修改」
     */
    private void doUpdate(EntityUpdateReqVO reqVO, boolean allowModelIdChange, boolean byOperation) {
        // 1) 读取旧值：用于不存在校验与关系差异计算
        EntityDO oldEntity = entityCoreService.get(reqVO.getId(), EntityFieldMapsSupport.getRequiredEntityTypeCode(reqVO.getBaseFields()));
        if (oldEntity == null) {
            throw new ServiceException(404, ENTITY_NOT_EXISTS);
        }
        String requestedEntityTypeCode = EntityFieldMapsSupport.getEntityTypeCode(reqVO.getBaseFields());
        String effectiveEntityTypeCode = StringUtils.hasText(requestedEntityTypeCode)
                ? requestedEntityTypeCode.trim()
                : oldEntity.getEntityTypeCode();
        dataScopeQueryService.assertWritable(dataScopeQueryService.scopeCatalogOf(reqVO.getRegistryCode(), effectiveEntityTypeCode),
                DataScopeQueryService.UPDATE, reqVO.getId(), reqVO.getBaseFields(), reqVO.getCustomFields());
        guardSopSystemFieldMutation(reqVO, oldEntity, effectiveEntityTypeCode, byOperation);
        guardPublishedPlanVersion(oldEntity, effectiveEntityTypeCode, byOperation);

        Long requestedModelId = EntityFieldMapsSupport.getModelId(reqVO.getBaseFields());
        if (!allowModelIdChange
                && requestedModelId != null
                && oldEntity.getModelId() != null
                && !Objects.equals(requestedModelId, oldEntity.getModelId())) {
            throw new ServiceException(400, "请使用「变更模型」接口修改 modelId，避免字段数据丢失");
        }

        EntityDO data = entityBusinessHelper.prepareUpdateEntity(reqVO, oldEntity);
        Long requestedParentId = IdTreeHierarchy.normalizeParentId(data.getParentId());
        Long oldParentId = IdTreeHierarchy.normalizeParentId(oldEntity.getParentId());
        boolean parentChanged = !Objects.equals(requestedParentId, oldParentId)
                && reqVO.getBaseFields() != null
                && (reqVO.getBaseFields().containsKey("parentId") || reqVO.getBaseFields().containsKey("parent_id"));
        // 改上级必须走 moveEntity（递归 treePath + 分类投影），禁止裸 update 留下脏路径
        if (parentChanged) {
            data.setParentId(oldParentId);
        }
        Map<String, Object> fieldValues = new LinkedHashMap<>(
                entityBusinessHelper.emptyIfNull(data.getCustomFields()));
        Long relationModelId = data.getModelId() != null ? data.getModelId() : oldEntity.getModelId();
        // 模型关联的名单在型号—型号表。这里留下提交值，落库的自定义字段不再带这个键。
        entityModelRelationSync.stripPersisted(relationModelId, data.getCustomFields());
        Map<String, Object> physicalColumns = entityDedicatedColumnService.extractPhysicalValuesAndStrip(
                data.getEntityTypeCode() != null ? data.getEntityTypeCode() : oldEntity.getEntityTypeCode(),
                data.getCustomFields());
        boolean modelChanged = allowModelIdChange
                && requestedModelId != null
                && !Objects.equals(requestedModelId, oldEntity.getModelId());
        // 默认「修改」：业务操作自己的写入不走这里，状态字段由它按配置推进。
        // 其它修改要过这本目录挂的条件和效果，并且不能改由业务操作管的状态字段。
        if (!byOperation) {
            Long ruleModelId = data.getModelId() != null ? data.getModelId() : oldEntity.getModelId();
            String ruleType = data.getEntityTypeCode() != null ? data.getEntityTypeCode() : oldEntity.getEntityTypeCode();
            defaultOperationRules.beforeUpdate(effectiveEntityTypeCode, ruleModelId, reqVO.getId(),
                    modelChanged, physicalColumns, data.getCustomFields(), dedicatedFieldCodes(ruleType));
        }
        try {
            entityCoreService.update(data);
            if (data.getId() == null) {
                data.setId(reqVO.getId());
            }
            entityDedicatedColumnService.applyAfterPersist(data, physicalColumns);
            if (parentChanged) {
                moveEntity(reqVO.getId(),
                        data.getEntityTypeCode() != null ? data.getEntityTypeCode() : oldEntity.getEntityTypeCode(),
                        requestedParentId);
                data.setParentId(requestedParentId);
            }
        } catch (org.springframework.dao.DataIntegrityViolationException ex) {
            throw translateDataIntegrityError(ex,
                    data.getEntityTypeCode() != null ? data.getEntityTypeCode() : oldEntity.getEntityTypeCode());
        }

        Long modelId = data.getModelId() != null ? data.getModelId() : oldEntity.getModelId();
        ModelDO model = modelMapper.selectById(modelId);
        Map<String, Object> oldFieldValues = new LinkedHashMap<>(
                entityBusinessHelper.emptyIfNull(oldEntity.getCustomFields()));
        entityDedicatedColumnService.mergePhysicalColumnsIntoBaseFields(oldEntity, oldFieldValues);
        if (fieldValues.containsKey(PayloadMounts.FIELD_CODE)) {
            String mountTypeCode = data.getEntityTypeCode() != null
                    ? data.getEntityTypeCode()
                    : oldEntity.getEntityTypeCode();
            payloadMountParentSync.sync(
                    mountTypeCode,
                    data.getId(),
                    oldFieldValues.get(PayloadMounts.FIELD_CODE),
                    fieldValues.get(PayloadMounts.FIELD_CODE));
        }
        String relationTypeCode = data.getEntityTypeCode() != null
                ? data.getEntityTypeCode()
                : oldEntity.getEntityTypeCode();
        entityModelRelationSync.syncSubmitted(relationTypeCode, relationModelId, fieldValues);
        entityRelationSyncService.syncRelationsOnUpdate(data, model, fieldValues, oldFieldValues);
        // REF 实体–实体同步之后：凡本次请求中的 REF，目标为分类即实体则投影分类–实体
        entityRefCategoryProjectionService.projectOnUpdate(data, fieldValues, oldFieldValues);

        // 4) 缓存失效 + 事件通知：确保读取一致性并通知下游链路
        String entityTypeCode = EntityFieldMapsSupport.getRequiredEntityTypeCode(reqVO.getBaseFields());
        entityCacheEvictionService.evictEntityCaches(modelId, entityTypeCode);
        if (allowModelIdChange
                && oldEntity.getModelId() != null
                && modelId != null
                && !Objects.equals(oldEntity.getModelId(), modelId)) {
            entityCacheEvictionService.evictEntityCaches(oldEntity.getModelId(), entityTypeCode);
        }
        List<String> changedFields = entityBusinessHelper.extractFieldCodes(reqVO.getBaseFields(), reqVO.getCustomFields());
        entityLifecycleEventPublisher.publishEntityUpdatedEvent(
                modelId,
                reqVO.getId(),
                entityTypeCode,
                changedFields,
                data);
        scheduleGeneratedTaskUpdateHint(data, oldFieldValues, fieldValues, reqVO);
    }

    /** 本目录专用表固定列的字段编码，供默认操作把效果写回分到 physical / custom。 */
    private Set<String> dedicatedFieldCodes(String entityTypeCode) {
        if (!StringUtils.hasText(entityTypeCode)) {
            return Set.of();
        }
        return entityDedicatedColumnService.listEnabledPhysicalFields(entityTypeCode.trim()).stream()
                .map(EntityDedicatedColumnService.PhysicalFieldSpec::fieldCode)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /**
     * 动作参数或检查项步骤保存提交之后，通知巡检任务服务记「需要更新」。
     * 事务还没提交时不通知，避免任务服务回头写任务时和这次保存互相等待。
     */
    private void scheduleGeneratedTaskUpdateHint(
            EntityDO data,
            Map<String, Object> oldFieldValues,
            Map<String, Object> newFieldValues,
            EntityUpdateReqVO reqVO
    ) {
        if (generatedTaskUpdateHintNotifier == null || data == null || data.getId() == null) {
            return;
        }
        String type = data.getEntityTypeCode() == null ? "" : data.getEntityTypeCode().trim();
        String fieldKey = null;
        if (ActionFieldCodes.ENTITY_TYPE_CODE.equalsIgnoreCase(type)) {
            fieldKey = ActionFieldCodes.PARAM_SLOTS_JSON;
        } else if ("inspection_item".equalsIgnoreCase(type)) {
            fieldKey = "step_tree_json";
        }
        if (fieldKey == null || !requestContainsField(reqVO, fieldKey)) {
            return;
        }
        Object before = oldFieldValues == null ? null : oldFieldValues.get(fieldKey);
        Object after = newFieldValues != null && newFieldValues.containsKey(fieldKey)
                ? newFieldValues.get(fieldKey)
                : (reqVO.getBaseFields() == null ? null : reqVO.getBaseFields().get(fieldKey));
        if (sameJson(before, after)) {
            return;
        }
        String entityTypeCode = type;
        Long entityId = data.getId();
        String code = data.getCode();
        String name = data.getName();
        Object beforeSnapshot = before;
        Object afterSnapshot = after;
        Runnable notify = () -> generatedTaskUpdateHintNotifier.notifySaved(
                entityTypeCode, entityId, code, name, beforeSnapshot, afterSnapshot);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    notify.run();
                }
            });
            return;
        }
        notify.run();
    }

    private static boolean requestContainsField(EntityUpdateReqVO reqVO, String fieldKey) {
        if (reqVO == null) {
            return false;
        }
        Map<String, Object> base = reqVO.getBaseFields();
        Map<String, Object> custom = reqVO.getCustomFields();
        return (base != null && base.containsKey(fieldKey)) || (custom != null && custom.containsKey(fieldKey));
    }

    private static boolean sameJson(Object before, Object after) {
        return jsonText(before).equals(jsonText(after));
    }

    private static String jsonText(Object raw) {
        if (raw == null) {
            return "";
        }
        if (raw instanceof String text) {
            return text.trim();
        }
        return JSON.toJSONString(raw);
    }

    /**
     * SOP 写入兜底：
     * 通用实体更新接口只允许改普通业务字段，禁止直接改 SOP 系统字段。
     *
     * 说明：这里只拦「值发生变化」的写入；若前端只是把旧值原样回传，不视为改写。
     */
    private void guardSopSystemFieldMutation(
            EntityUpdateReqVO reqVO,
            EntityDO oldEntity,
            String entityTypeCode,
            boolean byOperation) {
        if (!FlowFieldCodes.ENTITY_TYPE_CODE.equalsIgnoreCase(entityTypeCode == null ? "" : entityTypeCode.trim())) {
            return;
        }
        Map<String, Object> reqBase = EntityFieldMapsSupport.normalizeMap(reqVO.getBaseFields());
        Map<String, Object> reqCustom = EntityFieldMapsSupport.normalizeMap(reqVO.getCustomFields());
        Map<String, Object> oldFieldValues = new LinkedHashMap<>(
                entityBusinessHelper.emptyIfNull(oldEntity.getCustomFields()));
        entityDedicatedColumnService.mergePhysicalColumnsIntoBaseFields(oldEntity, oldFieldValues);

        List<String> changedLockedFields = new ArrayList<>();
        for (String fieldCode : SOP_SYSTEM_FIELD_CODES) {
            // 发布状态只由业务操作改。普通保存仍拒绝。
            if (byOperation && FlowFieldCodes.PUBLISH_STATUS.equals(fieldCode)) {
                continue;
            }
            // 系统字段不允许出现在 custom 桶（避免绕过 base 校验）
            if (reqCustom.containsKey(fieldCode)) {
                changedLockedFields.add(fieldCode);
                continue;
            }
            if (!reqBase.containsKey(fieldCode)) {
                continue;
            }
            Object requested = reqBase.get(fieldCode);
            Object existing = oldFieldValues.get(fieldCode);
            if (!sameStructuredValue(requested, existing)) {
                changedLockedFields.add(fieldCode);
            }
        }
        if (!changedLockedFields.isEmpty()) {
            throw new ServiceException(
                    400,
                    "SOP 系统字段仅允许专用命令维护，通用实体更新接口禁止改写："
                            + String.join("、", changedLockedFields));
        }
        guardSopPublishedStepMutation(reqBase, oldFieldValues);
    }

    /**
     * 已发布的预案版本正在被事件执行。
     * 通用保存不能覆盖这一版。另存版本和发布、撤回走版本命令与业务操作，不走这里。
     */
    private void guardPublishedPlanVersion(EntityDO oldEntity, String entityTypeCode, boolean byOperation) {
        if (byOperation || oldEntity == null || oldEntity.getId() == null) {
            return;
        }
        if (!"emergentcy_plan".equalsIgnoreCase(entityTypeCode == null ? "" : entityTypeCode.trim())) {
            return;
        }
        Map<String, Object> stored = new LinkedHashMap<>();
        entityDedicatedColumnService.mergePhysicalColumnsIntoBaseFields(oldEntity, stored);
        Object status = stored.get("publish_status");
        if (status != null && "PUBLISHED".equalsIgnoreCase(String.valueOf(status).trim())) {
            throw new ServiceException(400, "这一版已经发布。请另存为一个新版本后再改。");
        }
    }

    /**
     * 已发布 SOP 版本不允许在通用保存里直接覆盖步骤正文。
     *
     * 正确路径：先生成新版本（草稿）并修改，再通过发布动作指定版本发布。
     */
    private void guardSopPublishedStepMutation(
            Map<String, Object> reqBase,
            Map<String, Object> oldFieldValues) {
        String oldPublishStatus = String.valueOf(oldFieldValues.get(FlowFieldCodes.PUBLISH_STATUS))
                .trim()
                .toUpperCase(Locale.ROOT);
        if (!"PUBLISHED".equals(oldPublishStatus)) {
            return;
        }
        boolean stepTreeChanged = reqBase.containsKey(FlowFieldCodes.STEP_TREE_JSON)
                && !sameStructuredValue(reqBase.get(FlowFieldCodes.STEP_TREE_JSON),
                oldFieldValues.get(FlowFieldCodes.STEP_TREE_JSON));
        boolean flowGraphChanged = reqBase.containsKey(FlowFieldCodes.FLOW_GRAPH_JSON)
                && !sameStructuredValue(reqBase.get(FlowFieldCodes.FLOW_GRAPH_JSON),
                oldFieldValues.get(FlowFieldCodes.FLOW_GRAPH_JSON));
        if (!stepTreeChanged && !flowGraphChanged) {
            return;
        }
        throw new ServiceException(
                400,
                "当前是已发布版本，不能直接修改步骤。请先新建版本保存，再按版本号执行发布。");
    }

    private boolean sameStructuredValue(Object requested, Object existing) {
        return Objects.equals(normalizeStructuredValueForCompare(requested), normalizeStructuredValueForCompare(existing));
    }

    private String normalizeStructuredValueForCompare(Object value) {
        if (value == null) {
            return "__NULL__";
        }
        if (value instanceof String text) {
            String trimmed = text.trim();
            Object parsed = tryParseJson(trimmed);
            if (parsed != null) {
                return JSON.toJSONString(parsed);
            }
            return trimmed;
        }
        if (value instanceof Map<?, ?> || value instanceof Collection<?>) {
            return JSON.toJSONString(value);
        }
        return String.valueOf(value);
    }

    private Object tryParseJson(String text) {
        if (!StringUtils.hasText(text)) {
            return "";
        }
        if (!text.startsWith("{") && !text.startsWith("[")) {
            return null;
        }
        try {
            return JSON.parse(text);
        } catch (JSONException ignored) {
            return null;
        }
    }

    /**
     * 用户在数据页删一条记录（删除前约束校验 + 关系清理 + 本体删除 + 缓存/事件处理）。
     *
     * 目录挂了默认「删除」行时，按行上的配置删：
     * - 删除方式为物理删除 → 这一行从库里删掉，指向它的关系一并清掉；否则打删除标记。
     * - 「连同下级记录一起删除」→ 先按同一删除方式删掉登记的下级记录，再删这一条。
     * 下级删完后才核对「别的数据的引用字段还指着它」，因为下级记录本身就指着它。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(EntityDeleteReqVO reqVO) {
        // 1) 存在性与删除前约束校验
        EntityDO existingEntity = entityCoreService.get(reqVO.getId(), reqVO.getEntityTypeCode());
        if (existingEntity == null) {
            throw new ServiceException(404, ENTITY_NOT_EXISTS);
        }
        alarmFacilityNotice.schedule(reqVO.getEntityTypeCode(), java.util.List.of(reqVO.getId()));
        dataScopeQueryService.assertWritable(dataScopeQueryService.scopeCatalogOf(reqVO.getRegistryCode(), reqVO.getEntityTypeCode()),
                DataScopeQueryService.DELETE, reqVO.getId(), null, null);

        // 非强制删除时，做最小化保护：存在子实体则拒绝删除
        if (!Boolean.TRUE.equals(reqVO.getForceDelete())
                && entityCoreService.existsByParentId(reqVO.getId(), reqVO.getEntityTypeCode())) {
            throw new ServiceException(400, "存在子实体，无法删除。请先删除子实体或使用强制删除");
        }
        // 默认「删除」可选行：有配置才核对条件、定删除方式和下级记录；没有行就打删除标记。
        DefaultOperationRules.DeletePlan plan = defaultOperationRules.beforeDelete(
                reqVO.getEntityTypeCode(), existingEntity.getModelId(), reqVO.getId());
        plan.children().forEach((catalog, ids) -> ids.forEach(id -> deleteChildRecord(catalog, id, plan.physical())));
        // 被别的数据的引用字段指着就不能删，强制删除也不行
        entityInboundRefDeleteGuard.assertNotReferenced(reqVO.getEntityTypeCode(), reqVO.getId());
        removeActionFromCheckItems(existingEntity, reqVO.getEntityTypeCode());

        // 物理删除时指向它的关系必须一起清掉，否则关系指向一条已不存在的记录
        boolean clearInbound = plan.physical() || Boolean.TRUE.equals(reqVO.getForceDelete());
        // 分类即实体：删实体 → 断 link → 删分类节点（与从分类侧删除语义对齐）
        CategoryEntityLinkDO boundLink = categoryEntityLinkService.getLinkByEntityIdAndEntityTypeCode(
                reqVO.getId(), reqVO.getEntityTypeCode());
        if (boundLink != null && boundLink.getCategoryId() != null) {
            deleteCategoryBoundEntity(existingEntity, reqVO, boundLink, plan.physical(), clearInbound);
            defaultOperationRules.afterDelete(reqVO.getEntityTypeCode(), reqVO.getId());
            return;
        }

        // 2) 先清理关系（含自身发出的 REF），再删本体，避免关系悬挂
        cleanupAssociationsOnEntityDelete(reqVO.getId(), reqVO.getEntityTypeCode(), clearInbound);
        deleteEntityRow(reqVO.getId(), reqVO.getEntityTypeCode(), plan.physical());

        // 3) 写后副作用：缓存失效 + 删除事件
        entityCacheEvictionService.evictEntityCaches(existingEntity.getModelId(), reqVO.getEntityTypeCode());
        entityCacheEvictionService.evictEntity(reqVO.getId());
        entityLifecycleEventPublisher.publishEntityDeletedEvent(existingEntity.getModelId(), reqVO.getId(), reqVO.getEntityTypeCode());
        defaultOperationRules.afterDelete(reqVO.getEntityTypeCode(), reqVO.getId());
    }

    /**
     * 删掉上级记录登记的一条下级记录：清掉它的全部关系，再按上级的删除方式删本体。
     * 下级记录随上级一起删，不再单独走下级目录的默认「删除」行，也不核对互相之间的引用字段。
     * 已经不在的下级记录跳过。
     */
    private void deleteChildRecord(String catalog, Long id, boolean physical) {
        EntityDO child = entityCoreService.get(id, catalog);
        if (child == null) {
            return;
        }
        cleanupAssociationsOnEntityDelete(id, catalog, true);
        deleteEntityRow(id, catalog, physical);
        entityCacheEvictionService.evictEntityCaches(child.getModelId(), catalog);
        entityCacheEvictionService.evictEntity(id);
        entityLifecycleEventPublisher.publishEntityDeletedEvent(child.getModelId(), id, catalog);
    }

    /** 物理删除时从库里删掉这一行，否则打删除标记。 */
    private void deleteEntityRow(Long id, String entityTypeCode, boolean physical) {
        if (physical) {
            entityCoreService.physicalDelete(id, entityTypeCode);
        } else {
            entityCoreService.delete(id, entityTypeCode);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteEntityWithAssociationCleanup(Long id, String entityTypeCode, boolean clearInboundRelations) {
        if (id == null || !StringUtils.hasText(entityTypeCode)) {
            return;
        }
        EntityDO existingEntity = entityCoreService.get(id, entityTypeCode.trim());
        if (existingEntity == null) {
            return;
        }
        entityInboundRefDeleteGuard.assertNotReferenced(entityTypeCode.trim(), id);
        alarmFacilityNotice.schedule(entityTypeCode, java.util.List.of(id));
        removeActionFromCheckItems(existingEntity, entityTypeCode);
        cleanupAssociationsOnEntityDelete(id, entityTypeCode.trim(), clearInboundRelations);
        entityCoreService.delete(id, entityTypeCode.trim());
        entityCacheEvictionService.evictEntityCaches(existingEntity.getModelId(), entityTypeCode.trim());
        entityCacheEvictionService.evictEntity(id);
        entityLifecycleEventPublisher.publishEntityDeletedEvent(
                existingEntity.getModelId(), id, entityTypeCode.trim());
    }

    /**
     * 删的是动作时，检查项检查方法里引用这一动作的步骤一并去掉。
     * 其它实体类型不改检查项。
     */
    private void removeActionFromCheckItems(EntityDO entity, String entityTypeCode) {
        if (entity == null || !StringUtils.hasText(entity.getCode())) {
            return;
        }
        String type = entityTypeCode == null ? "" : entityTypeCode.trim();
        if (!ActionFieldCodes.ENTITY_TYPE_CODE.equals(type)) {
            return;
        }
        checkItemDeletedActionRemover.remove(entity.getCode());
    }

    /**
     * 分类即实体：实体列删除 = 删实体 → 断 link → 删分类节点。
     * 简单分类若误有 link，直接报错。
     */
    private void deleteCategoryBoundEntity(EntityDO existingEntity, EntityDeleteReqVO reqVO,
                                         CategoryEntityLinkDO boundLink, boolean physical, boolean clearInbound) {
        CategoryDO category = categoryMapper.selectById(boundLink.getCategoryId());
        if (category == null) {
            throw new ServiceException(400, "分类即实体绑定的分类不存在，拒绝删除以免留下脏数据");
        }
        cleanupAssociationsOnEntityDelete(reqVO.getId(), reqVO.getEntityTypeCode(), clearInbound);
        deleteEntityRow(reqVO.getId(), reqVO.getEntityTypeCode(), physical);
        categoryEntityLinkService.unlinkCategoryEntity(boundLink.getCategoryId());
        categoryService.deleteCategoryNodeAfterEntityRemoved(
                boundLink.getCategoryId(), category.getCategoryTypeCode());

        entityCacheEvictionService.evictEntityCaches(existingEntity.getModelId(), reqVO.getEntityTypeCode());
        entityCacheEvictionService.evictEntity(reqVO.getId());
        entityLifecycleEventPublisher.publishEntityDeletedEvent(
                existingEntity.getModelId(), reqVO.getId(), reqVO.getEntityTypeCode());
    }

    /**
     * 实体删除前级联清理（关联清理带 storage 类型，避免跨表同 id 误删）：
     * <ol>
     *   <li>本实体发出的 REF 关系镜像（如分区所属设施）——必清，属实体删除内建步骤</li>
     *   <li>可选：其它实体指向本实体的入站关系镜像</li>
     *   <li>实体–分类挂靠、分类即实体 link、划分成员</li>
     * </ol>
     * 专用表行上的自身 REF 列随后续 {@code entityCoreService.delete} 整行删除，无需单独置空。
     */
    private void cleanupAssociationsOnEntityDelete(Long entityId, String entityTypeCode,
                                                   boolean clearInboundRelations) {
        // 自身发出的 REF（所属设施等）→ 关系镜像表按 source 删除
        entityRelationSyncService.syncRelationsOnDelete(entityId, entityTypeCode);
        if (clearInboundRelations) {
            // 只删指向这张表里这条记录的行，别的目录里同编号记录的入站关联不动
            entityRelationMapper.deleteByTargetEntity(entityId,
                    entityTableNameHandler.listCodesSharingPhysicalTable(entityTypeCode));
        }
        entityCategoryRelationService.deleteAllByEntityIdInBusiness(entityId, entityTypeCode);
        categoryEntityLinkService.unlinkEntityCategory(entityId, entityTypeCode);
        deleteScopeMembershipForStorageEntity(entityId, entityTypeCode);
    }

    /** 只清 base=storage 的 SCOPE 入口成员，避免跨表同 id。 */
    private void deleteScopeMembershipForStorageEntity(Long entityId, String storageEntityTypeCode) {
        if (entityId == null || !StringUtils.hasText(storageEntityTypeCode)) {
            return;
        }
        List<EntityTypeDO> scopeTypes = entityTypeMapper.selectList(
                new cn.cheers.x.framework.mybatis.core.query.LambdaQueryWrapperX<EntityTypeDO>()
                        .eq(EntityTypeDO::getEntryKind, EntityTypeDO.ENTRY_KIND_SCOPE)
                        .eq(EntityTypeDO::getBaseEntityTypeCode, storageEntityTypeCode.trim())
                        .eq(EntityTypeDO::getDeleted, false));
        if (scopeTypes == null || scopeTypes.isEmpty()) {
            return;
        }
        List<String> codes = scopeTypes.stream()
                .map(EntityTypeDO::getCode)
                .filter(StringUtils::hasText)
                .map(String::trim)
                .toList();
        entityTypeScopeMapper.deleteByEntityIdAndCodes(entityId, codes);
    }

    @Override
    public EntityFieldAvailabilityRespVO checkFieldUnique(
            String entityTypeCode,
            Long modelId,
            String fieldKey,
            String value,
            Long excludeId) {
        if (!org.springframework.util.StringUtils.hasText(entityTypeCode)
                || !org.springframework.util.StringUtils.hasText(fieldKey)
                || !org.springframework.util.StringUtils.hasText(value)) {
            return new EntityFieldAvailabilityRespVO(true, null);
        }
        String typeCode = entityTypeCode.trim();
        String key = fieldKey.trim();
        String trimmedValue = value.trim();
        if ("name".equals(key)) {
            // 名称允许重复。金桥和洛阳可以各有「运行班」或「1号泵」。
            // 编码仍按实体类型查重，见下方 code 分支。
            return new EntityFieldAvailabilityRespVO(true, null);
        }
        if ("code".equals(key)) {
            // 编码唯一：同实体类型物理表（租户表）内，不按型号收窄
            boolean exists = entityRepository.existsByExactCode(typeCode, trimmedValue, excludeId);
            if (exists) {
                return new EntityFieldAvailabilityRespVO(false, "编码已存在");
            }
            return new EntityFieldAvailabilityRespVO(true, null);
        }
        return new EntityFieldAvailabilityRespVO(true, null);
    }

    /** =======================单实体详情获取：按主键获取实体详情。 ====================== */
    /**
     *  单实体详情获取：按主键获取实体详情。
     *
     * @return 实体详情；不存在时返回 null
     */
    @Override
    public EntityRespVO get(Long id, String entityTypeCode) {
        return get(id, entityTypeCode, false, null);
    }

    @Override
    public EntityRespVO get(Long id, String entityTypeCode, boolean includeAssociations,
            List<AssociationCategoryViewReqVO> associationCategoryViews) {
        if (id == null) {
            return null;
        }
        List<EntityDO> loaded = entityCoreService.listByIdsWithDedicatedBaseFields(
                Collections.singletonList(id), entityTypeCode);
        if (loaded == null || loaded.isEmpty()) {
            return null;
        }
        EntityRespVO vo = EntityDoVoHelper.toRespVO(
                loaded.get(0), customFieldValidationService, entityDedicatedColumnService);
        // 详情读路径与列表一致：REF 只存 id，展示名在此补齐（不写库）
        entityRefDisplayEnrichService.enrich(Collections.singletonList(vo));
        if (vo != null) {
            // 模型关联不在自定义字段里。这里只为详情这一格补上型号编号，不写回设备。
            Map<String, List<Long>> linkedModels = entityModelRelationSync.readForModel(
                    vo.getEntityTypeCode(), vo.getModelId());
            if (!linkedModels.isEmpty()) {
                Map<String, Object> customFields = vo.getCustomFields();
                if (customFields == null) {
                    customFields = new LinkedHashMap<>();
                    vo.setCustomFields(customFields);
                }
                customFields.putAll(linkedModels);
            }
            // 点位详情没有说明列。按点编号读字段库里已写的说明，只放在这次详情上。
            attachCollectionPointNote(vo);
        }
        if (vo != null && ActionFieldCodes.ENTITY_TYPE_CODE.equalsIgnoreCase(entityTypeCode)) {
            // 动作详情查询：子动作已删除的不出现在这次结果里，不改已保存的父动作。
            actionDeletedChildQueryFilter.omitFromBaseFields(
                    vo.getBaseFields(), actionDeletedChildQueryFilter.deletedCodes());
        }
        if (includeAssociations) {
            fillAssociations(vo, id, associationCategoryViews);
        }
        return vo;
    }

    /**
     * 点位详情展示字段库说明。
     * 说明跟点编号指向的字段走，不在点位上另存一份。
     */
    private void attachCollectionPointNote(EntityRespVO vo) {
        String code = firstText(vo.getBaseFields(), "point_field_code");
        if (!StringUtils.hasText(code)) {
            code = firstText(vo.getCustomFields(), "point_field_code");
        }
        if (!StringUtils.hasText(code)) {
            return;
        }
        FieldDO field = fieldMapper.selectByCode(code.trim());
        if (field == null || !StringUtils.hasText(field.getDescription())) {
            return;
        }
        String note = field.getDescription().trim();
        vo.setCollectionPointNote(note);
        // 放进这次详情的扩展袋，介绍区按「说明」这一行显示。不写回点位。
        Map<String, Object> customFields = vo.getCustomFields() == null
                ? new LinkedHashMap<>()
                : new LinkedHashMap<>(vo.getCustomFields());
        customFields.put("collectionPointNote", note);
        vo.setCustomFields(customFields);
    }

    private static String firstText(Map<String, Object> values, String key) {
        if (values == null || values.get(key) == null) {
            return null;
        }
        String text = String.valueOf(values.get(key)).trim();
        return text.isEmpty() ? null : text;
    }

    /**
     * 填充 {@link EntityRespVO#setAssociations}：每个引用字段一块，views 的 key 为 categoryTypeCode 或 default。
     *
     * <p>对端来源：本记录的单值专用列引用取基础字段里的值（不再有关联行）；
     * 多选、扩展字段引用和指向本记录的引用取实体关联表。</p>
     */
    private void fillAssociations(EntityRespVO vo, Long entityId, List<AssociationCategoryViewReqVO> associationCategoryViews) {
        Map<String, List<PeerEdge>> byField = new LinkedHashMap<>();
        for (RefColumnRoute route : entityRefColumnRouteQueryService.listRoutes(vo.getEntityTypeCode())) {
            Long targetId = vo.getBaseFields() == null ? null
                    : EntityDedicatedColumnService.extractRefId(vo.getBaseFields().get(route.fieldCode()));
            if (targetId != null) {
                byField.computeIfAbsent(route.fieldCode(), k -> new ArrayList<>())
                        .add(new PeerEdge(targetId, route.targetTypeCode()));
            }
        }
        List<EntityRelationDO> relations = entityRelationMapper.selectByEntityId(entityId);
        Map<String, List<EntityRelationDO>> relationsByField = (relations == null ? List.<EntityRelationDO>of() : relations)
                .stream()
                .filter(r -> r.getFieldCode() != null && !r.getFieldCode().isBlank())
                .collect(Collectors.groupingBy(EntityRelationDO::getFieldCode, LinkedHashMap::new, Collectors.toList()));
        relationsByField.forEach((code, rels) ->
                byField.computeIfAbsent(code, k -> new ArrayList<>()).addAll(listPeerEdges(entityId, rels)));
        if (byField.isEmpty()) {
            return;
        }
        vo.setAssociations(buildAssociationsVoList(vo, byField, associationCategoryViews));
    }

    private List<AssociationsVO> buildAssociationsVoList(EntityRespVO vo,
            Map<String, List<PeerEdge>> byField,
            List<AssociationCategoryViewReqVO> associationCategoryViews) {
        Map<String, List<PeerEdge>> pending = new LinkedHashMap<>(byField);
        List<AssociationsVO> ordered = new ArrayList<>();
        Long modelId = vo.getModelId();
        if (modelId != null) {
            List<ModelFieldAssignmentDO> assignments = modelFieldAssignmentMapper.selectByModelId(modelId);
            for (ModelFieldAssignmentDO assignment : assignments) {
                if (assignment.getFieldId() == null) {
                    continue;
                }
                FieldDO field = fieldMapper.selectById(assignment.getFieldId());
                if (field == null || !FieldTypeEnum.isEntityRef(field.getType())) {
                    continue;
                }
                String code = field.getCode();
                List<PeerEdge> peers = pending.remove(code);
                if (peers == null) {
                    continue;
                }
                ordered.add(buildAssociationsBlock(field, code, peers, associationCategoryViews));
            }
        }
        List<String> restKeys = new ArrayList<>(pending.keySet());
        Collections.sort(restKeys);
        for (String code : restKeys) {
            FieldDO field = fieldMapper.selectByCode(code);
            ordered.add(buildAssociationsBlock(field, code, pending.get(code), associationCategoryViews));
        }
        return ordered;
    }

    private AssociationsVO buildAssociationsBlock(FieldDO fieldOrNull, String fieldCode, List<PeerEdge> fieldPeers,
            List<AssociationCategoryViewReqVO> associationCategoryViews) {
        AssociationsVO block = new AssociationsVO();
        block.setFieldCode(fieldCode);
        if (fieldOrNull != null) {
            block.setFieldName(fieldOrNull.getName());
            block.setFieldType(fieldOrNull.getType());
        }
        List<PeerEdge> peers = dedupePeers(fieldPeers);
        Map<String, List<AssociationEntityRowVO>> views = new LinkedHashMap<>();
        List<AssociationCategoryViewReqVO> reqsForField = associationCategoryViews == null ? List.of()
                : associationCategoryViews.stream().filter(v -> fieldCode.equals(v.getFieldCode())).toList();
        if (reqsForField.isEmpty()) {
            views.put("default", buildAssociationRows(peers, null));
        } else {
            for (AssociationCategoryViewReqVO req : reqsForField) {
                if (req.getCategoryTypeCode() == null || req.getCategoryTypeCode().isBlank()) {
                    continue;
                }
                views.put(req.getCategoryTypeCode(), buildAssociationRows(peers, req.getCategoryTypeCode()));
            }
            if (views.isEmpty()) {
                views.put("default", buildAssociationRows(peers, null));
            }
        }
        block.setViews(views);
        return block;
    }

    private static List<PeerEdge> listPeerEdges(Long entityId, List<EntityRelationDO> rels) {
        List<PeerEdge> out = new ArrayList<>();
        for (EntityRelationDO r : rels) {
            boolean asSource = entityId.equals(r.getSourceEntityId());
            Long peerId = asSource ? r.getTargetEntityId() : r.getSourceEntityId();
            if (peerId != null) {
                out.add(new PeerEdge(peerId, asSource ? r.getTargetEntityTypeCode() : r.getSourceEntityTypeCode()));
            }
        }
        return out;
    }

    private static List<PeerEdge> dedupePeers(List<PeerEdge> peers) {
        Set<String> seen = new HashSet<>();
        List<PeerEdge> out = new ArrayList<>();
        for (PeerEdge p : peers) {
            if (seen.add(p.peerId + ":" + (p.peerBtc == null ? "" : p.peerBtc))) {
                out.add(p);
            }
        }
        return out;
    }

    private List<AssociationEntityRowVO> buildAssociationRows(List<PeerEdge> peers, String categoryTypeCodeOrNull) {
        List<AssociationEntityRowVO> rows = new ArrayList<>();
        for (PeerEdge p : peers) {
            rows.add(toAssociationRow(p, categoryTypeCodeOrNull));
        }
        return rows;
    }

    private AssociationEntityRowVO toAssociationRow(PeerEdge p, String categoryTypeCodeOrNull) {
        AssociationEntityRowVO row = new AssociationEntityRowVO();
        row.setEntityId(p.peerId);
        row.setEntityTypeCode(p.peerBtc);
        if (p.peerBtc != null && !p.peerBtc.isBlank()) {
            EntityRespVO peerVo = get(p.peerId, p.peerBtc);
            if (peerVo != null) {
                row.setName(peerVo.getName());
            }
        }
        if (categoryTypeCodeOrNull != null && !categoryTypeCodeOrNull.isBlank()) {
            resolveCategoryForPeer(p.peerId, p.peerBtc, categoryTypeCodeOrNull, row);
        }
        return row;
    }

    private void resolveCategoryForPeer(Long peerEntityId, String peerEntityTypeCode, String categoryTypeCode,
            AssociationEntityRowVO row) {
        if (peerEntityId == null || peerEntityTypeCode == null || peerEntityTypeCode.isBlank()
                || categoryTypeCode == null || categoryTypeCode.isBlank()) {
            return;
        }
        List<Long> catIds = entityCategoryRelationService.listCategoryIdsByEntityId(peerEntityId, peerEntityTypeCode);
        if (catIds == null || catIds.isEmpty()) {
            return;
        }
        for (Long cid : catIds) {
            CategoryDO c = categoryMapper.selectById(cid);
            if (c != null && categoryTypeCode.equals(c.getCategoryTypeCode())) {
                row.setCategoryId(cid);
                row.setCategoryName(c.getName());
                return;
            }
        }
    }

    /** 关联块里的一个对端记录：编号 + 所属目录。 */
    private record PeerEdge(Long peerId, String peerBtc) {
    }

    /**
     * 移动实体到新的父节点。（更新parentId 和 TreePath ，递归更新子实体）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void moveEntity(Long entityId, String entityTypeCode, Long newParentId) {
        entityCoreService.moveEntity(entityId, entityTypeCode, newParentId);
        advancedCategoryEntityHierarchyService.syncCategoryAfterEntityMove(entityId, entityTypeCode, newParentId);
    }

    /**
     * 批量/关联操作决策树（对外入口）
     *
     * <p>1) 批量改实体字段：{@link #batchUpdate(EntityBatchUpdateReqVO)}</p>
     * <p>2) 批量删实体：{@link #batchDelete(EntityBatchDeleteReqVO)}</p>
     * <p>3) 批量迁移到目标分类（拖拽常见）：{@link #batchRelocateCategory(EntityBatchMoveReqVO)}
     *    （仅改实体-分类关系，不改 parentId/treePath）</p>
     * <p>4) 先看影响范围再执行：{@link #getBatchOperationPreview(String, List)}</p>
     *
     * <p>说明：追加关联、取消关联、单实体全量替换、批量导入覆盖、分类合并迁移等场景，
     * 均应由 Service 层统一编排后调用关系服务原子方法，Controller 不直接调用关系服务。</p>
     */
    /**
     * 批量更新实体状态。
     */

    /**
     * 批量创建实体（逐条复用单条 create 流程）。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<Long> batchCreate(EntityBatchCreateReqVO reqVO) {
        if (reqVO == null || reqVO.getItems() == null || reqVO.getItems().isEmpty() || reqVO.getBase() == null) {
            return new ArrayList<>();
        }

        EntityCreateReqVO base = reqVO.getBase();
        EntityBatchCreateReqVO.Scope scope = reqVO.getScope();
        EntityBatchCreateReqVO.NamingRule namingRule = reqVO.getNamingRule();

        String separator = namingRule != null && namingRule.getSeparator() != null ? namingRule.getSeparator() : "-";
        int startNo = namingRule != null && namingRule.getStartNo() != null ? namingRule.getStartNo() : 1;
        int step = namingRule != null && namingRule.getStep() != null ? namingRule.getStep() : 1;
        int padLength = namingRule != null && namingRule.getPadLength() != null ? namingRule.getPadLength() : 0;
        boolean sequenceEnabled = namingRule != null && Boolean.TRUE.equals(namingRule.getSequenceEnabled());

        List<Long> ids = new ArrayList<>(reqVO.getItems().size());

        for (int i = 0; i < reqVO.getItems().size(); i++) {
            EntityBatchCreateReqVO.Item item = reqVO.getItems().get(i);
            String name = item.getName();
            if (name == null || name.isBlank()) {
                name = EntityFieldMapsSupport.asStringFromMap(base.getBaseFields(), "name");
                if (sequenceEnabled && name != null && !name.isBlank()) {
                    int currentNo = startNo + i * step;
                    String seq = padLength > 0
                            ? String.format("%0" + padLength + "d", currentNo)
                            : String.valueOf(currentNo);
                    name = name + separator + seq;
                }
            }

            Long parentId = item.getParentId() != null
                    ? item.getParentId()
                    : (scope != null ? scope.getParentEntityId()
                            : EntityFieldMapsSupport.asLongFromMap(base.getBaseFields(), "parentId"));
            Integer status = item.getStatus() != null
                    ? item.getStatus()
                    : EntityFieldMapsSupport.asIntegerFromMap(base.getBaseFields(), "status");

            Map<String, Object> baseOverlay = EntityWriteReqMaps.mergeBase(base.getBaseFields(), item.getBaseFields());
            EntityCreateReqVO createReq = EntityWriteReqMaps.createReq(
                    EntityFieldMapsSupport.getRequiredEntityTypeCode(base.getBaseFields()),
                    EntityFieldMapsSupport.getRequiredModelId(base.getBaseFields()),
                    name,
                    status,
                    parentId,
                    baseOverlay,
                    item.getCustomFields() != null ? item.getCustomFields() : base.getCustomFields());

            Long id = create(createReq);
            ids.add(id);

            if (scope != null && scope.getCategoryId() != null) {
                entityCategoryRelationService.associate(
                        id,
                        scope.getCategoryId(),
                        EntityFieldMapsSupport.getRequiredEntityTypeCode(base.getBaseFields()));
            }

            // TODO 后续完善：补充批量创建+分类关联失败时的审计与补偿策略。
        }
        return ids;
    }

    /**
     * 批量更新实体（逐条构造更新请求并复用 update 流程）。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public EntityBatchOperationRespVO batchUpdate(EntityBatchUpdateReqVO reqVO) {
        long startTime = System.currentTimeMillis();
        List<EntityBatchOperationRespVO.FailItem> failItems = new ArrayList<>();
        int successCount = 0;

        if (reqVO == null || reqVO.getIds() == null || reqVO.getIds().isEmpty()) {
            return EntityBatchOperationRespVO.builder()
                    .operationType("BATCH_UPDATE")
                    .totalCount(0)
                    .successCount(0)
                    .failCount(0)
                    .async(false)
                    .executionTime(System.currentTimeMillis() - startTime)
                    .build();
        }

        for (Long id : reqVO.getIds()) {
            try {
                EntityUpdateReqVO updateReq = EntityWriteReqMaps.updateReq(
                        id,
                        reqVO.getEntityTypeCode(),
                        reqVO.getModelId(),
                        reqVO.getName(),
                        reqVO.getStatus(),
                        reqVO.getParentId(),
                        null,
                        reqVO.getCustomFields());
                update(updateReq);
                successCount++;
            } catch (Exception e) {
                failItems.add(EntityBatchOperationRespVO.FailItem.builder()
                        .entityId(id)
                        .reason(e.getMessage())
                        .errorCode(500)
                        .build());
            }
        }

        return EntityBatchOperationRespVO.builder()
                .operationType("BATCH_UPDATE")
                .totalCount(reqVO.getIds().size())
                .successCount(successCount)
                .failCount(failItems.size())
                .async(Boolean.TRUE.equals(reqVO.getAsync()))
                .failItems(failItems)
                .executionTime(System.currentTimeMillis() - startTime)
                .build();
    }

    @Transactional(rollbackFor = Exception.class)
    public EntityBatchOperationRespVO batchUpdateStatus(String entityTypeCode, List<Long> ids, Integer status) {
        List<EntityBatchOperationRespVO.FailItem> failItems = new ArrayList<>();
        if (ids == null || ids.isEmpty()) {
            return EntityBatchOperationRespVO.builder()
                    .operationType("UPDATE_STATUS").totalCount(0).successCount(0).failCount(0)
                    .async(false).failItems(failItems).build();
        }

        List<EntityDO> existings = entityCoreService.listByIds(ids, entityTypeCode);
        Map<Long, EntityDO> existingMap = existings.stream()
                .filter(e -> e.getId() != null)
                .collect(Collectors.toMap(EntityDO::getId, e -> e, (a, b) -> a));

        List<EntityDO> toUpdate = new ArrayList<>();
        for (Long id : ids) {
            EntityDO existing = existingMap.get(id);
            if (existing == null) {
                failItems.add(EntityBatchOperationRespVO.FailItem.builder()
                        .entityId(id).reason(ENTITY_NOT_EXISTS).errorCode(404).build());
                continue;
            }
            existing.setStatus(status);
            toUpdate.add(existing);
        }

        entityCoreService.updateBatch(toUpdate);

        int successCount = toUpdate.size();
        return EntityBatchOperationRespVO.builder()
                .operationType("UPDATE_STATUS").totalCount(ids.size()).successCount(successCount).failCount(failItems.size())
                .async(false).failItems(failItems).build();
    }

    /**
     * 批量删除编排入口。
     *
     * <p>逐条调用单删流程（delete），汇总成功/失败明细，保证错误可追踪。</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public EntityBatchOperationRespVO batchDelete(EntityBatchDeleteReqVO reqVO) {
        long startTime = System.currentTimeMillis();
        List<EntityBatchOperationRespVO.FailItem> failItems = new ArrayList<>();
        int successCount = 0;

        String entityTypeCode = reqVO.getEntityTypeCode();
        List<Long> ids = reqVO.getIds();
        Boolean forceDelete = reqVO.getForceDelete();

        for (Long id : ids) {
            try {
                EntityDO existing = entityCoreService.get(id, entityTypeCode);
                if (existing == null) {
                    failItems.add(EntityBatchOperationRespVO.FailItem.builder()
                            .entityId(id).reason(ENTITY_NOT_EXISTS).errorCode(404).build());
                    continue;
                }

                dataScopeQueryService.assertWritable(dataScopeQueryService.scopeCatalogOf(reqVO.getRegistryCode(), entityTypeCode),
                        DataScopeQueryService.DELETE, id, null, null);
                String inboundRefs = entityInboundRefDeleteGuard.describeInboundRefs(entityTypeCode, id);
                if (!inboundRefs.isEmpty()) {
                    failItems.add(EntityBatchOperationRespVO.FailItem.builder()
                            .entityId(id).entityName(existing.getName())
                            .reason(EntityInboundRefDeleteGuard.rejectMessage(inboundRefs))
                            .errorCode(400).build());
                    continue;
                }
                if (Boolean.FALSE.equals(forceDelete)
                        && entityCoreService.existsByParentId(id, entityTypeCode)) {
                    failItems.add(EntityBatchOperationRespVO.FailItem.builder()
                            .entityId(id).entityName(existing.getName()).reason("存在子实体，无法删除")
                            .errorCode(400).build());
                    continue;
                }

                cleanupAssociationsOnEntityDelete(id, entityTypeCode, Boolean.TRUE.equals(forceDelete));
                entityCoreService.delete(id, entityTypeCode);
                successCount++;
            } catch (Exception e) {
                failItems.add(EntityBatchOperationRespVO.FailItem.builder()
                        .entityId(id).reason(e.getMessage()).errorCode(500).build());
            }
        }

        return EntityBatchOperationRespVO.builder()
                .operationType("DELETE").totalCount(ids.size()).successCount(successCount).failCount(failItems.size())
                .async(false).failItems(failItems).executionTime(System.currentTimeMillis() - startTime).build();
    }

    /**
     * 批量调整实体分类关联（目标分类）编排入口。
     * <p>说明：当前仅调整实体-分类关系，不做实体树 parentId/treePath 变更。</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public EntityBatchOperationRespVO batchRelocateCategory(EntityBatchMoveReqVO reqVO) {
        long startTime = System.currentTimeMillis();
        List<EntityBatchOperationRespVO.FailItem> failItems = new ArrayList<>();
        int successCount = 0;

        String entityTypeCode = reqVO.getEntityTypeCode();
        List<Long> ids = reqVO.getIds();
        Long targetCategoryId = reqVO.getTargetCategoryId();
        boolean replaceExisting = Boolean.TRUE.equals(reqVO.getReplaceExisting());

        for (Long id : ids) {
            try {
                if (replaceExisting) {
                    entityCategoryRelationService.updateAssociation(id, List.of(targetCategoryId), entityTypeCode);
                } else {
                    entityCategoryRelationService.associate(id, targetCategoryId, entityTypeCode);
                }
                successCount++;
            } catch (Exception e) {
                failItems.add(EntityBatchOperationRespVO.FailItem.builder()
                        .entityId(id).reason(e.getMessage()).errorCode(500).build());
            }
        }

        return EntityBatchOperationRespVO.builder()
                .operationType("RELOCATE_CATEGORY").totalCount(ids.size()).successCount(successCount).failCount(failItems.size())
                .async(Boolean.TRUE.equals(reqVO.getAsync())).failItems(failItems).executionTime(System.currentTimeMillis() - startTime).build();
    }

    /**
     * 批量追加实体到目标分类（保留实体原有关联）。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public BatchEntityCategoryAssociationRespVO batchAppendCategory(EntityBatchCategoryRelationReqVO reqVO) {
        return entityCategoryRelationService.batchAssociateEntitiesToCategory(
                reqVO.getEntityIds(), reqVO.getCategoryId(), reqVO.getEntityTypeCode(),
                reqVO.getEntityAssociationMode());
    }

    /**
     * 批量取消实体与目标分类的关联（不影响实体其它分类关联）。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public BatchEntityCategoryAssociationRespVO batchRemoveCategory(EntityBatchCategoryRelationReqVO reqVO) {
        return entityCategoryRelationService.batchDisassociateEntitiesFromCategory(
                reqVO.getEntityIds(), reqVO.getCategoryId(), reqVO.getEntityTypeCode());
    }

    /**
     * 批量覆盖实体分类集合（用于导入覆盖等场景）。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public BatchEntityCategoryAssociationRespVO batchReplaceCategories(EntityBatchReplaceCategoriesReqVO reqVO) {
        return entityCategoryRelationService.batchUpdateAssociation(
                reqVO.getEntityIds(), reqVO.getCategoryIds(), reqVO.getEntityTypeCode());
    }

    @Override
    public EntityBatchOperationRespVO getBatchOperationPreview(String entityTypeCode, List<Long> ids) {
        List<EntityBatchOperationRespVO.FailItem> previewItems = new ArrayList<>();
        int validCount = 0;

        List<EntityDO> loaded = entityCoreService.listByIdsWithDedicatedBaseFields(ids, entityTypeCode);
        Map<Long, EntityRespVO> byId = new HashMap<>();
        for (EntityRespVO vo : EntityDoVoHelper.toRespVOList(
                loaded, customFieldValidationService, entityDedicatedColumnService)) {
            if (vo != null && vo.getId() != null) {
                byId.put(vo.getId(), vo);
            }
        }

        for (Long id : ids) {
            EntityRespVO entity = byId.get(id);

            if (entity == null) {
                previewItems.add(EntityBatchOperationRespVO.FailItem.builder()
                        .entityId(id).reason(ENTITY_NOT_EXISTS).errorCode(404).build());
            } else {
                // 被引用的记录删不掉（强制删除也不行），预览里直接标成不可删
                String inboundRefs = entityInboundRefDeleteGuard.describeInboundRefs(entityTypeCode, id);
                if (!inboundRefs.isEmpty()) {
                    previewItems.add(EntityBatchOperationRespVO.FailItem.builder()
                            .entityId(id).entityName(entity.getName())
                            .reason(EntityInboundRefDeleteGuard.rejectMessage(inboundRefs))
                            .errorCode(400).build());
                    continue;
                }
                validCount++;
            }
        }

        return EntityBatchOperationRespVO.builder()
                .operationType("PREVIEW").totalCount(ids.size()).successCount(validCount).failCount(ids.size() - validCount)
                .async(false).failItems(previewItems).build();
    }

    /**
     * 获取实体从根到当前节点的路径。
     * 前提是实体有数型结构的情况下使用 （todo:这个待分析是否要优化）
     */

    @Override
    public List<String> getEntityPath(Long entityId, String entityTypeCode) {
        return entityCoreService.getEntityPath(entityId, entityTypeCode);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveEntitySort(EntitySortSaveReqVO reqVO) {
        if (reqVO == null || reqVO.getItems() == null || reqVO.getItems().isEmpty()) {
            throw new ServiceException(400, "实体排序列表不能为空");
        }
        String entityTypeCode = reqVO.getEntityTypeCode() == null ? "" : reqVO.getEntityTypeCode().trim();
        if (!StringUtils.hasText(entityTypeCode)) {
            throw new ServiceException(400, "业务类型编码不能为空");
        }

        List<EntitySortSaveReqVO.Item> orderedItems = reqVO.getItems().stream()
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(EntitySortSaveReqVO.Item::getIndex))
                .toList();

        List<Long> orderedEntityIds = orderedItems.stream()
                .map(EntitySortSaveReqVO.Item::getEntityId)
                .filter(Objects::nonNull)
                .toList();
        if (orderedEntityIds.isEmpty()) {
            throw new ServiceException(400, "实体排序列表不能为空");
        }

        if (reqVO.getCategoryId() != null) {
            for (Long entityId : orderedEntityIds) {
                EntityDO existing = entityCoreService.get(entityId, entityTypeCode);
                if (existing == null) {
                    throw new ServiceException(404, "实体不存在: " + entityId);
                }
                if (!entityTypeCode.equals(existing.getEntityTypeCode())) {
                    throw new ServiceException(400, "实体不属于指定业务类型: " + entityId);
                }
            }
            entityCategoryRelationService.reindexEntitySortInCategory(
                    reqVO.getCategoryId(), entityTypeCode, orderedEntityIds);
            return;
        }

        List<EntityDO> toUpdate = new ArrayList<>(orderedItems.size());
        int idx = 0;
        for (EntitySortSaveReqVO.Item item : orderedItems) {
            EntityDO existing = entityCoreService.get(item.getEntityId(), entityTypeCode);
            if (existing == null) {
                throw new ServiceException(404, "实体不存在: " + item.getEntityId());
            }
            if (!entityTypeCode.equals(existing.getEntityTypeCode())) {
                throw new ServiceException(400, "实体不属于指定业务类型: " + item.getEntityId());
            }
            EntityDO update = new EntityDO();
            update.setId(item.getEntityId());
            update.setEntityTypeCode(entityTypeCode);
            update.setSort(SparseSortUtils.reindexSortByPosition(idx++));
            toUpdate.add(update);
        }
        entityCoreService.updateBatch(toUpdate);
    }

    /**
     * 将库约束异常转成可读业务错误（仍优先靠提交前校验拦住；此处兜底未覆盖的约束）。
     */
    private ServiceException translateDataIntegrityError(
            org.springframework.dao.DataIntegrityViolationException ex, String entityTypeCode) {
        Throwable root = ex.getMostSpecificCause() != null ? ex.getMostSpecificCause() : ex;
        String raw = root.getMessage() == null ? "" : root.getMessage();
        String lower = raw.toLowerCase(Locale.ROOT);
        if (lower.contains("violates not-null constraint") || lower.contains("not-null")) {
            String column = extractQuotedToken(raw, "column \"");
            if (column == null) {
                column = extractQuotedToken(raw, "列\"");
            }
            String label = resolvePhysicalColumnLabel(entityTypeCode, column);
            if (label != null) {
                return new ServiceException(400, "必填字段未填写：" + label);
            }
            if (column != null) {
                return new ServiceException(400, "必填字段未填写：" + column);
            }
            return new ServiceException(400, "存在必填字段未填写");
        }
        if (lower.contains("duplicate key") || lower.contains("unique constraint") || lower.contains("唯一")) {
            String column = extractQuotedToken(raw, "Key (");
            if (column != null) {
                return new ServiceException(400, "字段值已存在，请更换：" + column);
            }
            return new ServiceException(400, "字段值与已有数据冲突，请检查编码等唯一字段");
        }
        if (lower.contains("foreign key") || lower.contains("violates foreign key")) {
            return new ServiceException(400, "关联目标不存在或不可用，请检查引用字段");
        }
        log.error("[translateDataIntegrityError] 未识别的数据完整性异常 entityTypeCode={}", entityTypeCode, ex);
        return new ServiceException(500, "数据保存失败，请检查必填项与唯一约束后重试");
    }

    private String resolvePhysicalColumnLabel(String entityTypeCode, String column) {
        if (!StringUtils.hasText(entityTypeCode) || !StringUtils.hasText(column)) {
            return null;
        }
        String code = column.trim();
        EntityTypeBaseFieldDO field = entityTypeBaseFieldMapper.selectByEntityTypeCodeAndFieldCode(
                entityTypeCode.trim(), code);
        if (field == null || !StringUtils.hasText(field.getFieldName())) {
            return null;
        }
        return field.getFieldName().trim();
    }

    private static String extractQuotedToken(String raw, String marker) {
        if (raw == null || marker == null) {
            return null;
        }
        int start = raw.indexOf(marker);
        if (start < 0) {
            return null;
        }
        start += marker.length();
        int end = raw.indexOf('"', start);
        if (end < 0) {
            end = raw.indexOf(')', start);
        }
        if (end <= start) {
            return null;
        }
        return raw.substring(start, end).trim();
    }
}
