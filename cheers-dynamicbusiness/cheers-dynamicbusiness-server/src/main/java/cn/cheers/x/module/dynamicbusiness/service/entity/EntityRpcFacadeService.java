package cn.cheers.x.module.dynamicbusiness.service.entity;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.framework.common.pojo.PageResult;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityCategoryMembershipDTO;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityFieldPageReqDTO;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityModelDTO;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityPageReqDTO;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityRespDTO;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityWriteReqDTO;
import cn.cheers.x.module.dynamicbusiness.controller.admin.category.vo.CategoryTreeRespVO;
import cn.cheers.x.module.dynamicbusiness.controller.admin.entity.vo.EntityCreateReqVO;
import cn.cheers.x.module.dynamicbusiness.controller.admin.entity.vo.EntityDeleteReqVO;
import cn.cheers.x.module.dynamicbusiness.controller.admin.entity.vo.EntityRespVO;
import cn.cheers.x.module.dynamicbusiness.controller.admin.entity.vo.EntitySceneQueryRespVO;
import cn.cheers.x.module.dynamicbusiness.controller.admin.entity.vo.FieldFilterReqVO;
import cn.cheers.x.module.dynamicbusiness.controller.admin.entity.vo.EntityUpdateReqVO;
import cn.cheers.x.module.dynamicbusiness.convert.entity.EntityDoVoHelper;
import cn.cheers.x.module.dynamicbusiness.convert.entity.EntityDtoConvert;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.entity.EntityDO;
import cn.cheers.x.module.dynamicbusiness.dal.repository.entity.PhysicalColumnFilter;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.model.ModelDO;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.model.ModelFieldAssignmentDO;
import cn.cheers.x.module.dynamicbusiness.dal.mysql.model.ModelFieldAssignmentMapper;
import cn.cheers.x.module.dynamicbusiness.dal.mysql.model.ModelMapper;
import cn.cheers.x.module.dynamicbusiness.service.category.CategoryService;
import cn.cheers.x.module.dynamicbusiness.service.entity.EntityDedicatedColumnService;
import cn.cheers.x.module.dynamicbusiness.enums.entity.EntityQueryScene;
import cn.cheers.x.module.dynamicbusiness.service.entity.core.EntityCoreService;
import cn.cheers.x.module.dynamicbusiness.service.entity.relation.EntityCategoryRelationService;
import cn.cheers.x.module.dynamicbusiness.service.field.CustomFieldValidationService;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 通用实体读 RPC 门面：委托 {@link EntityService} / {@link EntityCoreService}，投影为 {@link EntityRespDTO}。
 */
@Service
public class EntityRpcFacadeService {

    /** 分类树只读启用的节点。 */
    private static final Integer ENABLED_CATEGORY = 1;

    @Resource
    private EntityService entityService;
    @Resource
    private EntityCoreService entityCoreService;
    @Resource
    private CustomFieldValidationService customFieldValidationService;
    @Resource
    private ModelMapper modelMapper;
    @Resource
    private ModelFieldAssignmentMapper modelFieldAssignmentMapper;
    @Resource
    private EntityDedicatedColumnService entityDedicatedColumnService;
    @Resource
    private EntityCategoryRelationService entityCategoryRelationService;
    @Resource
    private CategoryService categoryService;

    public EntityRespDTO get(Long id, String entityTypeCode) {
        EntityRespVO vo = entityService.get(id, entityTypeCode);
        return EntityDtoConvert.toDto(vo);
    }

    public List<EntityRespDTO> listByIds(List<Long> ids, String entityTypeCode) {
        if (CollUtil.isEmpty(ids)) {
            return Collections.emptyList();
        }
        List<EntityDO> entities =
                entityCoreService.listByIdsWithDedicatedBaseFields(ids, entityTypeCode);
        List<EntityRespVO> vos = EntityDoVoHelper.toRespVOList(
                entities, customFieldValidationService, entityDedicatedColumnService);
        return EntityDtoConvert.toDtoList(vos);
    }

