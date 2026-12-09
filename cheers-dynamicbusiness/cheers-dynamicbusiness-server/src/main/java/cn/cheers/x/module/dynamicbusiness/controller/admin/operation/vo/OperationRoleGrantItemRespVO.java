package cn.cheers.x.module.dynamicbusiness.controller.admin.operation.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "角色已勾选的一项业务操作")
@Data
public class OperationRoleGrantItemRespVO {

    private String entityTypeCode;
    private String operationCode;
}
