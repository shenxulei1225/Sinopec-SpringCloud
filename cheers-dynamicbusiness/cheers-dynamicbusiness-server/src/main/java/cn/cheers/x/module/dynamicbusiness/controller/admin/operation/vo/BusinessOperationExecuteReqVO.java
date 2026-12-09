package cn.cheers.x.module.dynamicbusiness.controller.admin.operation.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Map;

@Schema(description = "提交一个业务操作")
@Data
public class BusinessOperationExecuteReqVO {

    @Schema(description = "记录所在目录的底座类型编码", requiredMode = Schema.RequiredMode.REQUIRED, example = "maintanance")
    @NotBlank(message = "目录编码不能为空")
    private String entityTypeCode;

    @Schema(description = "记录编号", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "记录不能为空")
    private Long entityId;

    @Schema(description = "业务操作编码", requiredMode = Schema.RequiredMode.REQUIRED, example = "accept")
    @NotBlank(message = "业务操作不能为空")
    private String operationCode;

    @Schema(description = "用户填写的内容，键是业务操作定义里的输入编码")
    private Map<String, Object> inputs;
}