    public boolean exists(Long id, String entityTypeCode) {
        return entityCoreService.existsById(id, entityTypeCode);
    }

    /**
     * 列表带回类型基础字段。协议指令的方向和协议版本写在专用列上，不在扩展字段里。
     */
    public List<EntityRespDTO> list(String entityTypeCode, Long modelId) {
        List<EntityDO> entities = entityCoreService.listEntities(entityTypeCode, modelId, null);
        if (entities == null || entities.isEmpty()) {
            return List.of();
        }
        List<Long> ids = new ArrayList<>();
        for (EntityDO entity : entities) {
            if (entity != null && entity.getId() != null) {
                ids.add(entity.getId());
            }
        }
        List<EntityDO> loaded = entityCoreService.listByIdsWithDedicatedBaseFields(ids, entityTypeCode);
        List<EntityRespVO> vos = EntityDoVoHelper.toRespVOList(
                loaded, customFieldValidationService, entityDedicatedColumnService);
        return EntityDtoConvert.toDtoList(vos);
    }

    /**
     * 数据库先完成过滤和分页，再一次加载本页基础字段。
     * 基础字段编码必须能由当前底座元数据解析为安全物理列。
     */
    public PageResult<EntityRespDTO> page(EntityPageReqDTO req) {
        if (req == null || StrUtil.isBlank(req.getEntityTypeCode())) {
            throw new ServiceException(400, "底座类型编码不能为空");
        }
        String entityTypeCode = req.getEntityTypeCode().trim();
        List<PhysicalColumnFilter> filters = new ArrayList<>();
        Map<String, Object> baseFieldEquals = req.getBaseFieldEquals() == null
                ? Map.of()
                : req.getBaseFieldEquals();
        for (Map.Entry<String, Object> entry : baseFieldEquals.entrySet()) {
            String fieldCode = StrUtil.trim(entry.getKey());
            String column = entityDedicatedColumnService.resolvePhysicalColumn(entityTypeCode, fieldCode);
            if (column == null) {
                throw new ServiceException(400, "基础字段不能用于数据库筛选：" + fieldCode);
            }
            filters.add(new PhysicalColumnFilter(column, "EQ", entry.getValue()));
        }
        PageResult<EntityDO> page = entityCoreService.pageEntities(
                entityTypeCode, req.getModelId(), req.getStatus(), req.getKeyword(),
                req.getPageNo(), req.getPageSize(), filters);
        List<Long> ids = page.getList().stream()
                .map(EntityDO::getId)
                .filter(java.util.Objects::nonNull)
                .toList();
        List<EntityDO> loaded = entityCoreService.listByIdsWithDedicatedBaseFields(ids, entityTypeCode);
        List<EntityRespVO> vos = EntityDoVoHelper.toRespVOList(
                loaded, customFieldValidationService, entityDedicatedColumnService);
        return new PageResult<>(EntityDtoConvert.toDtoList(vos), page.getTotal());
    }

