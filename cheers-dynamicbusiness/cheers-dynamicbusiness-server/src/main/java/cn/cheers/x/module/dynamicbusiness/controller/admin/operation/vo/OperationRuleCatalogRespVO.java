package cn.cheers.x.module.dynamicbusiness.controller.admin.operation.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Schema(description = "已登记的业务操作条件与效果编码")
@Data
public class OperationRuleCatalogRespVO {

    private List<RuleItemRespVO> criteria;
    private List<RuleItemRespVO> effects;

    @Data
    public static class RuleItemRespVO {
        private String code;
    }
}
