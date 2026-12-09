package cn.cheers.x.module.dynamicbusiness.service.operation.rule;

import cn.cheers.x.framework.common.pojo.PageResult;
import cn.cheers.x.module.dynamicbusiness.dal.repository.entity.EntityRepository;
import cn.cheers.x.module.dynamicbusiness.dal.repository.entity.PhysicalColumnFilter;
import cn.cheers.x.module.dynamicbusiness.service.entity.EntityDedicatedColumnService;
import cn.cheers.x.module.dynamicbusiness.service.operation.BusinessOperationCodes;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationContext;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationEffect;
import cn.cheers.x.module.dynamicbusiness.service.operation.OperationRuleParams;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 效果「连同下级记录一起删除」（delete_child_records）。只能挂在默认「删除」上。
 *
 * 参数：catalog → 下级记录所在目录；linkField → 下级记录上指向本记录的字段（必须是这本下级目录的专用列）。
 * 用户在数据页删一条上级记录时：找出下级目录里 linkField 等于这条记录编号的全部记录，登记到这次删除里。
 * 删除入口按默认「删除」的删除方式（打标记或物理删除）先删下级，再删上级。
 *
 * 不管什么：不自己删记录。删除、关系清理、缓存都由通用删除做。
 * 禁止：linkField 不是专用列时去自定义字段里猜；挂在新建、修改或别的业务操作上。
 */
@Component
public class ChildRecordDeleteEffect implements OperationEffect {

    private static final int PAGE_SIZE = 500;

    private final EntityRepository entityRepository;
    private final EntityDedicatedColumnService dedicatedColumnService;

    public ChildRecordDeleteEffect(EntityRepository entityRepository,
                                   EntityDedicatedColumnService dedicatedColumnService) {
        this.entityRepository = entityRepository;
        this.dedicatedColumnService = dedicatedColumnService;
    }

    @Override
    public String code() {
        return "delete_child_records";
    }

    @Override
    public void apply(OperationContext context, OperationRuleParams params) {
        if (!BusinessOperationCodes.DELETE.equals(context.operationCode())) {
            throw params.configError("连同下级记录一起删除只能挂在默认「删除」上");
        }
        String catalog = params.text("catalog");
        String linkField = params.text("linkField");
        String column = dedicatedColumnService.resolvePhysicalColumn(catalog, linkField);
        if (column == null) {
            throw params.configError("下级目录 " + catalog + " 的字段 " + linkField + " 不是专用列，不能按它找下级记录");
        }
        context.stageChildDelete(catalog, childIds(catalog, column, context.entityId()));
    }

    private List<Long> childIds(String catalog, String column, Long parentId) {
        List<Long> ids = new ArrayList<>();
        int pageNo = 1;
        while (true) {
            EntityRepository.EntityQuery query = EntityRepository.EntityQuery.builder()
                    .entityTypeCode(catalog)
                    .pageNo(pageNo)
                    .pageSize(PAGE_SIZE)
                    .physicalFilters(List.of(new PhysicalColumnFilter(column, "EQ", parentId)))
                    .build();
            PageResult<Long> page = entityRepository.findPageIds(query);
            List<Long> rows = page == null || page.getList() == null ? List.of() : page.getList();
            ids.addAll(rows);
            if (rows.size() < PAGE_SIZE) {
                return ids;
            }
            pageNo++;
        }
    }
}