    /**
     * 按业务编码读这一条的完整档案（含参数清单、步骤图）。
     * 编码只定位这一行，返回和按编号打开详情同一套装配。
     * 不扫该类型的列表。列表行没有这些固定列。
     */
    /**
     * 按字段等值分页：走数据页列表同一条查数（完整详情、按登录人数据范围收窄），再投影成 DTO。
     * 字段等值条件两袋都能用，由列表查数按字段定义决定落在哪一列。
     */
    public PageResult<EntityRespDTO> pageByFields(EntityFieldPageReqDTO req) {
        if (req == null || StrUtil.isBlank(req.getEntityTypeCode())) {
            throw new ServiceException(400, "底座类型编码不能为空");
        }
        String entityTypeCode = req.getEntityTypeCode().trim();
        List<FieldFilterReqVO> filters = new ArrayList<>();
        Map<String, Object> equals = req.getFieldEquals() == null ? Map.of() : req.getFieldEquals();
        for (Map.Entry<String, Object> entry : equals.entrySet()) {
            if (StrUtil.isBlank(entry.getKey())) {
                throw new ServiceException(400, "筛选字段编码不能为空");
            }
            FieldFilterReqVO filter = new FieldFilterReqVO();
            filter.setFieldCode(entry.getKey().trim());
            filter.setOp("EQ");
            filter.setValue(entry.getValue());
            filters.add(filter);
        }
        EntitySceneQueryRespVO queried = entityService.queryEntities(
                EntityQueryScene.ENTITIES_BY_MODEL, "PAGE", "FULL", null, entityTypeCode,
                null, null, null, null, null, null, null, null, null,
                req.getPageNo(), req.getPageSize(), null, null, filters,
                null, null, null, null, null, entityTypeCode);
        PageResult<EntityRespVO> page = queried == null ? null : queried.getPage();
        if (page == null || page.getList() == null) {
            return new PageResult<>(List.of(), 0L);
        }
        return new PageResult<>(EntityDtoConvert.toDtoList(page.getList()), page.getTotal());
    }

    /** 这本目录下的全部型号（编号、编码、名称）。 */
    public List<EntityModelDTO> listModels(String entityTypeCode) {
        if (StrUtil.isBlank(entityTypeCode)) {
            throw new ServiceException(400, "底座类型编码不能为空");
        }
        List<EntityModelDTO> models = new ArrayList<>();
        for (ModelDO model : modelMapper.selectByEntityTypeCode(entityTypeCode.trim())) {
            EntityModelDTO dto = new EntityModelDTO();
            dto.setId(model.getId());
            dto.setCode(model.getCode());
            dto.setName(model.getName());
            models.add(dto);
        }
        return models;
    }

    /**
     * 这本目录启用的分类树，以及每条记录归在哪些分类下。读这本目录启用的分类树，根节点是目录本身，从它的下级开始算。
     * 每个节点只取直接归在它上面的记录（归类关系），不补归类，也不往上级汇总。
     */
    public EntityCategoryMembershipDTO getEntityCategoryMembership(String entityTypeCode) {
        if (StrUtil.isBlank(entityTypeCode)) {
            throw new ServiceException(400, "底座类型编码不能为空");
        }
        String code = entityTypeCode.trim();
        EntityCategoryMembershipDTO membership = new EntityCategoryMembershipDTO();
        List<CategoryTreeRespVO> roots = categoryService.getCategoryTreeByType(code, ENABLED_CATEGORY);
        for (CategoryTreeRespVO root : roots == null ? List.<CategoryTreeRespVO>of() : roots) {
            collectMembership(code, root.getChildren(), null, membership);
        }
        return membership;
    }

    private void collectMembership(String entityTypeCode, List<CategoryTreeRespVO> nodes, Long parentId,
                                   EntityCategoryMembershipDTO membership) {
        if (nodes == null) {
            return;
        }
        for (CategoryTreeRespVO node : nodes) {
            if (node.getId() == null) {
                continue;
            }
            EntityCategoryMembershipDTO.Node dto = new EntityCategoryMembershipDTO.Node();
            dto.setId(node.getId());
            dto.setParentId(parentId);
            dto.setName(StrUtil.trim(node.getName()));
            membership.getCategories().add(dto);
            for (Long id : entityCategoryRelationService.listEntityIdsByCategoryIdOnly(node.getId(), entityTypeCode)) {
                membership.getCategoryIdsByEntity().computeIfAbsent(id, k -> new ArrayList<>()).add(node.getId());
            }
            collectMembership(entityTypeCode, node.getChildren(), node.getId(), membership);
        }
    }

    /**
     * 这个编码是否只剩已删除行。还有未删除的同编码时为 false。
     * 生成任务用来跳过已删除动作，不把编码不存在当成已删除。
     */
    public boolean isDeletedByCode(String code, String entityTypeCode) {
        return entityCoreService.isDeletedByCode(entityTypeCode, code);
    }

