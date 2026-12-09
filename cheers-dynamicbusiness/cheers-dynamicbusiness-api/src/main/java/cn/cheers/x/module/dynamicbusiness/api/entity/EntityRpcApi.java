package cn.cheers.x.module.dynamicbusiness.api.entity;

import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityCategoryMembershipDTO;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityFieldPageReqDTO;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityModelDTO;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityRespDTO;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityPageReqDTO;
import cn.cheers.x.module.dynamicbusiness.api.entity.dto.EntityWriteReqDTO;
import cn.cheers.x.module.dynamicbusiness.enums.ApiConstants;
import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.framework.common.pojo.PageResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

/**
 * 动态业务通用实体 RPC。读按 id / 编码；写按型号编码落到对应底座表。
 *
 * <p>跨模块只存实体 id；读写都须带 {@code entityTypeCode} 路由到对应存储策略。</p>
 */
@FeignClient(name = ApiConstants.NAME)
@Tag(name = "RPC 服务 - 动态业务实体读")
public interface EntityRpcApi {

    String PREFIX = ApiConstants.DYNAMICBUSINESS_PREFIX + "/entity";

    @GetMapping(PREFIX + "/get")
    @Operation(summary = "获取单个实体详情")
    CommonResult<EntityRespDTO> getEntity(
            @RequestParam("id") Long id,
            @Parameter(description = "实体类型编码", required = true, example = "facility")
            @RequestParam("entityTypeCode") String entityTypeCode);

    @GetMapping(PREFIX + "/list-by-ids")
    @Operation(summary = "按 ID 批量获取实体")
    CommonResult<List<EntityRespDTO>> listEntitiesByIds(
            @RequestParam("ids") List<Long> ids,
            @Parameter(description = "实体类型编码", required = true, example = "facility")
            @RequestParam("entityTypeCode") String entityTypeCode);

    @GetMapping(PREFIX + "/exists")
    @Operation(summary = "判断实体是否存在")
    CommonResult<Boolean> existsEntity(
            @RequestParam("id") Long id,
            @Parameter(description = "实体类型编码", required = true, example = "facility")
            @RequestParam("entityTypeCode") String entityTypeCode);

    @GetMapping(PREFIX + "/list")
    @Operation(summary = "按实体类型列出实体（可选按 modelId 过滤）")
    CommonResult<List<EntityRespDTO>> listEntities(
            @Parameter(description = "实体类型编码", required = true, example = "facility")
            @RequestParam("entityTypeCode") String entityTypeCode,
            @RequestParam(value = "modelId", required = false) Long modelId);

    /**
     * 实体表负责分页和基础字段过滤。调用方只核对返回的当前页。
     */
    @PostMapping(PREFIX + "/page")
    @Operation(summary = "按实体表条件分页")
    CommonResult<PageResult<EntityRespDTO>> pageEntities(@RequestBody EntityPageReqDTO req);

    /**
     * 按字段等值分页，和数据页列表同一条查数。每条带完整详情（基础字段和自定义字段两袋）。
     * 按登录人的数据范围收窄。
     */
    @PostMapping(PREFIX + "/page-by-fields")
    @Operation(summary = "按字段等值分页（完整详情）")
    CommonResult<PageResult<EntityRespDTO>> pageEntitiesByFields(@RequestBody EntityFieldPageReqDTO req);

    /** 这本目录下的全部型号。没有型号返回空列表；调用方自己决定要不要只认唯一一个。 */
    @GetMapping(PREFIX + "/models")
    @Operation(summary = "列出一本目录的型号")
    CommonResult<List<EntityModelDTO>> listModels(@RequestParam("entityTypeCode") String entityTypeCode);

    /**
     * 这本目录启用的分类树，以及每条记录归在哪些分类下。根节点（目录本身）不算分类。
     * 只读，不补归类。调用方按分类树自己决定取哪一个名称、怎么往上汇总。
     */
    @GetMapping(PREFIX + "/category-membership")
    @Operation(summary = "列出一本目录的分类树与记录归类")
    CommonResult<EntityCategoryMembershipDTO> getEntityCategoryMembership(@RequestParam("entityTypeCode") String entityTypeCode);

    @GetMapping(PREFIX + "/deleted-by-code")
    @Operation(summary = "编码是否只剩已删除行")
    CommonResult<Boolean> isDeletedByCode(
            @RequestParam("code") String code,
            @Parameter(description = "实体类型编码", required = true, example = "action")
            @RequestParam("entityTypeCode") String entityTypeCode);

    @GetMapping(PREFIX + "/get-by-code")
    @Operation(summary = "按业务编码获取实体")
    CommonResult<EntityRespDTO> getEntityByCode(
            @RequestParam("code") String code,
            @Parameter(description = "实体类型编码", required = true, example = "facility")
            @RequestParam("entityTypeCode") String entityTypeCode);

    @GetMapping(PREFIX + "/list-by-codes")
    @Operation(summary = "按业务编码批量获取实体")
    CommonResult<List<EntityRespDTO>> listEntitiesByCodes(
            @RequestParam("codes") List<String> codes,
            @Parameter(description = "实体类型编码", required = true, example = "facility")
            @RequestParam("entityTypeCode") String entityTypeCode);

    @PostMapping(PREFIX + "/create")
    @Operation(summary = "按型号编码创建实体")
    CommonResult<Long> createEntity(@RequestBody EntityWriteReqDTO req);

    @PutMapping(PREFIX + "/update-fields")
    @Operation(summary = "按字段编码更新实体")
    CommonResult<Boolean> updateEntityFields(@RequestBody EntityWriteReqDTO req);

    @GetMapping(PREFIX + "/model-id")
    @Operation(summary = "按型号编码取型号 id")
    CommonResult<Long> getModelIdByCode(@RequestParam("modelCode") String modelCode);

    @GetMapping(PREFIX + "/model-field-default")
    @Operation(summary = "按型号取已分配字段的默认值")
    CommonResult<String> getModelFieldDefault(
            @RequestParam("modelId") Long modelId,
            @RequestParam("fieldCode") String fieldCode);

    @DeleteMapping(PREFIX + "/delete")
    @Operation(summary = "删除实体")
    CommonResult<Boolean> deleteEntity(
            @RequestParam("id") Long id,
            @RequestParam("entityTypeCode") String entityTypeCode);

    /**
     * 实体—实体适用关联：按关联表双向取对端 id，不按字段码过滤。
     * 与数据页「相关实体」筛选同一条读法。任一侧空则空列表。
     */
    @GetMapping(PREFIX + "/counterpart-ids")
    @Operation(summary = "按关联取对端实体 id")
    CommonResult<List<Long>> listCounterpartEntityIds(
            @RequestParam("relatedEntityIds") List<Long> relatedEntityIds,
            @RequestParam("relatedEntityTypeCode") String relatedEntityTypeCode,
            @RequestParam("listEntityTypeCode") String listEntityTypeCode);

    @GetMapping(PREFIX + "/counterpart-ids-grouped")
    @Operation(summary = "批量按关联取对端实体 id 并保留分组")
    CommonResult<Map<Long, List<Long>>> listCounterpartEntityIdsGrouped(
            @RequestParam("relatedEntityIds") List<Long> relatedEntityIds,
            @RequestParam("relatedEntityTypeCode") String relatedEntityTypeCode,
            @RequestParam("listEntityTypeCode") String listEntityTypeCode);

}
