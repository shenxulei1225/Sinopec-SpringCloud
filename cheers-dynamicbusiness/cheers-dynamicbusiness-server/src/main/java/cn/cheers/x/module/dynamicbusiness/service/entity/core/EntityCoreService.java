package cn.cheers.x.module.dynamicbusiness.service.entity.core;

import cn.cheers.x.framework.common.pojo.PageResult;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.entity.EntityDO;
import cn.cheers.x.module.dynamicbusiness.dal.repository.entity.PhysicalColumnFilter;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Entity Core Service
 *
 * <p>仅负责实体本体（实体表）相关的标准能力：</p>
 * <ul>
 *   <li>基础写入：create / update / delete</li>
 *   <li>基础读取：get / list / page（仅实体表条件）</li>
 * </ul>
 *
 * <p>不负责：</p>
 * <ul>
 *   <li>分类/模型/关系等跨主语编排</li>
 *   <li>树构建、跨表聚合、场景化查询路由</li>
 * </ul>
 */
public interface EntityCoreService {

    // ==================== Existence ====================

    /**
     * 检查指定业务类型下实体是否存在。
     *
     * @param entityId 实体ID
     * @param entityTypeCode 业务类型编码（用于路由动态表）
     * @return true=存在；false=不存在
     */
    boolean existsById(Long entityId, String entityTypeCode);

    /**
     * 批量过滤出“真实存在”的实体ID集合。
     *
     * @param entityIds 待校验实体ID列表
     * @param entityTypeCode 业务类型编码（用于路由动态表）
     * @return 存在的实体ID集合
     */
    Set<Long> filterExistingEntityIds(List<Long> entityIds, String entityTypeCode);

    // ==================== CRUD ====================

    /**
     * 创建实体（仅实体本体，不处理分类/关联关系）。
     *
     * @param entity 实体DO
     * @return 新增实体ID
     */
    Long create(EntityDO entity);

    /**
     * 创建实体；{@code physicalColumns} 非空时与核心列同 INSERT（专用表 NOT NULL 固定列）。
     *
     * @param entity 实体DO
     * @param physicalColumns 列名 → 库值；可空
     * @return 新增实体ID
     */
    Long create(EntityDO entity, Map<String, Object> physicalColumns);

    /**
     * 更新实体（仅实体本体字段）。
     *
     * @param entity 实体DO
     */
    void update(EntityDO entity);

    /**
     * 批量更新实体（仅实体本体字段）。
     *
     * @param entities 实体DO列表
     */
    void updateBatch(List<EntityDO> entities);

    /**
     * 删除实体（仅实体本体）。
     *
     * @param id 实体ID
     * @param entityTypeCode 业务类型编码
     */
    void delete(Long id, String entityTypeCode);

    /**
     * 从库里删掉这一行（不打删除标记）。默认「删除」配了物理删除时由通用删除调用。
     */
    void physicalDelete(Long id, String entityTypeCode);

    /**
     * 获取单个实体详情（本体）。
     *
     * @param id 实体ID
     * @param entityTypeCode 业务类型编码
     * @return 实体DO，不存在时返回 null
     */
    EntityDO get(Long id, String entityTypeCode);

    /**
     * 按业务编码精确取一条未删除实体（只含本体列）。
     * 参数清单等固定列不在这一行里；要完整档案走详情装配。
     *
     * @return 命中行；编码为空或不存在返回 null
     */
    EntityDO findByExactCode(String entityTypeCode, String code);

    /**
     * 这个编码是否只剩已删除行。还有未删除的同编码时返回 false。
     */
    boolean isDeletedByCode(String entityTypeCode, String code);

    /**
     * 按条件查询实体列表（本体）。
     *
     * @param entityTypeCode 业务类型编码
     * @param modelId 模型ID（可选）
     * @param status 状态（可选）
     * @return 实体DO列表
     */
    List<EntityDO> listEntities(String entityTypeCode, Long modelId, Integer status);

    /**
     * 按ID批量查询实体（本体）。
     *
     * @param ids 实体ID列表
     * @param entityTypeCode 业务类型编码
     * @return 实体DO列表
     */
    List<EntityDO> listByIds(List<Long> ids, String entityTypeCode);

    /**
     * 按有序 id 一次加载本页行：核心列 + 专用表基础字段列（含 custom_fields）。
     *
     * <p>空 id 列表返回空；结果按 {@code orderedIds} 保序；
     * 基础字段原始列值在 {@link EntityDO#getDedicatedBaseFieldValues()}。</p>
     *
     * @param orderedIds 本页实体 id（保序）
     * @param entityTypeCode 业务类型编码
     * @return 实体DO列表
     */
    List<EntityDO> listByIdsWithDedicatedBaseFields(List<Long> orderedIds, String entityTypeCode);

