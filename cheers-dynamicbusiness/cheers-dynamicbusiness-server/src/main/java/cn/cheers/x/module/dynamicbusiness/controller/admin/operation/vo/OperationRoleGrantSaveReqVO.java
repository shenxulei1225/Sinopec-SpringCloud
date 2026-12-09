package cn.cheers.x.module.dynamicbusiness.controller.admin.operation.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Schema(description = "整份替换角色的业务操作授权")
@Data
public class OperationRoleGrantSaveReqVO {

    @NotNull
    private Long roleId;
    @Valid
    private List<OperationRoleGrantItemReqVO> items;

    @Data
    public static class OperationRoleGrantItemReqVO {
        @NotNull
        private String entityTypeCode;
        @NotNull
        private String operationCode;
    }
}