    public EntityRespDTO getByCode(String code, String entityTypeCode) {
        if (StrUtil.isBlank(code) || StrUtil.isBlank(entityTypeCode)) {
            return null;
        }
        EntityDO row = entityCoreService.findByExactCode(entityTypeCode, code.trim());
        if (row == null || row.getId() == null) {
            return null;
        }
        return get(row.getId(), entityTypeCode);
    }

    /**
     * 按编码一次定位实体，再一次加载完整基础字段。
     * 列表核对共享该批量结果，禁止逐编码调用详情接口。
     */
    public List<EntityRespDTO> listByCodes(List<String> codes, String entityTypeCode) {
        if (CollUtil.isEmpty(codes) || StrUtil.isBlank(entityTypeCode)) {
            return Collections.emptyList();
        }
        Set<String> seen = new HashSet<>();
        for (String code : codes) {
            if (StrUtil.isNotBlank(code)) {
                seen.add(code.trim());
            }
        }
        List<EntityDO> matched = entityCoreService.listByCodes(new ArrayList<>(seen), entityTypeCode.trim());
        List<Long> ids = matched.stream().map(EntityDO::getId).filter(java.util.Objects::nonNull).toList();
        List<EntityDO> loaded = entityCoreService.listByIdsWithDedicatedBaseFields(ids, entityTypeCode.trim());
        List<EntityRespVO> vos = EntityDoVoHelper.toRespVOList(
                loaded, customFieldValidationService, entityDedicatedColumnService);
        return EntityDtoConvert.toDtoList(vos);
    }

    /**
     * 按型号编码创建实体。缺型号或底座类型 → 报缺口，不猜默认型号。
     */
    public Long create(EntityWriteReqDTO req) {
        ModelDO model = requireModel(req);
        String entityTypeCode = requireEntityType(req, model);
        EntityCreateReqVO vo = new EntityCreateReqVO();
        Map<String, Object> baseFields = new LinkedHashMap<>();
        baseFields.put("entityTypeCode", entityTypeCode);
        baseFields.put("modelId", model.getId());
        if (StrUtil.isNotBlank(req.getName())) {
            baseFields.put("name", req.getName().trim());
        }
        baseFields.put("status", 1);
        baseFields.putAll(dedicatedBaseFields(req));
        vo.setBaseFields(baseFields);
        vo.setCustomFields(copyFields(req.getFields()));
        return entityService.create(vo);
    }

    /**
     * 按字段编码覆盖更新。先读旧值再合并，避免只带部分字段时把未传列抹掉。
     * 本次请求里的键若已在旧详情的基础列里（如步骤图默认空数组），必须用本次值盖掉，不能让旧空值再写回去。
     */
    public void updateFields(EntityWriteReqDTO req) {
        if (req == null || req.getId() == null) {
            throw new ServiceException(400, "实体 id 不能为空");
        }
        String entityTypeCode = StrUtil.trim(req.getEntityTypeCode());
        if (StrUtil.isBlank(entityTypeCode)) {
            throw new ServiceException(400, "底座类型编码不能为空");
        }
        EntityRespVO old = entityService.get(req.getId(), entityTypeCode);
        if (old == null) {
            throw new ServiceException(404, "实体不存在");
        }
        Map<String, Object> baseFields = old.getBaseFields() == null
                ? new LinkedHashMap<>()
                : new LinkedHashMap<>(old.getBaseFields());
        if (StrUtil.isNotBlank(req.getName())) {
            baseFields.put("name", req.getName().trim());
        }
        baseFields.put("entityTypeCode", entityTypeCode);
        Map<String, Object> customFields = old.getCustomFields() == null
                ? new LinkedHashMap<>()
                : new LinkedHashMap<>(old.getCustomFields());
        Map<String, Object> incoming = copyFields(req.getFields());
        customFields.putAll(incoming);
        for (Map.Entry<String, Object> entry : incoming.entrySet()) {
            if (entry.getKey() != null && baseFields.containsKey(entry.getKey())) {
                baseFields.put(entry.getKey(), entry.getValue());
            }
        }
        baseFields.putAll(dedicatedBaseFields(req));
        EntityUpdateReqVO vo = new EntityUpdateReqVO();
        vo.setId(req.getId());
        vo.setBaseFields(baseFields);
        vo.setCustomFields(customFields);
        entityService.update(vo);
    }