    /**
     * 同 {@link #listByIdsWithDedicatedBaseFields(List, String)}；
     * {@code includeCustomFields=false} 供列表热路径省略 JSON 列。
     */
    List<EntityDO> listByIdsWithDedicatedBaseFields(List<Long> orderedIds, String entityTypeCode,
                                                    boolean includeCustomFields);

    /**
     * 按实体本体条件分页查询。
     *
     * <p>仅作用于实体表本体字段（entityTypeCode / modelId / status / keyword），
     * 不涉及分类、关系或聚合逻辑。</p>
     *
     * @param entityTypeCode 业务类型编码
     * @param modelId 模型ID（可选）
     * @param status 状态（可选）
     * @param keyword 关键词（可选）
     * @param pageNo 页码
     * @param pageSize 每页条数
     * @return 分页结果
     */
    PageResult<EntityDO> pageEntities(String entityTypeCode, Long modelId, Integer status, String keyword, Integer pageNo, Integer pageSize);

    /**
     * 按实体表条件分页。物理列条件必须由上层按底座字段元数据校验后传入。
     */
    PageResult<EntityDO> pageEntities(String entityTypeCode, Long modelId, Integer status, String keyword,
                                      Integer pageNo, Integer pageSize,
                                      List<PhysicalColumnFilter> physicalFilters);

    /**
     * 按业务编码批量查询实体本体。
     */
    List<EntityDO> listByCodes(List<String> codes, String entityTypeCode);

    /**
     * 按多个模型ID进行实体本体分页查询。
     *
     * <p>使用完整的 modelIds 作为过滤条件，分页落在实体表侧。
     * 适用于“分类 -> 模型 -> 实体”的场景，避免在 model 层分页导致实体丢失。</p>
     *
     * @param entityTypeCode 业务类型编码
     * @param modelIds 模型ID列表（不能为空）
     * @param status 状态（可选）
     * @param keyword 关键词（可选）
     * @param pageNo 页码
     * @param pageSize 每页条数
     * @return 分页结果
     */
    PageResult<EntityDO> pageEntitiesByModelIds(String entityTypeCode, List<Long> modelIds, Integer status,
                                                    String keyword, Integer pageNo, Integer pageSize);

    // ==================== Tree / Path ====================

    /**
     * 移动实体到新的父节点下，并维护树路径。
     *
     * @param entityId 实体ID
     * @param entityTypeCode 业务类型编码
     * @param newParentId 新父实体ID，null/0 表示移动为根节点
     */
    void moveEntity(Long entityId, String entityTypeCode, Long newParentId);

    /**
     * 查询实体树原始节点列表（按业务类型/模型过滤）。
     *
     * <p>返回的是扁平节点集合，树结构组装由上层完成。</p>
     *
     * @param entityTypeCode 业务类型编码
     * @param modelId 模型ID（可选）
     * @return 实体DO扁平列表
     */
    List<EntityDO> listTreeEntities(String entityTypeCode, Long modelId);

    /**
     * 按父节点查询直接子实体；parentId 为 null 时仅返回根节点（parent_id IS NULL）。
     */
    List<EntityDO> listEntitiesByParentId(String entityTypeCode, Long parentId);

    /**
     * 按父节点分页查询直接子实体；parentId 为 null 时仅返回根节点（parent_id IS NULL）。
     */
    PageResult<EntityDO> pageEntitiesByParentId(String entityTypeCode, Long parentId, Integer pageNo, Integer pageSize);

    /**
     * 获取实体路径（从根到当前实体的名称路径）。
     * 前提是实体有数型结构的情况下使用  （todo:这个待分析是否要优化）
     *
     * @param entityId 实体ID
     * @param entityTypeCode 业务类型编码
     * @return 路径名称列表
     */
    List<String> getEntityPath(Long entityId, String entityTypeCode);

    // ==================== Precompute ====================

    /**
     * 按模型获取实体ID列表（用于预计算或批处理）。
     *
     * @param modelId 模型ID
     * @param entityTypeCode 业务类型编码
     * @return 实体ID列表
     */
    List<Long> getEntityIdsByModelId(Long modelId, String entityTypeCode);

    /**
     * 判断指定实体是否存在直接子实体。
     *
     * @param parentId 父实体ID
     * @param entityTypeCode 业务类型编码
     * @return 是否存在子实体
     */
    boolean existsByParentId(Long parentId, String entityTypeCode);
}