    public void delete(Long id, String entityTypeCode) {
        if (id == null) {
            throw new ServiceException(400, "实体 id 不能为空");
        }
        if (StrUtil.isBlank(entityTypeCode)) {
            throw new ServiceException(400, "底座类型编码不能为空");
        }
        EntityDeleteReqVO req = new EntityDeleteReqVO();
        req.setId(id);
        req.setEntityTypeCode(entityTypeCode.trim());
        entityService.delete(req);
    }

    /**
     * 读这个型号已经写下的字段默认值。没有分配或默认值为空则空着，不编一个数。
     */
    public String getModelFieldDefault(Long modelId, String fieldCode) {
        if (modelId == null || modelId <= 0 || StrUtil.isBlank(fieldCode)) {
            return null;
        }
        List<ModelFieldAssignmentDO> rows = modelFieldAssignmentMapper.selectByModelId(modelId);
        if (rows == null || rows.isEmpty()) {
            return null;
        }
        String code = fieldCode.trim();
        for (ModelFieldAssignmentDO row : rows) {
            if (row == null || !code.equals(row.getFieldCode())) {
                continue;
            }
            return StrUtil.trimToNull(row.getDefaultValue());
        }
        return null;
    }

    public Long getModelIdByCode(String modelCode) {
        if (StrUtil.isBlank(modelCode)) {
            throw new ServiceException(400, "型号编码不能为空");
        }
        ModelDO model = modelMapper.selectByCode(modelCode.trim());
        if (model == null || model.getId() == null) {
            throw new ServiceException(400, "型号不存在：" + modelCode);
        }
        return model.getId();
    }

    private ModelDO requireModel(EntityWriteReqDTO req) {
        if (req == null || StrUtil.isBlank(req.getModelCode())) {
            throw new ServiceException(400, "型号编码不能为空");
        }
        ModelDO model = modelMapper.selectByCode(req.getModelCode().trim());
        if (model == null || model.getId() == null) {
            throw new ServiceException(400, "型号不存在：" + req.getModelCode());
        }
        return model;
    }

    private static String requireEntityType(EntityWriteReqDTO req, ModelDO model) {
        String requested = req.getEntityTypeCode() == null ? "" : req.getEntityTypeCode().trim();
        String fromModel = model.getEntityTypeCode() == null ? "" : model.getEntityTypeCode().trim();
        if (StrUtil.isBlank(fromModel)) {
            throw new ServiceException(400, "型号没有底座类型");
        }
        if (StrUtil.isNotBlank(requested) && !requested.equals(fromModel)) {
            throw new ServiceException(400, "底座类型与型号不一致");
        }
        return fromModel;
    }

    /** 身份键由 entityTypeCode / modelCode / name 决定，不允许从基础字段里改。 */
    private static final Set<String> IDENTITY_KEYS = Set.of("entityTypeCode", "modelId", "name", "status", "id");

    /**
     * 请求里要写进基础字段的专用列值。夹带身份键直接拒绝，不静默忽略。
     */
    private static Map<String, Object> dedicatedBaseFields(EntityWriteReqDTO req) {
        Map<String, Object> base = copyFields(req.getBaseFields());
        for (String key : base.keySet()) {
            if (IDENTITY_KEYS.contains(key)) {
                throw new ServiceException(400, "基础字段里不能传 " + key + "，请用请求上的对应项");
            }
        }
        return base;
    }

    private static Map<String, Object> copyFields(Map<String, Object> fields) {
        return fields == null ? new LinkedHashMap<>() : new LinkedHashMap<>(fields);
    }

}
